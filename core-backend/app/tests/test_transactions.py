from datetime import datetime, timezone
from decimal import Decimal

import pytest
from httpx import AsyncClient
from sqlalchemy.ext.asyncio import AsyncSession

from app.repository.account_repo import AccountRepository
from app.repository.transaction_repo import TransactionRepository
from app.services import transaction_service
from app.core.exceptions import AccountNotFound, AccessDenied, TransactionNotFound
from app.schemas.transaction import (
    TransactionCreate, TransactionUpdate, TransactionConfirmRequest,
    TransactionUploadResult,
)
from app.models.enums import TransactionType, TransactionCategory


class TestCreateTransaction:
    async def test_create_income_success(
        self, db_session: AsyncSession, auth_headers, test_user, test_account
    ):
        headers, _, _ = auth_headers
        payload = TransactionCreate(
            account_id=test_account.id,
            amount=Decimal("100.00"),
            type=TransactionType.INCOME,
            category=TransactionCategory.OTHER,
            ts=datetime(2026, 1, 15, 10, 30, 0),
        )
        tx = await transaction_service.create_transaction(
            db_session, test_user, payload
        )
        assert tx.id is not None
        assert tx.amount == Decimal("100.00")
        assert tx.type == TransactionType.INCOME
        assert tx.balance == Decimal("1100.00")

    async def test_create_expense_success(
        self, db_session: AsyncSession, auth_headers, test_user, test_account
    ):
        headers, _, _ = auth_headers
        payload = TransactionCreate(
            account_id=test_account.id,
            amount=Decimal("250.00"),
            type=TransactionType.EXPENSE,
            category=TransactionCategory.SUPERMARKETS,
            ts=datetime(2026, 1, 16, 12, 0, 0),
        )
        tx = await transaction_service.create_transaction(
            db_session, test_user, payload
        )
        assert tx.id is not None
        assert tx.type == TransactionType.EXPENSE
        # Баланс счета уменьшился: 1000 - 250 = 750
        assert tx.balance == Decimal("750.00")

    async def test_create_transaction_account_not_found(
        self, db_session: AsyncSession, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        payload = TransactionCreate(
            account_id=99999,
            amount=Decimal("100.00"),
            type=TransactionType.INCOME,
            category=TransactionCategory.OTHER,
            ts=datetime(2026, 1, 15, 10, 30, 0),
        )
        with pytest.raises(AccountNotFound):
            await transaction_service.create_transaction(
                db_session, test_user, payload
            )

    async def test_create_transaction_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        # Создаём счёт для первого пользователя
        repo = AccountRepository(db_session)
        account = await repo.create(
            user_id=test_user.id, name="Private", type=AccountType.CHECKING,
            balance=Decimal("1000.00"),
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.post(
            "/api/v1/transactions/",
            json={
                "account_id": account.id,
                "amount": "100.00",
                "type": "income",
                "category": "other",
                "ts": "2026-01-15T10:30:00",
            },
            headers=headers2,
        )
        assert response.status_code == 403

    async def test_create_transaction_api_success(
        self, client: AsyncClient, auth_headers, test_account
    ):
        headers, _, _ = auth_headers
        response = await client.post(
            "/api/v1/transactions/",
            json={
                "account_id": test_account.id,
                "amount": "150.00",
                "type": "expense",
                "category": "restaurants-cafes",
                "ts": "2026-01-15T10:30:00",
            },
            headers=headers,
        )
        assert response.status_code == 201
        data = response.json()
        assert data["amount"] == "150.00"
        assert data["type"] == "expense"


class TestListTransactions:
    async def test_list_transactions_empty(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/transactions/", headers=headers)
        assert response.status_code == 200
        assert response.json() == []

    async def test_list_transactions(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user, test_account
    ):
        tx_repo = TransactionRepository(db_session)
        now = datetime(2026, 1, 15, 10, 0, 0)
        await tx_repo.create(
            user_id=test_user.id, account_id=test_account.id,
            amount=Decimal("100.00"), type=TransactionType.INCOME,
            ts=now, balance=Decimal("1100.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await tx_repo.create(
            user_id=test_user.id, account_id=test_account.id,
            amount=Decimal("50.00"), type=TransactionType.EXPENSE,
            ts=now, balance=Decimal("1050.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.get("/api/v1/transactions/", headers=headers)
        assert response.status_code == 200
        data = response.json()
        assert len(data) == 2


class TestGetTransaction:
    async def test_get_transaction_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user, test_account
    ):
        tx_repo = TransactionRepository(db_session)
        tx = await tx_repo.create(
            user_id=test_user.id, account_id=test_account.id,
            amount=Decimal("100.00"), type=TransactionType.INCOME,
            ts=datetime(2026, 1, 15, 10, 0, 0),
            balance=Decimal("1100.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.get(
            f"/api/v1/transactions/{tx.id}", headers=headers
        )
        assert response.status_code == 200
        data = response.json()
        assert data["id"] == tx.id

    async def test_get_transaction_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/transactions/99999", headers=headers)
        assert response.status_code == 404

    async def test_get_transaction_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        repo = AccountRepository(db_session)
        account = await repo.create(
            user_id=test_user.id, name="Private", type=AccountType.CHECKING,
            balance=Decimal("1000.00"),
        )
        await db_session.commit()

        tx_repo = TransactionRepository(db_session)
        tx = await tx_repo.create(
            user_id=test_user.id, account_id=account.id,
            amount=Decimal("100.00"), type=TransactionType.INCOME,
            ts=datetime(2026, 1, 15, 10, 0, 0),
            balance=Decimal("1100.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.get(
            f"/api/v1/transactions/{tx.id}", headers=headers2
        )
        assert response.status_code == 403


class TestUpdateTransaction:
    async def test_update_transaction_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user, test_account
    ):
        tx_repo = TransactionRepository(db_session)
        tx = await tx_repo.create(
            user_id=test_user.id, account_id=test_account.id,
            amount=Decimal("100.00"), type=TransactionType.INCOME,
            ts=datetime(2026, 1, 15, 10, 0, 0),
            balance=Decimal("1100.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.patch(
            f"/api/v1/transactions/{tx.id}",
            json={"amount": "200.00", "category": "utilities"},
            headers=headers,
        )
        assert response.status_code == 200
        data = response.json()
        assert data["amount"] == "200.00"
        assert data["category"] == "utilities"

    async def test_update_transaction_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.patch(
            "/api/v1/transactions/99999",
            json={"amount": "200.00"},
            headers=headers,
        )
        assert response.status_code == 404


class TestDeleteTransaction:
    async def test_delete_transaction_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user, test_account
    ):
        tx_repo = TransactionRepository(db_session)
        tx = await tx_repo.create(
            user_id=test_user.id, account_id=test_account.id,
            amount=Decimal("100.00"), type=TransactionType.INCOME,
            ts=datetime(2026, 1, 15, 10, 0, 0),
            balance=Decimal("1100.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.delete(
            f"/api/v1/transactions/{tx.id}", headers=headers
        )
        assert response.status_code == 204

        response = await client.get(
            f"/api/v1/transactions/{tx.id}", headers=headers
        )
        assert response.status_code == 404

    async def test_delete_transaction_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.delete(
            "/api/v1/transactions/99999", headers=headers
        )
        assert response.status_code == 404


class TestConfirmTransactions:
    async def test_confirm_transactions_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user, test_account
    ):
        tx_repo = TransactionRepository(db_session)
        tx = await tx_repo.create(
            user_id=test_user.id, account_id=test_account.id,
            amount=Decimal("100.00"), type=TransactionType.INCOME,
            ts=datetime(2026, 1, 15, 10, 0, 0),
            balance=Decimal("1100.00"),
            category=TransactionCategory.OTHER, goal_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.post(
            "/api/v1/transactions/confirm",
            json={
                "account_id": test_account.id,
                "transactions": [
                    {
                        "id": tx.id,
                        "amount": "150.00",
                        "type": "expense",
                        "category": "utilities",
                        "ts": "2026-01-16T10:00:00",
                        "balance": "950.00",
                        "goal_id": None,
                    }
                ],
            },
            headers=headers,
        )
        assert response.status_code == 200
        data = response.json()
        assert data["status"] == "success"
