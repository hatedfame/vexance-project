const relayKey = (process.env.IRC_KEY || "").trim();
const adminCode = (process.env.ADMIN_CODE || "SqD").trim();
const ghToken = (process.env.GH_TOKEN || process.env.GITHUB_TOKEN || "").trim();
const ghRepo = (process.env.GH_REPO || "").trim();
const ghBranch = (process.env.GH_BRANCH || "main").trim();
const ghDataPath = (process.env.GH_DATA_PATH || "irc-data/rooms.json").trim();
const maxPerRoom = Number(process.env.IRC_MAX_PER_ROOM || 256);
const ttlDefault = 9;
const ttlMax = 60;

function send(response, status, payload) {
    response.statusCode = status;
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("Content-Type", "application/json; charset=utf-8");
    response.end(JSON.stringify(payload));
}

function sendHtml(response, status, html) {
    response.statusCode = status;
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("Content-Type", "text/html; charset=utf-8");
    response.end(html);
}

function authorized(request) {
    if (!relayKey) {
        return true;
    }

    return request.headers["x-irc-key"] === relayKey;
}

function adminAuthorized(request, body) {
    const code = body && typeof body.code === "string"
        ? body.code
        : (request.headers["x-admin-code"] || "");

    return code === adminCode;
}

function validToken(value, length) {
    return typeof value === "string" && value.length === length && /^[0-9a-f]+$/i.test(value);
}

function validPresenceId(value) {
    return typeof value === "string" && value.length >= 1 && value.length <= 128;
}

function validServer(value) {
    return typeof value === "string" && value.length > 0 && value.length <= 128;
}

function readBody(request) {
    if (request.body == null) {
        return null;
    }

    if (typeof request.body === "string") {
        try {
            return JSON.parse(request.body);
        } catch (error) {
            return null;
        }
    }

    return request.body;
}

function cleanEntries(entries, now) {
    const output = {};

    for (const [key, value] of Object.entries(entries || {})) {
        if (value && typeof value.nameHash === "string" && value.expires > now) {
            output[key] = {
                nameHash: value.nameHash,
                expires: value.expires,
                connectedAt: typeof value.connectedAt === "number" ? value.connectedAt : now,
                lastSeenAt: typeof value.lastSeenAt === "number" ? value.lastSeenAt : now,
                server: validServer(value.server) ? value.server : null,
                minecraftName: validServer(value.minecraftName) ? value.minecraftName : null,
                clientName: validServer(value.clientName) ? value.clientName : null
            };
        }
    }

    return output;
}

function normalizeRoom(value, now) {
    const source = value && typeof value === "object" ? value : {};
    const entries = cleanEntries(source.entries && typeof source.entries === "object" ? source.entries : source, now);
    const createdAt = typeof source.createdAt === "number" ? source.createdAt : now;
    const server = validServer(source.server) ? source.server : null;

    return { createdAt, server, entries };
}

function cleanRooms(rooms, now) {
    const output = {};

    for (const [room, value] of Object.entries(rooms || {})) {
        const normalized = normalizeRoom(value, now);

        if (Object.keys(normalized.entries).length > 0) {
            output[room] = normalized;
        }
    }

    return output;
}

function githubHeaders() {
    return {
        "Authorization": `Bearer ${ghToken}`,
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "Content-Type": "application/json",
        "User-Agent": "vexance-irc-relay"
    };
}

async function loadStore() {
    if (!ghToken || !ghRepo) {
        return { rooms: {}, sha: null, mode: "memory" };
    }

    const url = `https://api.github.com/repos/${ghRepo}/contents/${encodeURIComponent(ghDataPath).replace(/%2F/g, "/")}?ref=${encodeURIComponent(ghBranch)}`;
    const response = await fetch(url, { headers: githubHeaders() });

    if (response.status === 404) {
        return { rooms: {}, sha: null, mode: "github" };
    }

    if (!response.ok) {
        throw new Error(`github-load-${response.status}`);
    }

    const data = await response.json();
    const content = Buffer.from((data.content || "").replace(/\n/g, ""), "base64").toString("utf8");
    let rooms = {};

    try {
        rooms = JSON.parse(content || "{}");
    } catch (error) {
        rooms = {};
    }

    return { rooms: cleanRooms(rooms, Date.now()), sha: data.sha || null, mode: "github" };
}

