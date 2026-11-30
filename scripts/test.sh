#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
sh scripts/build.sh
java -Xmx512m -Djava.awt.headless=true -cp build/classes jselh.ProjectTests "$@"
