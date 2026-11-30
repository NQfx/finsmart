import pytest
from httpx import AsyncClient

@pytest.mark.asyncio
async def test_get_income_expense(client: AsyncClient, auth_headers: dict, mocker):
    mock_get = mocker.patch("httpx.AsyncClient.get")
    mock_get.return_value.status_code = 200
    mock_get.return_value.json.return_value = {
        "total_income": "1000.00",
        "total_expense": "400.00",
        "average_income": "500.00",
        "average_expense": "200.00",
        "income_transactions_count": 2,
        "expense_transactions_count": 2
    }

    response = await client.get(
        "/api/v1/statistics/income-expense",
        headers=auth_headers
    )

    assert response.status_code == 200
    data = response.json()
    assert data["total_income"] == "1000.00"
    # Проверяем, что computed_field работает
    assert data["net_cash_flow"] == "600.00" 
    assert data["savings_rate"] == "60.00"

@pytest.mark.asyncio
async def test_get_statistics_ml_404(client: AsyncClient, auth_headers: dict, mocker):
    # Мокаем 404 от ML
    mock_get = mocker.patch("httpx.AsyncClient.get")
    mock_get.return_value.status_code = 404
    from httpx import HTTPStatusError
    mock_get.return_value.raise_for_status.side_effect = HTTPStatusError("Not found", request=mocker.Mock(), response=mocker.Mock(status_code=404))

    response = await client.get(
        "/api/v1/statistics/income-expense",
        headers=auth_headers
    )
    # Проверяем, что наш сервис пробросил 404
    assert response.status_code == 404