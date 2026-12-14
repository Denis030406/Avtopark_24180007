#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p bin
javac --release 17 -encoding UTF-8 -d bin src/FleetApp.java
printf '%s\n' 'Build successful. Run: sh start.sh'
