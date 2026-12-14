from decimal import Decimal
from decimal import Decimal, ROUND_HALF_UP
import enum
from typing import Literal
from pydantic import BaseModel, ConfigDict

class ORMBase(BaseModel):
    model_config = ConfigDict(from_attributes=True)

class RegressionPredictOut(ORMBase):
    ue_base: Decimal
    ue_prediction: Decimal
    prediction: Decimal

class VerdictStatus(enum.Enum):
    EXCELENT="excellent"
    GOOD="good"
    WELL="well"
    BAD="bad"
    TERRIBLE="terrible"

    
VerdictStatus = Literal["excellent", "good", "well", "bad", "terrible"]

class LLMMonthlyReportOut(BaseModel):
    model_config = ConfigDict(extra="forbid")

    summury: str
    verdict_status: VerdictStatus
    problems: str
    successes: str
    interpretation: str

class LLMDailyReportOut(BaseModel):
    model_config = ConfigDict(extra="forbid")

    summury: str
    problems: str
    successes: str
    interpretation: str