from fastapi import APIRouter

from app.api.v1 import auth, statistics, users, files, accounts,articles, transactions, goals

api_router = APIRouter(prefix="/api/v1")
api_router.include_router(auth.router)
api_router.include_router(users.router)
api_router.include_router(files.router)
api_router.include_router(accounts.router)
api_router.include_router(transactions.router)
api_router.include_router(articles.router)
api_router.include_router(goals.router)
api_router.include_router(statistics.router)