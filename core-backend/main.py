from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.api.v1.router import api_router
from app.db.init_db import init_models
from app.db.session import engine


@asynccontextmanager
async def lifespan(app: FastAPI):
    await init_models()
    yield
    await engine.dispose()


app = FastAPI(title="Auth API", lifespan=lifespan)
app.include_router(api_router)
