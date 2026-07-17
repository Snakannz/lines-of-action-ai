#!/usr/bin/env bash
set -euo pipefail

rm -rf build
mkdir -p build/classes
javac -d build/classes src/*.java benchmark/*.java
java -cp build/classes OpeningBenchmark "${1:-4900}"
