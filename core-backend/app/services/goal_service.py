from sqlalchemy.ext.asyncio import AsyncSession
from app.repository.goal_repo import GoalRepository
from app.repository.account_repo import AccountRepository
from app.schemas.goal import GoalCreate, GoalUpdate
from app.models.user import User
from app.models.goal import Goal
from app.core.exceptions import GoalNotFound, AccessDenied, AccountNotFound

async def create_goal(db: AsyncSession, user: User, payload: GoalCreate) -> Goal:
    goal_repo = GoalRepository(db)
    
    if payload.account_id is not None:
        account_repo = AccountRepository(db)
        account = await account_repo.get_by_id(payload.account_id)
        if not account:
            raise AccountNotFound()
        if account.user_id != user.id:
            raise AccessDenied("Вы не можете привязать цель к чужому счету")

    goal = await goal_repo.create(
        user_id=user.id,
        name=payload.name,
        target_amount=payload.target_amount,
        deadline=payload.deadline,
        account_id=payload.account_id
    )
    await db.commit()
    await db.refresh(goal)
    return goal

async def get_user_goals(db: AsyncSession, user: User, limit: int, offset: int) -> list[Goal]:
    repo = GoalRepository(db)
    return await repo.get_user_goals(user.id, limit, offset)

async def get_goal(db: AsyncSession, user: User, goal_id: int) -> Goal:
    repo = GoalRepository(db)
    goal = await repo.get_by_id(goal_id)
    
    if not goal:
        raise GoalNotFound()
    if goal.user_id != user.id:
        raise AccessDenied()
        
    return goal

async def update_goal(db: AsyncSession, user: User, goal_id: int, payload: GoalUpdate) -> Goal:
    goal = await get_goal(db, user, goal_id)
    
    update_data = payload.model_dump(exclude_unset=True)
    
    if "account_id" in update_data and update_data["account_id"] is not None:
        account_repo = AccountRepository(db)
        account = await account_repo.get_by_id(update_data["account_id"])
        if not account:
            raise AccountNotFound()
        if account.user_id != user.id:
            raise AccessDenied("Вы не можете привязать цель к чужому счету")

    for key, value in update_data.items():
        setattr(goal, key, value)

    await db.commit()
    await db.refresh(goal)
    return goal

async def delete_goal(db: AsyncSession, user: User, goal_id: int) -> None:
    goal = await get_goal(db, user, goal_id)
    
    repo = GoalRepository(db)
    await repo.delete(goal)
    await db.commit()