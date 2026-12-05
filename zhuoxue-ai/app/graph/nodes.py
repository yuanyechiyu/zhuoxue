"""题目生成 LangGraph 的七个节点实现。

执行顺序：
1. validate_request  入参校验与归一化（纯代码，不消耗 LLM）
2. load_history      检索历史错题（纯代码，失败降级为空）
3. generate_draft    首次出题（LLM）
4. normalize_check   解析与结构校验（纯代码）
5. verify_answer     独立复核（LLM）
6. repair            带错误原因重新生成（LLM）
7. finalize          组装最终响应（纯代码，不入库）
"""

import json
import logging

from pydantic import ValidationError

from app.core.config import settings
from app.core.models import get_chat_model
from app.core.prompts import (
    GENERATE_SYSTEM_PROMPT,
    VERIFY_SYSTEM_PROMPT,
    build_generate_user_prompt,
    build_repair_user_prompt,
    build_verify_user_prompt,
)
from app.graph.state import GenerateState
from app.schemas.generate import GenerateRequest, GenerateResponse
from app.services import question_vector_service

logger = logging.getLogger(__name__)

# 允许的题型白名单，模型输出超出范围时统一归为"其他"
ALLOWED_QUESTION_TYPES = {
    "选择题", "填空题", "判断题", "计算题",
    "解答题", "证明题", "应用题", "其他",
}

# GenerateResponse 必须包含的字段，缺任一即视为结构不合法
REQUIRED_FIELDS = (
    "questionType", "difficulty", "content",
    "answer", "analysis", "verified", "verifyNote",
)

def _strip_fence(text: str) -> str:
    """去掉模型可能包裹的 Markdown 代码块围栏，返回纯内容。"""
    text = (text or "").strip()
    if text.startswith("```"):
        # 去掉首行的 ```json / ``` 标记，以及结尾的 ```
        text = text.split("\n", 1)[-1].rsplit("```", 1)[0].strip()
    return text

def _invoke_and_parse(messages: list[dict]) -> tuple[str, dict | None]:
    """调用 LLM 并尝试解析为字典。

    返回 (原始文本, 解析后的字典或 None)：
    - 原始文本始终保留，供 repair 节点作为"上一版"输入；
    - 解析失败不抛异常，交由 normalize_check 统一判定。
    """
    response = get_chat_model().invoke(messages)
    content = response.content
    if not isinstance(content, str):
        # 部分模型会返回内容块列表，这里统一转成字符串
        content = str(content)
    raw = content.strip()
    try:
        parsed = json.loads(_strip_fence(raw))
    except json.JSONDecodeError:
        parsed = None
    return raw, parsed if isinstance(parsed, dict) else None

def _load_history_questions(request: GenerateRequest) -> list[dict]:
    """检索该用户的历史错题作为生成参考。

    优先按题目内容做相似检索；没有内容时按知识点检索；
    知识点检索首次为空时再做一次纯知识点检索兜底。
    """
    content = (request.content or "").strip()
    if content:
        return question_vector_service.search_similar(
            request.user_id, content, top_k=settings.generate_history_top_k
        )

    knowledge_point = (request.knowledge_point or "").strip()
    if not knowledge_point:
        return []

    history = question_vector_service.search_similar(
        request.user_id,
        knowledge_point,
        top_k=settings.generate_history_top_k,
        knowledge_point=knowledge_point,
    )
    if not history:
        history = question_vector_service.search_similar(
            request.user_id, knowledge_point, top_k=settings.generate_history_top_k
        )
    return history

def _check_failure(state: GenerateState, reason: str) -> dict:
    """normalize_check 的失败分支：未超限则交给 repair，超限则终止。"""
    attempts = state.get("attempts", 0)
    max_attempts = state.get("max_attempts", 1)
    if attempts >= max_attempts:
        # 已无重试机会，写入终止性错误，路由会直接走向 END
        return {
            "parse_error": reason,
            "error": f"题目生成失败：{reason}",
            "trace": ["normalize_check:exhausted"],
        }
    return {"parse_error": reason, "trace": ["normalize_check:retry"]}

