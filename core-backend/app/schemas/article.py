import uuid
from pydantic import BaseModel, ConfigDict

class ArticleListItem(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    
    id: uuid.UUID
    title: str
    summary: str
    author: str
    read_time_minutes: int

class ArticleDetail(ArticleListItem):
    content_html: str

class ArticleListResponse(BaseModel):
    articles: list[ArticleListItem]
    next_cursor: str | None = None
    has_more: bool = False