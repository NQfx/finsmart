import uuid
from typing import Annotated
from fastapi import APIRouter, Query, HTTPException, status

from app.api.v1.deps import DbSession
from app.schemas.article import ArticleListResponse, ArticleDetail
from app.services import article_service
from app.core.exceptions import ArticleNotFound

router = APIRouter(prefix="/articles", tags=["articles"])

@router.get("/", response_model=ArticleListResponse, summary="Лента статей")
async def get_articles(
    db: DbSession,
    cursor: Annotated[str | None, Query(description="Курсор для пагинации (ISO 8601)")] = None,
    limit: Annotated[int, Query(ge=1, le=50)] = 20
) -> ArticleListResponse:
    return await article_service.get_articles_list(db, cursor, limit)

@router.get("/{article_id}", response_model=ArticleDetail, summary="Детальная статья")
async def get_article_detail(
    article_id: uuid.UUID,
    db: DbSession
) -> ArticleDetail:
    try:
        article = await article_service.get_article_detail(db, article_id)
        return article
    except ArticleNotFound:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, 
            detail="Article not found"
        )