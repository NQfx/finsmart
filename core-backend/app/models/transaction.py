from datetime import datetime
from decimal import Decimal
from sqlalchemy import DateTime, ForeignKey, Integer, Numeric
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base
from app.models.enums import TransactionCategory, TransactionType

class Transaction(Base):
    __tablename__ = "transactions"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    user_id: Mapped[int] = mapped_column(Integer, ForeignKey("users.id", ondelete="CASCADE"), index=True)
    type: Mapped[TransactionType]
    account_id: Mapped[int | None] = mapped_column(Integer, ForeignKey("accounts.id", ondelete="CASCADE"), index=True)
    
    amount: Mapped[Decimal] = mapped_column(Numeric, nullable=False)
    ts: Mapped[datetime] = mapped_column(DateTime, nullable=False) 
    balance: Mapped[Decimal] = mapped_column(Numeric, nullable=False)
    
    category: Mapped[TransactionCategory] = mapped_column(nullable=False)
    goal_id: Mapped[int | None] = mapped_column(Integer, ForeignKey("goals.id", ondelete="SET NULL"))
    
    user: Mapped["User"] = relationship(back_populates="transactions")
    account: Mapped["Account"] = relationship(back_populates="transactions")
    goal: Mapped["Goal"] = relationship(back_populates="transactions")


