import asyncio
import base64
import os
import re
import shutil
import subprocess
import uuid
from pathlib import Path
from typing import Any, Callable
from urllib.parse import parse_qs, urlparse

import yt_dlp

_COOKIES_TEMP_PATH = Path("/tmp/vybe_yt_cookies.txt")
_STANDARD_HEIGHTS = (2160, 1440, 1080, 720, 480, 360, 240, 144)


def get_ytdlp_version() -> str:
    return yt_dlp.version.__version__


def get_deno_version() -> str | None:
    if not shutil.which("deno"):
        return None
    try:
        out = subprocess.check_output(["deno", "--version"], text=True, timeout=5)
        return out.splitlines()[0].strip() if out else None
    except Exception:
        return None


def get_ffmpeg_version() -> str | None:
    if not shutil.which("ffmpeg"):
        return None
    try:
        out = subprocess.check_output(["ffmpeg", "-version"], text=True, timeout=5)
        return out.splitlines()[0].strip() if out else None
    except Exception:
        return None


def _resolve_cookiefile() -> str | None:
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


def _is_youtube_url(url: str) -> bool:
    low = url.lower()
    return "youtube.com" in low or "youtu.be" in low


def _parse_youtube_ids(url: str) -> tuple[str | None, str | None, bool]:
    """Return (video_id, playlist_id, is_pure_playlist)."""
    parsed = urlparse(url)
    host = (parsed.hostname or "").lower().removeprefix("www.").removeprefix("m.")
    if host not in ("youtube.com", "youtu.be", "music.youtube.com") and not host.endswith(".youtube.com"):
        return None, None, False

    qs = parse_qs(parsed.query)
    playlist_id = qs.get("list", [None])[0]
    path = parsed.path or ""

    video_id: str | None = None
    if host == "youtu.be":
        seg = path.strip("/").split("/")[0]
        if seg:
            video_id = seg
    elif path.startswith("/shorts/") or path.startswith("/live/") or path.startswith("/embed/"):
        parts = [p for p in path.split("/") if p]
        if len(parts) >= 2:
            video_id = parts[1]
    elif path.startswith("/watch"):
        video_id = qs.get("v", [None])[0]

    is_pure_playlist = (path.startswith("/playlist") and bool(playlist_id)) or (
        bool(playlist_id) and not video_id
    )
    return video_id, playlist_id, is_pure_playlist


def _normalize_youtube_url(url: str) -> str:
    video_id, playlist_id, is_pure_playlist = _parse_youtube_ids(url)
    if is_pure_playlist and playlist_id:
        return f"https://www.youtube.com/playlist?list={playlist_id}"
    if video_id and "/shorts/" not in url.lower():
        if playlist_id:
            return f"https://www.youtube.com/watch?v={video_id}&list={playlist_id}"
        return f"https://www.youtube.com/watch?v={video_id}"
    return url


def _base_ydl_opts(player_clients: list[str] | None = None, is_youtube: bool = False) -> dict[str, Any]:
    """Build yt-dlp options without overriding client-specific User-Agents."""
    opts: dict[str, Any] = {
        "quiet": True,
        "no_warnings": True,
        "socket_timeout": 30,
        "retries": 3,
        "extractor_retries": 3,
        "fragment_retries": 3,
        "geo_bypass": True,
        "http_headers": {
            "Accept-Language": "en-US,en;q=0.9",
        },
    }
    if is_youtube:
        yt_args: dict[str, Any] = {}
        if player_clients:
            yt_args["player_client"] = player_clients
        if yt_args:
            opts["extractor_args"] = {"youtube": yt_args}
        if shutil.which("deno"):
            opts["js_runtimes"] = {"deno": {}}

    cookiefile = _resolve_cookiefile()
    if cookiefile:
        opts["cookiefile"] = cookiefile

    proxy = os.getenv("YTDLP_PROXY", "").strip()
    if proxy:
        opts["proxy"] = proxy

    return opts


