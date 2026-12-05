#!/bin/sh
# Compiles src/ (Phase 1, unchanged) + server/src/ into server/build and starts the API server.
# Usage: ./run-server.sh [port]      (default port 8080)
set -e
cd "$(dirname "$0")"

rm -rf server/build
mkdir -p server/build
javac --release 21 -d server/build src/*.java server/src/*.java

# Run from the repo root so the CSV files and web/ are found
exec java -cp server/build RideApiServer "${1:-8080}" . web
