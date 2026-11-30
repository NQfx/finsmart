import pytest
from httpx import AsyncClient

@pytest.mark.asyncio
async def test_register_and_login(client: AsyncClient):
    # 1. Регистрация
    reg_response = await client.post(
        "/api/v1/auth/register",
        json={"email": "new@example.com", "password": "strongpassword"}
    )
    assert reg_response.status_code == 201
    assert reg_response.json()["email"] == "new@example.com"

    # 2. Логин
    login_response = await client.post(
        "/api/v1/auth/login",
        json={"email": "new@example.com", "password": "strongpassword"}
    )
    assert login_response.status_code == 200
    token = login_response.json()["access_token"]
    assert token is not None

    # 3. Доступ к защищенной ручке с токеном
    me_response = await client.get(
        "/api/v1/users/me",
        headers={"Authorization": f"Bearer {token}"}
    )
    assert me_response.status_code == 200
    assert me_response.json()["email"] == "new@example.com"

@pytest.mark.asyncio
async def test_protected_route_without_token(client: AsyncClient):
    response = await client.get("/api/v1/users/me")
    assert response.status_code == 401

@pytest.mark.asyncio
async def test_logout(client: AsyncClient, auth_headers: dict):
    # Токен работает
    assert (await client.get("/api/v1/users/me", headers=auth_headers)).status_code == 200
    
    # Логаут
    logout_response = await client.post("/api/v1/auth/logout", headers=auth_headers)
    assert logout_response.status_code == 204
    
    # Токен больше не работает
    assert (await client.get("/api/v1/users/me", headers=auth_headers)).status_code == 401