#!/usr/bin/env bash
set -euo pipefail

CACHE_DIR="${ADDONS_CACHE_DIR:-.addons-cache}"
mkdir -p "$CACHE_DIR"

REPOS=(
  "https://github.com/digitilius/jmix-notify.git"
  "https://github.com/digitilius/jmix-sse.git"
  "https://github.com/digitilius/digitilius-llm-connection.git"
)

for url in "${REPOS[@]}"; do
  name="$(basename "$url" .git)"
  target="$CACHE_DIR/$name"
  if [ -d "$target/.git" ]; then
    echo "==> Updating $name..."
    git -C "$target" pull --ff-only
  else
    echo "==> Cloning $name..."
    git clone --depth 1 "$url" "$target"
  fi
  echo "==> Publishing $name to mavenLocal..."
  (cd "$target" && ./gradlew publishToMavenLocal -x test)
done

echo "==> All three Digitilius add-ons are installed in mavenLocal()."
