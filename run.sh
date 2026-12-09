#!/bin/sh
# Compile and run HostelOps (Linux / macOS).
#   ./run.sh            website + Swing warden console
#   ./run.sh web        website only
#   ./run.sh swing      Swing console only
#   ./run.sh --demo     run without MySQL (in-memory data)
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -d out $(find src -name "*.java") || exit 1
java -cp "out:lib/*" com.hostelops.Main "$@"
