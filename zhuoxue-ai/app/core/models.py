# 聊天模型相关函数
from functools import lru_cache

from langchain.chat_models import init_chat_model
from langchain.embeddings import init_embeddings

from app.core.config import settings


@lru_cache
def get_chat_model():
    return init_chat_model(
        model=f"openai:{settings.llm_chat_model}",
        api_key=settings.llm_chat_api_key,
        base_url=settings.llm_chat_base_url,
        temperature=settings.llm_chat_temperature,
        timeout=settings.llm_chat_timeout,
        max_retries=settings.llm_chat_max_retries,
    )

@lru_cache  # 使用lru_cache装饰器缓存函数结果，避免重复初始化模型
def get_embedding_model():
    return init_embeddings(
        model=f"openai:{settings.embedding_model}",  # 设置模型名称，格式为"openai:模型名称"
        api_key=settings.embedding_api_key,  # 设置API密钥
        base_url=settings.embedding_base_url,  # 设置API基础URL
    )