def _extract_with_fallbacks(
    url: str,
    extra_opts: dict[str, Any],
    is_youtube: bool,
) -> dict[str, Any]:
    client_attempts: list[list[str] | None] = (
        [None, ["mweb", "tv"], ["android", "ios"], ["web_safari", "tv"]]
        if is_youtube
        else [None]
    )
    last_error: Exception | None = None
    for clients in client_attempts:
        opts = _base_ydl_opts(player_clients=clients, is_youtube=is_youtube)
        opts.update(extra_opts)
        try:
            with yt_dlp.YoutubeDL(opts) as ydl:
                extracted = ydl.extract_info(url, download=False)
                if extracted:
                    return extracted
        except TypeError as exc:
            # Older yt-dlp versions may reject js_runtimes; retry without it
            if "js_runtimes" in opts:
                opts.pop("js_runtimes", None)
                try:
                    with yt_dlp.YoutubeDL(opts) as ydl:
                        extracted = ydl.extract_info(url, download=False)
                        if extracted:
                            return extracted
                except Exception as inner:
                    last_error = inner
            else:
                last_error = exc
        except Exception as exc:
            last_error = exc
            msg = str(exc).lower()
            if any(k in msg for k in ("private video", "video unavailable", "has been removed", "copyright")):
                break
    raise RuntimeError(str(last_error) if last_error else "No metadata extracted.")


def _best_thumb(entry: dict[str, Any]) -> str | None:
    thumbs = entry.get("thumbnails") or []
    if thumbs:
        best = max(thumbs, key=lambda t: (t.get("width") or 0) * (t.get("height") or 0))
        if best.get("url"):
            return str(best["url"])
    if entry.get("thumbnail"):
        return str(entry["thumbnail"])
    vid = entry.get("id")
    if vid and len(str(vid)) == 11:
        return f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg"
    return None


def _extract_playlist_entries_flat(playlist_url: str, is_youtube: bool, limit: int = 50) -> tuple[str | None, list[dict[str, Any]]]:
    try:
        pl_info = _extract_with_fallbacks(
            playlist_url,
            extra_opts={
                "skip_download": True,
                "extract_flat": "in_playlist",
                "playlistend": limit,
            },
            is_youtube=is_youtube,
        )
    except Exception:
        return None, []

    pl_title = str(pl_info.get("title") or "").strip() or None
    entries: list[dict[str, Any]] = []
    for raw in (pl_info.get("entries") or [])[:limit]:
        if not raw:
            continue
        vid = str(raw.get("id") or "")
        entry_url = raw.get("url") or (f"https://www.youtube.com/watch?v={vid}" if vid else None)
        if not entry_url:
            continue
        if is_youtube and not entry_url.startswith("http"):
            entry_url = f"https://www.youtube.com/watch?v={entry_url}"
        title = str(raw.get("title") or "").strip()
        if title in ("[Deleted video]", "[Private video]"):
            continue
        entries.append({
            "id": vid or str(uuid.uuid4()),
            "url": entry_url,
            "title": title or "Untitled Track",
            "creator": str(raw.get("uploader") or raw.get("channel") or ""),
            "duration_sec": int(raw.get("duration") or 0),
            "thumbnail_url": _best_thumb(raw),
        })
    return pl_title, entries


def _estimate_size_bytes(duration_sec: int, bitrate_kbps: float | None) -> int | None:
    if duration_sec <= 0 or not bitrate_kbps or bitrate_kbps <= 0:
        return None
    return int((duration_sec * bitrate_kbps * 1000.0) / 8.0)


