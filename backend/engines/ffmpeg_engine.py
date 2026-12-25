import asyncio
import shutil
import subprocess
from pathlib import Path
from typing import Callable

SUPPORTED_AUDIO = ["mp3", "m4a", "aac", "wav", "flac", "opus", "ogg"]
SUPPORTED_VIDEO = ["mp4", "mkv", "webm", "mov", "avi"]


def is_available() -> bool:
    return shutil.which("ffmpeg") is not None


async def convert_media_async(
    input_path: Path,
    output_path: Path,
    output_format: str,
    audio_bitrate_kbps: int = 192,
    sample_rate_hz: int = 44100,
    resolution: str | None = None,
    on_progress: Callable[[float], None] | None = None,
) -> Path:
    if not is_available():
        raise RuntimeError("FFmpeg binary is not installed on the server.")

    ext = output_format.lower().strip(".")
    if ext not in SUPPORTED_AUDIO and ext not in SUPPORTED_VIDEO:
        raise ValueError(f"Unsupported output format: {ext}")

    # Safe argument-array subprocess invocation (never shell=True)
    cmd = ["ffmpeg", "-y", "-i", str(input_path)]
    if ext in SUPPORTED_AUDIO:
        cmd.extend(["-vn", "-b:a", f"{max(64, min(audio_bitrate_kbps, 320))}k", "-ar", str(sample_rate_hz)])
    else:
        if resolution in ("1080p", "720p", "480p"):
            height = resolution.replace("p", "")
            cmd.extend(["-vf", f"scale=-2:{height}"])
        cmd.extend(["-b:a", f"{max(64, min(audio_bitrate_kbps, 320))}k"])
    cmd.append(str(output_path))

    loop = asyncio.get_running_loop()

    def _run() -> Path:
        if on_progress:
            on_progress(0.1)
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=600)
        if proc.returncode != 0:
            raise RuntimeError(f"FFmpeg failed: {proc.stderr[-300:]}")
        if on_progress:
            on_progress(1.0)
        return output_path

    return await loop.run_in_executor(None, _run)
