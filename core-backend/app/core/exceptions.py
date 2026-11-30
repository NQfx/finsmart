class AppError(Exception):
    """Базовое исключение для всего приложения."""
    pass

# Auth
class EmailAlreadyExists(AppError):
    pass

class InvalidCredentials(AppError):
    pass

# Files
class FileAlreadyExists(AppError):
    pass

class InvalidFileFormat(AppError):
    pass

class ArticleNotFound(AppError):
    """Статья не найдена."""
    pass

# User stuff
class AccountNotFound(AppError):
    """Счет не найден."""
    pass

class TransactionNotFound(AppError):
    """Транзакция не найдена."""
    pass

class AccessDenied(AppError):
    """Попытка получить доступ к чужим данным."""
    pass

class GoalNotFound(AppError):
    """Цель не найдена."""
    pass

# Other
class MLServiceError(AppError):
    """Ошибка при взаимодействии с ML-сервисом."""
    pass

class MLNotFoundError(AppError):
    """ML-сервис вернул 404 (данные не найдены)."""
    pass