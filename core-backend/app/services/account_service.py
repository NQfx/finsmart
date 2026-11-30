from sqlalchemy.ext.asyncio import AsyncSession
from app.repository.account_repo import AccountRepository
from app.schemas.account import AccountCreate, AccountUpdate
from app.models.user import User
from app.models.account import Account
from app.core.exceptions import AccountNotFound, AccessDenied

async def create_account(db: AsyncSession, user: User, payload: AccountCreate) -> Account:
    repo = AccountRepository(db)
    account = await repo.create(
        user_id=user.id,
        name=payload.name,
        type=payload.type,
        balance=payload.balance
    )
    await db.commit()
    await db.refresh(account)
    return account


async def update_account(db: AsyncSession, user: User, account_id: int, payload: AccountUpdate) -> Account:
    repo = AccountRepository(db)
    
    account = await repo.get_by_id(account_id)
    if not account:
        raise AccountNotFound()
        
    if account.user_id != user.id:
        raise AccessDenied()

    update_data = payload.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(account, key, value)

    await db.commit()
    await db.refresh(account)
    return account


async def delete_account(db: AsyncSession, user: User, account_id: int) -> None:
    repo = AccountRepository(db)
    
    account = await repo.get_by_id(account_id)
    if not account:
        raise AccountNotFound()
        
    if account.user_id != user.id:
        raise AccessDenied()

    await repo.delete(account)
    await db.commit()


async def get_user_accounts(db: AsyncSession, user: User) -> list[Account]:
    repo = AccountRepository(db)
    return await repo.get_user_accounts(user.id)


async def get_account(db: AsyncSession, user: User, account_id: int) -> Account:
    repo = AccountRepository(db)
    account = await repo.get_by_id(account_id)
    
    if not account:
        raise AccountNotFound()
    if account.user_id != user.id:
        raise AccessDenied()
        
    return account