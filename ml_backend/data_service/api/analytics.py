from datetime import date

from fastapi import HTTPException, APIRouter, Depends
from contracts.transaction import TransactionCategory
from sqlalchemy.ext.asyncio import AsyncSession
from typing import Optional
from api.dependecies import get_session
from analytics.predictor import Predictor
from analytics.llm import LLMClient
from schemas.analytics import LLMMonthlyReportOut, LLMDailyReportOut, RegressionPredictOut

router = APIRouter(tags=["Analytics"])

@router.get('/{user_id}/predict/monthly-expense/categories/{category}')
async def get_monthly_expense_prediction(
        user_id: int,
        category: TransactionCategory,
        cur_month_num: Optional[int] = None,
        ref_year: Optional[int] = None,
        account_id: Optional[int] = None,
        session: AsyncSession = Depends(get_session),
    ):
    if cur_month_num is None:
        cur_month_num = date.today().month
    if ref_year is None:
        ref_year = date.today().year

    predictor = Predictor(session)
    result = await predictor.predict_cat_month_expense(user_id, category, cur_month_num, ref_year, account_id)
    if not result:
        raise HTTPException(status_code=404, detail="No user or account found")
    return RegressionPredictOut.model_validate(result)

@router.get('/{user_id}/reports/monthly/')
async def get_monthly_llm_report(
        user_id: int,
        account_id: Optional[int] = None,
        session: AsyncSession = Depends(get_session),
    ):
    client = LLMClient(session, 0.7, 2000)
    response = await client.get_monthly_report(user_id, account_id, 3)
    return LLMMonthlyReportOut.model_validate(response)

@router.get('/{user_id}/reports/daily/')
async def get_daily_llm_report(
        user_id: int,
        account_id: Optional[int] = None,
        session: AsyncSession = Depends(get_session),
    ):
    client = LLMClient(session, 0.7, 2000)
    response = await client.get_daily_report(user_id, account_id, 3)
    return LLMDailyReportOut.model_validate(response)