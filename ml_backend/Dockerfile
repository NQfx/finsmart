FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

WORKDIR /app

COPY /requirements.txt ./requirements.txt
RUN apt-get update && apt-get install -y --no-install-recommends \
        libpq5 \
    && rm -rf /var/lib/apt/lists/*
RUN pip install --no-cache-dir --root-user-action=ignore -r requirements.txt

COPY data_service/ ./data_service/

WORKDIR /app/data_service
EXPOSE 8001
CMD ["python", "main.py"]
