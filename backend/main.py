import asyncio
import json
import uuid
from pathlib import Path
from typing import Any
from urllib.parse import quote

from fastapi import Depends, FastAPI, File, Form, HTTPException, Request, UploadFile
from fastapi.responses import FileResponse
from pydantic import BaseModel
from sse_starlette.sse import EventSourceResponse

from config import settings
from engines import ffmpeg_engine, ytdlp_engine
from security import check_rate_limit, require_auth, sanitize_filename, validate_public_url

app = FastAPI(title=settings.app_name, version=settings.api_version)

DOWNLOAD_JOBS: dict[str, dict[str, Any]] = {}
CONVERSION_JOBS: dict[str, dict[str, Any]] = {}


class InspectRequest(BaseModel):
    url: str


class SearchRequest(BaseModel):
    query: str
    source: str = "youtube"
    limit: int = 20


class CreateDownloadRequest(BaseModel):
    url: str
    format_id: str = "best"
    ext: str = "mp4"
    kind: str = "video"
    extract_audio: bool = False
    audio_bitrate_kbps: int | None = None


@app.get("/api/v1/health")
async def health() -> dict[str, Any]:
    return {
        "status": "ok",
        "version": settings.api_version,
        "ytdlp_version": ytdlp_engine.get_ytdlp_version(),
        "ffmpeg_version": ytdlp_engine.get_ffmpeg_version(),
        "deno_version": ytdlp_engine.get_deno_version(),
        "engines": ["yt-dlp", "ffmpeg"] if ffmpeg_engine.is_available() else ["yt-dlp"],
    }


@app.get("/api/v1/engines", dependencies=[Depends(require_auth)])
async def engines() -> dict[str, Any]:
    return {
        "ytdlp_available": True,
        "ytdlp_version": ytdlp_engine.get_ytdlp_version(),
        "ffmpeg_available": ffmpeg_engine.is_available(),
        "ffmpeg_version": ytdlp_engine.get_ffmpeg_version(),
        "deno_version": ytdlp_engine.get_deno_version(),
        "audio_formats": ffmpeg_engine.SUPPORTED_AUDIO,
        "video_formats": ffmpeg_engine.SUPPORTED_VIDEO,
        "supported_extractors": ["youtube", "tiktok", "instagram", "facebook", "x", "vimeo", "soundcloud", "twitch", "reddit", "bandcamp"],
    }


@app.post("/api/v1/media/inspect", dependencies=[Depends(require_auth), Depends(check_rate_limit)])
async def inspect_media(req: InspectRequest) -> dict[str, Any]:
    url = validate_public_url(req.url)
    try:
        return await asyncio.to_thread(ytdlp_engine.inspect_url_sync, url)
    except Exception as exc:
        raise HTTPException(status_code=422, detail=f"Extraction failed: {exc}") from exc


@app.post("/api/v1/media/search", dependencies=[Depends(require_auth), Depends(check_rate_limit)])
async def search_media(req: SearchRequest) -> dict[str, Any]:
    try:
        results = await asyncio.to_thread(ytdlp_engine.search_sync, req.query, req.source, req.limit)
        return {"query": req.query, "results": results}
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Search failed: {exc}") from exc


@app.post("/api/v1/downloads", dependencies=[Depends(require_auth), Depends(check_rate_limit)])
async def create_download(req: CreateDownloadRequest) -> dict[str, Any]:
    url = validate_public_url(req.url)
    job_id = str(uuid.uuid4())
    job = {
        "id": job_id,
        "status": "queued",
        "progress": 0.0,
        "downloaded_bytes": 0,
        "total_bytes": -1,
        "speed_bps": 0,
        "title": "",
        "filename": None,
        "artifact_url": None,
        "error_message": None,
    }
    DOWNLOAD_JOBS[job_id] = job

    async def _worker() -> None:
        try:
            job["status"] = "downloading"
            out_file, extracted_title = await ytdlp_engine.run_download_async(
                job_id=job_id,
                url=url,
                format_id=req.format_id,
                ext=req.ext,
                extract_audio=req.extract_audio,
                out_dir=settings.work_dir / "downloads",
                on_progress=lambda p: job.update(p),
                audio_bitrate_kbps=req.audio_bitrate_kbps,
                is_cancelled=lambda: job.get("status") == "cancelled",
            )
            if job.get("status") == "cancelled":
                return
            size = out_file.stat().st_size
            if size <= 0:
                raise RuntimeError("Downloaded file was empty.")
            display_name = sanitize_filename(
                f"{extracted_title}{out_file.suffix}" if extracted_title else out_file.name
            )
            job["status"] = "completed"
            job["progress"] = 1.0
            job["title"] = extracted_title or display_name
            job["filename"] = display_name
            job["total_bytes"] = size
            job["downloaded_bytes"] = size
            job["artifact_url"] = f"/api/v1/artifacts/downloads/{job_id}/{quote(out_file.name, safe='')}"
        except Exception as exc:
            if job.get("status") != "cancelled":
                job["status"] = "failed"
                job["error_message"] = str(exc)

    asyncio.create_task(_worker())
    return job


