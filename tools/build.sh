#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
NDK="${ANDROID_NDK_HOME:-$HOME/Library/Android/sdk/ndk/28.2.13676358}"
case "$(uname)" in
  Darwin) HOST=darwin-x86_64 ;;
  *) HOST=linux-x86_64 ;;
esac
CC="$NDK/toolchains/llvm/prebuilt/$HOST/bin/aarch64-linux-android30-clang"
OUT="../app/src/main/assets"
mkdir -p "$OUT"

build() {
  local src="$1" dst="$2"
  echo "CC $dst"
  "$CC" -O2 -static -s -o "$OUT/$dst" "$src"
  chmod 755 "$OUT/$dst"
}

build exploit/vivo_exp.c vivo_exp
build ksloader/loader.c ksloader
build hkdprobe/hkdprobe.c hkdprobe
build setmgr/setmgr.c setmgr
build trig/trig.c trig
build roprotect/roprotect.c roprotect

# X300 Pro (V2514, PD2502F_EX_A_17.1.18.2.W20, kernel 6.12.58) experimental port
build_x300() {
  local src="$1" dst="$2"
  echo "CC $dst"
  "$CC" -O2 -static -s -DX300_BUILD -o "$OUT/$dst" "$src"
  chmod 755 "$OUT/$dst"
}
build_x300 exploit/vivo_exp.c vivo_exp_x300
build_x300 ksloader/loader.c ksloader_x300
build_x300 hkdprobe/hkdprobe.c hkdprobe_x300

# X500 Pro Max (V2610, PD2602F_EX_A_17.0.13.21.W20, kernel 6.18.21) experimental port
build_x500() {
  local src="$1" dst="$2"
  echo "CC $dst"
  "$CC" -O2 -static -s -DX500_BUILD -o "$OUT/$dst" "$src"
  chmod 755 "$OUT/$dst"
}
build_x500 exploit/vivo_exp.c vivo_exp_x500
build_x500 ksloader/loader.c ksloader_x500
build_x500 hkdprobe/hkdprobe.c hkdprobe_x500

echo "done -> $OUT"
