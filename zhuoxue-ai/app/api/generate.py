from fastapi import APIRouter, HTTPException

from app.schemas.generate import GenerateResponse, GenerateRequest
from app.services import generate_service

router = APIRouter(tags=["generate"])

@router.post("/generate", response_model=GenerateResponse)
def generate(request: GenerateRequest) -> GenerateResponse:
    try:
        return generate_service.generate(request)
    except Exception as e:
        raise HTTPException(status_code=500, detail="AI生成失败" + str(e))