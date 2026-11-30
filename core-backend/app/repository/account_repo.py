from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.models.account import Account

class AccountRepository:
    def __init__(self, db: AsyncSession):
        self.db = db

    async def get_by_id(self, account_id: int) -> Account | None:
        return await self.db.get(Account, account_id)

    async def get_user_accounts(self, user_id: int) -> list[Account]:
        stmt = (
            select(Account)
            .where(Account.user_id == user_id)
            .order_by(Account.id.desc()) # Сначала новые
        )
        result = await self.db.scalars(stmt)
        return list(result.all())

    async def create(self, user_id: int, name: str, type: str, balance: float) -> Account:
        account = Account(user_id=user_id, name=name, type=type, balance=balance)
        self.db.add(account)
        return account

    async def delete(self, account: Account) -> None:
        await self.db.delete(account)