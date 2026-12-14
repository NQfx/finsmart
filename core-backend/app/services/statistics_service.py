from datetime import datetime, date
from typing import Optional
import httpx
from sqlalchemy.ext.asyncio import AsyncSession

from app.config import settings
from app.models.user import User
from app.models.enums import TransactionCategory, Timeframe
from app.repository.goal_repo import GoalRepository
from app.repository.account_repo import AccountRepository
from app.schemas.statistics import (
    IncomeExpenseOut, IncomeExpenseCategoryOut, 
    IncomeExpenseTimeseriesOut, IncomeExpenseTimeseriesCategoryOut,
    GoalStatOut, GoalDetailStatOut, GoalPaymentStatOut, DailyReportOut, MonthlyReportOut
)
from app.core.exceptions import MLServiceError, MLNotFoundError, GoalNotFound, AccessDenied, AccountNotFound

async def _fetch_ml_statistics(
    url_template: str, 
    user: User, 
    timeframe: Optional[Timeframe] = None,
    date_from: Optional[datetime] = None, 
    date_to: Optional[datetime] = None, 
    account_id: Optional[int] = None,
    **path_params
) -> dict | list:
    
    url = url_template.format(user_id=user.id, **path_params)
    
    params = {}
    if timeframe: params["timeframe"] = timeframe.value
    if date_from: params["date_from"] = date_from.isoformat()
    if date_to: params["date_to"] = date_to.isoformat()
    if account_id: params["account_id"] = account_id

    try:
        async with httpx.AsyncClient(timeout=settings.ML_SERVICE_TIMEOUT) as client:
            response = await client.get(url, params=params)
            response.raise_for_status()
            return response.json()
            
    except httpx.HTTPStatusError as exc:
        if exc.response.status_code == 404:
            raise MLNotFoundError("Statistics not found in ML service")
        raise MLServiceError(f"ML service error: {exc.response.status_code}")
    except httpx.RequestError as exc:
        raise MLServiceError(f"ML service unavailable: {str(exc)}")


# Вспомогательная функция для проверки акка
async def _validate_account(db: AsyncSession, user: User, account_id: Optional[int]) -> None:
    if account_id is None:
        return
    
    account_repo = AccountRepository(db)
    account = await account_repo.get_by_id(account_id)
    
    if not account:
        raise AccountNotFound()
    if account.user_id != user.id:
        raise AccessDenied("Access to this account is denied")


async def get_income_expense(
    db: AsyncSession,
    user: User, 
    date_from: Optional[datetime], 
    date_to: Optional[datetime], 
    account_id: Optional[int]
) -> IncomeExpenseOut:
    await _validate_account(db, user, account_id)
    
    data = await _fetch_ml_statistics(
        settings.ML_STAT_INCOME_EXPENSE_URL, 
        user, 
        date_from=date_from,
        date_to=date_to,
        account_id=account_id
    )
    return IncomeExpenseOut.model_validate(data)


async def get_income_expense_categories(
    db: AsyncSession,
    user: User, 
    date_from: Optional[datetime], 
    date_to: Optional[datetime], 
    account_id: Optional[int]
) -> list[IncomeExpenseCategoryOut]:
    await _validate_account(db, user, account_id)
    
    data = await _fetch_ml_statistics(
        url_template=settings.ML_STAT_CATEGORIES_URL, 
        user=user, 
        date_from=date_from, 
        date_to=date_to, 
        account_id=account_id
    )
    return [IncomeExpenseCategoryOut.model_validate(item) for item in data]


async def get_timeseries(
    db: AsyncSession,
    user: User, 
    timeframe: Timeframe,
    date_from: Optional[datetime], 
    date_to: Optional[datetime], 
    account_id: Optional[int]
) -> list[IncomeExpenseTimeseriesOut]:
    await _validate_account(db, user, account_id)
    
    data = await _fetch_ml_statistics(
        settings.ML_STAT_TIMESERIES_URL, 
        user, 
        timeframe=timeframe,
        date_from=date_from,
        date_to=date_to,
        account_id=account_id
    )
    return [IncomeExpenseTimeseriesOut.model_validate(item) for item in data]


