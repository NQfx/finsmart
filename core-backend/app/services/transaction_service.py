import httpx
from sqlalchemy.ext.asyncio import AsyncSession

from app.repository.account_repo import AccountRepository
from app.repository.transaction_repo import TransactionRepository
from app.schemas.transaction import TransactionCreate, TransactionUpdate, TransactionConfirmRequest
from app.models.enums import TransactionType
from app.models.user import User
from app.models.transaction import Transaction
from app.core.exceptions import AccountNotFound, AccessDenied, TransactionNotFound
from app.config import settings


async def create_transaction(db: AsyncSession, user: User, payload: TransactionCreate) -> Transaction:
    account_repo = AccountRepository(db)
    tx_repo = TransactionRepository(db)

    account = await account_repo.get_by_id(payload.account_id)
    if not account: raise AccountNotFound()
    if account.user_id != user.id: raise AccessDenied()

    # Обновляем баланс счета в зависимости от типа
    if payload.type == TransactionType.INCOME:
        account.balance += payload.amount
    else:
        account.balance -= payload.amount

    tx = await tx_repo.create(
        user_id=user.id, 
        account_id=payload.account_id, 
        amount=payload.amount,
        type=payload.type,
        ts=payload.ts, 
        balance=account.balance, 
        category=payload.category, 
        goal_id=payload.goal_id
    )
    
    await db.commit()
    await db.refresh(tx)
    return tx


async def get_transaction(db: AsyncSession, user: User, tx_id: int) -> Transaction:
    tx_repo = TransactionRepository(db)
    tx = await tx_repo.get_by_id(tx_id)
    
    if not tx: raise TransactionNotFound()
    if tx.user_id != user.id: raise AccessDenied()
    return tx


async def get_user_transactions(db: AsyncSession, user: User, limit: int, offset: int) -> list[Transaction]:
    tx_repo = TransactionRepository(db)
    return await tx_repo.get_user_transactions(user.id, limit, offset)


async def update_transaction(db: AsyncSession, user: User, tx_id: int, payload: TransactionUpdate) -> Transaction:
    tx = await get_transaction(db, user, tx_id)
    account_repo = AccountRepository(db)
    account = await account_repo.get_by_id(tx.account_id)
    
    if account is None:
        raise AccountNotFound()

    if payload.amount is not None or payload.type is not None:
        new_amount = payload.amount if payload.amount is not None else tx.amount
        new_type = payload.type if payload.type is not None else tx.type

        if tx.type == TransactionType.INCOME:
            account.balance -= tx.amount
        else:
            account.balance += tx.amount

        if new_type == TransactionType.INCOME:
            account.balance += new_amount
        else:
            account.balance -= new_amount
        
        tx.amount = new_amount
        tx.type = new_type
        tx.balance = account.balance

    if payload.category is not None: tx.category = payload.category
    if payload.ts is not None: tx.ts = payload.ts
    if payload.goal_id is not None: tx.goal_id = payload.goal_id
    
    await db.commit()
    await db.refresh(tx)
    return tx


async def delete_transaction(db: AsyncSession, user: User, tx_id: int) -> None:
    tx = await get_transaction(db, user, tx_id)
    account_repo = AccountRepository(db)
    account = await account_repo.get_by_id(tx.account_id)

    if account is None:
        raise AccountNotFound()
    if tx.type == TransactionType.INCOME:
        account.balance -= tx.amount
    else:
        account.balance += tx.amount

    tx_repo = TransactionRepository(db)
    await tx_repo.delete(tx)
    await db.commit()


# ФОНОВАЯ ОТПРАВКА В ML
# async def send_batch_to_ml(transactions_data: list[dict]):
#     """Фоновая функция для отправки батча в ML"""
#     try:
#         async with httpx.AsyncClient(timeout=10.0) as client:
#             await client.post(settings.ML_TRANSACTIONS_BATCH_URL, json={"transactions": transactions_data})
#     except Exception as e:
#         print(f"Failed to send batch to ML: {e}")


# async def check_and_trigger_ml_batch(db: AsyncSession, user: User):
#     """Проверяет, набралось ли X транзакций, и готовит батч."""
#     tx_repo = TransactionRepository(db)
#     count = await tx_repo.count_user_transactions(user.id)
    
#     if count > 0 and count % settings.ML_BATCH_SIZE == 0:
#         recent_txs = await tx_repo.get_user_transactions(user.id, limit=settings.ML_BATCH_SIZE)
        
#         batch_data = [
#             {
#                 "id": str(tx.id), 
#                 "amount": float(tx.amount), 
#                 "type": tx.type.value, 
#                 "category": tx.category.value, 
#                 "ts": tx.ts.isoformat()
#             }
#             for tx in recent_txs
#         ]
        
#         return batch_data
#     return None


async def confirm_transactions(db: AsyncSession, user: User, payload: TransactionConfirmRequest) -> None:
    account_repo = AccountRepository(db)
    account = await account_repo.get_by_id(payload.account_id)
    if not account:
        raise AccountNotFound()
    if account.user_id != user.id:
        raise AccessDenied()

    if payload.transactions:
        tx_repo = TransactionRepository(db)
        
        for tx_data in payload.transactions:
            tx = await tx_repo.get_by_id(tx_data.id)
            
            if not tx:
                raise TransactionNotFound(f"Transaction {tx_data.id} not found")
            if tx.user_id != user.id or tx.account_id != account.id:
                raise AccessDenied(f"Access denied to transaction {tx_data.id}")

            tx.amount = tx_data.amount
            tx.ts = tx_data.ts
            tx.balance = tx_data.balance
            tx.category = tx_data.category
            tx.type = tx_data.type
            tx.goal_id = tx_data.goal_id

        await db.commit()