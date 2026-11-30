import hashlib
import httpx
from pydantic import ValidationError
from fastapi import UploadFile
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.exc import IntegrityError

from app.config import settings
from app.core.exceptions import FileAlreadyExists, MLServiceError, AccountNotFound, AccessDenied
from app.repository.file_repo import FileRepository
from app.repository.account_repo import AccountRepository
from app.repository.transaction_repo import TransactionRepository
from app.models.user import User
from app.models.transaction import Transaction
from app.schemas.transaction import MLTransactionData

async def process_pdf(db: AsyncSession, user: User, account_id: int, parser: str, file: UploadFile) -> list[Transaction]:
    account_repo = AccountRepository(db)
    account = await account_repo.get_by_id(account_id)
    if not account:
        raise AccountNotFound()
    if account.user_id != user.id:
        raise AccessDenied()

    content = await file.read()
    file_hash = hashlib.sha256(content).hexdigest()

    file_repo = FileRepository(db)
    if await file_repo.get_by_hash(file_hash, user.id):
        raise FileAlreadyExists()

    db_file = await file_repo.create(file_hash, user.id)
    try:
        await db.commit()
    except IntegrityError:
        await db.rollback()
        raise FileAlreadyExists()

    try:
        async with httpx.AsyncClient(timeout=settings.ML_SERVICE_TIMEOUT) as client:
            files = {"file": (file.filename, content, file.content_type)}
            params = {"parser": parser}
            
            response = await client.post(
                settings.ML_SERVICE_URL_PARSER, 
                files=files, 
                params=params
            )
            response.raise_for_status()
            
            ml_data_list = [MLTransactionData.model_validate(item) for item in response.json()]

    except (httpx.RequestError, httpx.HTTPStatusError, ValidationError) as exc:
        await db.delete(db_file)
        await db.commit()
        raise MLServiceError(f"ML parsing error: {str(exc)}")

    tx_repo = TransactionRepository(db)
    saved_transactions: list[Transaction] = []

    try:
        for tx_data in ml_data_list:
            tx = await tx_repo.create(
                user_id=user.id,
                account_id=account.id,
                amount=tx_data.amount,
                type=tx_data.type,
                ts=tx_data.ts,
                balance=tx_data.balance,
                category=tx_data.category,
                goal_id=None
            )
            saved_transactions.append(tx)
            
        await db.commit()
    except Exception as exc:
        await db.rollback()
        await db.delete(db_file)
        await db.commit()
        raise MLServiceError(f"Failed to save parsed transactions: {str(exc)}")

    return saved_transactions