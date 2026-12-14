import uuid
from sqlalchemy import Boolean, Integer, String, UUID
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base, TimestampMixin

class User(Base, TimestampMixin):
    __tablename__ = "users"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)

    email: Mapped[str] = mapped_column(String(255), unique=True, index=True, nullable=False)
    password_hash: Mapped[str] = mapped_column(String(255), nullable=False)
    is_active: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    is_verified: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)

    accounts: Mapped[list["Account"]] = relationship(back_populates="user", cascade="all, delete-orphan", passive_deletes=True)
    transactions: Mapped[list["Transaction"]] = relationship(back_populates="user", cascade="all, delete-orphan", passive_deletes=True)
    goals: Mapped[list["Goal"]] = relationship(back_populates="user", cascade="all, delete-orphan", passive_deletes=True)

    tokens: Mapped[list["SessionToken"]] = relationship(back_populates="user", cascade="all, delete-orphan", lazy="selectin")
    jobs: Mapped[list["Job"]] = relationship(back_populates="user", cascade="all, delete-orphan")