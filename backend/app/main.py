
from fastapi import FastAPI, HTTPException
from app.core.supabase import supabase

app = FastAPI(
    title="EduPass API",
    description="Backend API for EduPass",
    version="1.0.0",
)


@app.get("/")
def root():
    return {"message": "EduPass API is running"}



@app.get("/health")
def health_check():
    try:
        result = supabase.table("departments").select("id").limit(1).execute()

        return {
            "status": "healthy",
            "database": "connected",
        }

    except Exception as e:
        print("SUPABASE ERROR:", repr(e))
        raise HTTPException(
            status_code=503,
            detail=str(e),
        )
