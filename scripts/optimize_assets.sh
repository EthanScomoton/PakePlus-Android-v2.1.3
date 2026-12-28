#!/usr/bin/env bash
# Optional text-only preview. Never edit the app or touch other bundled assets.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd -P)"
assets="$root/app/src/main/assets"
test -d "$assets" || { echo 'Missing app assets' >&2; exit 1; }
mkdir -p "$root/app/build"
preview="$(mktemp -d "$root/app/build/text-preview.XXXXXX")"
trap 'rm -rf "$preview"' EXIT
for file in index.html styles.css main.js custom.js; do
    src="$assets/$file"
    dest="$preview/$file"
    if [[ -L "$src" ]]; then echo "Refusing linked asset $file" >&2; exit 1; fi
    [[ -f "$src" ]] || continue
    case "$file" in
        *.js) if command -v terser >/dev/null; then
                  terser "$src" -c -m -o "$dest"
              elif command -v uglifyjs >/dev/null; then
                  uglifyjs "$src" -c -m -o "$dest"
              else cp "$src" "$dest"; fi ;;
        *.css) if command -v cleancss >/dev/null; then
                   cleancss -o "$dest" "$src"
               else cp "$src" "$dest"; fi ;;
        *.html) if command -v html-minifier-terser >/dev/null; then
                    html-minifier-terser --remove-comments -o "$dest" "$src"
                else cp "$src" "$dest"; fi ;;
    esac
    if [[ -s "$src" && ! -s "$dest" ]]; then echo "No output for $file" >&2; exit 1; fi
done
trap - EXIT
echo "$preview"