@app.get("/api/v1/downloads", dependencies=[Depends(require_auth)])
async def list_downloads() -> list[dict[str, Any]]:
    return list(DOWNLOAD_JOBS.values())


@app.get("/api/v1/downloads/{job_id}", dependencies=[Depends(require_auth)])
async def get_download(job_id: str) -> dict[str, Any]:
    job = DOWNLOAD_JOBS.get(job_id)
    if not job:
        raise HTTPException(status_code=404, detail="Download job not found.")
    return job


@app.get("/api/v1/downloads/{job_id}/events", dependencies=[Depends(require_auth)])
async def stream_download_events(job_id: str, request: Request):
    async def event_gen():
        while True:
            if await request.is_disconnected():
                break
            job = DOWNLOAD_JOBS.get(job_id)
            if not job:
                break
            yield {"data": json.dumps(job)}
            if job["status"] in ("completed", "failed", "cancelled"):
                break
            await asyncio.sleep(0.5)

    return EventSourceResponse(event_gen())


@app.post("/api/v1/downloads/{job_id}/cancel", dependencies=[Depends(require_auth)])
async def cancel_download(job_id: str) -> dict[str, Any]:
    job = DOWNLOAD_JOBS.get(job_id)
    if not job:
        raise HTTPException(status_code=404, detail="Download job not found.")
    job["status"] = "cancelled"
    return job


@app.post("/api/v1/conversions", dependencies=[Depends(require_auth), Depends(check_rate_limit)])
async def create_conversion(
    file: UploadFile = File(...),
    output_format: str = Form(...),
    audio_bitrate_kbps: int = Form(192),
    sample_rate_hz: int = Form(44100),
    resolution: str | None = Form(None),
) -> dict[str, Any]:
    job_id = str(uuid.uuid4())
    conv_dir = settings.work_dir / "conversions" / job_id
    conv_dir.mkdir(parents=True, exist_ok=True)
    safe_in = sanitize_filename(file.filename or "input")
    in_path = conv_dir / safe_in
    max_bytes = settings.max_file_size_mb * 1024 * 1024
    written = 0
    with in_path.open("wb") as out:
        while chunk := await file.read(1024 * 1024):
            written += len(chunk)
            if written > max_bytes:
                in_path.unlink(missing_ok=True)
                raise HTTPException(status_code=413, detail="Uploaded file exceeds configured limit.")
            out.write(chunk)

    ext = output_format.lower().strip(".")
    out_name = f"{Path(safe_in).stem}.{ext}"
    out_path = conv_dir / out_name
    job = {
        "id": job_id,
        "status": "converting",
        "progress": 0.05,
        "artifact_url": None,
        "output_size_bytes": 0,
        "error_message": None,
    }
    CONVERSION_JOBS[job_id] = job

    async def _worker() -> None:
        try:
            await ffmpeg_engine.convert_media_async(
                input_path=in_path,
                output_path=out_path,
                output_format=ext,
                audio_bitrate_kbps=audio_bitrate_kbps,
                sample_rate_hz=sample_rate_hz,
                resolution=resolution,
                on_progress=lambda p: job.update({"progress": p}),
            )
            job["status"] = "completed"
            job["progress"] = 1.0
            job["output_size_bytes"] = out_path.stat().st_size
            job["artifact_url"] = f"/api/v1/artifacts/conversions/{job_id}/{quote(out_name, safe='')}"
        except Exception as exc:
            job["status"] = "failed"
            job["error_message"] = str(exc)
        finally:
            in_path.unlink(missing_ok=True)

    asyncio.create_task(_worker())
    return job


@app.get("/api/v1/conversions/{job_id}", dependencies=[Depends(require_auth)])
async def get_conversion(job_id: str) -> dict[str, Any]:
    job = CONVERSION_JOBS.get(job_id)
    if not job:
        raise HTTPException(status_code=404, detail="Conversion job not found.")
    return job


@app.get("/api/v1/artifacts/{kind}/{job_id}/{filename}", dependencies=[Depends(require_auth)])
async def download_artifact(kind: str, job_id: str, filename: str):
    if kind not in ("downloads", "conversions"):
        raise HTTPException(status_code=400, detail="Invalid artifact category.")
    base = (settings.work_dir / kind / job_id).resolve()
    target = (base / filename).resolve()
    if base not in target.parents or not target.is_file():
        raise HTTPException(status_code=404, detail="Artifact not found.")
    return FileResponse(target, filename=sanitize_filename(target.name))


@app.get("/api/v1/history", dependencies=[Depends(require_auth)])
async def history() -> dict[str, Any]:
    return {
        "downloads": list(DOWNLOAD_JOBS.values())[-50:],
        "conversions": list(CONVERSION_JOBS.values())[-50:],
    }
