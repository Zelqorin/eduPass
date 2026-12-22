
from datetime import datetime
from typing import Literal
from uuid import UUID

from pydantic import BaseModel, Field


class PermissionCreate(BaseModel):
    permission_type_id: UUID
    reason: str = Field(min_length=5, max_length=2000)
    destination: str | None = None
    organization_name: str | None = None
    contact_number: str | None = None
    start_at: datetime
    end_at: datetime


class PermissionDocumentUpload(BaseModel):
    file_name: str = Field(min_length=1, max_length=255)
    content_type: Literal["application/pdf", "image/jpeg", "image/png"]
    content_base64: str = Field(min_length=1)