def validate_request(state: GenerateState) -> dict:
    """节点 1：入参校验与归一化。

    在调用任何外部资源之前完成校验，避免"先花 token 再报错"。
    """
    request = state["request"]

    # 知识点是出题的核心约束，缺失则无法生成有意义的题
    if not (request.knowledge_point or "").strip():
        return {"error": "知识点不能为空", "trace": ["validate_request:invalid"]}

    # 学段约束是防止跨学段出题的前提
    if not (request.stage or "").strip():
        return {"error": "学段不能为空", "trace": ["validate_request:invalid"]}

    # 题型白名单归一化
    question_type = (request.question_type or "").strip()
    if question_type not in ALLOWED_QUESTION_TYPES:
        question_type = "解答题"

    # 难度归一化到 1~5
    difficulty = request.difficulty if isinstance(request.difficulty, int) else 3
    difficulty = max(1, min(5, difficulty))

    # 用 model_copy 生成新对象，遵守"节点不原地修改 state"的约定
    normalized = request.model_copy(
        update={"question_type": question_type, "difficulty": difficulty}
    )
    return {"request": normalized, "trace": ["validate_request:ok"]}

def load_history(state: GenerateState) -> dict:
    """节点 2：检索历史错题。

    历史错题只是"锦上添花"，任何异常都降级为空列表，不阻断主流程。
    """
    try:
        history = _load_history_questions(state["request"])
    except Exception:
        logger.exception("历史错题检索失败，降级为空列表")
        history = []
    return {"history": history, "trace": [f"load_history:{len(history)}"]}

def generate_draft(state: GenerateState) -> dict:
    """节点 3：首次出题。

    只负责"拿到模型结果"，不做字段校验；校验交给 normalize_check。
    attempts 在这里递增，保证路由判断口径统一。
    """
    request = state["request"]
    messages = [
        {"role": "system", "content": GENERATE_SYSTEM_PROMPT},
        {
            "role": "user",
            "content": build_generate_user_prompt(
                request, history_questions=state.get("history") or []
            ),
        },
    ]
    try:
        raw, draft = _invoke_and_parse(messages)
    except Exception as exc:
        # 模型调用本身失败（网络/鉴权等），直接终止，不再重试
        logger.exception("题目生成调用失败")
        return {
            "error": f"题目生成调用失败：{exc}",
            "trace": ["generate_draft:exception"],
        }
    return {
        "raw_output": raw,
        "draft": draft,
        "attempts": state.get("attempts", 0) + 1,
        "trace": ["generate_draft:ok" if draft else "generate_draft:not_json"],
    }

def normalize_check(state: GenerateState) -> dict:
    """节点 4：解析与结构校验。

    这是所有重试判断的"质检闸门"：
    - 失败时写 parse_error，路由决定是 repair 还是终止；
    - 成功时必须显式把 parse_error 置为 None，否则旧错误会残留。
    """
    draft = state.get("draft")
    if not isinstance(draft, dict):
        return _check_failure(state, "JSON 解析失败")

    # 必填字段检查
    missing = [key for key in REQUIRED_FIELDS if key not in draft]
    if missing:
        return _check_failure(state, f"生成结果缺少字段：{', '.join(missing)}")

    # 复制一份再改，避免原地修改 state 中的对象
    draft = dict(draft)

    # 题型、难度二次归一化，防御模型越界
    if draft.get("questionType") not in ALLOWED_QUESTION_TYPES:
        draft["questionType"] = "其他"
    difficulty = draft.get("difficulty")
    if not isinstance(difficulty, int) or not 1 <= difficulty <= 5:
        draft["difficulty"] = 3

    # 文本字段统一转成字符串，避免 None 进入响应模型
    for key in ("content", "answer", "analysis", "verifyNote"):
        value = draft.get(key)
        draft[key] = value if isinstance(value, str) else ("" if value is None else str(value))

    # verified 只接受 1/0，兼容模型输出 true/"1" 等写法
    draft["verified"] = 1 if str(draft.get("verified")).strip().lower() in {"1", "true"} else 0

    # 题干为空视为无效题目
    if not draft["content"].strip():
        return _check_failure(state, "生成结果题干为空")

    # 最后交给 Pydantic 做类型层面的最终校验
    try:
        GenerateResponse(**draft)
    except ValidationError as exc:
        return _check_failure(state, f"生成结果结构异常：{exc.errors()}")

    return {"draft": draft, "parse_error": None, "trace": ["normalize_check:ok"]}

