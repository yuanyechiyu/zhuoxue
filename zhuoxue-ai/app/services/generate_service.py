"""题目生成服务：只做薄封装，编排逻辑全部交给 LangGraph 图。"""

from app.graph.build import run_generate
from app.schemas.generate import GenerateRequest, GenerateResponse

def generate(request: GenerateRequest) -> GenerateResponse:
    """执行题目生成图，并把最终状态转换为对外响应模型。

    入参校验、历史检索、出题、结构校验、复核与纠错都由图中节点完成，
    这里只负责错误兜底和响应转换，避免与节点逻辑重复。
    """
    state = run_generate(request)
    if state.get("error") or not state.get("response"):
        raise ValueError(state.get("error") or "AI 生成失败，请重试")
    return GenerateResponse(**state["response"])