import asyncio
import base64
import os
import shutil
import subprocess
import uuid
from pathlib import Path
from typing import Any, Callable

import yt_dlp

_COOKIES_TEMP_PATH = Path("/tmp/vybe_yt_cookies.txt")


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


def _resolve_cookiefile() -> str | None:
    # Optional server-side cookies via Render/Cloud Run env var (never bundled in APK)
    file_path = os.getenv("YTDLP_COOKIES_FILE", "").strip()
    if file_path and Path(file_path).is_file():
        return file_path

    b64 = os.getenv("YTDLP_COOKIES_B64", "").strip()
    if b64:
        try:
            decoded = base64.b64decode(b64)
            _COOKIES_TEMP_PATH.write_bytes(decoded)
            return str(_COOKIES_TEMP_PATH)
        except Exception:
            pass
    return None


def _base_ydl_opts(player_clients: list[str] | None = None) -> dict[str, Any]:
    opts: dict[str, Any] = {
        "quiet": True,
        "no_warnings": True,
        "socket_timeout": 25,
        "retries": 2,
        "extractor_retries": 2,
        "geo_bypass": True,
        "http_headers": {
            "User-Agent": (
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            ),
            "Accept-Language": "en-US,en;q=0.9",
        },
    }
    if player_clients:
        opts["extractor_args"] = {"youtube": {"player_client": player_clients}}

    cookiefile = _resolve_cookiefile()
    if cookiefile:
        opts["cookiefile"] = cookiefile

    proxy = os.getenv("YTDLP_PROXY", "").strip()
    if proxy:
        opts["proxy"] = proxy

    return opts


def _is_youtube_url(url: str) -> bool:
    low = url.lower()
    return "youtube.com" in low or "youtu.be" in low


def inspect_url_sync(url: str) -> dict[str, Any]:
    client_attempts: list[list[str] | None] = (
        [None, ["mweb", "tv", "web_safari"], ["android", "ios"]]
        if _is_youtube_url(url)
        else [None]
    )

    last_error: Exception | None = None
    info: dict[str, Any] | None = None

    for clients in client_attempts:
        opts = _base_ydl_opts(player_clients=clients)
        opts.update({"skip_download": True, "extract_flat": False})
        try:
            with yt_dlp.YoutubeDL(opts) as ydl:
                extracted = ydl.extract_info(url, download=False)
                if extracted:
                    info = extracted
                    break
        except Exception as exc:
            last_error = exc
            msg = str(exc).lower()
            # If the video itself is private/deleted/unavailable, don't waste retries
            if any(k in msg for k in ("private video", "video unavailable", "has been removed", "copyright")):
                break

    if not info:
        raise RuntimeError(str(last_error) if last_error else "No metadata extracted.")

    # Handle playlists cleanly (use first entries metadata if full formats aren't present)
    is_playlist = info.get("_type") == "playlist"
    if is_playlist and not info.get("formats"):
        entries = [e for e in (info.get("entries") or []) if e]
        if entries:
            first = entries[0]
            formats = [{
                "format_id": "best",
                "label": f"Playlist Best ({len(entries)} items)",
                "ext": "mp4",
                "kind": "video",
            }]
        else:
            formats = []
    else:
        formats = []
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
        "is_playlist": is_playlist,
        "formats": formats[:30],
        "subtitles": subtitles[:20],
    }


def search_sync(query: str, source: str, limit: int = 15) -> list[dict[str, Any]]:
    prefix = "ytsearch" if source in ("youtube", "music") else "scsearch" if source == "soundcloud" else "ytsearch"
    opts = _base_ydl_opts()
    opts.update({"extract_flat": True, "skip_download": True})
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

    client_attempts: list[list[str] | None] = (
        [None, ["mweb", "tv", "web_safari"], ["android", "ios"]]
        if _is_youtube_url(url)
        else [None]
    )

    def _exec() -> Path:
        last_err: Exception | None = None
        for clients in client_attempts:
            ydl_opts = _base_ydl_opts(player_clients=clients)
            ydl_opts.update({
                "format": format_id if format_id and format_id != "best" else ("bestaudio/best" if extract_audio else "bestvideo+bestaudio/best"),
                "outtmpl": template,
                "noplaylist": True,
                "progress_hooks": [hook],
            })
            if extract_audio:
                ydl_opts["postprocessors"] = [
                    {"key": "FFmpegExtractAudio", "preferredcodec": ext or "mp3", "preferredquality": "192"}
                ]
            try:
                with yt_dlp.YoutubeDL(ydl_opts) as ydl:
                    ydl.download([url])
                files = [f for f in target_dir.iterdir() if f.is_file() and not f.name.endswith(".part")]
                if files:
                    return max(files, key=lambda p: p.stat().st_size)
            except Exception as exc:
                last_err = exc
        raise RuntimeError(str(last_err) if last_err else "No output file produced by yt-dlp.")

    return await loop.run_in_executor(None, _exec)
