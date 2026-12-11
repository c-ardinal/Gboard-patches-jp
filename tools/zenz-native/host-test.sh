#!/usr/bin/env bash
# Builds the zenz scorer for the host and checks that the bundled model still picks the expected
# conversion in context (extensions/extension/native/zenz/test). Run after tools/zenz-native/build.sh,
# which fetches the pinned llama.cpp checkout and the model this test reuses.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
llama_dir="$root/build/zenz-native/llama.cpp"
model="$root/patches/src/main/resources/zenz-assets/zenz-v3.2-xsmall-q5_k_m.gguf"
for required in "$llama_dir/CMakeLists.txt" "$model"; do
  if [[ ! -f "$required" ]]; then
    echo "Missing $required: run tools/zenz-native/build.sh first" >&2
    exit 1
  fi
done

build_dir="$root/build/zenz-native/host"
cmake -S "$root/extensions/extension/native/zenz" -B "$build_dir" \
  -DCMAKE_BUILD_TYPE=Release \
  -DZENZ_BUILD_TESTS=ON \
  -DLLAMA_CPP_DIR="$llama_dir"
cmake --build "$build_dir" --parallel --target zenz_regression_test
"$build_dir/zenz_regression_test" "$model"
