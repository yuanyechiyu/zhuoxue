from fastapi import APIRouter

from app.api import health, analyze, generate

router = APIRouter()
router.include_router(health.router)
router.include_router(analyze.router)
router.include_router(generate.router)