async function saveStore(store) {
    if (store.mode !== "github") {
        return;
    }

    const url = `https://api.github.com/repos/${ghRepo}/contents/${encodeURIComponent(ghDataPath).replace(/%2F/g, "/")}`;
    const body = {
        message: "update irc presence",
        content: Buffer.from(JSON.stringify(store.rooms)).toString("base64"),
        branch: ghBranch
    };

    if (store.sha) {
        body.sha = store.sha;
    }

    const response = await fetch(url, {
        method: "PUT",
        headers: githubHeaders(),
        body: JSON.stringify(body)
    });

    if (!response.ok) {
        throw new Error(`github-save-${response.status}`);
    }
}

function iso(value) {
    return new Date(value).toISOString();
}

function buildAdminData(store) {
    const now = Date.now();
    const rooms = Object.entries(store.rooms || {}).map(([room, value]) => {
        const normalized = normalizeRoom(value, now);
        const players = Object.entries(normalized.entries)
            .map(([presenceId, entry]) => ({
                presenceId,
                nameHash: entry.nameHash,
                server: entry.server || normalized.server || "unknown",
                minecraftName: entry.minecraftName || null,
                clientName: entry.clientName || null,
                connectedAt: entry.connectedAt,
                connectedAtIso: iso(entry.connectedAt),
                lastSeenAt: entry.lastSeenAt,
                lastSeenAtIso: iso(entry.lastSeenAt),
                expiresAt: entry.expires,
                expiresAtIso: iso(entry.expires),
                ttlSeconds: Math.max(0, Math.ceil((entry.expires - now) / 1000))
            }))
            .sort((a, b) => a.connectedAt - b.connectedAt);

        return {
            room,
            server: normalized.server || players.find((player) => player.server !== "unknown")?.server || "unknown",
            createdAt: normalized.createdAt,
            createdAtIso: iso(normalized.createdAt),
            playerCount: players.length,
            players
        };
    }).sort((a, b) => b.createdAt - a.createdAt);

    return {
        ok: true,
        now,
        nowIso: iso(now),
        storage: store.mode,
        roomCount: rooms.length,
        playerCount: rooms.reduce((sum, room) => sum + room.playerCount, 0),
        rooms
    };
}

