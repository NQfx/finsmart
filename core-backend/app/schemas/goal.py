from datetime import date
from decimal import Decimal
from pydantic import BaseModel, ConfigDict, Field

class GoalCreate(BaseModel):
    name: str = Field(min_length=1, max_length=100)
    target_amount: Decimal = Field(gt=0)
    deadline: date | None = None
    account_id: int | None = None

class GoalRead(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    
    id: int
    name: str
    target_amount: Decimal
    current_amount: Decimal
    deadline: date | None
    account_id: int | None

class GoalUpdate(BaseModel):
    name: str | None = Field(default=None, min_length=1, max_length=100)
    target_amount: Decimal | None = Field(default=None, gt=0)
    current_amount: Decimal | None = Field(default=None, ge=0)
    deadline: date | None = None
    account_id: int | None = None