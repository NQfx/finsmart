from typing import AsyncIterator
from uuid import UUID

from fastapi import Depends, HTTPException
from sqlalchemy.ext.asyncio import AsyncSession

from core.database import async_session
from repositories.user_data import UserRepository

async def get_session():
    async with async_session() as session:
        yield session
