#!/usr/bin/env bash
set -euo pipefail

command -v git >/dev/null 2>&1 || {
  echo "ERROR: Git is required. Install Git and run this script again." >&2
  exit 1
}

clone_and_pin() {
  local url="$1" dir="$2" commit="$3"

  if [[ -e "$dir" ]] && ! git -C "$dir" rev-parse --git-dir >/dev/null 2>&1; then
    # ZIP exports may preserve empty gitlink directories without the .git metadata.
    if [[ -d "$dir" ]] && [[ -z "$(find "$dir" -mindepth 1 -maxdepth 1 -print -quit)" ]]; then
      rmdir "$dir"
    else
      echo "ERROR: '$dir' already exists but is not an empty directory or Git repository. Rename it and rerun this script." >&2
      return 1
    fi
  fi

  if [[ -e "$dir" ]]; then
    local current_url
    current_url="$(git -C "$dir" remote get-url origin)"
    if [[ "$current_url" != "$url" ]]; then
      echo "ERROR: '$dir' has unexpected origin '$current_url' (expected '$url')." >&2
      return 1
    fi
  else
    echo "Cloning $dir ..."
    git clone --no-checkout "$url" "$dir"
  fi

  echo "Pinning $dir to $commit ..."
  git -C "$dir" fetch origin "$commit"
  git -C "$dir" checkout --detach "$commit"
}

clone_and_pin https://github.com/AmakerGame/SharedModulesF.git SharedModules 4307bd0c20928bd4c0820c7a45fbfb73ee92a248
clone_and_pin https://github.com/AmakerGame/MediaServiceCoreF.git MediaServiceCore 8532d6844d2d85dd2fc356676ca17e6dc5e06ead
clone_and_pin https://github.com/AmakerGame/youtubeapiandroid.git youtubeapiandroid b204549323c6eeeafac3a08d63de635966318d61

echo "Dependencies are ready. Open this folder in Android Studio and sync Gradle."
