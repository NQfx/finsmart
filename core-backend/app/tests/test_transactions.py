import pytest
from httpx import AsyncClient
import uuid

@pytest.mark.asyncio
async def test_create_transaction(client: AsyncClient, auth_headers: dict):
    # Сначала создаем счет
    acc_res = await client.post(
        "/api/v1/accounts/",
        headers=auth_headers,
        json={"name": "Card", "type": "checking", "balance": "5000.00"}
    )
    account_id = acc_res.json()["id"]

    # Создаем транзакцию
    tx_res = await client.post(
        "/api/v1/transactions/",
        headers=auth_headers,
        json={
            "account_id": account_id,
            "amount": "500.00",
            "category": "salary",
            "ts": "2023-10-27T10:00:00Z"
        }
    )
    assert tx_res.status_code == 201
    assert tx_res.json()["balance"] == "5500.00" # Баланс должен был вырасти

@pytest.mark.asyncio
async def test_confirm_transactions_with_ml_mock(client: AsyncClient, auth_headers: dict, mocker):
    # Мокаем httpx.AsyncClient.get (который вызывается в ML-сервисе)
    mock_get = mocker.patch("httpx.AsyncClient.get")
    mock_get.return_value.status_code = 200
    mock_get.return_value.json.return_value = {
        "status": "success",
        "metrics": {"total_spent": 100, "total_income": 500}
    }

    # Создаем счет
    acc_res = await client.post(
        "/api/v1/accounts/", headers=auth_headers,
        json={"name": "Card", "type": "checking", "balance": "0.00"}
    )
    account_id = acc_res.json()["id"]

    # Вызываем подтверждение
    res = await client.post(
        "/api/v1/transactions/confirm",
        headers=auth_headers,
        json={"account_id": account_id, "transactions": None}
    )
    
    assert res.status_code == 200
    assert res.json()["metrics"]["total_income"] == 500