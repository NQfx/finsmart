from datetime import datetime
from decimal import Decimal
from pydantic import BaseModel, ConfigDict, Field, field_validator
from app.models.enums import TransactionCategory, TransactionType

class TransactionCreate(BaseModel):
    account_id: int
    amount: Decimal = Field(gt=0)
    type: TransactionType 
    category: TransactionCategory
    ts: datetime
    goal_id: int | None = None

    @field_validator("ts", mode="before")
    @classmethod
    def strip_timezone(cls, v):
        if isinstance(v, str):
            dt = datetime.fromisoformat(v.replace("Z", "+00:00"))
            return dt.replace(tzinfo=None) # Убираем таймзону
        elif isinstance(v, datetime):
            return v.replace(tzinfo=None)
        return v


class TransactionUpdate(BaseModel):
    amount: Decimal | None = Field(default=None, gt=0)
    type: TransactionType | None = None
    category: TransactionCategory | None = None
    ts: datetime | None = None
    goal_id: int | None = None

    @field_validator("ts", mode="before")
    @classmethod
    def strip_timezone(cls, v):
        if v is None: return v
        if isinstance(v, str):
            dt = datetime.fromisoformat(v.replace("Z", "+00:00"))
            return dt.replace(tzinfo=None)
        elif isinstance(v, datetime):
            return v.replace(tzinfo=None)
        return v

class TransactionRead(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    account_id: int | None
    amount: Decimal
    balance: Decimal
    type: TransactionType
    category: TransactionCategory
    ts: datetime
    goal_id: int | None


# Ml connection
class MLTransactionData(BaseModel):
    category: TransactionCategory
    type: TransactionType
    ts: datetime
    amount: Decimal
    balance: Decimal
    

class MLTransactionResponse(BaseModel):
    transactions: list[MLTransactionData]

class TransactionUploadResult(MLTransactionData):
    model_config = ConfigDict(from_attributes=True)
    
    id: int

class TransactionConfirmRequest(BaseModel):
    account_id: int
    transactions: list[TransactionUploadResult] | None = None