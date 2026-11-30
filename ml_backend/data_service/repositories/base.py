from sqlalchemy.ext.asyncio import AsyncSession

def apply_updates(obj, fields: dict) -> None:
    for key, value in fields.items():
        if hasattr(obj, key) and value:
            setattr(obj, key, value)


class BaseRepository:
    def __init__(self, session: AsyncSession):
        self.session = session