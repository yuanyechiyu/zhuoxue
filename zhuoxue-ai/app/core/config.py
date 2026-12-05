from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BASE_DIR = Path(__file__).resolve().parents[2]

class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=BASE_DIR / ".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    app_name: str = "琢学AI服务"
    app_version: str = "0.0.1"
    app_host: str = "127.0.0.1"
    app_port: int = 8000

    llm_chat_model: str
    llm_chat_api_key: str
    llm_chat_base_url: str
    llm_chat_temperature: float = 0.2
    llm_chat_timeout: int = 60
    llm_chat_max_retries: int = 2

    generate_max_attempts: int = 2
    generate_verify_enabled: bool = True
    generate_history_top_k: int = 3

    embedding_model: str = ""
    embedding_api_key: str = ""
    embedding_base_url: str = ""

    knowledge_data_path: str = "app/data/knowledge_points.json"

    chroma_persist_dir: str = "app/data/chroma"
    chroma_collection_prefix: str = "user_questions"

settings = Settings()