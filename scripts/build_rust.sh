#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUST_DIR="$ROOT_DIR/rust_core"
OUT_DIR="$ROOT_DIR/app/src/main/jniLibs"

SDK_ROOT="${ANDROID_HOME:-/opt/android-sdk}"
NDK_DIR="${ANDROID_NDK_HOME:-}"
if [ -z "$NDK_DIR" ]; then
  NDK_DIR="$(ls -d "$SDK_ROOT/ndk/"* 2>/dev/null | sort -V | tail -n 1 || true)"
fi

if [ -z "$NDK_DIR" ] || [ ! -d "$NDK_DIR" ]; then
  echo "ERROR: Android NDK not found under $SDK_ROOT/ndk/" >&2
  exit 1
fi

TOOLCHAIN="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin"
API_LEVEL="26"

mkdir -p "$OUT_DIR/arm64-v8a" "$OUT_DIR/armeabi-v7a" "$OUT_DIR/x86_64"

build_target() {
  local rust_target="$1"
  local abi="$2"
  local linker="$3"
  local ar="$TOOLCHAIN/llvm-ar"
  local env_target
  env_target="$(echo "$rust_target" | tr '[:lower:]-' '[:upper:]_')"

  echo "==> Building Rust core for $abi ($rust_target)"
  export "CARGO_TARGET_${env_target}_LINKER=$TOOLCHAIN/$linker"
  export "CARGO_TARGET_${env_target}_AR=$ar"
  export "CARGO_TARGET_${env_target}_RUSTFLAGS=-C link-arg=-Wl,-z,max-page-size=16384"

  cargo build --manifest-path "$RUST_DIR/Cargo.toml" --release --target "$rust_target"
  cp "$RUST_DIR/target/$rust_target/release/libhorizon_core.so" "$OUT_DIR/$abi/libhorizon_core.so"
}

build_target "aarch64-linux-android" "arm64-v8a" "aarch64-linux-android${API_LEVEL}-clang"
build_target "armv7-linux-androideabi" "armeabi-v7a" "armv7a-linux-androideabi${API_LEVEL}-clang"
build_target "x86_64-linux-android" "x86_64" "x86_64-linux-android${API_LEVEL}-clang"

echo "==> Built native Rust libraries:"
ls -lh "$OUT_DIR"/*/libhorizon_core.so
