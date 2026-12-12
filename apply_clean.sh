#!/usr/bin/env bash
set -e
rm -rf app/src
cp -R WaveSync_HiFi79_Clean/* .
echo "Cleanly replaced app/src and Gradle configs."
