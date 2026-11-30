from typing import Optional, Sequence
from sqlalchemy import Row, and_, case, cast, func, select, text
from datetime import datetime, timedelta
from contracts.transaction import TimeFrame, TransactionCategory
from models.user_data import Transaction, TransactionType, Goal
from repositories.base import BaseRepository

_INTERVALS = {
    TimeFrame.HOUR:  text("interval '1 hour'"),
    TimeFrame.DAY:   text("interval '1 day'"),
    TimeFrame.WEEK:  text("interval '1 week'"),
    TimeFrame.MONTH: text("interval '1 month'"),
    TimeFrame.YEAR:  text("interval '1 year'"),
}

class StatisticsRepository(BaseRepository):
    def _period_conditions(
        self,
        user_id: int,
        date_from: Optional[datetime] = None,
        date_to: Optional[datetime] = None,
        account_id: Optional[int] = None,
    ):
        conditions = [Transaction.user_id == user_id]

        if date_from is not None:
            conditions.append(Transaction.ts >= date_from)
        if date_to is not None:
            conditions.append(Transaction.ts < date_to)
        if account_id is not None:
            conditions.append(Transaction.account_id == account_id)

        return conditions

    def _make_income_expense_agg(self) -> dict:
        is_income = Transaction.type == TransactionType.INCOME
        is_expense = Transaction.type == TransactionType.EXPENSE

        def sum_case(cond, default=0):
            return func.coalesce(func.sum(case((cond, Transaction.amount), else_=default)), default)

        def avg_case(cond):
            return func.coalesce(func.avg(case((cond, Transaction.amount))), 0)

        return {
            "income": func.abs(sum_case(is_income)),
            "expense": func.abs(sum_case(is_expense)),
            "average_income": func.abs(avg_case(is_income)),
            "average_expense": func.abs(avg_case(is_expense)),
            "income_transactions_count": func.count(case((is_income, Transaction.id))),
            "expense_transactions_count": func.count(case((is_expense, Transaction.id))),
        }

    def _bucket_of(self, timeframe: TimeFrame):
        return func.date_trunc(timeframe.value, Transaction.ts)

    def _bucket_grid(self, timeframe: TimeFrame, date_from: datetime, date_to: datetime):
        ts_type = Transaction.ts.type
        unit = timeframe.value
        end = func.date_trunc(unit, cast(date_to - timedelta(minutes=1), ts_type))
        return (
            select(
                func.generate_series(
                    func.date_trunc(unit, cast(date_from, ts_type)),
                    end,
                    _INTERVALS[timeframe],
                    type_=ts_type,
                ).label("bucket")
            ).subquery()
        )

    def _agg_columns(self, aggs: dict) -> list:
        return [
            aggs["income"].label("total_income"),
            aggs["expense"].label("total_expense"),
            aggs["average_income"].label("average_income"),
            aggs["average_expense"].label("average_expense"),
            aggs["income_transactions_count"].label("income_transactions_count"),
            aggs["expense_transactions_count"].label("expense_transactions_count"),
        ]

    async def get_categories_income_expense(
        self,
        user_id: int,
        date_from: Optional[datetime] = None,
        date_to: Optional[datetime] = None,
        account_id: Optional[int] = None,
    ) -> Sequence[Row]:
        aggs = self._make_income_expense_agg()

        stmt = (
            select(
                Transaction.category.label("category"),
                *self._agg_columns(aggs),
            )
            .where(
                *self._period_conditions(user_id, date_from, date_to, account_id),
                Transaction.category.is_not(None),
            )
            .group_by(Transaction.category)
            .order_by(Transaction.category)
        )

        result = await self.session.execute(stmt)
        return result.all()

    async def get_income_expense(
        self,
        user_id: int,
        date_from: Optional[datetime] = None,
        date_to: Optional[datetime] = None,
        account_id: Optional[int] = None,
    ) -> Row:
        aggs = self._make_income_expense_agg()

        stmt = (
            select(*self._agg_columns(aggs))
            .where(*self._period_conditions(user_id, date_from, date_to, account_id))
        )

        result = await self.session.execute(stmt)
        return result.one()

    async def _income_expense_timeseries(
        self,
        user_id: int,
        timeframe: TimeFrame,
        date_from: Optional[datetime],
        date_to: Optional[datetime],
        account_id: Optional[int],
        category: Optional[TransactionCategory] = None,
    ) -> Sequence[Row]:
        aggs = self._make_income_expense_agg()

        extra_select: list = []
        extra_group: list = []
        extra_on: list = []

        if category is not None:
            extra_on = [Transaction.category == category]
            extra_select = [Transaction.category.label("category")]
            extra_group = [Transaction.category]

        if date_from is not None and date_to is not None:
            grid = self._bucket_grid(timeframe, date_from, date_to)
            bucket = grid.c.bucket

            stmt = (
                select(
                    bucket.label("bucket"),
                    *extra_select,
                    *self._agg_columns(aggs),
                )
                .select_from(grid)
                .outerjoin(
                    Transaction,
                    and_(
                        Transaction.ts >= bucket,
                        Transaction.ts < bucket + _INTERVALS[timeframe],
                        *extra_on,
                        *self._period_conditions(user_id, date_from, date_to, account_id),
                    ),
                )
                .group_by(bucket, *extra_group)
                .order_by(bucket)
            )
        else:
            bucket = self._bucket_of(timeframe)
            stmt = (
                select(
                    bucket.label("bucket"),
                    *extra_select,
                    *self._agg_columns(aggs),
                )
                .where(
                    *extra_on,
                    *self._period_conditions(user_id, date_from, date_to, account_id),
                )
                .group_by(bucket, *extra_group)
                .order_by(bucket)
            )

        result = await self.session.execute(stmt)
        return result.all()

    async def get_income_expense_timeseries(
        self,
        user_id: int,
        timeframe: TimeFrame,
        date_from: Optional[datetime] = None,
        date_to: Optional[datetime] = None,
        account_id: Optional[int] = None,
    ) -> Sequence[Row]:
        return await self._income_expense_timeseries(
            user_id=user_id,
            timeframe=timeframe,
            date_from=date_from,
            date_to=date_to,
            account_id=account_id,
        )

    async def get_category_income_expense_timeseries(
        self,
        user_id: int,
        timeframe: TimeFrame,
        category: TransactionCategory,
        date_from: Optional[datetime] = None,
        date_to: Optional[datetime] = None,
        account_id: Optional[int] = None,
    ) -> Sequence[Row]:
        return await self._income_expense_timeseries(
            user_id=user_id,
            timeframe=timeframe,
            date_from=date_from,
            date_to=date_to,
            account_id=account_id,
            category=category,
        )

    async def get_user_goals(
        self,
        user_id: int,
        account_id: Optional[int] = None
    ):
        stmt = select(Goal).where(Goal.user_id == user_id)

        if account_id is not None:
            stmt = stmt.where(Goal.account_id == account_id)

        result = await self.session.execute(stmt)
        return result.scalars().all()

    async def get_goal(
        self,
        goal_id: int,
    ):
        stmt = select(Goal).where(Goal.id == goal_id)
        result = await self.session.execute(stmt)
        return result.scalars().first()
    