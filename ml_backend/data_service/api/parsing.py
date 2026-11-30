import io
from utils.parse_pdf import parse_transactions_from_pdf
from fastapi import HTTPException, UploadFile, APIRouter
from schemas.parsing import ParsedTransactionOut, ParserType

router = APIRouter(tags=["Parsing"])

@router.post('/pdf')
async def parse_pdf(file: UploadFile, parser: ParserType):
    content = await file.read()
    data = parse_transactions_from_pdf(io.BytesIO(content), parser)
    if not data:
        raise HTTPException(status_code=404, detail="No valid data in file")
    return [ParsedTransactionOut.model_validate(tx) for tx in data]