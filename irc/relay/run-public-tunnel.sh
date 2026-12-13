#!/usr/bin/env bash
set -euo pipefail

if ! command -v cloudflared >/dev/null 2>&1; then
    echo "cloudflared not found" >&2
    exit 1
fi

if ! command -v python3 >/dev/null 2>&1; then
    echo "python3 not found" >&2
    exit 1
fi

if [[ -z "${IRC_KEY:-}" ]]; then
    echo "Set IRC_KEY to a private shared secret first" >&2
    exit 1
fi

RELAY_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PORT="${IRC_PORT:-8765}"

export IRC_HOST="127.0.0.1"
export IRC_PORT="$PORT"
export IRC_KEY

python3 "$RELAY_DIR/relay.py" &
RELAY_PID=$!

cleanup() {
    kill "$RELAY_PID" 2>/dev/null || true
    wait "$RELAY_PID" 2>/dev/null || true
}

trap cleanup EXIT INT TERM

cloudflared tunnel --url "http://127.0.0.1:${PORT}" --no-autoupdate
