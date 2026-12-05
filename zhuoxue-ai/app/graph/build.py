"""题目生成 LangGraph 的图组装。

拓扑：
START → validate_request → load_history → generate_draft → normalize_check
      → verify_answer → finalize → END
失败分支：
- 入参非法 → END
- 结构校验失败且未超限 → repair → normalize_check（循环）
- 结构校验失败且超限 → END
- 复核不通过且未超限 → repair → normalize_check（循环）
- 复核不通过且超限 → finalize（带 verified=0 返回）
"""

from langgraph.graph import END, START, StateGraph

from app.core.config import settings
from app.graph.nodes import (
    finalize,
    generate_draft,
    load_history,
    normalize_check,
    repair,
    validate_request,
    verify_answer,
)
from app.graph.state import GenerateState
from app.schemas.generate import GenerateRequest

def _route_after_validate(state: GenerateState) -> str:
    """入参不合法直接结束，合法则进入历史检索。"""
    return END if state.get("error") else "load_history"

def _route_after_check(state: GenerateState) -> str:
    """结构校验后的分支：终止 / 纠错 / 复核。"""
    if state.get("error"):
        return END
    if state.get("parse_error"):
        return "repair"
    return "verify_answer"

def _route_after_draft(state: GenerateState) -> str:
    """出题调用异常直接结束，正常则进入结构校验。"""
    return END if state.get("error") else "normalize_check"

def _route_after_verify(state: GenerateState) -> str:
    """复核后的分支：跳过或通过则收尾，未通过且还有次数则纠错。"""
    verify = state.get("verify")
    if verify is None or verify.get("verified") == 1:
        return "finalize"
    if state.get("attempts", 0) < state.get("max_attempts", 1):
        return "repair"
    # 次数用尽仍不通过，也照常返回，由 verified=0 告知前端
    return "finalize"

def _route_after_repair(state: GenerateState) -> str:
    """纠错调用异常直接结束，否则重新走结构校验。"""
    return END if state.get("error") else "normalize_check"

def _build_graph():
    """构建并编译题目生成图，模块加载时只编译一次。"""
    builder = StateGraph(GenerateState)

    builder.add_node("validate_request", validate_request)
    builder.add_node("load_history", load_history)
    builder.add_node("generate_draft", generate_draft)
    builder.add_node("normalize_check", normalize_check)
    builder.add_node("verify_answer", verify_answer)
    builder.add_node("repair", repair)
    builder.add_node("finalize", finalize)

    builder.add_edge(START, "validate_request")
    builder.add_conditional_edges(
        "validate_request",
        _route_after_validate,
        {"load_history": "load_history", END: END},
    )
    builder.add_edge("load_history", "generate_draft")
    builder.add_conditional_edges(
        "generate_draft",
        _route_after_draft,
        {"normalize_check": "normalize_check", END: END},
    )
    builder.add_conditional_edges(
        "normalize_check",
        _route_after_check,
        {"repair": "repair", "verify_answer": "verify_answer", END: END},
    )
    builder.add_conditional_edges(
        "verify_answer",
        _route_after_verify,
        {"repair": "repair", "finalize": "finalize"},
    )
    # 纠错产物需要重新走一遍校验，而不是直接回到出题节点
    builder.add_conditional_edges(
        "repair",
        _route_after_repair,
        {"normalize_check": "normalize_check", END: END},
    )
    builder.add_edge("finalize", END)

    return builder.compile()

generate_graph = _build_graph()

def run_generate(request: GenerateRequest) -> GenerateState:
    """执行一次完整的题目生成图，返回最终状态。

    max_attempts 通过配置注入，未配置时默认 2（首次 + 1 次纠错）。
    """
    initial_state: GenerateState = {
        "request": request,
        "attempts": 0,
        "max_attempts": settings.generate_max_attempts,
        "trace": ["start"],
    }
    return generate_graph.invoke(initial_state)