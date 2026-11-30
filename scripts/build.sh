#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/classes
find src tests/java -name '*.java' -print | LC_ALL=C sort > build/sources.txt
javac --release 17 -encoding UTF-8 -d build/classes @build/sources.txt
