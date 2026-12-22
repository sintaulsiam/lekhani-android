#!/usr/bin/env bash
set -euo pipefail

echo "Running Lekhani release latency gate..."
cargo test --release --lib bench_normal_typing_release -- --ignored --nocapture
cargo test --release --lib bench_gibberish_per_keystroke -- --ignored --nocapture
echo "Latency gate finished."
