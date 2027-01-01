#!/usr/bin/env bash
set -euo pipefail

REPO_URL="https://github.com/findingankush/nexus-camera.git"

if ! command -v git >/dev/null 2>&1; then
  echo "Git is not installed. Install it with: sudo apt install git"
  exit 1
fi

if [ ! -d .git ]; then
  git init
fi

git add .
if ! git diff --cached --quiet; then
  git commit -m "Build Nexus Camera app"
else
  echo "No new changes to commit."
fi

git branch -M main
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$REPO_URL"
else
  git remote add origin "$REPO_URL"
fi

git push -u origin main
echo "Push complete. Open GitHub Actions to download the APK artifact."
