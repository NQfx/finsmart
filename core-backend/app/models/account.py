from decimal import Decimal
from sqlalchemy import ForeignKey, Integer, Numeric, func, DateTime, String
from sqlalchemy.orm import Mapped, mapped_column, relationship
from datetime import datetime 

from app.db.base import Base
from app.models.enums import AccountType

class Account(Base):
    __tablename__ = "accounts"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    user_id: Mapped[int] = mapped_column(Integer, ForeignKey("users.id", ondelete="CASCADE"), index=True)
    name: Mapped[str] = mapped_column(String, nullable=False)
    type: Mapped[AccountType]
    balance: Mapped[Decimal] = mapped_column(Numeric, nullable=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )

    user: Mapped["User"] = relationship(back_populates="accounts")
    transactions: Mapped[list["Transaction"]] = relationship(back_populates="account", cascade="all, delete-orphan", passive_deletes=True)
    contracts: Mapped[list["Contract"]] = relationship(back_populates="account", cascade="all, delete-orphan", passive_deletes=True)
    goals: Mapped[list["Goal"]] = relationship(back_populates="account")