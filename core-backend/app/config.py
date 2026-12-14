from pydantic import Field, computed_field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
        case_sensitive=False,
    )

    # БД
    DB_HOST: str = "localhost"
    DB_PORT: int = 5432
    DB_USER: str = "appuser"
    DB_PASSWORD: str = "supersecret"
    DB_NAME: str = "appdb"
    DB_DRIVER: str = "asyncpg"

    # Пул
    DB_ECHO: bool = False
    DB_POOL_SIZE: int = 10
    DB_MAX_OVERFLOW: int = 20

    # Безопасность
    SECRET_KEY: str = Field(default="change-me", min_length=8)
    TOKEN_EXPIRE_DAYS: int = 30

    ML_SERVICE_URL_PARSER: str = "http://ml-backend:8001/api/v1/parsing/pdf"
    # ML_SERVICE_URL: str = "http://localhost:8001/predict"
    # ML_USER_CREATE_URL: str = "http://localhost:8001/api/v1/users/"
    # ML_USER_DELETE_URL: str = "http://localhost:8001/api/v1/users/{user_uuid}"
    ML_SERVICE_TIMEOUT: float = 10.0
    ML_TRANSACTIONS_BATCH_URL: str = "http://localhost:8001/api/v1/transactions/batch"
    ML_BATCH_SIZE: int = 10

    ML_STAT_INCOME_EXPENSE_URL: str = "http://localhost:8001/api/v1/statistics/{user_id}/income-expense"
    ML_STAT_CATEGORIES_URL: str = "http://localhost:8001/api/v1/statistics/{user_id}/income-expense/categories"

    ML_STAT_TIMESERIES_URL: str = "http://localhost:8001/api/v1/statistics/{user_id}/timeseries/"
    ML_STAT_TIMESERIES_CAT_URL: str = "http://localhost:8001/api/v1/statistics/{user_id}/timeseries/categories/{category}"

    ML_STAT_GOALS_URL: str = "http://localhost:8001/api/v1/statistics/{user_id}/goals"
    ML_STAT_GOAL_DETAIL_URL: str = "http://localhost:8001/api/v1/statistics/goals/{goal_id}"
    ML_STAT_GOAL_PAYMENT_URL: str = "http://localhost:8001/api/v1/statistics/goals/{goal_id}/recommended-payment"
    ML_SERVICE_ANALYTICS_DAILY: str = "http://localhost:8001/api/v1/analytics/{user_id}/reports/daily/"
    ML_SERVICE_ANALYTICS_MONTHLY: str = "http://localhost:8001/api/v1/analytics/{user_id}/reports/monthly/"

    @computed_field
    @property
    def DATABASE_URL(self) -> str:
        if self.DB_DRIVER == "aiosqlite":
            return f"sqlite+aiosqlite:///{self.DB_NAME}.db"
        return (
            f"postgresql+{self.DB_DRIVER}://"
            f"{self.DB_USER}:{self.DB_PASSWORD}@"
            f"{self.DB_HOST}:{self.DB_PORT}/{self.DB_NAME}"
        )

    @computed_field
    @property
    def is_sqlite(self) -> bool:
        return self.DB_DRIVER == "aiosqlite"


settings = Settings()