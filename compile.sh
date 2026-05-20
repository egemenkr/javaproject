#!/usr/bin/env bash
# Compiles all Java sources into the out/ directory.
set -e
cd "$(dirname "$0")"
mkdir -p out
javac -d out src/common/*.java src/server/*.java src/client/*.java
echo
echo "Compilation OK. Class files written to out/"
