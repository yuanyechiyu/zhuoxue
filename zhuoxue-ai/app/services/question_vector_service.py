import logging
import time
import uuid
from functools import lru_cache
from pathlib import Path

import chromadb
from langchain_chroma import Chroma

from app.core.config import settings
from app.core.models import get_embedding_model
from app.schemas.analyze import AnalyzeRequest, AnalyzeResponse

logger = logging.getLogger(__name__)

_PROJECT_ROOT = Path(__file__).resolve().parents[2]

def _resolve_persist_dir() -> Path:
    path = Path(settings.chroma_persist_dir)
    return path if path.is_absolute() else _PROJECT_ROOT / path

@lru_cache
def _get_client():
    persist_dir = _resolve_persist_dir()
    persist_dir.mkdir(parents=True, exist_ok=True)
    return chromadb.PersistentClient(path=str(persist_dir))

def get_user_collection_name(user_id: int) -> str:
    return f"{settings.chroma_collection_prefix}_{user_id}"

@lru_cache
def _get_vector_store(user_id: int) -> Chroma:
    return Chroma(
        client=_get_client(),
        collection_name=get_user_collection_name(user_id),
        embedding_function=get_embedding_model(),
    )

def _build_metadata(request: AnalyzeRequest, response: AnalyzeResponse) -> dict:
    return {
        "user_id": request.user_id,
        "stage": response.stage,
        "subject": response.subject,
        "chapter": response.chapter,
        "knowledge_point": response.knowledgePoint,
        "question_type": response.questionType,
        "difficulty": response.difficulty,
        "correct_answer": response.correctAnswer or "",
        "error_reason": response.errorReason or "",
        "my_answer": request.my_answer or "",
        "created_at": int(time.time()),
    }

def store_question(request: AnalyzeRequest, response: AnalyzeResponse) -> None:
    """
    将用户提交的错题向量化后写入 Chroma，按 userId 划分集合。
    存储失败只记录日志，不影响分析主流程。
    """
    if not settings.embedding_model:
        logger.warning("未配置 EMBEDDING_MODEL，跳过错题向量化存储")
        return

    try:
        vector_store = _get_vector_store(request.user_id)
        vector_store.add_texts(
            texts=[request.content],
            metadatas=[_build_metadata(request, response)],
            ids=[uuid.uuid4().hex],
        )
        logger.info(
            "错题向量化存储成功 user_id=%s collection=%s",
            request.user_id,
            get_user_collection_name(request.user_id),
        )
    except Exception:
        logger.exception("错题向量化存储失败 user_id=%s", request.user_id)

def search_similar(
    user_id: int,
    query: str,
    top_k: int = 3,
    knowledge_point: str | None = None,
) -> list[dict]:
    """
    检索用户历史错题中与 query 最相似的 top_k 条记录。
    检索失败或未配置向量模型时返回空列表，不影响生成主流程。
    """
    query = (query or "").strip()
    if not query or not settings.embedding_model:
        return []

    try:
        vector_store = _get_vector_store(user_id)
        results = vector_store.similarity_search_with_score(
            query,
            k=top_k,
            filter={"knowledge_point": knowledge_point} if knowledge_point else None,
        )
    except Exception:
        logger.exception("错题相似检索失败 user_id=%s", user_id)
        return []

    history: list[dict] = []
    seen: set[str] = set()
    for document, score in results:
        content = (document.page_content or "").strip()
        if not content or content == query or content in seen:
            continue
        seen.add(content)
        history.append(
            {
                "content": content,
                "metadata": document.metadata or {},
                "score": score,
            }
        )
    return history