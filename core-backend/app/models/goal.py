from datetime import date
from decimal import Decimal
from sqlalchemy import BigInteger, Date, ForeignKey, Integer, Numeric, String
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base

class Goal(Base):
    __tablename__ = "goals"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    user_id: Mapped[int] = mapped_column(Integer, ForeignKey("users.id", ondelete="CASCADE"), index=True)
    name: Mapped[str] = mapped_column(String, nullable=False)
    target_amount: Mapped[Decimal] = mapped_column(Numeric, nullable=False)
    current_amount: Mapped[Decimal] = mapped_column(Numeric, nullable=False)
    deadline: Mapped[date | None] = mapped_column(Date, nullable=True)
    account_id: Mapped[int | None] = mapped_column(Integer, ForeignKey("accounts.id", ondelete="CASCADE"), nullable=True)

    user: Mapped["User"] = relationship(back_populates="goals")
    account: Mapped["Account"] = relationship(back_populates="goals")
    transactions: Mapped[list["Transaction"]] = relationship(back_populates="goal", passive_deletes=True)