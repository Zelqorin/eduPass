
from fastapi import Depends, HTTPException, status

from app.core.security import get_current_user


def require_roles(*allowed_roles: str):
    def role_checker(user: dict = Depends(get_current_user)):
        if user["role"] not in allowed_roles:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="You don't have permission to perform this action",
            )

        if user["must_change_password"]:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Change your password before continuing",
            )

        return user

    return role_checker
