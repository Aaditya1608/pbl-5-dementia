import os
import hmac
import logging

from datetime import datetime, timedelta
from zoneinfo import ZoneInfo

from fastapi import APIRouter, Header, HTTPException
from sqlalchemy.exc import SQLAlchemyError

from app.core.database import SessionLocal
from app.services.report_generator import generate_daily_reports


logger = logging.getLogger(__name__)

router = APIRouter(
    prefix="/cron",
    tags=["Cron Jobs"]
)

INDIA_TZ = ZoneInfo("Asia/Kolkata")


@router.get("/daily-analytics")
def run_daily_analytics(
    authorization: str | None = Header(default=None)
):
    cron_secret = os.getenv("CRON_SECRET")

    if not cron_secret:
        logger.error("CRON_SECRET is not configured")
        raise HTTPException(
            status_code=500,
            detail="Cron authentication is not configured"
        )

    expected = f"Bearer {cron_secret}"

    if not authorization or not hmac.compare_digest(
        authorization,
        expected
    ):
        raise HTTPException(
            status_code=401,
            detail="Unauthorized"
        )

    report_date = (
        datetime.now(INDIA_TZ).date() - timedelta(days=1)
    )

    db = SessionLocal()

    try:
        logger.info(
            "Cron triggered. Generating reports for %s",
            report_date
        )

        reports_processed = generate_daily_reports(
            db=db,
            report_date=report_date
        )

        logger.info(
            "Daily analytics completed. Reports processed: %s",
            reports_processed
        )

        return {
            "success": True,
            "report_date": report_date.isoformat(),
            "reports_processed": reports_processed
        }

    except Exception:
        db.rollback()

        logger.exception(
            "Daily analytics cron execution failed"
        )

        raise HTTPException(
            status_code=500,
            detail="Analytics generation failed"
        )

    finally:
        db.close()
