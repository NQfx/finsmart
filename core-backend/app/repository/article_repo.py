import uuid
from datetime import datetime
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.article import Article

class ArticleRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def get_by_id(self, article_id: uuid.UUID) -> Article | None:
        return await self.db.get(Article, article_id)

    async def get_paginated(self, cursor: datetime | None, limit: int) -> list[Article]:
        stmt = select(Article).order_by(Article.published_at.desc())
        
        if cursor:
            # Берем статьи старше курсора
            stmt = stmt.where(Article.published_at < cursor)

        stmt = stmt.limit(limit + 1)
        
        result = await self.db.scalars(stmt)
        return list(result.all())