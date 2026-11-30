from datetime import datetime
from decimal import Decimal
from typing import Optional
from decimal import Decimal, ROUND_HALF_UP
from datetime import datetime, date
from typing import Optional
import enum

from pydantic import BaseModel, ConfigDict, computed_field
from contracts.transaction import TransactionCategory

class ORMBase(BaseModel):
    model_config = ConfigDict(from_attributes=True)

class IncomeExpenseOut(ORMBase):
    total_income: Decimal
    total_expense: Decimal
    average_income: Decimal
    average_expense: Decimal
    income_transactions_count: int
    expense_transactions_count: int

    @computed_field
    @property
    def net_cash_flow(self) -> Decimal:
        return self.total_income - self.total_expense

    @computed_field
    @property
    def savings_rate(self) -> Optional[Decimal]:
        if self.total_income == Decimal(0):
            return None
        return (
            (self.total_income - self.total_expense)
            / self.total_income
            * Decimal(100)
        ).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


class CategoryIncomeExpenseOut(IncomeExpenseOut):
    category: TransactionCategory
    
class IncomeExpenseTimeSeriesOut(IncomeExpenseOut):
    bucket: datetime

class GoalDisplayStatus(str, enum.Enum):
    ACTIVE = "active"
    COMPLETED = "completed"
    OVERDUE = "overdue"

class GoalStatusOut(ORMBase):
    name: str
    target_amount: Decimal
    current_amount: Decimal
    deadline: Optional[date] = None

    @computed_field
    @property
    def remaining(self) -> Decimal:
        return max(self.target_amount - self.current_amount, Decimal(0))

    @computed_field
    @property
    def progress_pct(self) -> Optional[Decimal]:
        if self.target_amount == Decimal(0):
            return None
        ratio = min(self.current_amount / self.target_amount, Decimal(1))
        return (ratio * Decimal(100)).quantize(
            Decimal("0.01"), rounding=ROUND_HALF_UP
        )

    @computed_field
    @property
    def months_left(self) -> Optional[int]:
        if self.deadline is None:
            return None
        today = date.today()
        if self.deadline <= today:
            return 0
        months = (self.deadline.year - today.year) * 12 + (
            self.deadline.month - today.month
        )
        if self.deadline.day > today.day:
            months += 1
        return months

    @computed_field
    @property
    def display_status(self) -> GoalDisplayStatus:
        if self.deadline is None:
            return GoalDisplayStatus.ACTIVE
        if date.today() > self.deadline:
            return (
                GoalDisplayStatus.COMPLETED
                if self.current_amount >= self.target_amount
                else GoalDisplayStatus.OVERDUE
            )
        return GoalDisplayStatus.ACTIVE


class GoalRecommendedPaymentOut(ORMBase):
    name: str
    account_id: Optional[int]
    target_amount: Decimal
    current_amount: Decimal
    deadline: Optional[date] = None

    @computed_field
    @property
    def remaining(self) -> Decimal:
        return max(self.target_amount - self.current_amount, Decimal(0))

    @computed_field
    @property
    def months_left(self) -> Optional[int]:
        if self.deadline is None:
            return None
        today = date.today()
        if self.deadline <= today:
            return 0
        months = (self.deadline.year - today.year) * 12 + (
            self.deadline.month - today.month
        )
        if self.deadline.day > today.day:
            months += 1
        return months

    @computed_field
    @property
    def recommended_monthly(self) -> Optional[Decimal]:
        if self.months_left is None:
            return None
        if self.remaining == Decimal(0):
            return Decimal("0.00")
        if self.months_left <= 0:
            return self.remaining.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
        return (self.remaining / self.months_left).quantize(
            Decimal("0.01"), rounding=ROUND_HALF_UP
        )