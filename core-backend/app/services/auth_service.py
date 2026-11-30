from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.exc import IntegrityError

from app.core import security
from app.core.exceptions import EmailAlreadyExists, InvalidCredentials
from app.repository.user_repo import UserRepository
from app.repository.token_repo import TokenRepository
from app.models.user import User

async def register_user(db: AsyncSession, email: str, password: str) -> User:
    """Регистрация нового пользователя."""
    user_repo = UserRepository(db)
    user = await user_repo.create(email, security.hash_password(password))
    
    try:
        await db.commit()
    except IntegrityError:
        await db.rollback()
        raise EmailAlreadyExists()
        
    await db.refresh(user)
    return user

async def authenticate(db: AsyncSession, email: str, password: str) -> User:
    """Проверка email и пароля при входе."""
    user_repo = UserRepository(db)
    user = await user_repo.get_by_email(email)

    if user is None or not security.verify_password(password, user.password_hash):
        raise InvalidCredentials()
        
    if not user.is_active:
        raise InvalidCredentials()
        
    return user

async def issue_token(db: AsyncSession, user: User) -> str:
    """Генерация токена и сохранение его хеша в БД."""
    token_repo = TokenRepository(db)
    
    # 1 Генерируем "сырой" токен для клиента
    raw_token = security.generate_raw_token()
    
    # 2 Хешируем его для БД и сохраняем
    await token_repo.create(
        token_hash=security.hash_token(raw_token),
        user_id=user.id,
        expires_at=security.token_expiry()
    )
    
    await db.commit()
    
    # 3 Возвращаем сырой токен клиенту (в БД его нет)
    return raw_token

async def revoke_token(db: AsyncSession, raw_token: str) -> None:
    """Выход из системы (удаление токена)."""
    token_repo = TokenRepository(db)
    row = await token_repo.get_by_hash(security.hash_token(raw_token))
    if row is not None:
        await token_repo.delete(row)
        await db.commit()

async def get_user_by_token(db: AsyncSession, raw_token: str) -> User:
    """Получение текущего пользователя по токену."""
    token_repo = TokenRepository(db)
    user_repo = UserRepository(db)

    session_token = await token_repo.get_by_hash(security.hash_token(raw_token))
    if session_token is None:
        raise InvalidCredentials()

    # Проверка срока действия
    from datetime import datetime, timezone
    if session_token.expires_at <= datetime.now(timezone.utc):
        await token_repo.delete(session_token)
        await db.commit()
        raise InvalidCredentials()

    user = await user_repo.get_by_id(session_token.user_id)
    if user is None or not user.is_active:
        raise InvalidCredentials()

    return user

async def delete_user(db: AsyncSession, user: User) -> None:
    """Удаление пользователя и всех его данных."""
    user_repo = UserRepository(db)
    await user_repo.delete(user)
    await db.commit()