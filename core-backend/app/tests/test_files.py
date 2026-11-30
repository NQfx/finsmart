import pytest
from httpx import AsyncClient
from unittest.mock import AsyncMock, patch

@pytest.mark.asyncio
async def test_upload_pdf_mocked_ml(client: AsyncClient, auth_headers: dict, mocker):
    # Создаем счет
    acc_res = await client.post(
        "/api/v1/accounts/", headers=auth_headers,
        json={"name": "Card", "type": "checking", "balance": "0.00"}
    )
    account_id = acc_res.json()["id"]

    # Мокаем ответ от ML-сервиса (post-запрос)
    mock_post = mocker.patch("httpx.AsyncClient.post")
    mock_post.return_value.status_code = 200
    mock_post.return_value.json.return_value = {
        "transactions": [
            {
                "amount": "150.00",
                "ts": "2023-10-27T10:00:00Z",
                "balance": "150.00",
                "category": "supermarkets",
                "account_id": account_id,
                "goal_id": None
            }
        ]
    }

    # Отправляем фейковый PDF-файл
    files = {"file": ("test.pdf", b"%PDF-1.4 fake content", "application/pdf")}
    data = {"account_id": str(account_id)}

    response = await client.post(
        "/api/v1/files/upload",
        headers=auth_headers,
        files=files,
        data=data
    )

    assert response.status_code == 200
    assert len(response.json()) == 1
    assert response.json()[0]["category"] == "supermarkets"