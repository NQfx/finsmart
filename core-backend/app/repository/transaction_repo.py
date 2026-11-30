from datetime import datetime
from decimal import Decimal
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.transaction import Transaction
from app.models.enums import TransactionType

from datetime import datetime
from decimal import Decimal
from sqlalchemy import select, func
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.transaction import Transaction
from app.models.enums import TransactionCategory

class TransactionRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def create(self, user_id: int, account_id: int | None, amount: Decimal, type: TransactionType, ts: datetime, balance: Decimal, category: TransactionCategory, goal_id: int | None) -> Transaction:
        tx = Transaction(
            user_id=user_id, account_id=account_id, amount=amount, type=type, 
            ts=ts, balance=balance, category=category, goal_id=goal_id
        )
        self.db.add(tx)
        return tx

    async def get_by_id(self, tx_id: int) -> Transaction | None:
        return await self.db.get(Transaction, tx_id)

    async def get_user_transactions(self, user_id: int, limit: int = 50, offset: int = 0) -> list[Transaction]:
        stmt = (
            select(Transaction)
            .where(Transaction.user_id == user_id)
            .order_by(Transaction.ts.desc())
            .limit(limit)
            .offset(offset)
        )
        result = await self.db.scalars(stmt)
        return list(result.all())

    async def count_user_transactions(self, user_id: int) -> int:
        stmt = select(func.count()).select_from(Transaction).where(Transaction.user_id == user_id)
        return await self.db.scalar(stmt) or 0

    async def delete(self, tx: Transaction) -> None:
        await self.db.delete(tx)