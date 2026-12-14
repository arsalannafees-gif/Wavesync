#!/usr/bin/env bash
set -e
echo "Cleaning stale source directories..."
rm -rf ../app/src/main/java/com/aistudio/wavesync/qrmzkx/*
rm -rf ../app/src/main/java/com/example/*
cp -r app ../
cp -r gradle ../
cp -r build.gradle.kts settings.gradle.kts gradle.properties ../
echo "Clean installation complete!"
