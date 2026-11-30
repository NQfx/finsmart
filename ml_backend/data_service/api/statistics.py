from typing import Optional
from contracts.transaction import TimeFrame, TransactionCategory
from schemas import statistics as stat_schemas
from repositories import statistics as stat_rep
from sqlalchemy.ext.asyncio import AsyncSession
from fastapi import APIRouter, Depends, HTTPException
from api.dependecies import get_session
from datetime import datetime

router = APIRouter(tags=["Statistics"])

@router.get('/{user_id}/income-expense')
async def get_income_expense(
    user_id: int,
    date_from: Optional[datetime] = None,
    date_to: Optional[datetime] = None,
    account_id: Optional[int] = None,
    session: AsyncSession = Depends(get_session),
):
    repo = stat_rep.StatisticsRepository(session)
    data = await repo.get_income_expense(
        user_id,
        date_from=date_from,
        date_to=date_to,
        account_id=account_id,
    )
    if data is None:
        raise HTTPException(status_code=404, detail="Income/expense statistics not found")
    return stat_schemas.IncomeExpenseOut.model_validate(data)

@router.get('/{user_id}/income-expense/categories')
async def get_categoris_income_expense(
    user_id: int,
    date_from: Optional[datetime] = None,
    date_to: Optional[datetime] = None,
    account_id: Optional[int] = None,
    session: AsyncSession = Depends(get_session)
):
    repo = stat_rep.StatisticsRepository(session)
    categories = await repo.get_categories_income_expense(
        user_id,
        date_from=date_from,
        date_to=date_to,
        account_id=account_id,
    )
    if not categories:
        raise HTTPException(status_code=404, detail="Category statistics not found")
    return [stat_schemas.CategoryIncomeExpenseOut.model_validate(cat) for cat in categories]

@router.get('/{user_id}/timeseries/')
async def get_income_expense_series(
    user_id: int,
    timeframe: TimeFrame,
    date_from: Optional[datetime] = None,
    date_to: Optional[datetime] = None,
    account_id: Optional[int] = None,
    session: AsyncSession = Depends(get_session)
):
    repo = stat_rep.StatisticsRepository(session)
    series = await repo.get_income_expense_timeseries(
        user_id,
        timeframe,
        date_from=date_from,
        date_to=date_to,
        account_id=account_id,
    )
    if not series:
        raise HTTPException(status_code=404, detail="Income/expense time series not found")
    return [stat_schemas.IncomeExpenseTimeSeriesOut.model_validate(s) for s in series]

@router.get('/{user_id}/timeseries/categories/{category}')
async def get_category_income_expense_series(
    user_id: int,
    category: TransactionCategory,
    timeframe: TimeFrame,
    date_from: Optional[datetime] = None,
    date_to: Optional[datetime] = None,
    account_id: Optional[int] = None,
    session: AsyncSession = Depends(get_session)
):
    repo = stat_rep.StatisticsRepository(session)
    series = await repo.get_category_income_expense_timeseries(
        user_id,
        timeframe,
        category,
        date_from=date_from,
        date_to=date_to,
        account_id=account_id,
    )
    if not series:
        raise HTTPException(status_code=404, detail="Category time series not found")
    return [stat_schemas.IncomeExpenseTimeSeriesOut.model_validate(s) for s in series]

@router.get('/{user_id}/goals')
async def get_user_goals_status(
    user_id: int,
    account_id: Optional[int] = None,
    session: AsyncSession = Depends(get_session)
):
    repo = stat_rep.StatisticsRepository(session)
    data = await repo.get_user_goals(
        user_id,
        account_id=account_id,
    )
    if not data:
        raise HTTPException(status_code=404, detail="Goals not found")
    return [stat_schemas.GoalStatusOut.model_validate(d) for d in data]

@router.get('/goals/{goal_id}')
async def get_goal_status(
    goal_id: int,
    session: AsyncSession = Depends(get_session)
):
    repo = stat_rep.StatisticsRepository(session)
    data = await repo.get_goal(goal_id)
    if data is None:
        raise HTTPException(status_code=404, detail="Goal not found")
    return stat_schemas.GoalStatusOut.model_validate(data)

@router.get('/goals/{goal_id}/recommended-payment')
async def get_user_goal_recommended_payment(
    goal_id: int,
    session: AsyncSession = Depends(get_session)
):
    repo = stat_rep.StatisticsRepository(session)
    data = await repo.get_goal(goal_id)
    if data is None:
        raise HTTPException(status_code=404, detail="Goal not found")
    return stat_schemas.GoalRecommendedPaymentOut.model_validate(data)