def _curate_formats(info: dict[str, Any], has_ffmpeg: bool) -> list[dict[str, Any]]:
    raw_formats = info.get("formats") or []
    duration_sec = int(info.get("duration") or 0)

    # Identify best native audio stream for accurate combined size estimates
    audio_streams = [
        f for f in raw_formats
        if f.get("vcodec") == "none" and f.get("acodec") not in (None, "none") and f.get("format_id")
    ]
    best_audio = max(
        audio_streams,
        key=lambda f: (1 if f.get("ext") == "m4a" else 0, f.get("abr") or f.get("tbr") or 0),
        default=None,
    )
    best_audio_size: int | None = None
    best_audio_kbps: float | None = None
    if best_audio:
        best_audio_size = best_audio.get("filesize") or best_audio.get("filesize_approx")
        best_audio_kbps = float(best_audio.get("abr") or best_audio.get("tbr") or 0) or None
        if not best_audio_size and best_audio_kbps:
            best_audio_size = _estimate_size_bytes(duration_sec, best_audio_kbps)

    curated: list[dict[str, Any]] = []

    # 1. Video options deduplicated by standard height
    video_streams = [
        f for f in raw_formats
        if f.get("vcodec") not in (None, "none")
        and f.get("ext") not in ("mhtml", "storyboard")
        and f.get("format_id")
    ]
    by_height: dict[int, list[dict[str, Any]]] = {}
    for f in video_streams:
        h = int(f.get("height") or 0)
        if h <= 0:
            continue
        by_height.setdefault(h, []).append(f)

    if by_height:
        def _video_rank(f: dict[str, Any]) -> tuple[int, int, int, float]:
            is_mp4 = 1 if f.get("ext") == "mp4" else 0
            has_aud = 1 if f.get("acodec") not in (None, "none") else 0
            is_h264 = 1 if str(f.get("vcodec") or "").startswith("avc") else 0
            tbr = float(f.get("tbr") or f.get("vbr") or 0)
            return (is_mp4, has_aud, is_h264, tbr)

        selected_heights: list[int] = []
        for target_h in _STANDARD_HEIGHTS:
            if target_h in by_height:
                selected_heights.append(target_h)
        # Include any non-standard heights (e.g. vertical Shorts / Instagram reels) if no standard matched
        if not selected_heights:
            selected_heights = sorted(by_height.keys(), reverse=True)[:5]
        elif len(selected_heights) < 2:
            for h in sorted(by_height.keys(), reverse=True):
                if h not in selected_heights:
                    selected_heights.append(h)
                if len(selected_heights) >= 4:
                    break

        for h in sorted(selected_heights, reverse=True):
            chosen = max(by_height[h], key=_video_rank)
            fid = str(chosen["format_id"])
            ext = str(chosen.get("ext") or "mp4").lower()
            has_audio = chosen.get("acodec") not in (None, "none")
            exact_size = chosen.get("filesize")
            approx_size = chosen.get("filesize_approx")
            is_estimated = False

            if has_audio:
                if exact_size:
                    size_bytes: int | None = int(exact_size)
                elif approx_size:
                    size_bytes = int(approx_size)
                    is_estimated = True
                else:
                    size_bytes = _estimate_size_bytes(duration_sec, chosen.get("tbr") or chosen.get("vbr"))
                    is_estimated = size_bytes is not None
            else:
                v_size = exact_size or approx_size
                if v_size and best_audio and best_audio.get("filesize"):
                    size_bytes = int(v_size) + int(best_audio["filesize"])
                    is_estimated = exact_size is None
                elif v_size and best_audio_size:
                    size_bytes = int(v_size) + int(best_audio_size)
                    is_estimated = True
                else:
                    total_kbps = float(chosen.get("tbr") or chosen.get("vbr") or 0) + float(best_audio_kbps or 128)
                    size_bytes = _estimate_size_bytes(duration_sec, total_kbps)
                    is_estimated = size_bytes is not None

            display_ext = "mp4" if (not has_audio and has_ffmpeg) else ext
            curated.append({
                "format_id": fid,
                "label": f"{display_ext.upper()} · {h}p",
                "ext": display_ext,
                "kind": "video",
                "resolution": f"{chosen.get('width')}x{h}" if chosen.get("width") else f"{h}p",
                "vcodec": None if chosen.get("vcodec") == "none" else chosen.get("vcodec"),
                "acodec": None if chosen.get("acodec") == "none" else chosen.get("acodec"),
                "abr_kbps": int(best_audio_kbps) if (not has_audio and best_audio_kbps) else (int(chosen["abr"]) if chosen.get("abr") else None),
                "filesize_bytes": size_bytes,
                "is_estimated_size": is_estimated,
                "has_audio": has_audio or has_ffmpeg,
                "has_video": True,
                "needs_merge": not has_audio,
                "direct_url": None,
            })
    elif video_streams:
        best_v = video_streams[-1]
        size_val = best_v.get("filesize") or best_v.get("filesize_approx")
        curated.append({
            "format_id": str(best_v["format_id"]),
            "label": f"{str(best_v.get('ext') or 'mp4').upper()} · Best",
            "ext": str(best_v.get("ext") or "mp4").lower(),
            "kind": "video",
            "resolution": None,
            "vcodec": best_v.get("vcodec"),
            "acodec": best_v.get("acodec"),
            "filesize_bytes": int(size_val) if size_val else None,
            "is_estimated_size": best_v.get("filesize") is None and size_val is not None,
            "has_audio": True,
            "has_video": True,
            "needs_merge": False,
            "direct_url": None,
        })

    # 2. Audio extraction options (MP3 320 / 192 / 128 when FFmpeg available + native M4A/OPUS)
    if audio_streams or video_streams:
        if has_ffmpeg:
            for bitrate in (320, 192, 128):
                est = _estimate_size_bytes(duration_sec, float(bitrate))
                curated.append({
                    "format_id": f"bestaudio_mp3_{bitrate}",
                    "label": f"MP3 · {bitrate} kbps",
                    "ext": "mp3",
                    "kind": "audio",
                    "resolution": None,
                    "vcodec": None,
                    "acodec": "mp3",
                    "abr_kbps": bitrate,
                    "filesize_bytes": est,
                    "is_estimated_size": True,
                    "has_audio": True,
                    "has_video": False,
                    "needs_merge": False,
                    "direct_url": None,
                })

        if best_audio:
            ext = str(best_audio.get("ext") or "m4a").lower()
            abr = int(best_audio.get("abr") or best_audio.get("tbr") or 128)
            exact_a = best_audio.get("filesize")
            approx_a = best_audio.get("filesize_approx")
            size_a = int(exact_a) if exact_a else (int(approx_a) if approx_a else best_audio_size)
            curated.append({
                "format_id": str(best_audio["format_id"]),
                "label": f"{ext.upper()} · {abr} kbps",
                "ext": ext,
                "kind": "audio",
                "resolution": None,
                "vcodec": None,
                "acodec": best_audio.get("acodec"),
                "abr_kbps": abr,
                "filesize_bytes": size_a,
                "is_estimated_size": exact_a is None and size_a is not None,
                "has_audio": True,
                "has_video": False,
                "needs_merge": False,
                "direct_url": None,
            })

    return curated


