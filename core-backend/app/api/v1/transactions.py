from typing import Annotated
from fastapi import APIRouter, HTTPException, status, Query, BackgroundTasks
from app.api.v1.deps import CurrentUser, DbSession
from app.schemas.transaction import TransactionCreate, TransactionRead, TransactionUpdate, TransactionConfirmRequest
from app.services import transaction_service
from app.core.exceptions import AccountNotFound, AccessDenied, TransactionNotFound

router = APIRouter(prefix="/transactions", tags=["transactions"])

@router.post("/", response_model=TransactionRead, status_code=status.HTTP_201_CREATED)
async def create_transaction(
    payload: TransactionCreate,
    current_user: CurrentUser,
    db: DbSession,
    # background_tasks: BackgroundTasks
) -> TransactionRead:
    try:
        tx = await transaction_service.create_transaction(db, current_user, payload)
        
        # Проверяем, нужно ли отправить батч в ML
        # batch_data = await transaction_service.check_and_trigger_ml_batch(db, current_user)
        # if batch_data:
        #     # Отправляем в фоне
        #     background_tasks.add_task(transaction_service.send_batch_to_ml, batch_data)
            
        return tx
    except AccountNotFound:
        raise HTTPException(status_code=404, detail="Account not found")
    except AccessDenied:
        raise HTTPException(status_code=403, detail="Access denied")

@router.get("/", response_model=list[TransactionRead])
async def list_transactions(
    current_user: CurrentUser,
    db: DbSession,
    limit: Annotated[int, Query(ge=1, le=100)] = 50,
    offset: Annotated[int, Query(ge=0)] = 0
) -> list[TransactionRead]:
    return await transaction_service.get_user_transactions(db, current_user, limit, offset)

@router.get("/{tx_id}", response_model=TransactionRead)
async def get_transaction(
    tx_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> TransactionRead:
    try:
        return await transaction_service.get_transaction(db, current_user, tx_id)
    except TransactionNotFound:
        raise HTTPException(status_code=404, detail="Transaction not found")
    except AccessDenied:
        raise HTTPException(status_code=403, detail="Access denied")

@router.patch("/{tx_id}", response_model=TransactionRead)
async def update_transaction(
    tx_id: int,
    payload: TransactionUpdate,
    current_user: CurrentUser,
    db: DbSession
) -> TransactionRead:
    try:
        return await transaction_service.update_transaction(db, current_user, tx_id, payload)
    except TransactionNotFound:
        raise HTTPException(status_code=404, detail="Transaction not found")
    except AccessDenied:
        raise HTTPException(status_code=403, detail="Access denied")

@router.delete("/{tx_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_transaction(
    tx_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> None:
    try:
        await transaction_service.delete_transaction(db, current_user, tx_id)
    except TransactionNotFound:
        raise HTTPException(status_code=404, detail="Transaction not found")
    except AccessDenied:
        raise HTTPException(status_code=403, detail="Access denied")

@router.post(
    "/confirm", 
    status_code=status.HTTP_200_OK, 
    summary="Подтверждение транзакций"
)
async def confirm_transactions(
    payload: TransactionConfirmRequest,
    current_user: CurrentUser,
    db: DbSession
) -> dict:
    try:
        await transaction_service.confirm_transactions(db, current_user, payload)
        return {"status": "success", "message": "Transactions confirmed successfully"}
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except TransactionNotFound as e:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(e))
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))