from datetime import datetime
from typing import Annotated, Optional
from fastapi import APIRouter, HTTPException, status, Query

from app.api.v1.deps import CurrentUser, DbSession
from app.models.enums import TransactionCategory, Timeframe
from app.schemas.statistics import (
    IncomeExpenseOut, IncomeExpenseCategoryOut,
    IncomeExpenseTimeseriesOut, IncomeExpenseTimeseriesCategoryOut,
    GoalStatOut, GoalDetailStatOut, GoalPaymentStatOut, DailyReportOut, MonthlyReportOut
)
from app.services import statistics_service
from app.core.exceptions import (
    MLServiceError, MLNotFoundError, GoalNotFound, AccessDenied, AccountNotFound
)

router = APIRouter(prefix="/statistics", tags=["statistics"])

@router.get(
    "/income-expense", 
    response_model=IncomeExpenseOut,
    summary="Общая статистика доходов и расходов"
)
async def get_income_expense(
    current_user: CurrentUser,
    db: DbSession,
    date_from: Annotated[Optional[datetime], Query()] = None,
    date_to: Annotated[Optional[datetime], Query()] = None,
    account_id: Annotated[Optional[int], Query()] = None
) -> IncomeExpenseOut:
    try:
        return await statistics_service.get_income_expense(
            db, current_user, date_from, date_to, account_id
        )
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))


@router.get(
    "/income-expense/categories", 
    response_model=list[IncomeExpenseCategoryOut],
    summary="Статистика доходов и расходов по категориям"
)
async def get_income_expense_categories(
    current_user: CurrentUser,
    db: DbSession,
    date_from: Annotated[Optional[datetime], Query()] = None,
    date_to: Annotated[Optional[datetime], Query()] = None,
    account_id: Annotated[Optional[int], Query()] = None
) -> list[IncomeExpenseCategoryOut]:
    try:
        return await statistics_service.get_income_expense_categories(
            db, current_user, date_from, date_to, account_id
        )
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))


@router.get(
    "/timeseries/", 
    response_model=list[IncomeExpenseTimeseriesOut],
    summary="Статистика по временным отрезкам"
)
async def get_timeseries(
    current_user: CurrentUser,
    db: DbSession,
    timeframe: Timeframe, 
    date_from: Annotated[Optional[datetime], Query()] = None,
    date_to: Annotated[Optional[datetime], Query()] = None,
    account_id: Annotated[Optional[int], Query()] = None
) -> list[IncomeExpenseTimeseriesOut]:
    try:
        return await statistics_service.get_timeseries(
            db, current_user, timeframe, date_from, date_to, account_id
        )
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))


@router.get(
    "/timeseries/categories/{category}", 
    response_model=list[IncomeExpenseTimeseriesCategoryOut],
    summary="Статистика по временным отрезкам для конкретной категории"
)
async def get_timeseries_categories(
    current_user: CurrentUser,
    db: DbSession,
    category: TransactionCategory, 
    timeframe: Timeframe,
    date_from: Annotated[Optional[datetime], Query()] = None,
    date_to: Annotated[Optional[datetime], Query()] = None,
    account_id: Annotated[Optional[int], Query()] = None
) -> list[IncomeExpenseTimeseriesCategoryOut]:
    try:
        return await statistics_service.get_timeseries_categories(
            db, current_user, category, timeframe, date_from, date_to, account_id
        )
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))


@router.get(
    "/goals", 
    response_model=list[GoalStatOut],
    summary="Список целей со статистикой"
)
async def get_goals_stats(
    current_user: CurrentUser,
    db: DbSession,
    account_id: Annotated[Optional[int], Query()] = None
) -> list[GoalStatOut]:
    try:
        return await statistics_service.get_goals_stats(
            db, current_user, account_id
        )
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))

@router.get(
    "/goals/{goal_id}", 
    response_model=GoalDetailStatOut,
    summary="Детальная статистика по цели"
)
async def get_goal_detail_stats(
    goal_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> GoalDetailStatOut:
    try:
        return await statistics_service.get_goal_detail_stats(db, current_user, goal_id)
    except GoalNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Goal not found")
    except AccessDenied:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access denied")
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))


@router.get(
    "/goals/{goal_id}/recommended-payment", 
    response_model=GoalPaymentStatOut,
    summary="Рекомендуемый платеж по цели"
)
async def get_goal_payment_stats(
    goal_id: int,
    current_user: CurrentUser,
    db: DbSession
) -> GoalPaymentStatOut:
    try:
        return await statistics_service.get_goal_payment_stats(db, current_user, goal_id)
    except GoalNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Goal not found")
    except AccessDenied:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access denied")
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Statistics not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))


@router.get(
    "/reports_daily",
    response_model=DailyReportOut,
    summary="Ежедневный LLM-отчет по финансам"
)
async def get_daily_report(
    current_user: CurrentUser,
    db: DbSession,
    account_id: Annotated[Optional[int], Query()] = None
) -> DailyReportOut:
    try:
        return await statistics_service.get_daily_report(
            db, current_user, account_id
        )
    except AccountNotFound:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    except MLServiceError as e:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(e))

@router.get(
    "/reports_monthly",
    response_model=MonthlyReportOut,
    summary="Ежемесячный LLM-отчет по финансам"
)
async def get_monthly_report(
    current_user: CurrentUser,
    db: DbSession,
    account_id: Annotated[Optional[int], Query()] = None
) -> MonthlyReportOut:
    try:
        return await statistics_service.get_monthly_report(db, current_user, account_id)
    except AccountNotFound:
        raise HTTPException(status_code=404, detail="Account not found")
    except AccessDenied as e:
        raise HTTPException(status_code=403, detail=str(e))
    except MLNotFoundError:
        raise HTTPException(status_code=404, detail="Report not found")
    except MLServiceError as e:
        raise HTTPException(status_code=502, detail=str(e))
