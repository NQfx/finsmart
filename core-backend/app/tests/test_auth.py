import pytest
from httpx import AsyncClient
from sqlalchemy.ext.asyncio import AsyncSession

from app.services import auth_service
from app.core.exceptions import EmailAlreadyExists, InvalidCredentials
from app.schemas.user import UserCreate, UserLogin


class TestRegister:
    async def test_register_success(self, db_session: AsyncSession):
        user = await auth_service.register_user(
            db_session, "new@example.com", "password123"
        )
        assert user.id is not None
        assert user.email == "new@example.com"
        assert user.is_active is True

    async def test_register_duplicate_email(self, db_session: AsyncSession, test_user):
        with pytest.raises(EmailAlreadyExists):
            await auth_service.register_user(
                db_session, test_user.email, "password123"
            )

    async def test_register_api_success(self, client: AsyncClient):
        response = await client.post(
            "/api/v1/auth/register",
            json={"email": "api@example.com", "password": "password123"},
        )
        assert response.status_code == 201
        data = response.json()
        assert data["email"] == "api@example.com"
        assert data["is_active"] is True

    async def test_register_api_duplicate(self, client: AsyncClient, test_user):
        response = await client.post(
            "/api/v1/auth/register",
            json={"email": test_user.email, "password": "password123"},
        )
        assert response.status_code == 409


class TestLogin:
    async def test_login_success(self, db_session: AsyncSession, test_user):
        user = await auth_service.authenticate(
            db_session, "test@example.com", "testpassword123"
        )
        assert user.id == test_user.id

    async def test_login_wrong_password(self, db_session: AsyncSession, test_user):
        with pytest.raises(InvalidCredentials):
            await auth_service.authenticate(
                db_session, "test@example.com", "wrongpassword"
            )

    async def test_login_unknown_email(self, db_session: AsyncSession):
        with pytest.raises(InvalidCredentials):
            await auth_service.authenticate(
                db_session, "unknown@example.com", "password123"
            )

    async def test_login_api_success(self, client: AsyncClient, test_user):
        response = await client.post(
            "/api/v1/auth/login",
            json={"email": "test@example.com", "password": "testpassword123"},
        )
        assert response.status_code == 200
        data = response.json()
        assert "access_token" in data
        assert data["token_type"] == "bearer"

    async def test_login_api_wrong_password(self, client: AsyncClient, test_user):
        response = await client.post(
            "/api/v1/auth/login",
            json={"email": "test@example.com", "password": "wrongpassword"},
        )
        assert response.status_code == 401


class TestCurrentUser:
    async def test_get_me_success(
        self, client: AsyncClient, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/users/me", headers=headers)
        assert response.status_code == 200
        data = response.json()
        assert data["email"] == test_user.email

    async def test_get_me_no_token(self, client: AsyncClient):
        response = await client.get("/api/v1/users/me")
        assert response.status_code == 401

    async def test_get_me_invalid_token(self, client: AsyncClient):
        response = await client.get(
            "/api/v1/users/me",
            headers={"Authorization": "Bearer invalid-token"},
        )
        assert response.status_code == 401


class TestDeleteUser:
    async def test_delete_user_success(
        self, db_session: AsyncSession, test_user
    ):
        await auth_service.delete_user(db_session, test_user)
        from app.repository.user_repo import UserRepository

        repo = UserRepository(db_session)
        deleted = await repo.get_by_id(test_user.id)
        assert deleted is None

    async def test_delete_user_api_success(
        self, client: AsyncClient, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        response = await client.delete("/api/v1/users/me", headers=headers)
        assert response.status_code == 204

    async def test_delete_user_api_no_token(self, client: AsyncClient):
        response = await client.delete("/api/v1/users/me")
        assert response.status_code == 401
