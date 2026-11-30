from datetime import date
from decimal import Decimal
from sqlalchemy import BigInteger, Date, ForeignKey, Numeric, String
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base
from app.models.enums import ContractKind

class Contract(Base):
    __tablename__ = "contracts"

    id: Mapped[int] = mapped_column(BigInteger, primary_key=True)
    account_id: Mapped[int] = mapped_column(BigInteger, ForeignKey("accounts.id", ondelete="CASCADE"), index=True)
    
    kind: Mapped[ContractKind]
    rate: Mapped[Decimal] = mapped_column(Numeric, nullable=False)
    principal_amount: Mapped[Decimal | None] = mapped_column(Numeric, nullable=True)
    maturity_date: Mapped[date | None] = mapped_column(Date, nullable=True)
    compounding: Mapped[str | None] = mapped_column(String, nullable=True)
    payment_amount: Mapped[Decimal | None] = mapped_column(Numeric, nullable=True)

    account: Mapped["Account"] = relationship(back_populates="contracts")