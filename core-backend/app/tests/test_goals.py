from datetime import date
from decimal import Decimal

import pytest
from httpx import AsyncClient
from sqlalchemy.ext.asyncio import AsyncSession

from app.repository.account_repo import AccountRepository
from app.repository.goal_repo import GoalRepository
from app.services import goal_service
from app.core.exceptions import GoalNotFound, AccessDenied, AccountNotFound
from app.schemas.goal import GoalCreate, GoalUpdate
from app.models.enums import AccountType


class TestCreateGoal:
    async def test_create_goal_success(
        self, db_session: AsyncSession, auth_headers, test_user
    ):
        headers, _, _ = auth_headers
        payload = GoalCreate(
            name="Vacation",
            target_amount=Decimal("5000.00"),
            deadline=date(2026, 12, 31),
            account_id=None,
        )
        goal = await goal_service.create_goal(db_session, test_user, payload)
        assert goal.id is not None
        assert goal.name == "Vacation"
        assert goal.target_amount == Decimal("5000.00")
        assert goal.current_amount == Decimal("0.00")
        assert goal.user_id == test_user.id

    async def test_create_goal_with_account(
        self, db_session: AsyncSession, auth_headers, test_user, test_account
    ):
        headers, _, _ = auth_headers
        payload = GoalCreate(
            name="New Car",
            target_amount=Decimal("20000.00"),
            deadline=None,
            account_id=test_account.id,
        )
        goal = await goal_service.create_goal(db_session, test_user, payload)
        assert goal.account_id == test_account.id

    async def test_create_goal_api_success(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.post(
            "/api/v1/goals/",
            json={
                "name": "Vacation",
                "target_amount": "5000.00",
                "deadline": "2026-12-31",
                "account_id": None,
            },
            headers=headers,
        )
        assert response.status_code == 201
        data = response.json()
        assert data["name"] == "Vacation"
        assert data["target_amount"] == "5000.00"


class TestListGoals:
    async def test_list_goals_empty(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/goals/", headers=headers)
        assert response.status_code == 200
        assert response.json() == []

    async def test_list_goals(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user
    ):
        repo = GoalRepository(db_session)
        await repo.create(
            user_id=test_user.id, name="Goal 1",
            target_amount=Decimal("1000.00"), deadline=None, account_id=None,
        )
        await repo.create(
            user_id=test_user.id, name="Goal 2",
            target_amount=Decimal("2000.00"), deadline=None, account_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.get("/api/v1/goals/", headers=headers)
        assert response.status_code == 200
        data = response.json()
        assert len(data) == 2


class TestGetGoal:
    async def test_get_goal_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user
    ):
        repo = GoalRepository(db_session)
        goal = await repo.create(
            user_id=test_user.id, name="Goal 1",
            target_amount=Decimal("1000.00"), deadline=None, account_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.get(
            f"/api/v1/goals/{goal.id}", headers=headers
        )
        assert response.status_code == 200
        data = response.json()
        assert data["id"] == goal.id

    async def test_get_goal_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.get("/api/v1/goals/99999", headers=headers)
        assert response.status_code == 404

    async def test_get_goal_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        repo = GoalRepository(db_session)
        goal = await repo.create(
            user_id=test_user.id, name="Private",
            target_amount=Decimal("1000.00"), deadline=None, account_id=None,
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.get(
            f"/api/v1/goals/{goal.id}", headers=headers2
        )
        assert response.status_code == 403


class TestUpdateGoal:
    async def test_update_goal_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user
    ):
        repo = GoalRepository(db_session)
        goal = await repo.create(
            user_id=test_user.id, name="Goal 1",
            target_amount=Decimal("1000.00"), deadline=None, account_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.patch(
            f"/api/v1/goals/{goal.id}",
            json={"name": "Updated Goal", "target_amount": "2000.00"},
            headers=headers,
        )
        assert response.status_code == 200
        data = response.json()
        assert data["name"] == "Updated Goal"
        assert data["target_amount"] == "2000.00"

    async def test_update_goal_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.patch(
            "/api/v1/goals/99999",
            json={"name": "X"},
            headers=headers,
        )
        assert response.status_code == 404


class TestDeleteGoal:
    async def test_delete_goal_success(
        self, db_session: AsyncSession, client: AsyncClient, auth_headers,
        test_user
    ):
        repo = GoalRepository(db_session)
        goal = await repo.create(
            user_id=test_user.id, name="Goal 1",
            target_amount=Decimal("1000.00"), deadline=None, account_id=None,
        )
        await db_session.commit()

        headers, _, _ = auth_headers
        response = await client.delete(
            f"/api/v1/goals/{goal.id}", headers=headers
        )
        assert response.status_code == 204

        response = await client.get(
            f"/api/v1/goals/{goal.id}", headers=headers
        )
        assert response.status_code == 404

    async def test_delete_goal_not_found(
        self, client: AsyncClient, auth_headers
    ):
        headers, _, _ = auth_headers
        response = await client.delete("/api/v1/goals/99999", headers=headers)
        assert response.status_code == 404

    async def test_delete_goal_access_denied(
        self, db_session: AsyncSession, test_user, second_user, second_user_headers,
        client: AsyncClient
    ):
        repo = GoalRepository(db_session)
        goal = await repo.create(
            user_id=test_user.id, name="Private",
            target_amount=Decimal("1000.00"), deadline=None, account_id=None,
        )
        await db_session.commit()

        headers2, _, _ = second_user_headers
        response = await client.delete(
            f"/api/v1/goals/{goal.id}", headers=headers2
        )
        assert response.status_code == 403
