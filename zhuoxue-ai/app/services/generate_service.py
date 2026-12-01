import json
import logging
from pydantic import ValidationError

from app.core.models import get_chat_model
from app.core.prompts import (
    GENERATE_SYSTEM_PROMPT,
    build_generate_user_prompt,
)
from app.schemas.generate import GenerateResponse, GenerateRequest
from app.services import question_vector_service

logger = logging.getLogger(__name__)

def _load_history_questions(request: GenerateRequest) -> list[dict]:
    """
    检索该用户的历史错题作为生成参考。
    有参考题目时按题目内容做相似检索，否则按知识点检索。
    检索异常时向量服务返回空列表，不影响生成主流程。
    """
    content = (request.content or "").strip()  # 获取并清理请求内容
    if content:  # 如果有内容，则按内容进行相似检索
        return question_vector_service.search_similar(request.user_id, content, top_k=3)
    knowledge_point = (request.knowledge_point or "").strip()  # 获取并清理知识点
    if not knowledge_point:  # 如果没有知识点，返回空列表
        return []
    # 首先尝试使用知识点进行检索
    history = question_vector_service.search_similar(
        request.user_id, knowledge_point, top_k=3, knowledge_point=knowledge_point
    )
    if not history:  # 如果首次检索无结果，尝试仅用知识点进行二次检索
        history = question_vector_service.search_similar(request.user_id, knowledge_point, top_k=3)
    return history  # 返回检索结果

def generate(request: GenerateRequest) -> GenerateResponse:
    """
    根据知识点生成变式训练题，返回包含题目、答案、解析等的字典。
    返回结构对应 GENERATE_SYSTEM_PROMPT 要求的字段。
    """
    try:
        history_questions = _load_history_questions(request)
        messages = [
            {"role": "system", "content": GENERATE_SYSTEM_PROMPT},
            {"role": "user", "content": build_generate_user_prompt(
                request,
                history_questions=history_questions,
            )},
        ]
        ai_response = get_chat_model().invoke(messages)
        raw_content = ai_response.content.strip()

        # 移除可能的 Markdown 代码块标记（防御性）
        if raw_content.startswith("```"):
            raw_content = raw_content.split("\n", 1)[-1].rsplit("```", 1)[0].strip()

        try:
            data = json.loads(raw_content)
        except json.JSONDecodeError as e:
            logger.error(f"LLM 返回非 JSON 格式: {raw_content[:200]}")
            raise ValueError("AI 返回格式错误，请重试") from e

        required = ["questionType", "difficulty", "content", "answer", "analysis", "verified", "verifyNote"]
        for k in required:
            if k not in data:
                raise ValueError(f"生成结果缺少字段: {k}")

        # 校验题型、难度等（同 analyze）
        allowed_types = {"选择题","填空题","判断题","计算题","解答题","证明题","应用题","其他"}
        if data["questionType"] not in allowed_types:
            data["questionType"] = "其他"

        diff = data.get("difficulty", 3)
        if not isinstance(diff, int) or diff < 1 or diff > 5:
            data["difficulty"] = 3

        try:
            response = GenerateResponse(**data)
        except ValidationError as ve:
            logger.error(f"字段类型校验失败: {ve.errors()}")
            raise ValueError("AI 返回数据结构异常") from ve

        return response

    except Exception as e:
        logger.exception("生成变式题失败")
        raise