#!/usr/bin/env python3
"""Build a DirtyVivo profile JSON (schema 1) for the external profile feed/importer.

Example (existing tested vivo X200 Pro profile):
  python3 tools/profile_builder.py \
    --boot boot.img \
    --profile-id new --display-name "vivo X200 Pro" \
    --model V2413 --build PD2405F_EX_A_17.2.12.1.W30 \
    --panic-on-oops 0xffffffc08214a8b8 --vr-scan-delta 0xfffffffffff59540 \
    --assets-dir app/src/main/assets --tested --exploit-ready \
    --out profiles-v1.json

The generated manifest can be uploaded as a GitHub release asset named
`profiles-v1.json` next to the payload files (vivo_exp, hkdprobe, ksloader,
setmgr, roprotect, trig, kernelsu.ko, kernelsu_official.ko), or imported via
DirtyVivo -> menu -> Import profile (JSON).
"""

from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import lzma
import re
import shutil
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

REQUIRED_ASSETS = [
    "vivo_exp", "hkdprobe", "ksloader", "setmgr", "roprotect", "trig",
    "kernelsu.ko", "kernelsu_official.ko",
]


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def _u32(data: bytes, off: int) -> int:
    return struct.unpack_from("<I", data, off)[0]


def extract_kernel_from_boot(boot_path: Path, workdir: Path) -> bytes:
    with open(boot_path, "rb") as f:
        head = f.read(4096)
    if head[:8] != b"ANDROID!":
        raw = boot_path.read_bytes()
    else:
        kernel_size = _u32(head, 8)
        header_version = _u32(head, 40)
        page = 4096 if header_version >= 3 else (_u32(head, 36) or 2048)
        if page not in (2048, 4096, 8192, 16384):
            page = 2048
        with open(boot_path, "rb") as f:
            f.seek(page)
            raw = f.read(kernel_size)
    if raw[:2] == b"\x1f\x8b":
        return gzip.decompress(raw)
    if raw[:6] == b"\xfd7zXZ\x00":
        return lzma.decompress(raw)
    if raw[:4] in (b"\x02\x21\x4c\x18", b"\x04\x22\x4d\x18"):
        lz4 = shutil.which("lz4") or "/opt/homebrew/bin/lz4"
        if not Path(lz4).is_file():
            return raw
        tmp_in = workdir / "kernel.lz4"
        tmp_out = workdir / "kernel.img"
        tmp_in.write_bytes(raw)
        subprocess.run([lz4, "-d", "-f", str(tmp_in), str(tmp_out)],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)
        if tmp_out.is_file():
            return tmp_out.read_bytes()
    return raw


def kernel_release_from_boot(boot_path: Path) -> str:
    with tempfile.TemporaryDirectory() as td:
        kernel = extract_kernel_from_boot(boot_path, Path(td))
    m = re.search(rb"Linux version (\S+)", kernel)
    if not m:
        raise SystemExit("could not find Linux version banner in " + str(boot_path))
    return m.group(1).decode("ascii", "replace").strip()


def load_existing(path: Path) -> list[dict]:
    if not path or not path.is_file():
        return []
    root = json.loads(path.read_text(encoding="utf-8"))
    if root.get("schema") != 1 or not isinstance(root.get("profiles"), list):
        raise SystemExit("existing manifest is not schema 1: " + str(path))
    return root["profiles"]


def main() -> int:
    p = argparse.ArgumentParser(description="Build DirtyVivo profiles-v1.json")
    p.add_argument("--boot", type=Path, help="boot.img of the target firmware (kernel release is read from its banner)")
    p.add_argument("--kernel", help="exact uname -r (optional if --boot is given; must match boot otherwise)")
    p.add_argument("--profile-id", required=True)
    p.add_argument("--display-name", required=True)
    p.add_argument("--model", action="append", required=True, help="allowed Build.MODEL (repeatable)")
    p.add_argument("--build", action="append", required=True, help="allowed Build.DISPLAY prefix (repeatable)")
    p.add_argument("--backend", default="vivo_exp")
    p.add_argument("--panic-on-oops", default="0x0")
    p.add_argument("--vr-scan-delta", default="")
    p.add_argument("--note", default="")
    p.add_argument("--assets-dir", type=Path, help="directory with vivo_exp/hkdprobe/... payload files")
    p.add_argument("--tested", action="store_true")
    p.add_argument("--exploit-ready", action="store_true")
    p.add_argument("--out", type=Path, default=Path("profiles-v1.json"))
    p.add_argument("--merge", type=Path, help="existing profiles-v1.json to merge into")
    p.add_argument("--copy-payloads", type=Path, help="optional output directory to copy payload files next to the manifest")
    args = p.parse_args()

    if not args.boot and not args.kernel:
        raise SystemExit("provide --boot and/or --kernel")
    kernel = args.kernel
    if args.boot:
        from_boot = kernel_release_from_boot(args.boot)
        if kernel and kernel != from_boot:
            raise SystemExit(f"kernel mismatch: --kernel {kernel} != boot banner {from_boot}")
        kernel = from_boot
        print("boot kernel:", kernel)

    if not re.match(r"^[a-z0-9_-]{1,32}$", args.profile_id):
        raise SystemExit("invalid profile id (use [a-z0-9_-]{1,32})")

    payloads = {}
    if args.assets_dir:
        missing = []
        for asset in REQUIRED_ASSETS:
            f = args.assets_dir / asset
            if not f.is_file():
                missing.append(asset)
                continue
            payloads[asset] = sha256_file(f)
            print(f"payload {asset}: {payloads[asset]}")
        if missing:
            if args.exploit_ready:
                raise SystemExit("missing required assets: " + ", ".join(missing))
            print("note: missing assets (profile cannot be exploit-ready):", ", ".join(missing))
    elif args.exploit_ready:
        raise SystemExit("--exploit-ready requires --assets-dir with all required payloads")

    if args.exploit_ready and len(payloads) != len(REQUIRED_ASSETS):
        raise SystemExit("--exploit-ready requires all required payload hashes")

    profile = {
        "id": args.profile_id,
        "displayName": args.display_name,
        "backend": args.backend,
        "models": args.model,
        "builds": args.build,
        "kernel": kernel,
        "panicOnOops": args.panic_on_oops,
        "vrScanDeltaHex": args.vr_scan_delta,
        "tested": bool(args.tested),
        "exploitReady": bool(args.exploit_ready),
        "note": args.note,
    }
    if payloads:
        profile["payloads"] = payloads

    profiles = [x for x in load_existing(args.merge) if x.get("id") != args.profile_id]
    profiles.append(profile)
    manifest = {"schema": 1, "profiles": profiles}
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print("wrote", args.out, "with", len(profiles), "profile(s)")

    if args.copy_payloads:
        if not args.assets_dir:
            raise SystemExit("--copy-payloads requires --assets-dir")
        dest = args.copy_payloads / args.profile_id
        dest.mkdir(parents=True, exist_ok=True)
        for asset in payloads:
            shutil.copy2(args.assets_dir / asset, dest / asset)
        print("copied payloads to", dest)
    return 0


if __name__ == "__main__":
    sys.exit(main())
