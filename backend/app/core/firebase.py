import firebase_admin
from firebase_admin import credentials

from app.core.config import settings

firebase_app = firebase_admin.initialize_app(
    credentials.ApplicationDefault(),
    {
        "projectId": settings.FIREBASE_PROJECT_ID,
    },
)