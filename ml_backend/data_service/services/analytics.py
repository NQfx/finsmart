from datetime import date
from typing import Optional

from contracts.transaction import TimeFrame
from repositories.statistics import StatisticsRepository
from schemas.statistics import IncomeExpenseTimeSeriesOut
from utils.tf_windows import month_window, day_window
from decimal import Decimal, ROUND_HALF_UP

from schemas.statistics import GoalRecommendedPaymentOut, GoalStatusOut

from sqlalchemy.ext.asyncio import AsyncSession

class AnalyticsService:
    def __init__(self, session: AsyncSession):
        self.session = session
        self.repo = StatisticsRepository(session)

    @staticmethod
    def _ie_dict(row) -> dict:
        return IncomeExpenseTimeSeriesOut.model_validate(
            row, from_attributes=True
        ).model_dump()

    async def get_ie_by_month(
        self,
        user_id: int,
        cur_month_num: int,
        ref_year: int,
        depth: int,
        account_id: Optional[int] = None,
    ) -> list[dict]:
        now = date(ref_year, cur_month_num, 1)
        date_from, date_to = month_window(depth, now=now)
        rows = await self.repo.get_income_expense_timeseries(
            user_id=user_id,
            timeframe=TimeFrame.MONTH,
            date_from=date_from,
            date_to=date_to,
            account_id=account_id,
        )
        return [self._ie_dict(r) for r in rows]

    async def get_categories_ie_by_month(
        self,
        user_id: int,
        cur_month_num: int,
        ref_year: int,
        depth: int,
        account_id: Optional[int] = None,
    ) -> list[dict]:
        now = date(ref_year, cur_month_num, 1)
        date_from, date_to = month_window(depth, now=now)
        rows = await self.repo.get_categories_income_expense(
            user_id=user_id,
            date_from=date_from,
            date_to=date_to,
            account_id=account_id,
        )
        return [
            self._ie_dict(r) | {"category": r.category.value} for r in rows
        ]

    async def get_ie_by_day(
        self,
        user_id: int,
        cur_day: int,
        cur_month_num: int,
        ref_year: int,
        depth: int,
        account_id: Optional[int] = None,
    ) -> list[dict]:
        now = date(ref_year, cur_month_num, cur_day)
        date_from, date_to = day_window(depth, now=now)
        rows = await self.repo.get_income_expense_timeseries(
            user_id=user_id,
            timeframe=TimeFrame.DAY,
            date_from=date_from,
            date_to=date_to,
            account_id=account_id,
        )
        return [self._ie_dict(r) for r in rows]

    async def get_goals(
        self,
        user_id: int,
        account_id: Optional[int] = None,
        ie_depth: int = 3,
    ) -> dict:
        rows = await self.repo.get_user_goals(user_id=user_id, account_id=account_id)
        goals = [self._goal_dict(r) for r in rows]

        avg_net = await self._avg_net_cash_flow(user_id, account_id, ie_depth)

        total_recommended = sum(
            (g["recommended_monthly"] for g in goals
             if g["recommended_monthly"] is not None),
            Decimal(0),
        )
        surplus = avg_net - total_recommended

        return {
            "goals": goals,
            "affordability": {
                "avg_net_cash_flow": avg_net,
                "total_recommended_monthly": total_recommended,
                "surplus": surplus,
                "is_feasible": surplus >= Decimal(0),
            },
        }

    async def _avg_net_cash_flow(
        self, user_id: int, account_id: Optional[int], depth: int,
    ) -> Decimal:
        today = date.today()
        series = await self.get_ie_by_month(
            user_id=user_id,
            cur_month_num=today.month,
            ref_year=today.year,
            depth=depth + 1,
            account_id=account_id,
        )
        complete = series[:-1]
        if not complete:
            return Decimal(0)
        total = sum((Decimal(b["net_cash_flow"]) for b in complete), Decimal(0))
        return (total / Decimal(len(complete))).quantize(
            Decimal("0.01"), rounding=ROUND_HALF_UP
        )

    @staticmethod
    def _goal_dict(row) -> dict:
        d = GoalRecommendedPaymentOut.model_validate(
            row, from_attributes=True
        ).model_dump()

        status = GoalStatusOut.model_validate(row, from_attributes=True)
        d["progress_pct"] = status.progress_pct
        d["display_status"] = status.display_status.value

        d["elapsed_pct"], d["pace"] = AnalyticsService._pace(
            row, status.progress_pct
        )
        return d

    @staticmethod
    def _pace(row, progress_pct) -> tuple[Optional[Decimal], Optional[Decimal]]:
        created = getattr(row, "created_at", None)
        deadline = row.deadline
        if created is None or deadline is None or progress_pct is None:
            return None, None

        created_d = created.date() if hasattr(created, "date") else created
        total_days = (deadline - created_d).days
        if total_days <= 0:
            return None, None

        elapsed_days = (date.today() - created_d).days
        elapsed_pct = min(
            (Decimal(elapsed_days) / Decimal(total_days) * Decimal(100)),
            Decimal(100),
        ).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)

        pace = (progress_pct - elapsed_pct).quantize(
            Decimal("0.01"), rounding=ROUND_HALF_UP
        )
        return elapsed_pct, pace