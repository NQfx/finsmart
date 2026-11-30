from typing import Annotated
from fastapi import APIRouter, HTTPException, status, Depends
from fastapi.security import OAuth2PasswordRequestForm

from app.api.v1.deps import DbSession
from app.core.exceptions import EmailAlreadyExists, InvalidCredentials
from app.schemas.token import TokenResponse
from app.schemas.user import UserCreate, UserLogin, UserRead
from app.services import auth_service

router = APIRouter(prefix="/auth", tags=["auth"])

@router.post("/register", response_model=UserRead, status_code=status.HTTP_201_CREATED)
async def register(payload: UserCreate, db: DbSession) -> UserRead:
    try:
        user = await auth_service.register_user(db, str(payload.email), payload.password)
    except EmailAlreadyExists:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Email already registered")
    return user

@router.post("/login", response_model=TokenResponse)
async def login(payload: UserLogin, db: DbSession) -> TokenResponse:
    try:
        user = await auth_service.authenticate(db, str(payload.email), payload.password)
    except InvalidCredentials:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid email or password",
            headers={"WWW-Authenticate": "Bearer"},
        )
        
    raw_token = await auth_service.issue_token(db, user)
    return TokenResponse(access_token=raw_token)

@router.post("/token", response_model=TokenResponse, include_in_schema=False)
async def login_for_swagger(
    form_data: Annotated[OAuth2PasswordRequestForm, Depends()],
    db: DbSession
) -> TokenResponse:
    try:
        user = await auth_service.authenticate(
            db, email=form_data.username, password=form_data.password
        )
    except InvalidCredentials:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Incorrect email or password",
            headers={"WWW-Authenticate": "Bearer"},
        )
    
    raw_token = await auth_service.issue_token(db, user)
    return TokenResponse(access_token=raw_token)