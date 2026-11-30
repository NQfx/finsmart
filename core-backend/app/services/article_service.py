import uuid
from datetime import datetime
from sqlalchemy.ext.asyncio import AsyncSession
from app.repository.article_repo import ArticleRepository
from app.schemas.article import ArticleListResponse, ArticleListItem, ArticleDetail
from app.models.article import Article
from app.core.exceptions import ArticleNotFound

async def get_articles_list(db: AsyncSession, cursor_str: str | None, limit: int) -> ArticleListResponse:
    repo = ArticleRepository(db)

    cursor_dt = None
    if cursor_str:
        try:
            cursor_dt = datetime.fromisoformat(cursor_str)
        except ValueError:
            pass

    articles = await repo.get_paginated(cursor_dt, limit)
    
    has_more = len(articles) > limit
    
    # Если запросили больше, чем есть, обрезаем список
    if has_more:
        articles = articles[:limit]
        
    next_cursor = None
    if has_more and articles:
        next_cursor = articles[-1].published_at.isoformat()

    items = [ArticleListItem.model_validate(a) for a in articles]

    return ArticleListResponse(
        articles=items,
        next_cursor=next_cursor,
        has_more=has_more
    )

async def get_article_detail(db: AsyncSession, article_id: uuid.UUID) -> Article:
    repo = ArticleRepository(db)
    article = await repo.get_by_id(article_id)
    if not article:
        raise ArticleNotFound()
    return article