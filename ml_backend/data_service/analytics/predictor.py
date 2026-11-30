import pandas as pd
from typing import Optional
from catboost import CatBoostRegressor
from datetime import date
from decimal import Decimal
from pathlib import Path
import asyncio

from sqlalchemy.ext.asyncio import AsyncSession
from contracts.transaction import TransactionCategory
from repositories.analytics import AnalyticsRepository

from pathlib import Path

MODEL_NAME = "cb_m3l_ce.cbm"
PROJECT_ROOT = Path(__file__).resolve().parents[1]
MODEL_PATH = PROJECT_ROOT / "analytics" / "artifacts" / MODEL_NAME


if not MODEL_PATH.exists():
    raise FileNotFoundError(f"Model not found at {MODEL_PATH} (cwd={Path.cwd()})")

model = CatBoostRegressor()
model.load_model(str(MODEL_PATH))

FEATURES = [
    "Category",
    "sin_month", "cos_month",
    "expense_lag_1_ue", "expense_lag_2_ue", "expense_lag_3_ue",
    "avg_expense_lag_1_ue", "avg_expense_lag_2_ue", "avg_expense_lag_3_ue",
    "income_lag_1_ue", "income_lag_2_ue", "income_lag_3_ue",
]
CAT_FEATURES = ["Category"]

model = CatBoostRegressor().load_model(str(MODEL_PATH))

class Predictor():
    def __init__(self, session: AsyncSession):
        self.session = session
        self.repo = AnalyticsRepository(session)

    def _prepare_features(self, base: Decimal, lags: dict) -> dict:
        base = Decimal(base) if base is not None else Decimal(0)
        prepared: dict = {}
        for key, value in lags.items():
            if key.endswith("_lag") or key.endswith("_lag_1") or key.endswith("_lag_2") \
                    or key.endswith("_lag_3"):
                prepared[f"{key}_ue"] = Decimal(value) / base if base != 0 else Decimal(0)
            else:
                prepared[key] = value
        return prepared

    async def predict_cat_month_expense(
        self,
        user_id: int,
        category: TransactionCategory,
        curr_month_num: int,
        ref_year: int,
        account_id: Optional[int] = None,
    ):
        ue_base = await self.repo.get_ue_base_by_month(user_id, curr_month_num, ref_year, 3, account_id)
        features = await self.repo.get_category_lags_by_month(user_id, category, curr_month_num, ref_year, 3, account_id)

        if not features:
            return None

        ue_features = self._prepare_features(ue_base, features)

        row = {"Category": translate_category(category)}
        row.update(ue_features)

        X = pd.DataFrame([row])[FEATURES]
        ue_pred_res = await asyncio.to_thread(model.predict, X)
        ue_pred = ue_pred_res[0]
        return {
            "ue_base": ue_base, 
            "ue_prediction": ue_pred, 
            "prediction": Decimal(ue_pred)*ue_base
            }

_TO_CATEGORY_FEATURE: dict[str, str] = {
    "AUTO": "Other Shopping",
    "GAS_STATION": "Travel",
    "PHARMACY": "Health",
    "BUSINESS_SERVICES": "Services",
    "CHARITY": "Others",
    "HOUSEHOLD_SERVICES": "Home Improvement",
    "GOVERNMENT_PAYMENTS": "Bills",
    "FOOD_DELIVERY": "Dine Out",
    "UTILITIES": "Bills",
    "ART": "Other Shopping",
    "RESTAURANTS_CAFES": "Dine Out",
    "CINEMA_THEATRE": "Entertainment",
    "COMMISSION": "Services",
    "LOANS": "Bills",
    "GAMBLING": "Entertainment",
    "MARKETPLACES": "Other Shopping",
    "MEDICAL_SERVICES": "Health",
    "INVESTMENT": "Supplementary Income",
    "EDUCATION": "Services",
    "CLOTHING_SHOES": "Clothes",
    "WHOLESALE": "Other Shopping",
    "PERFUME_COSMETICS": "Other Shopping",
    "PERSON_TRANSFERS": "Cash",
    "TRANSPORT_DELIVERY": "Travel",
    "PETS": "Other Shopping",
    "SUBSCRIPTIONS": "Entertainment",
    "HOUSING": "Rent",
    "OTHERS": "Others",
    "TRAVEL": "Travel",
    "BEAUTY_SALONS": "Services",
    "SELF_EMPLOYMENT": "Supplementary Income",
    "CASH_WITHDRAWAL": "Cash",
    "SPORTS_FITNESS": "Fitness",
    "SUPERMARKETS": "Food Shopping",
    "TOBACCO_STORES": "Other Shopping",
    "TAXI_CAR_SHARING": "Travel",
    "KIDS_PRODUCTS": "Other Shopping",
    "HOME_PRODUCTS": "Home Improvement",
    "VEHICLE": "Other Shopping",
    "INSURANCE": "Insurance",
    "HOBBIES": "Entertainment",
    "MEMBERSHIP": "Entertainment",
    "ELECTRONICS": "Other Shopping",
    "JEWELRY": "Other Shopping",
    "TRANSFERS": "Others",
}

def translate_category(category: TransactionCategory) -> str:
    if (feature := _TO_CATEGORY_FEATURE.get(category.name)) is not None:
        return feature
    return "Other Shopping" if any(
        t in category.value for t in ("shop", "store", "market", "retail")
    ) else "Others"
