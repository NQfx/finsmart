from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.token import SessionToken

class TokenRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def create(self, token_hash: str, user_id: int, expires_at) -> SessionToken:
        token = SessionToken(token_hash=token_hash, user_id=user_id, expires_at=expires_at)
        self.db.add(token)
        return token

    async def get_by_hash(self, token_hash: str) -> SessionToken | None:
        return await self.db.scalar(select(SessionToken).where(SessionToken.token_hash == token_hash))

    async def delete(self, token: SessionToken) -> None:
        await self.db.delete(token)