import pytest
from httpx import AsyncClient

@pytest.mark.asyncio
async def test_create_and_get_account(client: AsyncClient, auth_headers: dict):
    # Создание счета
    create_res = await client.post(
        "/api/v1/accounts/",
        headers=auth_headers,
        json={"name": "My Card", "type": "checking", "balance": "100.00"}
    )
    assert create_res.status_code == 201
    account_id = create_res.json()["id"]

    # Получение списка счетов
    list_res = await client.get("/api/v1/accounts/", headers=auth_headers)
    assert list_res.status_code == 200
    assert len(list_res.json()) == 1
    assert list_res.json()[0]["name"] == "My Card"

    # Получение конкретного счета
    get_res = await client.get(f"/api/v1/accounts/{account_id}", headers=auth_headers)
    assert get_res.status_code == 200
    assert get_res.json()["balance"] == "100.00"