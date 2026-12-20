
from fastapi import FastAPI

app = FastAPI(
    title="EduPass API",
    description="Backend API for the EduPass permission management system",
    version="1.0.0",
)


@app.get("/")
def root():
    return {
        "message": "EduPass API is running",
        "status": "healthy",
    }


@app.get("/health")
def health_check():
    return {"status": "ok"}
