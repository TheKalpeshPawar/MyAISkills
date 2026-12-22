"""Draws the app icon in the formats of Linux, Windows and macOS from app-icon.svg. Needs rsvg-convert."""
import struct
import subprocess
from pathlib import Path

FOLDER = Path(__file__).resolve().parent
LINUX = FOLDER.parent / "src/commonMain/composeResources/drawable/app_icon.png"
WINDOWS_SIZES = [16, 24, 32, 48, 64, 128, 256]
MAC_TYPES = {b"ic07": 128, b"ic08": 256, b"ic09": 512, b"ic10": 1024}


def png(size: int) -> bytes:
    command = ["rsvg-convert", "-w", str(size), "-h", str(size), str(FOLDER / "app-icon.svg")]
    return subprocess.run(command, check=True, capture_output=True).stdout


def ico() -> bytes:
    images = [png(size) for size in WINDOWS_SIZES]
    header = struct.pack("<HHH", 0, 1, len(images))
    offset = len(header) + 16 * len(images)
    for size, image in zip(WINDOWS_SIZES, images):
        header += struct.pack("<BBBBHHII", size % 256, size % 256, 0, 0, 1, 32, len(image), offset)
        offset += len(image)
    return header + b"".join(images)


def icns() -> bytes:
    images = [(name, png(size)) for name, size in MAC_TYPES.items()]
    entries = b"".join(name + struct.pack(">I", len(image) + 8) + image for name, image in images)
    return b"icns" + struct.pack(">I", len(entries) + 8) + entries


LINUX.write_bytes(png(512))
(FOLDER / "app-icon.ico").write_bytes(ico())
(FOLDER / "app-icon.icns").write_bytes(icns())
