# app/graph/state.py
from operator import add
from typing import Annotated, TypedDict
from app.schemas.generate import GenerateRequest

class GenerateState(TypedDict, total=False):
    request: GenerateRequest
    history: list[dict]
    draft: dict | None
    raw_output: str | None
    parse_error: str | None
    verify: dict | None
    attempts: int
    max_attempts: int
    response: dict | None
    error: str | None
    trace: Annotated[list[str], add]