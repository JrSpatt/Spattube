import os
import tempfile
from pathlib import Path

from yt_dlp.postprocessor.ffmpeg import FFmpegPostProcessor
from yt_dlp.utils import PostProcessingError


class SpattubeAudioTargetPP(FFmpegPostProcessor):
    """Apply an explicitly selected audio bitrate when extraction kept the source stream."""

    def __init__(self, downloader=None, rate=None):
        super().__init__(downloader)
        self.rate = int(rate)
        if self.rate not in (64, 128, 192):
            raise PostProcessingError("Unsupported audio bitrate")

    def run(self, info):
        source = Path(info["filepath"])
        codec = {".mp3": "libmp3lame", ".m4a": "aac", ".opus": "libopus"}.get(source.suffix.lower())
        if not codec:
            raise PostProcessingError("Unexpected output container")
        stream = next((s for s in self.get_metadata_object(str(source)).get("streams", ())
                       if s.get("codec_type") == "audio"), {})
        try:
            rate = int(stream.get("bit_rate") or 0)
        except (TypeError, ValueError):
            rate = 0
        if abs(rate - self.rate * 1000) <= self.rate * 40:
            return [], info
        fd, name = tempfile.mkstemp(dir=source.parent, suffix=source.suffix)
        os.close(fd)
        try:
            self.run_ffmpeg(str(source), name, ["-map", "0", "-map_metadata", "0", "-c", "copy",
                                                "-c:a", codec, "-b:a", f"{self.rate}k"])
            os.replace(name, source)
        finally:
            Path(name).unlink(missing_ok=True)
        return [], info
