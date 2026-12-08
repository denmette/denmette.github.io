#!/bin/sh
# UC-007 step 4 and A2: every image the site shows is in the build, in every
# width, and every image address of the Hugo site still answers; otherwise the
# publication stops.
#
# Usage: sh scripts/verify-image-output.sh
#
# Environment:
#   OUTPUT_DIR  Optional. The built site. Defaults to target/roq.
set -eu

repo_root="$(CDPATH='' cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$repo_root"

out="${OUTPUT_DIR:-target/roq}"
legacy="src/main/resources/legacy-images.tsv"

if [ ! -f "$out/index.html" ]; then
  echo "$out/ is missing; generate the site first (./mvnw package quarkus:run -Dquarkus.roq.generator.batch=true)" >&2
  exit 1
fi

failures=0
fail() {
  echo "$1" >&2
  failures=$((failures + 1))
}

# Every post in the build has its cover, and every width its srcset names (UC-002 BR-008).
posts=0
for page in "$out"/posts/*/index.html; do
  [ -f "$page" ] || continue
  bundle="$(dirname -- "$page")"
  posts=$((posts + 1))
  [ -f "$bundle/cover.webp" ] || fail "missing cover: $bundle/cover.webp"
  for address in $(grep -o 'srcset="[^"]*"' "$page" | sed 's/^srcset="//; s/"$//' | tr ',' '\n' | awk '{ print $1 }' | sort -u); do
    case "$address" in
      /*) [ -f "${out}${address}" ] || fail "missing width: ${address} (named in $page)" ;;
    esac
  done
done
if [ "$posts" -eq 0 ]; then
  fail "no post pages in $out/posts/"
fi

# Every image address of the Hugo site (_hu_) still answers, so a link or a
# search result that points at one keeps working (UC-002 BR-009).
legacy_count=0
if [ -f "$legacy" ]; then
  while IFS="$(printf '\t')" read -r address width; do
    case "$address" in
      ''|'#'*) continue ;;
    esac
    legacy_count=$((legacy_count + 1))
    [ -f "${out}${address}" ] || fail "missing Hugo image address: ${address} (${width}px)"
  done < "$legacy"
fi

# A page always has an image for social cards.
for page in "$out"/index.html "$out"/posts/index.html "$out"/tags/index.html; do
  if grep -Eq '(og|twitter):image" content=""' "$page"; then
    fail "empty social image in $page"
  fi
done

if [ "$failures" -gt 0 ]; then
  echo "image output verification failed: ${failures} problem(s)" >&2
  exit 1
fi
echo "image output verification passed: ${posts} posts, ${legacy_count} Hugo image addresses"
