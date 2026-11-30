from fastapi import APIRouter

from . import statistics
from . import parsing
from . import analytics

main_router = APIRouter(prefix="/api/v1")

main_router.include_router(statistics.router, prefix="/statistics")
main_router.include_router(parsing.router, prefix="/parsing")
main_router.include_router(analytics.router, prefix="/analytics")
