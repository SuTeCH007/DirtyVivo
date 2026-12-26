#!/usr/bin/env python3
"""Fetch third-party binaries for DirtyVivo assets.

  app/src/main/assets/kernelsu.ko  - KernelSU-Next v3.4.2 LKM (android15-6.6 aarch64),
                                     with .modinfo vermagic patched to the running kernel.
  app/src/main/assets/ksud         - lib/arm64-v8a/libksud.so from KernelSU Next manager APK.

Both are GPL-2.0 from https://github.com/KernelSU-Next/KernelSU-Next (v3.4.2).
"""
import os, struct, sys, urllib.request, zipfile

BASE = "https://github.com/KernelSU-Next/KernelSU-Next/releases/download/v3.4.2"
KO_URL = BASE + "/aarch64_android15-6.6_kernelsu.ko"
APK_URL = BASE + "/KernelSU_Next_v3.4.2_33355-release.apk"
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


def main():
    ko_path = os.path.join(ASSETS, "kernelsu.ko")
    apk_path = os.path.join(ASSETS, "ksud")
    print("downloading", KO_URL)
    ko = bytearray(urllib.request.urlopen(KO_URL).read())
    ko = patch_vermagic(ko)
    open(ko_path, "wb").write(ko)
    print("wrote", ko_path, len(ko), "bytes (vermagic patched)")

    print("downloading", APK_URL)
    tmp = os.path.join(HERE, ".manager.apk")
    urllib.request.urlretrieve(APK_URL, tmp)
    with zipfile.ZipFile(tmp) as z:
        data = z.read("lib/arm64-v8a/libksud.so")
    os.remove(tmp)
    open(apk_path, "wb").write(data)
    os.chmod(apk_path, 0o755)
    print("wrote", apk_path, len(data), "bytes")
    print("note: app/src/main/assets/{vivo_exp,ksloader,hkdprobe,setmgr,trig} are built by tools/build.sh")


if __name__ == "__main__":
    main()
