from typing import Annotated
from fastapi import APIRouter, File, Form, UploadFile, HTTPException, status

from app.api.v1.deps import CurrentUser, DbSession
from app.core.exceptions import FileAlreadyExists, MLServiceError, AccountNotFound, AccessDenied
from app.schemas.file import FileUploadResponse
from app.schemas.transaction import TransactionUploadResult
from app.services import file_service

router = APIRouter(prefix="/files", tags=["files"])

@router.post(
    "/upload", 
    response_model=list[TransactionUploadResult],
    summary="Загрузка PDF-выписки и сохранение транзакций"
)
async def upload_pdf(
    current_user: CurrentUser,
    db: DbSession,
    account_id: Annotated[int, Form(description="ID счета")],
    parser: Annotated[str, Form(description="Название парсера (например, sber)")],
    file: Annotated[UploadFile, File(description="PDF-файл")]
) -> list[TransactionUploadResult]:
    
    if not file.filename or not file.filename.lower().endswith(".pdf"):
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Only PDF files are allowed")
    
    try:
        transactions = await file_service.process_pdf(db, current_user, account_id, parser, file)
        return transactions
        
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access to this account is denied")
    except FileAlreadyExists:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="This file has already been uploaded")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))