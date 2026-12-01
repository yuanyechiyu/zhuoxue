import json
from functools import lru_cache
from pathlib import Path

from app.core.config import settings

_PROJECT_ROOT = Path(__file__).resolve().parents[2]

def _resolve_data_path() -> Path:
    data_path = Path(settings.knowledge_data_path)
    return data_path if data_path.is_absolute() else _PROJECT_ROOT / data_path

@lru_cache
def load_knowledge_map() -> dict[str, dict[str, dict[str, list[str]]]]:
    data_path = _resolve_data_path()
    if not data_path.exists():
        return {}
    with data_path.open("r", encoding="utf-8") as fp:
        raw = json.load(fp)
    return raw

def get_knowledge_by_stage(stage: str) -> dict[str,dict[str, list[str]]]:
    raw = load_knowledge_map()
    res = raw.get(stage)
    return res or {}