function adminPage() {
    return `<!doctype html>
<html lang="ru">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>vexance irc admin</title>
  <style>
    * { margin: 0; padding: 0; box-sizing: border-box; }
    body {
      min-height: 100vh;
      padding: 24px;
      background: #252525;
      font-family: monospace;
      color: #d4d4d4;
      font-size: 16px;
    }
    .top {
      display: flex;
      gap: 12px;
      align-items: center;
      margin-bottom: 20px;
      flex-wrap: wrap;
    }
    .title { color: #dcdcaa; font-size: 22px; margin-right: 8px; }
    .muted { color: #808080; }
    .bad { color: #f48771; }
    input {
      background: #1f1f1f;
      color: #d4d4d4;
      border: 1px solid #454545;
      padding: 8px 10px;
      font: inherit;
      min-width: 220px;
      outline: none;
    }
    input:focus { border-color: #6a6a6a; }
    button {
      background: transparent;
      color: #9cdcfe;
      border: 1px solid #454545;
      padding: 8px 10px;
      font: inherit;
      cursor: pointer;
    }
    button:hover { background: #ffffff08; }
    .json { font-size: 20px; }
    .json-header {
      display: inline-flex;
      align-items: center;
      gap: 9px;
      cursor: pointer;
      user-select: none;
      padding: 2px 0;
    }
    .arrow {
      width: 9px;
      height: 9px;
      border-right: 2px solid #999;
      border-bottom: 2px solid #999;
      transform: rotate(-45deg);
      transition: transform 150ms ease;
      margin-right: 3px;
      flex: 0 0 auto;
    }
    .json-header.open .arrow { transform: rotate(45deg); }
    .name { color: #dcdcaa; }
    .count { color: #808080; font-size: 16px; margin-left: 6px; }
    .content {
      margin-left: 22px;
      padding-left: 14px;
      border-left: 1px solid #454545;
      margin-top: 8px;
      margin-bottom: 8px;
    }
    .property {
      display: table;
      padding: 3px 8px;
      margin-left: -8px;
      border-radius: 3px;
      font-size: 18px;
      line-height: 1.8;
      cursor: default;
    }
    .property:hover { background: #ffffff08; }
    .key { color: #9cdcfe; }
    .value { color: #ce9178; }
    .value.string { color: #ce9178; }
    .value.number { color: #b5cea8; }
    .value.boolean { color: #569cd6; }
    .hidden { display: none !important; }
    .details {
      position: fixed;
      top: 24px;
      right: 24px;
      width: min(460px, calc(100vw - 48px));
      font-size: 15px;
      opacity: 0;
      visibility: hidden;
      transition: opacity 120ms ease;
      background: #252525;
      border-left: 1px solid #454545;
      padding-left: 14px;
    }
    .details.visible { opacity: 1; visibility: visible; }
    .details-title { color: #808080; margin-bottom: 8px; }
    .details-line { line-height: 1.8; white-space: pre-wrap; word-break: break-word; }
    .details-key { color: #9cdcfe; }
    .details-value { color: #ce9178; }
    .details-punctuation { color: #d4d4d4; }
    .section { margin-top: 10px; }
    @media (max-width: 900px) {
      .details { position: static; width: auto; margin-top: 24px; border-left: none; padding-left: 0; border-top: 1px solid #454545; padding-top: 14px; }
    }
  </style>
</head>
<body>
  <div class="top">
    <div class="title">vexance_irc_admin</div>
    <input id="code" type="password" placeholder="code" autocomplete="off">
    <button id="login">login</button>
    <button id="refresh" class="hidden">refresh</button>
    <span id="status" class="muted">enter code</span>
  </div>

  <div id="app" class="json hidden"></div>

  <div class="details" id="details">
    <div class="details-title">details</div>
    <div class="details-line"><span class="details-key">key</span><span class="details-punctuation">: </span><span class="details-value" id="detailKey"></span></div>
    <div class="details-line"><span class="details-key">value</span><span class="details-punctuation">: </span><span class="details-value" id="detailValue"></span></div>
    <div class="details-line"><span class="details-key">type</span><span class="details-punctuation">: </span><span class="details-value" id="detailType"></span></div>
    <div class="details-line"><span class="details-key">description</span><span class="details-punctuation">: </span><span class="details-value" id="detailDescription"></span></div>
  </div>

  <script>
    let adminCode = '';

    function esc(value) {
      return String(value)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;');
    }

    function fmtTime(iso) {
      if (!iso) return '-';
      const date = new Date(iso);
      if (Number.isNaN(date.getTime())) return iso;
      return date.toLocaleString();
    }

    function setStatus(text, bad) {
      const status = document.getElementById('status');
      status.textContent = text;
      status.className = bad ? 'bad' : 'muted';
    }

    function showDetails(data) {
      document.getElementById('detailKey').textContent = data.key;
      document.getElementById('detailValue').textContent = data.value;
      document.getElementById('detailType').textContent = data.type;
      document.getElementById('detailDescription').textContent = data.description;
      document.getElementById('details').classList.add('visible');
    }

    function hideDetails() {
      document.getElementById('details').classList.remove('visible');
    }

    function prop(key, value, type, description, displayValue) {
      const shown = displayValue === undefined ? String(value) : String(displayValue);
      return '<div class="property" data-key="' + esc(key) + '" data-value="' + esc(value) + '" data-type="' + esc(type) + '" data-description="' + esc(description) + '" onmouseenter="showDetails(this.dataset)" onmouseleave="hideDetails()">' +
        '<span class="key">' + esc(key) + '</span><span>: </span><span class="value ' + esc(type) + '">' + esc(shown) + '</span>' +
      '</div>';
    }

    function block(name, countText, inner, open) {
      const id = 'b_' + Math.random().toString(36).slice(2);
      return '<div class="section">' +
        '<div class="json-header ' + (open ? 'open' : '') + '" data-target="' + id + '">' +
          '<span class="arrow"></span>' +
          '<span class="name">' + esc(name) + '</span>' +
          (countText ? '<span class="count">' + esc(countText) + '</span>' : '') +
        '</div>' +
        '<div id="' + id + '" class="' + (open ? '' : 'hidden') + '"><div class="content">' + inner + '</div></div>' +
      '</div>';
    }

    function toggleBlock(header) {
      header.classList.toggle('open');
      document.getElementById(header.dataset.target).classList.toggle('hidden');
      hideDetails();
    }

    document.getElementById('app').addEventListener('click', (event) => {
      const header = event.target.closest('.json-header');
      if (header) {
        toggleBlock(header);
      }
    });

    function render(data) {
      const root = [];
      root.push(prop('storage', data.storage || '-', 'string', 'где relay хранит presence'));
      root.push(prop('now', data.nowIso || '-', 'string', 'время ответа сервера', fmtTime(data.nowIso)));
      root.push(prop('room_count', data.roomCount || 0, 'number', 'сколько активных комнат'));
      root.push(prop('player_count', data.playerCount || 0, 'number', 'сколько активных игроков'));

      let roomsInner = '';
      if (!data.rooms || data.rooms.length === 0) {
        roomsInner = prop('empty', 'no active rooms', 'string', 'активных комнат сейчас нет');
      } else {
        data.rooms.forEach((room, index) => {
          let roomInner = '';
          roomInner += prop('server_ip', room.server || 'unknown', 'string', 'сервер/IP, на котором создана комната (видно только админке)');
          roomInner += prop('room_hash', room.room, 'string', 'id комнаты = sha256(server), используется клиентами для матчинга');
          roomInner += prop('created_at', room.createdAtIso, 'string', 'когда комната появилась', fmtTime(room.createdAtIso));
          roomInner += prop('player_count', room.playerCount, 'number', 'сколько игроков сейчас в комнате');

          let playersInner = '';
          if (!room.players || room.players.length === 0) {
            playersInner = prop('empty', 'no players', 'string', 'в комнате нет активных игроков');
          } else {
            room.players.forEach((player, pIndex) => {
              let playerInner = '';
              playerInner += prop('server_ip', player.server || room.server || 'unknown', 'string', 'сервер/IP, на котором этот игрок онлайн');
              playerInner += prop('minecraft_name', player.minecraftName || 'unknown', 'string', 'ник игрока в Minecraft');
              playerInner += prop('client_name', player.clientName || 'unknown', 'string', 'ник пользователя в Vexance');
              playerInner += prop('name_hash', player.nameHash, 'string', 'хеш ника для метки, дополнительно хранится');
              playerInner += prop('presence_id', player.presenceId, 'string', 'случайный id сессии клиента');
              playerInner += prop('connected_at', player.connectedAtIso, 'string', 'когда игрок первый раз объявился в этой комнате', fmtTime(player.connectedAtIso));
              playerInner += prop('last_seen_at', player.lastSeenAtIso, 'string', 'последний announce от игрока', fmtTime(player.lastSeenAtIso));
              playerInner += prop('expires_at', player.expiresAtIso, 'string', 'когда presence истечет без нового announce', fmtTime(player.expiresAtIso));
              playerInner += prop('ttl_seconds', player.ttlSeconds, 'number', 'сколько секунд осталось до истечения');
              playersInner += block('player_' + (pIndex + 1), player.server || room.server || 'unknown', playerInner, true);
            });
          }

          roomInner += block('players', String(room.playerCount) + ' online', playersInner, true);
          roomsInner += block('room_' + (index + 1), room.server || 'unknown', roomInner, true);
        });
      }

      root.push(block('rooms', String(data.roomCount || 0) + ' active', roomsInner, true));
      document.getElementById('app').innerHTML = block('irc', 'admin', root.join(''), true);
    }

    async function load() {
      if (!adminCode) {
        setStatus('enter code', true);
        return;
      }

      setStatus('loading...', false);

      try {
        const response = await fetch('/admin/data', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ code: adminCode })
        });

        if (response.status === 401) {
          document.getElementById('app').classList.add('hidden');
          document.getElementById('refresh').classList.add('hidden');
          setStatus('wrong code', true);
          return;
        }

        const data = await response.json();
        if (!data.ok) {
          setStatus('error', true);
          return;
        }

        document.getElementById('app').classList.remove('hidden');
        document.getElementById('refresh').classList.remove('hidden');
        setStatus('ok', false);
        render(data);
      } catch (error) {
        setStatus('network error', true);
      }
    }

    document.getElementById('login').addEventListener('click', () => {
      adminCode = document.getElementById('code').value.trim();
      load();
    });

    document.getElementById('code').addEventListener('keydown', (event) => {
      if (event.key === 'Enter') {
        adminCode = document.getElementById('code').value.trim();
        load();
      }
    });

    document.getElementById('refresh').addEventListener('click', load);
    setInterval(() => {
      if (adminCode && !document.getElementById('app').classList.contains('hidden')) {
        load();
      }
    }, 5000);
  </script>
</body>
</html>`;
}

