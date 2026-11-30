#!/usr/bin/env bash
# Cross-compiles Stockfish for Android with the NDK and puts the executables into
# app/src/main/jniLibs/<abi>/libstockfish.so (with the NNUE network embedded).
set -euo pipefail

SF_TAG="${SF_TAG:-sf_19}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/app/src/main/jniLibs"
NDK="${ANDROID_NDK_LATEST_HOME:-${ANDROID_NDK_HOME:-}}"
if [ -z "$NDK" ] || [ ! -d "$NDK" ]; then
  echo "::error::Android NDK not found (ANDROID_NDK_LATEST_HOME)"; exit 1
fi
echo "Using NDK: $NDK"
export PATH="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin:$PATH"

WORK="$(mktemp -d)"
git clone --depth 1 --branch "$SF_TAG" https://github.com/official-stockfish/Stockfish.git "$WORK/sf"
cd "$WORK/sf/src"

build() {
  local abi="$1" arch="$2"
  echo "=== Building Stockfish $SF_TAG for $abi (ARCH=$arch) ==="
  make clean >/dev/null
  make -j"$(nproc)" build ARCH="$arch" COMP=ndk EXTRALDFLAGS="-Wl,-z,max-page-size=16384"
  llvm-strip stockfish
  mkdir -p "$OUT/$abi"
  cp stockfish "$OUT/$abi/libstockfish.so"
  ls -la "$OUT/$abi/libstockfish.so"
}

build arm64-v8a armv8
build armeabi-v7a armv7-neon || echo "::warning::Stockfish build for armeabi-v7a failed; 32-bit devices will not get the engine"
build x86_64 x86-64-sse41-popcnt || echo "::warning::Stockfish build for x86_64 failed"

mkdir -p "$ROOT/app/src/main/assets/licenses"
cp ../Copying.txt "$ROOT/app/src/main/assets/licenses/COPYING.txt"
echo "Stockfish built."