def inspect_url_sync(url: str) -> dict[str, Any]:
    is_yt = _is_youtube_url(url)
    normalized = _normalize_youtube_url(url) if is_yt else url
    has_ffmpeg = shutil.which("ffmpeg") is not None

    video_id, playlist_id, is_pure_playlist = _parse_youtube_ids(normalized) if is_yt else (None, None, False)

    # Pure YouTube playlist URL (/playlist?list=...)
    if is_pure_playlist and playlist_id:
        pl_title, entries = _extract_playlist_entries_flat(normalized, is_youtube=True, limit=50)
        if not entries:
            raise RuntimeError("This playlist appears to be empty or private.")
        first = entries[0]
        total_dur = sum(e.get("duration_sec") or 0 for e in entries)
        avg_dur = int(first.get("duration_sec") or 0)
        est_mp4 = _estimate_size_bytes(total_dur, 1800.0) if total_dur > 0 else None
        est_mp3 = _estimate_size_bytes(total_dur, 192.0) if total_dur > 0 else None
        formats = [
            {
                "format_id": "best",
                "label": "MP4 · 720p (Best)",
                "ext": "mp4",
                "kind": "video",
                "resolution": "720p",
                "filesize_bytes": est_mp4,
                "is_estimated_size": est_mp4 is not None,
                "has_audio": True,
                "has_video": True,
                "needs_merge": True,
            },
        ]
        if has_ffmpeg:
            formats.append({
                "format_id": "bestaudio_mp3_192",
                "label": "MP3 · 192 kbps",
                "ext": "mp3",
                "kind": "audio",
                "abr_kbps": 192,
                "filesize_bytes": est_mp3,
                "is_estimated_size": est_mp3 is not None,
                "has_audio": True,
                "has_video": False,
                "needs_merge": False,
            })
        return {
            "id": playlist_id,
            "source_url": normalized,
            "title": pl_title or f"YouTube Playlist ({len(entries)} videos)",
            "creator": first.get("creator") or "YouTube",
            "platform": "YOUTUBE",
            "duration_sec": avg_dur,
            "thumbnail_url": first.get("thumbnail_url"),
            "description": f"{len(entries)} videos in this playlist.",
            "is_playlist": True,
            "playlist_title": pl_title,
            "entries": entries,
            "formats": formats,
            "subtitles": [],
        }

    # Single video (possibly accompanied by a Mix/Playlist `list=` param)
    target_url = f"https://www.youtube.com/watch?v={video_id}" if (is_yt and video_id) else normalized
    info = _extract_with_fallbacks(
        target_url,
        extra_opts={"skip_download": True, "extract_flat": False, "noplaylist": True},
        is_youtube=is_yt,
    )

    is_playlist_result = info.get("_type") == "playlist"
    entries: list[dict[str, Any]] = []
    playlist_title: str | None = None

    if is_playlist_result and info.get("entries"):
        playlist_title = str(info.get("title") or "").strip() or None
        for raw in (info.get("entries") or [])[:50]:
            if not raw:
                continue
            eid = str(raw.get("id") or uuid.uuid4())
            entries.append({
                "id": eid,
                "url": raw.get("webpage_url") or raw.get("url") or target_url,
                "title": str(raw.get("title") or "Untitled"),
                "creator": str(raw.get("uploader") or raw.get("channel") or ""),
                "duration_sec": int(raw.get("duration") or 0),
                "thumbnail_url": _best_thumb(raw),
            })
        if not info.get("formats") and info.get("entries"):
            info = next((e for e in info["entries"] if e), info)
    elif is_yt and playlist_id:
        pl_url = f"https://www.youtube.com/playlist?list={playlist_id}" if not playlist_id.startswith("RD") else normalized
        playlist_title, entries = _extract_playlist_entries_flat(pl_url, is_youtube=True, limit=30)
        if entries:
            is_playlist_result = True

    formats = _curate_formats(info, has_ffmpeg=has_ffmpeg)

    subtitles: list[dict[str, Any]] = []
    for lang, sub_list in (info.get("subtitles") or {}).items():
        for sub in sub_list[:1]:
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
        "source_url": target_url,
        "title": str(info.get("title") or "Untitled Media"),
        "creator": str(info.get("uploader") or info.get("channel") or "Unknown"),
        "platform": str(info.get("extractor_key") or "WEB"),
        "duration_sec": int(info.get("duration") or 0),
        "thumbnail_url": _best_thumb(info),
        "description": str(info.get("description") or "")[:600],
        "is_playlist": is_playlist_result and bool(entries),
        "playlist_title": playlist_title,
        "entries": entries,
        "formats": formats,
        "subtitles": subtitles[:15],
    }


