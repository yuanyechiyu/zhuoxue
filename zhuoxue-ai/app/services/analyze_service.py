import json
import logging

from pydantic import ValidationError

from app.core.models import get_chat_model
from app.core.prompts import (
    ANALYZE_SYSTEM_PROMPT,
    build_analyze_user_prompt,
)
from app.schemas.analyze import AnalyzeRequest, AnalyzeResponse
from app.services import knowledge_node_service, question_vector_service

logger = logging.getLogger(__name__)


def analyze(request: AnalyzeRequest) -> AnalyzeResponse:
    """
    分析学生错题，返回结构化分析结果。
    """
    try:
        # 1. 加载知识点图谱
        catalog = knowledge_node_service.get_knowledge_by_stage(stage=request.stage)

        # 2. 构造消息列表
        messages = [
            {"role": "system", "content": ANALYZE_SYSTEM_PROMPT},
            {"role": "user", "content": build_analyze_user_prompt(
                request,
                catalog=catalog
            )},
        ]

        # 3. 调用 LLM
        ai_response = get_chat_model().invoke(messages)
        raw_content = ai_response.content.strip()

        if raw_content.startswith("```"):
            raw_content = raw_content.split("\n", 1)[-1].rsplit("```", 1)[0].strip()

        # 4. 尝试解析 JSON
        try:
            data = json.loads(raw_content)
        except json.JSONDecodeError as e:
            logger.error(f"LLM 返回非 JSON 格式: {raw_content[:200]}")
            raise ValueError("AI 返回格式错误，请重试") from e

        # 5. 校验必填字段是否存在
        required_keys = [
            "stage", "subject", "chapter", "knowledgePoint",
            "questionType", "difficulty", "correctAnswer",
            "errorReason", "aiAnalysis", "aiSolution",
        ]
        for key in required_keys:
            if key not in data:
                raise ValueError(f"AI 返回缺少必要字段: {key}")

        # 6. 强制 stage 与请求一致（防止 LLM 篡改）
        data["stage"] = request.stage

        # 7. 校验 questionType 是否在允许范围内
        allowed_types = {"选择题","填空题","判断题","计算题","解答题","证明题","应用题","其他"}
        if data["questionType"] not in allowed_types:
            logger.warning(f"非法题型 {data['questionType']}，重置为 '其他'")
            data["questionType"] = "其他"

        # 8. 校验 difficulty 范围 1~5
        diff = data.get("difficulty", 3)
        if not isinstance(diff, int) or diff < 1 or diff > 5:
            data["difficulty"] = 3

        # 9. 确保 knowledgePoint 存在于候选清单中（可选严格校验）
        #    如果 catalog 是字典结构，可以检查叶子节点名
        #    这里简单跳过，由 LLM 保证

        # 10. 转换为 Pydantic 模型（自动校验类型）
        try:
            response = AnalyzeResponse(**data)
        except ValidationError as ve:
            logger.error(f"字段类型校验失败: {ve.errors()}")
            raise ValueError("AI 返回数据结构异常") from ve

        question_vector_service.store_question(request, response)

        return response

    except Exception as e:
        logger.exception("分析题目时发生异常")
        # 生产环境可返回一个默认错误响应，或向上抛出
        raise