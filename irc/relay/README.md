# Vexance Irc relay

Minimal anonymous presence rendezvous. One relay can serve many game servers.

Run:

```bash
python3 relay.py
```

Defaults: `IRC_HOST=0.0.0.0`, `IRC_PORT=8765`. Set `IRC_KEY` to require clients
to send `X-Irc-Key`. Put `https://relay.example` in the in-game `Irc` module's
`Relay` field. Clients can read `X-Irc-Key` material from `VEXANCE_IRC_KEY` or
`-Dvexance.irc.key=...`.

Use TLS in front of the relay for internet deployments. No chat, no nametag text,
no plaintext player name, no server address, no client address or session content
is stored. `room`, `nameHash`, and `presenceId` are client-generated opaque
values. `nameHash = SHA-256(room + ":" + lower(playerName))`. `room =
SHA-256("vexance-irc-room:" + lower(serverKey))`. Entries expire; `/leave`
removes them.

Protocol:

```http
POST /announce  {"room": hex64, "presenceId": token, "nameHash": hex64, "ttlSeconds": 9}
POST /leave     {"room": hex64, "presenceId": token}
GET  /room/{room}
GET  /health
```

Response for `/room/{room}`:

```json
{"ok": true, "names": ["hex64"], "count": 1}
```

Privacy notes: a relay operator can correlate opaque ids and timing, run a
dictionary attack against guessed player names, or show stale entries until TTL.
Anonymize disables announcing. Disable `Marks` only hides rendering. Disable
`Irc` stops discovery and sends `/leave`.
