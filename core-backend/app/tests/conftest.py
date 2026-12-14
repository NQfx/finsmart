import asyncio
import os
import sys
from datetime import datetime, timedelta, timezone
from decimal import Decimal

import pytest
import pytest_asyncio
from httpx import ASGITransport, AsyncClient
from sqlalchemy.ext.asyncio import (
    AsyncSession,
    create_async_engine,
    async_sessionmaker,
)

_PROJECT_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
if _PROJECT_ROOT not in sys.path:
    sys.path.insert(0, _PROJECT_ROOT)

from main import app
from app.config import settings
from app.db.base import Base
from app.db.session import get_db
from app.core.security import pwd_context, generate_raw_token, hash_token, token_expiry
from app.repository.user_repo import UserRepository
from app.repository.account_repo import AccountRepository
from app.repository.transaction_repo import TransactionRepository
from app.repository.goal_repo import GoalRepository
from app.models.enums import AccountType, TransactionType, TransactionCategory

TEST_DB_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "test_finsmart.db"))
TEST_DATABASE_URL = f"sqlite+aiosqlite:///{TEST_DB_PATH}"

os.environ["DB_DRIVER"] = "aiosqlite"
os.environ["DB_NAME"] = TEST_DB_PATH

test_engine = create_async_engine(TEST_DATABASE_URL, echo=False)
TestSessionLocal = async_sessionmaker(
    bind=test_engine,
    class_=AsyncSession,
    expire_on_commit=False,
    autoflush=False,
)


async def _override_get_db() -> AsyncSession:
    async with TestSessionLocal() as session:
        try:
            yield session
        except Exception:
            await session.rollback()
            raise
        finally:
            await session.close()


app.dependency_overrides[get_db] = _override_get_db


@pytest.fixture(scope="session")
def event_loop():
    loop = asyncio.new_event_loop()
    yield loop
    loop.close()


@pytest_asyncio.fixture(scope="function")
async def db_session() -> AsyncSession:
    """Создаёт чистую тестовую БД для каждого теста."""
    async with test_engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)

    async with TestSessionLocal() as session:
        yield session

    async with test_engine.begin() as conn:
        await conn.run_sync(Base.metadata.drop_all)


@pytest_asyncio.fixture
async def client(db_session: AsyncSession) -> AsyncClient:
    """HTTP-клиент приложения с переопределённой сессией БД."""
    async with AsyncClient(
        transport=ASGITransport(app=app),
        base_url="http://testserver",
    ) as ac:
        yield ac


@pytest_asyncio.fixture
async def test_user(db_session: AsyncSession):
    """Создаёт тестового пользователя и возвращает (user, raw_token)."""
    user_repo = UserRepository(db_session)
    user = await user_repo.create(
        email="test@example.com",
        password_hash=pwd_context.hash("testpassword123"),
    )
    await db_session.commit()
    await db_session.refresh(user)
    return user


@pytest_asyncio.fixture
async def auth_headers(db_session: AsyncSession, test_user):
    """Возвращает заголовки с Bearer-токеном для авторизованного пользователя."""
    from app.repository.token_repo import TokenRepository

    token_repo = TokenRepository(db_session)
    raw_token = generate_raw_token()
    await token_repo.create(
        token_hash=hash_token(raw_token),
        user_id=test_user.id,
        expires_at=token_expiry(),
    )
    await db_session.commit()
    return {"Authorization": f"Bearer {raw_token}"}, test_user, raw_token


@pytest_asyncio.fixture
async def test_account(db_session: AsyncSession, test_user):
    """Создаёт тестовый счёт для пользователя."""
    account_repo = AccountRepository(db_session)
    account = await account_repo.create(
        user_id=test_user.id,
        name="Test Account",
        type=AccountType.CHECKING,
        balance=Decimal("1000.00"),
    )
    await db_session.commit()
    await db_session.refresh(account)
    return account


@pytest_asyncio.fixture
async def second_user(db_session: AsyncSession):
    """Второй пользователь для проверки изоляции данных."""
    user_repo = UserRepository(db_session)
    user = await user_repo.create(
        email="second@example.com",
        password_hash=pwd_context.hash("password123"),
    )
    await db_session.commit()
    await db_session.refresh(user)
    return user


@pytest_asyncio.fixture
async def second_user_headers(db_session: AsyncSession, second_user):
    """Заголовки авторизации для второго пользователя."""
    from app.repository.token_repo import TokenRepository

    token_repo = TokenRepository(db_session)
    raw_token = generate_raw_token()
    await token_repo.create(
        token_hash=hash_token(raw_token),
        user_id=second_user.id,
        expires_at=token_expiry(),
    )
    await db_session.commit()
    return {"Authorization": f"Bearer {raw_token}"}, second_user, raw_token
