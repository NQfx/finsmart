from fastapi import FastAPI
from api import main_router
import uvicorn

app = FastAPI(telemetry={"tracing": False})
app.include_router(main_router)

if __name__  == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8001)