async def get_timeseries_categories(
    db: AsyncSession,
    user: User, 
    category: TransactionCategory,
    timeframe: Timeframe,
    date_from: Optional[datetime], 
    date_to: Optional[datetime], 
    account_id: Optional[int]
) -> list[IncomeExpenseTimeseriesCategoryOut]:
    await _validate_account(db, user, account_id)
    
    data = await _fetch_ml_statistics(
        url_template=settings.ML_STAT_TIMESERIES_CAT_URL, 
        user=user, 
        timeframe=timeframe, 
        date_from=date_from, 
        date_to=date_to, 
        account_id=account_id, 
        category=category.value
    )
    return [IncomeExpenseTimeseriesCategoryOut.model_validate(item) for item in data]


async def get_goals_stats(
    db: AsyncSession,
    user: User, 
    account_id: Optional[int]
) -> list[GoalStatOut]:
    await _validate_account(db, user, account_id)
    
    data = await _fetch_ml_statistics(
        settings.ML_STAT_GOALS_URL, 
        user=user, 
        account_id=account_id
    )
    return [GoalStatOut.model_validate(item) for item in data]

async def get_goal_detail_stats(db: AsyncSession, user: User, goal_id: int) -> GoalDetailStatOut:
    goal_repo = GoalRepository(db)
    goal = await goal_repo.get_by_id(goal_id)
    if not goal:
        raise GoalNotFound()
    if goal.user_id != user.id:
        raise AccessDenied()

    data = await _fetch_ml_statistics(
        settings.ML_STAT_GOAL_DETAIL_URL, user, goal_id=goal_id
    )
    return GoalDetailStatOut.model_validate(data)

async def get_goal_payment_stats(db: AsyncSession, user: User, goal_id: int) -> GoalPaymentStatOut:
    goal_repo = GoalRepository(db)
    goal = await goal_repo.get_by_id(goal_id)
    if not goal:
        raise GoalNotFound()
    if goal.user_id != user.id:
        raise AccessDenied()

    data = await _fetch_ml_statistics(
        settings.ML_STAT_GOAL_PAYMENT_URL, user, goal_id=goal_id
    )
    return GoalPaymentStatOut.model_validate(data)


async def get_daily_report(
    db: AsyncSession,
    user: User,
    account_id: Optional[int] = None
) -> DailyReportOut:
    
    await _validate_account(db, user, account_id)

    url = settings.ML_SERVICE_ANALYTICS_DAILY.format(user_id=user.id)
    
    params = {}
    if account_id is not None:
        params["account_id"] = account_id

    try:
        async with httpx.AsyncClient(timeout=settings.ML_SERVICE_TIMEOUT) as client:
            response = await client.get(url, params=params)
            response.raise_for_status()
            return DailyReportOut.model_validate(response.json())
    except httpx.HTTPStatusError as exc:
        if exc.response.status_code == 404:
            raise MLNotFoundError("Daily report not found")
        raise MLServiceError(f"ML service error: {exc.response.status_code}")
    except httpx.RequestError as exc:
        raise MLServiceError(f"ML service unavailable: {str(exc)}")

async def get_monthly_report(
    db: AsyncSession,
    user: User,
    account_id: Optional[int] = None
) -> MonthlyReportOut:
    await _validate_account(db, user, account_id)
    url = settings.ML_SERVICE_ANALYTICS_MONTHLY.format(user_id=user.id)
    params = {}
    if account_id is not None:
        params["account_id"] = account_id
    try:
        async with httpx.AsyncClient(timeout=settings.ML_SERVICE_TIMEOUT) as client:
            response = await client.get(url, params=params)
            response.raise_for_status()
            return MonthlyReportOut.model_validate(response.json())
    except httpx.HTTPStatusError as exc:
        if exc.response.status_code == 404:
            raise MLNotFoundError("Monthly report not found")
        raise MLServiceError(f"ML service error: {exc.response.status_code}")
    except httpx.RequestError as exc:
        raise MLServiceError(f"ML service unavailable: {str(exc)}")
