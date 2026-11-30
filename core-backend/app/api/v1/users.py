from fastapi import APIRouter, HTTPException, status
from app.api.v1.deps import CurrentUser, DbSession
from app.services import auth_service
from app.schemas.user import UserRead

router = APIRouter(prefix="/users", tags=["users"])

@router.get("/me", response_model=UserRead)
async def read_me(current_user: CurrentUser) -> UserRead:
    return current_user

@router.delete("/me", status_code=status.HTTP_204_NO_CONTENT)
async def delete_me(
    current_user: CurrentUser,
    db: DbSession
) -> None:
    await auth_service.delete_user(db, current_user)