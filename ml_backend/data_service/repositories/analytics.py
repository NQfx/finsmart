from typing import Optional
from decimal import Decimal
import math
from sqlalchemy import case, func, select
from datetime import datetime
from contracts.transaction import TransactionCategory
from models.user_data import Transaction, TransactionType
from repositories.base import BaseRepository

class AnalyticsRepository(BaseRepository):
    async def get_ue_base_by_month(
        self,
        user_id: int,
        curr_month_num: int,
        ref_year: int,
        depth: int = 3,
        account_id: Optional[int] = None,
    ) -> Decimal:
        if depth <= 0:
            return Decimal(0)

        def _to_ym(idx: int) -> tuple[int, int]:
            y, m0 = divmod(idx, 12)
            return y, m0 + 1

        curr_index = ref_year * 12 + (curr_month_num - 1)
        start_index = curr_index - depth
        end_index = curr_index - 1

        start_year, start_month = _to_ym(start_index)
        curr_year, curr_month = _to_ym(curr_index)

        start_dt = datetime(start_year, start_month, 1)
        end_dt = datetime(curr_year, curr_month, 1)

        year_col = func.extract("year", Transaction.ts)
        month_col = func.extract("month", Transaction.ts)

        stmt = (
            select(
                year_col.label("year"),
                month_col.label("month"),
                func.sum(Transaction.amount).label("total"),
            )
            .where(
                Transaction.user_id == user_id,
                Transaction.type == TransactionType.EXPENSE,
                Transaction.ts >= start_dt,
                Transaction.ts < end_dt,
            )
            .group_by(year_col, month_col)
        )
        if account_id is not None:
            stmt = stmt.where(Transaction.account_id == account_id)

        result = await self.session.execute(stmt)
        sums = {(int(y), int(m)): Decimal(total) for y, m, total in result.all()}

        targets = [_to_ym(idx) for idx in range(start_index, end_index + 1)]

        total_sum = sum((sums.get(ym, Decimal(0)) for ym in targets), Decimal(0))
        return total_sum / Decimal(len(targets))

    async def get_category_lags_by_month(
        self,
        user_id: int,
        category: TransactionCategory,
        curr_month_num: int,
        ref_year: int,
        depth: int = 3,
        account_id: Optional[int] = None
    ) -> dict[str, Decimal]:
        if depth <= 0:
            return {}

        def _to_ym(idx: int) -> tuple[int, int]:
            y, m0 = divmod(idx, 12)
            return y, m0 + 1

        curr_index = ref_year * 12 + (curr_month_num - 1)
        start_index = curr_index - depth

        start_year, start_month = _to_ym(start_index)
        curr_year, curr_month = _to_ym(curr_index)

        start_dt = datetime(start_year, start_month, 1)
        end_dt = datetime(curr_year, curr_month, 1)

        year_col = func.extract("year", Transaction.ts)
        month_col = func.extract("month", Transaction.ts)

        expense_case = case((Transaction.type == TransactionType.EXPENSE, Transaction.amount), else_=None)
        income_case = case((Transaction.type == TransactionType.INCOME, Transaction.amount), else_=None)

        stmt = (
            select(
                year_col.label("year"),
                month_col.label("month"),
                func.sum(expense_case).label("expense_sum"),
                func.avg(expense_case).label("expense_avg"),
                func.sum(income_case).label("income_sum"),
            )
            .where(
                Transaction.user_id == user_id,
                Transaction.category == category,
                Transaction.ts >= start_dt,
                Transaction.ts < end_dt,
            )
            .group_by(year_col, month_col)
        )
        if account_id is not None:
            stmt = stmt.where(Transaction.account_id == account_id)

        result = await self.session.execute(stmt)

        zero = Decimal(0)
        rows: dict[tuple[int, int], tuple[Decimal, Decimal, Decimal]] = {}
        for y, m, exp_sum, exp_avg, inc_sum in result.all():
            rows[(int(y), int(m))] = (
                Decimal(exp_sum) if exp_sum is not None else zero,
                Decimal(exp_avg) if exp_avg is not None else zero,
                Decimal(inc_sum) if inc_sum is not None else zero,
            )

        targets = {lag: _to_ym(curr_index - lag) for lag in range(1, depth + 1)}

        out: dict[str, Decimal] = {}

        angle = 2 * math.pi * (curr_month_num - 1) / 12
        out["sin_month"] = Decimal(str(math.sin(angle)))
        out["cos_month"] = Decimal(str(math.cos(angle)))

        for lag in range(1, depth + 1):
            out[f"expense_lag_{lag}"] = rows.get(targets[lag], (zero, zero, zero))[0]
        for lag in range(1, depth + 1):
            out[f"avg_expense_lag_{lag}"] = rows.get(targets[lag], (zero, zero, zero))[1]
        for lag in range(1, depth + 1):
            out[f"income_lag_{lag}"] = rows.get(targets[lag], (zero, zero, zero))[2]

        return out