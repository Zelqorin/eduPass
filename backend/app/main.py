
from fastapi import FastAPI, HTTPException
import os
from dotenv import load_dotenv

from fastapi.middleware.cors import CORSMiddleware
from app.core.supabase import admin_supabase
from app.routers.auth import router as auth_router
from app.routers.users import router as users_router
from app.routers.admin import router as admin_router
from app.routers.password import router as password_router
from app.routers.academic import router as academic_router
from app.routers.faculty import router as faculty_router
from app.routers.hod import router as hod_router
from app.routers.student import router as student_router
from app.routers.cr import router as cr_router
from app.routers.approvals import router as approvals_router
from app.routers.passes import router as passes_router
from app.routers.principal import router as principal_router
from app.routers.notifications import router as notifications_router
from app.routers.student_passes import router as student_passes_router
from app.routers.dashboard import router as dashboard_router
from app.routers.workflow import router as workflow_router
from app.routers.devices import router as devices_router
from app.routers.internal import router as internal_router


app = FastAPI(
    title="EduPass API",
    description="Backend API for EduPass",
    version="1.0.0",
)
load_dotenv()
app.add_middleware(
    CORSMiddleware,
    allow_origins=[
        os.getenv("ADMIN_FRONTEND"),
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "http://10.11.52.155:5173",
        "http://localhost:5173/viitsmartpass/"
    ],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(auth_router, prefix="/api/v1")
app.include_router(users_router, prefix="/api/v1")
app.include_router(admin_router, prefix="/api/v1")
app.include_router(password_router, prefix="/api/v1")
app.include_router(academic_router, prefix="/api/v1")
app.include_router(faculty_router, prefix="/api/v1")
app.include_router(hod_router, prefix="/api/v1")
app.include_router(student_router, prefix="/api/v1")
app.include_router(cr_router, prefix="/api/v1")
app.include_router(approvals_router, prefix="/api/v1")
app.include_router(passes_router, prefix="/api/v1")
app.include_router(principal_router, prefix="/api/v1")
app.include_router(notifications_router, prefix="/api/v1")
app.include_router(student_passes_router, prefix="/api/v1")
app.include_router(dashboard_router, prefix="/api/v1")
app.include_router(workflow_router, prefix="/api/v1")
app.include_router(devices_router, prefix="/api/v1")
app.include_router(internal_router, prefix="/api/v1")


@app.get("/")
def root():
    return {"message": "EduPass API is running"}


@app.get("/health")
def health_check():
    try:
        admin_supabase.table("departments").select("id").limit(1).execute()
        return {"status": "healthy", "database": "connected"}
    except Exception as e:
        print("SUPABASE ERROR:", repr(e))
        raise HTTPException(status_code=503, detail="Database connection failed")
