from decimal import Decimal

import pytest
from httpx import AsyncClient
from sqlalchemy.ext.asyncio import AsyncSession

from app.repository.account_repo import AccountRepository
from app.services import account_service
from app.core.exceptions import AccountNotFound, AccessDenied
from app.schemas.account import AccountCreate, AccountUpdate
from app.models.enums import AccountType


class TestCreateAccount:
    async def test_create_account_success(
        self, db_session: AsyncSession, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        payload = AccountCreate(
            name="Savings", type=AccountType.DEPOSIT, balance=Decimal("500.00")
        )
        account = await account_service.create_account(db_session, test_user, payload)
        assert account.id is not None
        assert account.name == "Savings"
        assert account.type == AccountType.DEPOSIT
        assert account.balance == Decimal("500.00")
        assert account.user_id == test_user.id

    async def test_create_account_api_success(
        self, client: AsyncClient, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        response = await client.post(
            "/api/v1/accounts/",
            json={"name": "Savings", "type": "deposit", "balance": "500.00"},
            headers=headers,
        )
        assert response.status_code == 201
        data = response.json()
        assert data["name"] == "Savings"
        assert data["type"] == "deposit"
        assert data["balance"] == "500.00"


class TestListAccounts:
    async def test_list_accounts_empty(
        self, client: AsyncClient, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/accounts/", headers=headers)
        assert response.status_code == 200
        assert response.json() == []

    async def test_list_accounts(
        self, client: AsyncClient, auth_headers, test_account
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/accounts/", headers=headers)
        assert response.status_code == 200
        data = response.json()
        assert len(data) == 1
        assert data[0]["name"] == test_account.name

    async def test_list_accounts_isolation(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers
    ):
        repo = AccountRepository(db_session)
        account1 = await repo.create(
            user_id=test_user.id, name="Acc1", type=AccountType.CHECKING,
            balance=Decimal("100.00"),
        )
        account2 = await repo.create(
            user_id=second_user.id, name="Acc2", type=AccountType.DEPOSIT,
            balance=Decimal("200.00"),
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.get("/api/v1/accounts/", headers=headers2)
        assert response.status_code == 200
        data = response.json()
        assert len(data) == 1
        assert data[0]["name"] == "Acc2"


class TestGetAccount:
    async def test_get_account_success(
        self, client: AsyncClient, auth_headers, test_account
    ):
        headers, _, _ = auth_headers
        response = await client.get(
            f"/api/v1/accounts/{test_account.id}", headers=headers
        )
        assert response.status_code == 200
        data = response.json()
        assert data["id"] == test_account.id

    async def test_get_account_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/accounts/99999", headers=headers)
        assert response.status_code == 404

    async def test_get_account_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        from app.repository.account_repo import AccountRepository

        repo = AccountRepository(db_session)
        account = await repo.create(
            user_id=test_user.id, name="Private", type=AccountType.CHECKING,
            balance=Decimal("100.00"),
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.get(
            f"/api/v1/accounts/{account.id}", headers=headers2
        )
        assert response.status_code == 403


class TestUpdateAccount:
    async def test_update_account_success(
        self, client: AsyncClient, auth_headers, test_account
    ):
        headers, _, _ = auth_headers
        response = await client.patch(
            f"/api/v1/accounts/{test_account.id}",
            json={"name": "Updated Name", "balance": "2000.00"},
            headers=headers,
        )
        assert response.status_code == 200
        data = response.json()
        assert data["name"] == "Updated Name"
        assert data["balance"] == "2000.00"

    async def test_update_account_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.patch(
            "/api/v1/accounts/99999", json={"name": "X"}, headers=headers
        )
        assert response.status_code == 404

    async def test_update_account_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        from app.repository.account_repo import AccountRepository

        repo = AccountRepository(db_session)
        account = await repo.create(
            user_id=test_user.id, name="Private", type=AccountType.CHECKING,
            balance=Decimal("100.00"),
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.patch(
            f"/api/v1/accounts/{account.id}",
            json={"name": "Hacked"},
            headers=headers2,
        )
        assert response.status_code == 403


class TestDeleteAccount:
    async def test_delete_account_success(
        self, client: AsyncClient, auth_headers, test_account
    ):
        headers, _, _ = auth_headers
        response = await client.delete(
            f"/api/v1/accounts/{test_account.id}", headers=headers
        )
        assert response.status_code == 204

        # Проверяем, что счёт удалён
        response = await client.get(
            f"/api/v1/accounts/{test_account.id}", headers=headers
        )
        assert response.status_code == 404

    async def test_delete_account_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.delete("/api/v1/accounts/99999", headers=headers)
        assert response.status_code == 404

    async def test_delete_account_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        from app.repository.account_repo import AccountRepository

        repo = AccountRepository(db_session)
        account = await repo.create(
            user_id=test_user.id, name="Private", type=AccountType.CHECKING,
            balance=Decimal("100.00"),
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.delete(
            f"/api/v1/accounts/{account.id}", headers=headers2
        )
        assert response.status_code == 403
