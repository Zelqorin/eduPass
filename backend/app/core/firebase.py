import threading

import firebase_admin
from firebase_admin import credentials

from app.core.config import settings

_lock = threading.Lock()
_app = None


def get_firebase_app():
    """Return the default Firebase App, initializing it lazily on first use.

    Uses Google Application Default Credentials and the configured
    ``FIREBASE_PROJECT_ID``. Safe to call repeatedly: the app is initialized
    at most once and reused afterwards.

    Before reusing an already-initialized default app, its project ID is
    compared against ``FIREBASE_PROJECT_ID``; an app bound to a different
    Firebase project is never silently reused.

    Raises:
        RuntimeError: if Firebase cannot be initialized (for example when
            ``FIREBASE_PROJECT_ID`` is missing or ADC is unavailable), or
            when an existing default app is bound to a different project.
    """
    global _app

    if _app is not None:
        return _app

    with _lock:
        # Double-checked locking for thread-safe, one-time initialization.
        if _app is not None:
            return _app

        # Reuse an app already initialized elsewhere only if it matches our
        # configured Firebase project. Never silently reuse an app bound to
        # another project.
        try:
            existing_app = firebase_admin.get_app()
        except ValueError:
            existing_app = None

        if existing_app is not None:
            existing_project_id = existing_app.options.get("projectId")
            if existing_project_id == settings.FIREBASE_PROJECT_ID:
                _app = existing_app
                return _app
            raise RuntimeError(
                "Firebase app already initialized for project "
                f"{existing_project_id!r}, but FIREBASE_PROJECT_ID is "
                f"{settings.FIREBASE_PROJECT_ID!r}. "
                "Refusing to silently reuse an app bound to another project."
            )

        if not settings.FIREBASE_PROJECT_ID:
            raise RuntimeError(
                "FIREBASE_PROJECT_ID is not configured. "
                "Set it in the backend environment to enable Firebase Cloud Messaging."
            )

        try:
            _app = firebase_admin.initialize_app(
                credentials.ApplicationDefault(),
                {
                    "projectId": settings.FIREBASE_PROJECT_ID,
                },
            )
            return _app
        except Exception as error:
            raise RuntimeError(f"Failed to initialize Firebase: {error}") from error
