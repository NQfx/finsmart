from pydantic import BaseModel
from app.schemas.transaction import TransactionUploadResult

class FileUploadResponse(BaseModel):
    job_id: str
    file_hash: str
    saved_transactions: int
    transactions: list[TransactionUploadResult]
    metrics: dict