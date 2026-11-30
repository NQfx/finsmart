from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.file import FileHash

class FileRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def get_by_hash(self, file_hash: str, user_id: int) -> FileHash | None:
        return await self.db.scalar(
            select(FileHash).where(FileHash.hash == file_hash, FileHash.user_id == user_id)
        )

    async def create(self, file_hash: str, user_id: int) -> FileHash:
        db_file = FileHash(hash=file_hash, user_id=user_id)
        self.db.add(db_file)
        return db_file

    async def delete(self, db_file: FileHash) -> None:
        await self.db.delete(db_file)