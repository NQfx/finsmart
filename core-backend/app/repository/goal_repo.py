from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.goal import Goal
from decimal import Decimal

class GoalRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def create(self, user_id: int, name: str, target_amount: Decimal, deadline, account_id: int | None) -> Goal:
        goal = Goal(
            user_id=user_id,
            name=name,
            target_amount=target_amount,
            current_amount=Decimal("0.00"), # Стартовое значение всегда 0
            deadline=deadline,
            account_id=account_id
        )
        self.db.add(goal)
        return goal

    async def get_by_id(self, goal_id: int) -> Goal | None:
        return await self.db.get(Goal, goal_id)

    async def get_user_goals(self, user_id: int, limit: int = 50, offset: int = 0) -> list[Goal]:
        stmt = (
            select(Goal)
            .where(Goal.user_id == user_id)
            .order_by(Goal.id.desc())
            .limit(limit)
            .offset(offset)
        )
        result = await self.db.scalars(stmt)
        return list(result.all())

    async def delete(self, goal: Goal) -> None:
        await self.db.delete(goal)