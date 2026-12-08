#!/usr/bin/env bash
# Keep the build credentials in Google Secret Manager so any machine can build.
#
#   scripts/secrets.sh push   # pack the files below, upload them, destroy older versions
#   scripts/secrets.sh pull   # download the latest version and unpack it here
#   scripts/secrets.sh list   # show what the latest version holds
#
# Needs: gcloud signed in with an account that can read secrets in the project
# (gcloud auth login && gcloud config set project iching-2001a).
set -euo pipefail

PROJECT="${ICHING_GCP_PROJECT:-iching-2001a}"
SECRET="client-secrets"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

# Every file a release build of Android, iOS or the functions emulator reads.
FILES=(
  frontend/release.jks                           # Play upload key
  frontend/keystore.properties                   # its passwords and alias
  frontend/local.properties                      # API URLs, RevenueCat, AdMob (sdk.dir is dropped)
  frontend/androidApp/google-services.json       # Firebase Android
  frontend/iosApp/iosApp/GoogleService-Info.plist # Firebase iOS
  frontend/iosApp/Configuration/Secrets.xcconfig # iOS signing overrides
  backend/functions/.secret.local                # Gemini/RevenueCat for the emulator
)

die() { echo "secrets.sh: $*" >&2; exit 1; }
command -v gcloud >/dev/null || die "gcloud is not installed"

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

push() {
  mkdir -p "$tmp/stage"
  for f in "${FILES[@]}"; do
    [[ -f "$ROOT/$f" ]] || die "missing $f"
    mkdir -p "$tmp/stage/$(dirname "$f")"
    cp "$ROOT/$f" "$tmp/stage/$f"
  done
  # sdk.dir is a path on this Mac; pull writes the right one for the other machine.
  sed -i '' '/^sdk\.dir=/d' "$tmp/stage/frontend/local.properties"
  (cd "$tmp/stage" && COPYFILE_DISABLE=1 tar czf "$tmp/bundle.tgz" "${FILES[@]}")
  # Base64 keeps the binary keystore intact through Secret Manager.
  base64 -i "$tmp/bundle.tgz" -o "$tmp/bundle.b64"

  if ! gcloud secrets describe "$SECRET" --project "$PROJECT" >/dev/null 2>&1; then
    gcloud secrets create "$SECRET" --project "$PROJECT" \
      --replication-policy automatic --labels source=iching-client
  fi
  new="$(gcloud secrets versions add "$SECRET" --project "$PROJECT" \
    --data-file "$tmp/bundle.b64" --format 'value(name)')"
  new="${new##*/}"
  echo "uploaded version $new"

  # Only the newest version is kept: every enabled or disabled version is billed,
  # and the free tier is 6 versions per billing account.
  for v in $(gcloud secrets versions list "$SECRET" --project "$PROJECT" \
      --filter 'state!=DESTROYED' --format 'value(name)'); do
    v="${v##*/}"
    [[ "$v" == "$new" ]] && continue
    gcloud secrets versions destroy "$v" --secret "$SECRET" --project "$PROJECT" --quiet
  done
}

fetch() {
  gcloud secrets versions access latest --secret "$SECRET" --project "$PROJECT" \
    --out-file "$tmp/bundle.b64" >/dev/null
  base64 -d -i "$tmp/bundle.b64" -o "$tmp/bundle.tgz"
}

pull() {
  fetch
  mkdir -p "$tmp/out"
  tar xzf "$tmp/bundle.tgz" -C "$tmp/out"

  # Put this machine's sdk.dir back before comparing, so it doesn't count as a change.
  sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
  props="$tmp/out/frontend/local.properties"
  local_props="$ROOT/frontend/local.properties"
  if [[ -f "$local_props" ]] && grep -q '^sdk\.dir=' "$local_props"; then
    { grep '^sdk\.dir=' "$local_props"; cat "$props"; } > "$props.new" && mv "$props.new" "$props"
  elif [[ -d "$sdk" ]]; then
    { printf 'sdk.dir=%s\n' "$sdk"; cat "$props"; } > "$props.new" && mv "$props.new" "$props"
  else
    echo "note  Android SDK not found; Android Studio will add sdk.dir on first open"
  fi

  for f in "${FILES[@]}"; do
    [[ -f "$tmp/out/$f" ]] || { echo "skip  $f (not in the bundle)"; continue; }
    dest="$ROOT/$f"
    if [[ -f "$dest" ]] && ! cmp -s "$tmp/out/$f" "$dest"; then
      cp "$dest" "$dest.bak"
      echo "kept  $f.bak (local copy differed)"
    fi
    mkdir -p "$(dirname "$dest")"
    cp "$tmp/out/$f" "$dest"
    chmod 600 "$dest"
    echo "wrote $f"
  done
}

case "${1:-}" in
  push) push ;;
  pull) pull ;;
  list) fetch; tar tzvf "$tmp/bundle.tgz" ;;
  *) die "usage: $0 push|pull|list" ;;
esac
