from typing import Annotated
from fastapi import APIRouter, HTTPException, status, Query
from app.api.v1.deps import CurrentUser, DbSession
from app.schemas.goal import GoalCreate, GoalRead, GoalUpdate
from app.services import goal_service
from app.core.exceptions import GoalNotFound, AccessDenied, AccountNotFound

router = APIRouter(prefix="/goals", tags=["goals"])

@router.post("/", response_model=GoalRead, status_code=status.HTTP_201_CREATED)
async def create_goal(
    payload: GoalCreate,
    current_user: CurrentUser,
    db: DbSession
) -> GoalRead:
    try:
        return await goal_service.create_goal(db, current_user, payload)
    except AccountNotFound:
        raise HTTPException(status_code=404, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=403, detail=str(e))

@router.get("/", response_model=list[GoalRead])
async def list_goals(
    current_user: CurrentUser,
    db: DbSession,
    limit: Annotated[int, Query(ge=1, le=100)] = 50,
    offset: Annotated[int, Query(ge=0)] = 0
) -> list[GoalRead]:
    return await goal_service.get_user_goals(db, current_user, limit, offset)

@router.get("/{goal_id}", response_model=GoalRead)
async def get_goal(
    goal_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> GoalRead:
    try:
        return await goal_service.get_goal(db, current_user, goal_id)
    except GoalNotFound:
        raise HTTPException(status_code=404, detail="Goal not found")
    except AccessDenied:
        raise HTTPException(status_code=403, detail="Access denied")

@router.delete("/{goal_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_goal(
    goal_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> None:
    try:
        await goal_service.delete_goal(db, current_user, goal_id)
    except GoalNotFound:
        raise HTTPException(status_code=404, detail="Goal not found")
    except AccessDenied:
        raise HTTPException(status_code=403, detail="Access denied")

@router.patch("/{goal_id}", response_model=GoalRead, summary="Обновить цель")
async def update_goal(
    goal_id: int,
    payload: GoalUpdate,
    current_user: CurrentUser,
    db: DbSession
) -> GoalRead:
    try:
        return await goal_service.update_goal(db, current_user, goal_id, payload)
    except GoalNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Goal not found")
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))