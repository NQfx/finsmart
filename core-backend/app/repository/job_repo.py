import uuid
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.job import Job

class JobRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def create(self, user_id: int, job_uuid: uuid.UUID) -> Job:
        job = Job(user_id=user_id, uuid=job_uuid)
        self.db.add(job)
        return job