module.exports = async function handler(request, response) {
    const url = new URL(request.url, `https://${request.headers.host || "localhost"}`);
    const rawPathname = url.pathname.replace(/\/+$/, "") || "/";
    const operation = url.searchParams.get("op") || rawPathname;

    if (request.method === "GET" && (operation === "/admin" || operation === "admin")) {
        sendHtml(response, 200, adminPage());
        return;
    }

    if ((request.method === "POST" || request.method === "GET") && (operation === "/admin/data" || operation === "admin/data")) {
        const body = readBody(request);

        if (!adminAuthorized(request, body)) {
            send(response, 401, { ok: false });
            return;
        }

        try {
            const store = await loadStore();
            send(response, 200, buildAdminData(store));
        } catch (error) {
            send(response, 500, { ok: false });
        }

        return;
    }

    if (!authorized(request)) {
        send(response, 401, { ok: false });
        return;
    }

    if (request.method === "GET" && (operation === "/" || operation === "/health" || operation === "health" || operation === "")) {
        send(response, 200, { ok: true, storage: ghToken && ghRepo ? "github" : "memory" });
        return;
    }

    try {
        const store = await loadStore();
        const now = Date.now();
        store.rooms = cleanRooms(store.rooms, now);

        if (request.method === "GET" && (
            rawPathname.startsWith("/room/") || operation === "room" || url.searchParams.has("room")
        )) {
            const room = rawPathname.startsWith("/room/")
                ? decodeURIComponent(rawPathname.slice("/room/".length))
                : url.searchParams.get("room") || "";

            if (!validToken(room, 64)) {
                send(response, 400, { ok: false });
                return;
            }

            const normalized = normalizeRoom(store.rooms[room] || {}, now);
            const names = [...new Set(Object.values(normalized.entries).map((entry) => entry.nameHash))].sort();
            send(response, 200, { ok: true, names, count: names.length });
            return;
        }

        if (request.method === "POST" && (
            operation === "/announce" || operation === "announce"
            || operation === "/leave" || operation === "leave"
        )) {
            const body = readBody(request);

            if (!body || typeof body !== "object") {
                send(response, 400, { ok: false });
                return;
            }

            const room = body.room;
            const presenceId = body.presenceId;

            if (!validToken(room, 64) || !validPresenceId(presenceId)) {
                send(response, 400, { ok: false });
                return;
            }

            const normalized = normalizeRoom(store.rooms[room] || {}, now);
            const entries = normalized.entries;

            if (operation === "/leave" || operation === "leave") {
                delete entries[presenceId];

                if (Object.keys(entries).length === 0) {
                    delete store.rooms[room];
                } else {
                    store.rooms[room] = { createdAt: normalized.createdAt, server: normalized.server, entries };
                }

                await saveStore(store);
                send(response, 200, { ok: true });
                return;
            }

            const nameHash = body.nameHash;

            if (!validToken(nameHash, 64)) {
                send(response, 400, { ok: false });
                return;
            }

            if (!entries[presenceId] && Object.keys(entries).length >= maxPerRoom) {
                send(response, 429, { ok: false });
                return;
            }

            let ttl = Number(body.ttlSeconds || ttlDefault);
            if (!Number.isFinite(ttl)) {
                ttl = ttlDefault;
            }
            ttl = Math.max(3, Math.min(ttlMax, Math.trunc(ttl)));

            const previous = entries[presenceId];
            const server = validServer(body.server) ? body.server.trim() : (previous?.server || normalized.server || null);
            const minecraftName = validServer(body.minecraftName)
                ? body.minecraftName.trim() : (previous?.minecraftName || null);
            const clientName = validServer(body.clientName)
                ? body.clientName.trim() : (previous?.clientName || null);
            entries[presenceId] = {
                nameHash,
                expires: now + ttl * 1000,
                connectedAt: previous && typeof previous.connectedAt === "number" ? previous.connectedAt : now,
                lastSeenAt: now,
                server,
                minecraftName,
                clientName
            };
            store.rooms[room] = {
                createdAt: normalized.createdAt,
                server: server || normalized.server || null,
                entries
            };
            await saveStore(store);
            send(response, 200, { ok: true });
            return;
        }

        send(response, 404, { ok: false });
    } catch (error) {
        send(response, 500, { ok: false });
    }
}
