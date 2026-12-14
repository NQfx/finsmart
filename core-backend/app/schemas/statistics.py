from decimal import Decimal, ROUND_HALF_UP
from typing import Optional
from datetime import datetime, date
from pydantic import BaseModel, computed_field
from app.models.enums import TransactionCategory, GoalDisplayStatus

class IncomeExpenseOut(BaseModel):
    total_income: Decimal
    total_expense: Decimal
    average_income: Decimal
    average_expense: Decimal
    income_transactions_count: int
    expense_transactions_count: int
    net_cash_flow: Decimal
    savings_rate: Decimal | None = None

class IncomeExpenseCategoryOut(IncomeExpenseOut):
    category: TransactionCategory

class IncomeExpenseTimeseriesOut(IncomeExpenseOut):
    bucket: datetime

class IncomeExpenseTimeseriesCategoryOut(IncomeExpenseCategoryOut):
    bucket: datetime

class GoalStatOut(BaseModel):
    months_left: int | None = None
    display_status: GoalDisplayStatus

class GoalDetailStatOut(BaseModel):
    name: str
    target_amount: Decimal
    current_amount: Decimal
    deadline: date | None = None
    remaining: Decimal
    progress_pct: Decimal | None = None
    months_left: int | None = None

class GoalPaymentStatOut(BaseModel):
    name: str
    account_id: int | None = None
    target_amount: Decimal
    current_amount: Decimal
    deadline: date | None = None
    remaining: Decimal
    months_left: int | None = None
    recommended_monthly: Decimal | None = None


class DailyReportOut(BaseModel):
    summury: str
    problems: str
    successes: str
    interpretation: str

class MonthlyReportOut(BaseModel):
    summury: str
    verdict_status: str
    problems: str
    successes: str
    interpretation: str
