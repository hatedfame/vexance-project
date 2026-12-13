import json
import os
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HOST = os.environ.get("IRC_HOST", "0.0.0.0")
PORT = int(os.environ.get("IRC_PORT", "8765"))
RELAY_KEY = os.environ.get("IRC_KEY", "").strip()
MAX_ROOMS = int(os.environ.get("IRC_MAX_ROOMS", "10000"))
MAX_PER_ROOM = int(os.environ.get("IRC_MAX_PER_ROOM", "256"))
MAX_BODY_BYTES = 2048
TTL_DEFAULT = 9
TTL_MAX = 60

lock = threading.Lock()
rooms = {}


def clean_room(room, now):
    entries = rooms.get(room)
    if entries is None:
        return {}
    expired = [key for key, value in entries.items() if value["expires"] <= now]
    for key in expired:
        del entries[key]
    if not entries:
        rooms.pop(room, None)
        return {}
    return entries


def clean_all(now):
    for room in list(rooms.keys()):
        clean_room(room, now)


def valid_token(value, length=64):
    if not isinstance(value, str) or len(value) != length:
        return False
    try:
        int(value, 16)
    except ValueError:
        return False
    return True


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        pass

    def _send(self, status, payload):
        body = json.dumps(payload, separators=(",", ":")).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def _authorized(self):
        if not RELAY_KEY:
            return True
        return self.headers.get("X-Irc-Key", "") == RELAY_KEY

    def _body(self):
        length = int(self.headers.get("Content-Length", "0") or 0)
        if length <= 0 or length > MAX_BODY_BYTES:
            return None
        raw = self.rfile.read(length)
        try:
            return json.loads(raw.decode("utf-8"))
        except (ValueError, UnicodeDecodeError):
            return None

    def do_GET(self):
        if not self._authorized():
            self._send(401, {"ok": False})
            return

        now = time.time()

        if self.path == "/health":
            with lock:
                clean_all(now)
                room_count = len(rooms)
            self._send(200, {"ok": True, "rooms": room_count})
            return

        if self.path.startswith("/room/"):
            room = self.path[len("/room/"):]

            if not valid_token(room):
                self._send(400, {"ok": False})
                return

            with lock:
                entries = clean_room(room, now)
                names = sorted({entry["nameHash"] for entry in entries.values()})
            self._send(200, {"ok": True, "names": names, "count": len(names)})
            return

        self._send(404, {"ok": False})

    def do_POST(self):
        if not self._authorized():
            self._send(401, {"ok": False})
            return

        if self.path not in ("/announce", "/leave"):
            self._send(404, {"ok": False})
            return

        body = self._body()

        if not isinstance(body, dict):
            self._send(400, {"ok": False})
            return

        room = body.get("room")
        presence_id = body.get("presenceId")

        if not valid_token(room) or not isinstance(presence_id, str) \
                or not 1 <= len(presence_id) <= 128:
            self._send(400, {"ok": False})
            return

        now = time.time()

        if self.path == "/leave":
            with lock:
                entries = rooms.get(room, {})
                entries.pop(presence_id, None)
                if not entries:
                    rooms.pop(room, None)
                else:
                    rooms[room] = entries
            self._send(200, {"ok": True})
            return

        name_hash = body.get("nameHash")

        if not valid_token(name_hash):
            self._send(400, {"ok": False})
            return

        ttl = body.get("ttlSeconds", TTL_DEFAULT)
        try:
            ttl = max(3, min(TTL_MAX, int(ttl)))
        except (TypeError, ValueError):
            ttl = TTL_DEFAULT

        with lock:
            clean_all(now)
            if room not in rooms:
                if len(rooms) >= MAX_ROOMS:
                    self._send(429, {"ok": False})
                    return
                rooms[room] = {}
            entries = rooms[room]
            if presence_id not in entries and len(entries) >= MAX_PER_ROOM:
                self._send(429, {"ok": False})
                return
            entries[presence_id] = {"nameHash": name_hash, "expires": now + ttl}

        self._send(200, {"ok": True})


def sweeper():
    while True:
        time.sleep(5)
        with lock:
            clean_all(time.time())


def main():
    thread = threading.Thread(target=sweeper, daemon=True)
    thread.start()
    server = ThreadingHTTPServer((HOST, PORT), Handler)
    print(f"irc relay listening on {HOST}:{PORT}", flush=True)
    server.serve_forever()


if __name__ == "__main__":
    main()
