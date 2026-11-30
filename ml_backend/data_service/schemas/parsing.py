from datetime import datetime
from decimal import Decimal
import enum

from pydantic import BaseModel

from contracts.transaction import TransactionCategory
from models.user_data import TransactionType

class ParsedTransactionOut(BaseModel):
    category: TransactionCategory
    type: TransactionType
    ts: datetime
    amount: Decimal
    balance: Decimal

class ParserType(enum.Enum):
    SBER = "sber"