def search_sync(query: str, source: str, limit: int = 15) -> list[dict[str, Any]]:
    prefix = "scsearch" if source == "soundcloud" else "ytsearch"
    opts = _base_ydl_opts(is_youtube=(prefix == "ytsearch"))
    opts.update({"extract_flat": "in_playlist", "skip_download": True})
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(f"{prefix}{min(limit, 25)}:{query}", download=False)
    entries = (info or {}).get("entries") or []
    results = []
    for e in entries:
        if not e:
            continue
        vid = str(e.get("id") or "")
        url = e.get("url") or (f"https://www.youtube.com/watch?v={vid}" if vid else "")
        if not url:
            continue
        if prefix == "ytsearch" and not url.startswith("http"):
            url = f"https://www.youtube.com/watch?v={url}"
        results.append({
            "id": vid or str(uuid.uuid4()),
            "url": url,
            "title": str(e.get("title") or "Untitled"),
            "creator": str(e.get("uploader") or e.get("channel") or ""),
            "duration_sec": int(e.get("duration") or 0),
            "thumbnail_url": _best_thumb(e),
            "platform": "SC" if prefix == "scsearch" else "YT",
            "view_count": e.get("view_count"),
            "is_playlist": e.get("_type") == "playlist" or "playlist?list=" in url.lower(),
        })
    return results


def _safe_ascii_stem(text: str, max_len: int = 48) -> str:
    cleaned = re.sub(r"[^a-zA-Z0-9._-]+", "_", text).strip("._-")
    return (cleaned[:max_len] or "vybe_media")


def _build_format_selector(format_id: str, ext: str, extract_audio: bool) -> tuple[str, bool]:
    fid = (format_id or "").strip()
    if extract_audio or fid.startswith("bestaudio_mp3_"):
        return "bestaudio/best", True
    if not fid or fid == "best":
        return "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best", False
    # For explicit video format IDs (e.g. YouTube DASH 137/136/135), always merge best audio
    return f"{fid}+bestaudio[ext=m4a]/{fid}+bestaudio/{fid}/best", False


