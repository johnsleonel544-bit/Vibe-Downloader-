import os
from pathlib import Path
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    app_name: str = "VYBE Downloader Cloud Engine"
    api_version: str = "1.0.0"
    api_token: str = os.getenv("VYBE_API_TOKEN", "")
    work_dir: Path = Path(os.getenv("VYBE_WORK_DIR", "/tmp/vybe_artifacts"))
    max_file_size_mb: int = int(os.getenv("VYBE_MAX_FILE_SIZE_MB", "500"))
    artifact_ttl_seconds: int = int(os.getenv("VYBE_ARTIFACT_TTL_SECONDS", "3600"))
    rate_limit_per_minute: int = int(os.getenv("VYBE_RATE_LIMIT_PER_MINUTE", "30"))
    database_url: str = os.getenv("DATABASE_URL", "sqlite:///./vybe_jobs.db")
    redis_url: str = os.getenv("REDIS_URL", "")
    allowed_origins: str = os.getenv("VYBE_ALLOWED_ORIGINS", "")

    class Config:
        env_file = ".env"


settings = Settings()
settings.work_dir.mkdir(parents=True, exist_ok=True)
