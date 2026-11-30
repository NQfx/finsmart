from typing import Annotated
from fastapi import APIRouter, HTTPException, status
from app.api.v1.deps import CurrentUser, DbSession
from app.schemas.account import AccountCreate, AccountRead, AccountUpdate
from app.services import account_service
from app.core.exceptions import AccountNotFound, AccessDenied

router = APIRouter(prefix="/accounts", tags=["accounts"])

@router.post("/", response_model=AccountRead, status_code=status.HTTP_201_CREATED)
async def create_account(
    payload: AccountCreate,
    current_user: CurrentUser,
    db: DbSession
) -> AccountRead:
    return await account_service.create_account(db, current_user, payload)


@router.patch("/{account_id}", response_model=AccountRead)
async def update_account(
    account_id: int,
    payload: AccountUpdate,
    current_user: CurrentUser,
    db: DbSession
) -> AccountRead:
    try:
        return await account_service.update_account(db, current_user, account_id, payload)
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access to this account is denied")

@router.delete("/{account_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_account(
    account_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> None:
    try:
        await account_service.delete_account(db, current_user, account_id)
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access to this account is denied")

@router.get("/", response_model=list[AccountRead], summary="Получить все счета пользователя")
async def list_accounts(
    current_user: CurrentUser,
    db: DbSession
) -> list[AccountRead]:
    return await account_service.get_user_accounts(db, current_user)

@router.get("/{account_id}", response_model=AccountRead, summary="Получить конкретный счет")
async def get_account(
    account_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> AccountRead:
    try:
        return await account_service.get_account(db, current_user, account_id)
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access to this account is denied")