async def run_download_async(
    job_id: str,
    url: str,
    format_id: str,
    ext: str,
    extract_audio: bool,
    out_dir: Path,
    on_progress: Callable[[dict[str, Any]], None],
    audio_bitrate_kbps: int | None = None,
    is_cancelled: Callable[[], bool] | None = None,
) -> tuple[Path, str]:
    loop = asyncio.get_running_loop()
    target_dir = out_dir / job_id
    target_dir.mkdir(parents=True, exist_ok=True)
    is_yt = _is_youtube_url(url)
    normalized = _normalize_youtube_url(url) if is_yt else url
    video_id, _, _ = _parse_youtube_ids(normalized) if is_yt else (None, None, False)
    download_url = f"https://www.youtube.com/watch?v={video_id}" if (is_yt and video_id) else normalized

    # Determine bitrate from format_id if encoded (e.g., bestaudio_mp3_320)
    bitrate = audio_bitrate_kbps
    if not bitrate and format_id.startswith("bestaudio_mp3_"):
        tail = format_id.rsplit("_", 1)[-1]
        if tail.isdigit():
            bitrate = int(tail)
    bitrate = int(bitrate or 192)

    fmt_selector, is_audio = _build_format_selector(format_id, ext, extract_audio)
    has_ffmpeg = shutil.which("ffmpeg") is not None
    # Use a collision-free ASCII disk filename so HTTP artifact URLs never break on #, ?, %, emojis
    disk_stem = f"vybe_{job_id[:8]}"
    template = str(target_dir / f"{disk_stem}.%(ext)s")
    extracted_title: dict[str, str] = {"title": ""}

    def hook(d: dict[str, Any]) -> None:
        if is_cancelled and is_cancelled():
            raise RuntimeError("Cancelled by user.")
        if d.get("status") == "downloading":
            total = d.get("total_bytes") or d.get("total_bytes_estimate") or -1
            downloaded = d.get("downloaded_bytes") or 0
            pct = float(downloaded) / float(total) if total > 0 else 0.0
            on_progress({
                "status": "downloading",
                "downloaded_bytes": int(downloaded),
                "total_bytes": int(total),
                "speed_bps": int(d.get("speed") or 0),
                "progress": max(0.0, min(0.99, pct)),
            })

    client_attempts: list[list[str] | None] = (
        [None, ["mweb", "tv"], ["android", "ios"], ["web_safari", "tv"]]
        if is_yt
        else [None]
    )

    def _exec() -> tuple[Path, str]:
        last_err: Exception | None = None
        def _find_output() -> Path | None:
            candidates = [
                f for f in target_dir.iterdir()
                if f.is_file() and not f.name.endswith((".part", ".ytdl", ".temp")) and f.stat().st_size > 0
            ]
            if not candidates:
                return None
            target_ext = (ext or ("mp3" if is_audio else "mp4")).lower().lstrip(".")
            exact = [f for f in candidates if f.suffix.lower().lstrip(".") == target_ext]
            pool = exact if exact else candidates
            return max(pool, key=lambda p: p.stat().st_size)

        for clients in client_attempts:
            if is_cancelled and is_cancelled():
                raise RuntimeError("Cancelled by user.")
            for stale in list(target_dir.iterdir()):
                if stale.is_file():
                    stale.unlink(missing_ok=True)
            ydl_opts = _base_ydl_opts(player_clients=clients, is_youtube=is_yt)
            ydl_opts.update({
                "format": fmt_selector,
                "outtmpl": template,
                "noplaylist": True,
                "progress_hooks": [hook],
                "overwrites": True,
            })
            if is_audio and has_ffmpeg:
                ydl_opts["postprocessors"] = [
                    {
                        "key": "FFmpegExtractAudio",
                        "preferredcodec": (ext or "mp3").lower(),
                        "preferredquality": str(bitrate),
                    }
                ]
            elif not is_audio and has_ffmpeg:
                ydl_opts["merge_output_format"] = "mp4" if (ext or "mp4").lower() == "mp4" else ext.lower()

            try:
                with yt_dlp.YoutubeDL(ydl_opts) as ydl:
                    meta = ydl.extract_info(download_url, download=True)
                    if meta and meta.get("title"):
                        extracted_title["title"] = str(meta["title"])
                out_file = _find_output()
                if out_file:
                    return out_file, extracted_title["title"]
            except TypeError as exc:
                if "js_runtimes" in ydl_opts:
                    ydl_opts.pop("js_runtimes", None)
                    try:
                        with yt_dlp.YoutubeDL(ydl_opts) as ydl:
                            meta = ydl.extract_info(download_url, download=True)
                            if meta and meta.get("title"):
                                extracted_title["title"] = str(meta["title"])
                        out_file = _find_output()
                        if out_file:
                            return out_file, extracted_title["title"]
                    except Exception as inner:
                        last_err = inner
                else:
                    last_err = exc
            except Exception as exc:
                last_err = exc
                msg = str(exc).lower()
                if "cancelled by user" in msg:
                    raise
                if any(k in msg for k in ("private video", "video unavailable", "has been removed", "copyright")):
                    break
        raise RuntimeError(str(last_err) if last_err else "No output file produced by yt-dlp.")

    return await loop.run_in_executor(None, _exec)
