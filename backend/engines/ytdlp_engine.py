import asyncio
import shutil
import subprocess
import uuid
from pathlib import Path
from typing import Any, Callable

import yt_dlp


def get_ytdlp_version() -> str:
    return yt_dlp.version.__version__


def get_ffmpeg_version() -> str | None:
    if not shutil.which("ffmpeg"):
        return None
    try:
        out = subprocess.check_output(["ffmpeg", "-version"], text=True, timeout=5)
        return out.splitlines()[0].strip() if out else None
    except Exception:
        return None


def inspect_url_sync(url: str) -> dict[str, Any]:
    opts = {
        "quiet": True,
        "no_warnings": True,
        "skip_download": True,
        "extract_flat": False,
        "socket_timeout": 20,
    }
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(url, download=False)
        if not info:
            raise RuntimeError("No metadata extracted.")

    formats: list[dict[str, Any]] = []
    for fmt in info.get("formats") or []:
        fid = str(fmt.get("format_id", ""))
        ext = str(fmt.get("ext", "mp4"))
        vcodec = fmt.get("vcodec")
        acodec = fmt.get("acodec")
        if vcodec == "none" and acodec == "none":
            continue
        is_audio = vcodec == "none"
        height = fmt.get("height")
        label = (
            f"Audio {int(fmt['abr'])}kbps ({ext.upper()})"
            if is_audio and fmt.get("abr")
            else f"{height}p ({ext.upper()})"
            if height
            else f"{fid} ({ext.upper()})"
        )
        formats.append({
            "format_id": fid,
            "label": label,
            "ext": ext,
            "kind": "audio" if is_audio else "video",
            "resolution": f"{fmt.get('width')}x{height}" if height else None,
            "vcodec": None if vcodec == "none" else vcodec,
            "acodec": None if acodec == "none" else acodec,
            "abr_kbps": int(fmt["abr"]) if fmt.get("abr") else None,
            "filesize_bytes": fmt.get("filesize") or fmt.get("filesize_approx"),
            "direct_url": None,
        })

    subtitles: list[dict[str, Any]] = []
    for lang, sub_list in (info.get("subtitles") or {}).items():
        for sub in sub_list[:2]:
            sub_ext = str(sub.get("ext", "vtt"))
            subtitles.append({
                "format_id": f"sub_{lang}_{sub_ext}",
                "label": f"{lang.upper()} ({sub_ext.upper()})",
                "ext": sub_ext,
                "kind": "subtitle",
                "language": lang,
                "direct_url": sub.get("url"),
            })

    return {
        "id": str(info.get("id") or uuid.uuid4()),
        "source_url": url,
        "title": str(info.get("title") or "Untitled Media"),
        "creator": str(info.get("uploader") or info.get("channel") or "Unknown"),
        "platform": str(info.get("extractor_key") or "WEB"),
        "duration_sec": int(info.get("duration") or 0),
        "thumbnail_url": info.get("thumbnail"),
        "description": str(info.get("description") or "")[:600],
        "is_playlist": info.get("_type") == "playlist",
        "formats": formats[:30],
        "subtitles": subtitles[:20],
    }


def search_sync(query: str, source: str, limit: int = 15) -> list[dict[str, Any]]:
    prefix = "ytsearch" if source in ("youtube", "music") else "scsearch" if source == "soundcloud" else "ytsearch"
    opts = {
        "quiet": True,
        "no_warnings": True,
        "extract_flat": True,
        "skip_download": True,
    }
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(f"{prefix}{min(limit, 25)}:{query}", download=False)
    entries = (info or {}).get("entries") or []
    results = []
    for e in entries:
        if not e:
            continue
        url = e.get("url") or f"https://www.youtube.com/watch?v={e.get('id')}"
        results.append({
            "id": str(e.get("id") or uuid.uuid4()),
            "url": url,
            "title": str(e.get("title") or "Untitled"),
            "creator": str(e.get("uploader") or e.get("channel") or ""),
            "duration_sec": int(e.get("duration") or 0),
            "thumbnail_url": (e.get("thumbnails") or [{}])[-1].get("url") if e.get("thumbnails") else None,
            "platform": "YT",
            "view_count": e.get("view_count"),
            "is_playlist": False,
        })
    return results


async def run_download_async(
    job_id: str,
    url: str,
    format_id: str,
    ext: str,
    extract_audio: bool,
    out_dir: Path,
    on_progress: Callable[[dict[str, Any]], None],
) -> Path:
    loop = asyncio.get_running_loop()
    target_dir = out_dir / job_id
    target_dir.mkdir(parents=True, exist_ok=True)
    template = str(target_dir / "%(title).80s.%(ext)s")

    def hook(d: dict[str, Any]) -> None:
        if d.get("status") == "downloading":
            total = d.get("total_bytes") or d.get("total_bytes_estimate") or -1
            downloaded = d.get("downloaded_bytes") or 0
            pct = float(downloaded) / float(total) if total > 0 else 0.0
            on_progress({
                "status": "downloading",
                "downloaded_bytes": int(downloaded),
                "total_bytes": int(total),
                "speed_bps": int(d.get("speed") or 0),
                "progress": max(0.0, min(1.0, pct)),
            })

    ydl_opts: dict[str, Any] = {
        "format": format_id if format_id and format_id != "best" else ("bestaudio/best" if extract_audio else "bestvideo+bestaudio/best"),
        "outtmpl": template,
        "noplaylist": True,
        "quiet": True,
        "progress_hooks": [hook],
    }
    if extract_audio:
        ydl_opts["postprocessors"] = [
            {"key": "FFmpegExtractAudio", "preferredcodec": ext or "mp3", "preferredquality": "192"}
        ]

    def _exec() -> Path:
        with yt_dlp.YoutubeDL(ydl_opts) as ydl:
            ydl.download([url])
        files = [f for f in target_dir.iterdir() if f.is_file() and not f.name.endswith(".part")]
        if not files:
            raise RuntimeError("No output file produced by yt-dlp.")
        return max(files, key=lambda p: p.stat().st_size)

    return await loop.run_in_executor(None, _exec)