def verify_answer(state: GenerateState) -> dict:
    """节点 5：独立复核。

    用第二次 LLM 调用检查题干是否泄露答案、答案与解析是否一致、
    是否跨学段/跨学科。复核失败只降级为"未通过"，不抛异常。
    """
    # 配置关闭校验时跳过本节点，finalize 会回退使用草稿里的自校验字段
    if not settings.generate_verify_enabled:
        return {"trace": ["verify_answer:skipped"]}

    request = state["request"]
    draft = state.get("draft") or {}
    messages = [
        {"role": "system", "content": VERIFY_SYSTEM_PROMPT},
        {"role": "user", "content": build_verify_user_prompt(request, draft)},
    ]
    try:
        _, verdict = _invoke_and_parse(messages)
        if not isinstance(verdict, dict):
            verdict = {"verified": 0, "verifyNote": "校验结果解析失败"}
    except Exception:
        logger.exception("答案校验调用失败，降级为未通过")
        verdict = {"verified": 0, "verifyNote": "校验调用失败"}

    # 归一化复核结论
    verdict["verified"] = 1 if str(verdict.get("verified")).strip().lower() in {"1", "true"} else 0
    verdict["verifyNote"] = str(verdict.get("verifyNote") or "")
    return {"verify": verdict, "trace": [f"verify_answer:{verdict['verified']}"]}

def repair(state: GenerateState) -> dict:
    """节点 6：带错误原因重新生成。

    把"上一版原文 + 不通过原因"一起交给模型，要求它输出完整 JSON。
    attempts 同样在这里递增，与 generate_draft 口径一致。
    """
    request = state["request"]
    reason = (
        state.get("parse_error")
        or (state.get("verify") or {}).get("verifyNote")
        or "未通过校验"
    )
    messages = [
        {"role": "system", "content": GENERATE_SYSTEM_PROMPT},
        {
            "role": "user",
            "content": build_repair_user_prompt(
                request,
                history_questions=state.get("history") or [],
                previous_output=state.get("raw_output") or "",
                failure_reason=reason,
            ),
        },
    ]
    try:
        raw, draft = _invoke_and_parse(messages)
    except Exception as exc:
        logger.exception("题目纠错调用失败")
        return {
            "error": f"题目纠错调用失败：{exc}",
            "trace": ["repair:exception"],
        }
    return {
        "raw_output": raw,
        "draft": draft,
        "attempts": state.get("attempts", 0) + 1,
        "trace": ["repair:ok" if draft else "repair:not_json"],
    }

def finalize(state: GenerateState) -> dict:
    """节点 7：组装最终响应。

    只做数据组装，不写数据库——按项目既定流程，
    生成结果由用户确认后再通过独立保存接口入库。
    """
    draft = state.get("draft") or {}
    verify = state.get("verify") or {}

    # 复核被跳过时，回退使用草稿里的自校验字段，保持与原行为兼容
    verified = verify.get("verified", draft.get("verified", 0))
    verify_note = verify.get("verifyNote", draft.get("verifyNote", ""))

    response = {
        "questionType": draft.get("questionType", "解答题"),
        "difficulty": draft.get("difficulty", 3),
        "content": draft.get("content", ""),
        "answer": draft.get("answer", ""),
        "analysis": draft.get("analysis", ""),
        "verified": verified,
        "verifyNote": verify_note,
    }
    return {"response": response, "trace": ["finalize:ok"]}