from datetime import date, timedelta
import json
from openai import AsyncOpenAI
from core.config import settings
from sqlalchemy.ext.asyncio import AsyncSession
from services.analytics import AnalyticsService
from pathlib import Path
from schemas.analytics import LLMMonthlyReportOut, LLMDailyReportOut
from utils.pii_guard import clean_all_pii

client = AsyncOpenAI(
    api_key=settings.OPENAI_API_KEY,
    base_url=settings.OPENAI_API
)

PROMPTS_DIR = Path(__file__).parent / "prompts"
MONTHLY_REPORT_PROMPT = "monthly_report_prompt.md"
DAILY_REPORT_PROMPT = "daily_report_prompt.md"

class LLMClient:
    def __init__(self, session: AsyncSession, temperature=0.2, max_tokens=1000):
        self.session = session
        self.service = AnalyticsService(session)
        self.temperature = temperature
        self.max_tokens = max_tokens

    async def _get_monthly_metrics(self, user_id: int, account_id: int | None, depth: int):
        today = date.today()
        cur_month_num = today.month
        ref_year = today.year

        income_expense = await self.service.get_ie_by_month(
            user_id, cur_month_num, ref_year, depth, account_id
        )
        income_expense_categories = await self.service.get_categories_ie_by_month(
            user_id, cur_month_num, ref_year, depth, account_id
        )
        income_expense_delta = await self.service.get_ie_delta_by_month(
            user_id, cur_month_num, ref_year, depth, account_id
        )
        goals = await self.service.get_goals(user_id, account_id)

        return {
            "income_expense_timeseries": income_expense,
            "income_expense_delta": income_expense_delta,
            "income_expense_for_categories": income_expense_categories,
            "goals": goals,
        }

    async def _get_daily_metrics(self, user_id: int, account_id: int | None, depth: int):
        yesterday = date.today() - timedelta(days=1)
        cur_day = yesterday.day
        cur_month_num = yesterday.month
        ref_year = yesterday.year

        income_expense = await self.service.get_ie_by_day(
            user_id, cur_day, cur_month_num, ref_year, depth, account_id
        )
        income_expense_categories = await self.service.get_categories_ie_by_day(
            user_id, cur_day, cur_month_num, ref_year, depth, account_id
        )
        income_expense_delta = await self.service.get_ie_delta_by_day(
            user_id, cur_day, cur_month_num, ref_year, depth, account_id
        )
        goals = await self.service.get_goals(user_id, account_id)

        return {
            "income_expense_timeseries": income_expense,
            "income_expense_delta": income_expense_delta,
            "income_expense_for_categories": income_expense_categories,
            "goals": goals,
        }

    @staticmethod
    def _read_prompt(file_name: str) -> str:
        with (PROMPTS_DIR / file_name).open(encoding="utf-8") as f:
            return f.read()

    async def get_monthly_report(
        self,
        user_id: int,
        account_id: int | None,
        depth: int = 3,
    ) -> LLMMonthlyReportOut:
        system_prompt = self._read_prompt(MONTHLY_REPORT_PROMPT)
        metrics = await self._get_monthly_metrics(user_id, account_id, depth)

        user_prompt = json.dumps(metrics, ensure_ascii=False, default=str)

        resp = await client.chat.completions.create(
            model=settings.OPENAI_MODEL,
            temperature=self.temperature,
            max_tokens=self.max_tokens,
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": clean_all_pii(user_prompt)},
            ],
            response_format={
                "type": "json_schema",
                "json_schema": {
                    "name": "monthly_report",
                    "strict": True,
                    "schema": LLMMonthlyReportOut.model_json_schema(),
                },
            },
        )
        content = resp.choices[0].message.content
        if content is None:
            raise ValueError("LLM returned empty message content")
        return LLMMonthlyReportOut.model_validate_json(content)

    async def get_daily_report(
        self,
        user_id: int,
        account_id: int | None,
        depth: int = 1,
    ) -> LLMDailyReportOut:
        system_prompt = self._read_prompt(DAILY_REPORT_PROMPT)
        metrics = await self._get_daily_metrics(user_id, account_id, depth)

        user_prompt = json.dumps(metrics, ensure_ascii=False, default=str)

        resp = await client.chat.completions.create(
            model=settings.OPENAI_MODEL,
            temperature=self.temperature,
            max_tokens=self.max_tokens,
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": clean_all_pii(user_prompt)},
            ],
            response_format={
                "type": "json_schema",
                "json_schema": {
                    "name": "daily_report",
                    "strict": True,
                    "schema": LLMDailyReportOut.model_json_schema(),
                },
            },
        )
        content = resp.choices[0].message.content
        if content is None:
            raise ValueError("LLM returned empty message content")
        return LLMDailyReportOut.model_validate_json(content)
