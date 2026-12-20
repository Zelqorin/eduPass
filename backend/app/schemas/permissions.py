
from pydantic import BaseModel, Field
from datetime import datetime
from uuid import UUID


class PermissionCreate(BaseModel):
    permission_type_id: UUID
    reason: str = Field(min_length=5, max_length=2000)
    destination: str | None = None
    organization_name: str | None = None
    contact_number: str | None = None
    start_at: datetime
    end_at: datetime
