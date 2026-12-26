#!/usr/bin/env python3
"""Fetch third-party binaries for DirtyVivo assets.

  app/src/main/assets/kernelsu.ko          - KernelSU-Next v3.4.2 LKM (android15-6.6 aarch64)
  app/src/main/assets/kernelsu_official.ko - KernelSU official v3.3.2 LKM (android15-6.6 aarch64)
Both have .modinfo vermagic patched to the running kernel; ksloader re-patches the release in memory
for the old firmware profile.
ksud is no longer bundled: DirtyVivo stages libksud.so from the selected SU
manager's own APK at runtime (like DirtyFrag/DFRoot). KernelSU-Next is GPL-2.0.
"""
import os, struct, sys, urllib.request

BASE = "https://github.com/KernelSU-Next/KernelSU-Next/releases/download/v3.4.2"
KO_URL = BASE + "/aarch64_android15-6.6_kernelsu.ko"
KSU_BASE = "https://github.com/tiann/KernelSU/releases/download/v3.3.2"
KSU_KO_URL = KSU_BASE + "/lkm-aarch64-android15-6.6_kernelsu.ko"
VERMAGIC = b"vermagic=6.6.127-android15-8-g9219fdbf541a-ab16467006-4k SMP preempt mod_unload modversions aarch64"

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "app", "src", "main", "assets")
os.makedirs(ASSETS, exist_ok=True)


def patch_vermagic(data: bytearray) -> bytearray:
    e_shoff = struct.unpack_from("<Q", data, 0x28)[0]
    e_shentsize = struct.unpack_from("<H", data, 0x3A)[0]
    e_shnum = struct.unpack_from("<H", data, 0x3C)[0]
    e_shstrndx = struct.unpack_from("<H", data, 0x3E)[0]
    shstr_base = e_shoff + e_shstrndx * e_shentsize
    shstr_off = struct.unpack_from("<Q", data, shstr_base + 0x18)[0]
    shstr_sz = struct.unpack_from("<Q", data, shstr_base + 0x20)[0]
    shstr = data[shstr_off:shstr_off + shstr_sz]

    def name_at(off):
        end = shstr.find(b"\0", off)
        return shstr[off:end].decode()

    for i in range(e_shnum):
        base = e_shoff + i * e_shentsize
        if name_at(struct.unpack_from("<I", data, base)[0]) == ".modinfo":
            break
    else:
        raise SystemExit("no .modinfo section")
    off = struct.unpack_from("<Q", data, base + 0x18)[0]
    sz = struct.unpack_from("<Q", data, base + 0x20)[0]
    mod = bytes(data[off:off + sz])
    entries = [e for e in mod.split(b"\0") if e]
    entries = [VERMAGIC if e.startswith(b"vermagic=") else e for e in entries]
    newmod = b"\0".join(entries) + b"\0"
    # append new .modinfo at end (8-byte aligned) and repoint the section header
    data.extend(b"\0" * ((-len(data)) % 8))
    newoff = len(data)
    data.extend(newmod)
    struct.pack_into("<Q", data, base + 0x18, newoff)
    struct.pack_into("<Q", data, base + 0x20, len(newmod))
    return data


def fetch_patched(url, name):
    path = os.path.join(ASSETS, name)
    print("downloading", url)
    data = bytearray(urllib.request.urlopen(url).read())
    data = patch_vermagic(data)
    open(path, "wb").write(data)
    print("wrote", path, len(data), "bytes (vermagic patched)")


def main():
    fetch_patched(KO_URL, "kernelsu.ko")
    fetch_patched(KSU_KO_URL, "kernelsu_official.ko")

    print("ksud is staged at runtime from the selected SU manager's libksud.so")
    print("note: app/src/main/assets/{vivo_exp,ksloader,hkdprobe,setmgr,trig,roprotect} are built by tools/build.sh")


if __name__ == "__main__":
    main()
