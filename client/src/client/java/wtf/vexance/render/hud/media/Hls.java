package wtf.vexance.render.hud.media;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class Hls {
    record Playlist(byte[] init, List<String> segments) {
    }

    record Plan(int[] samples, byte[] mdat) {
    }

    private static volatile HttpClient client;

    private Hls() {
    }

    static boolean hasDrm(String playlist) {
        for (String line : playlist.split("\n")) {
            String trimmed = line.trim();

            if (trimmed.startsWith("#EXT-X-KEY") && !trimmed.contains("METHOD=NONE")) {
                return true;
            }
        }

        return false;
    }

    static Playlist load(String url) throws IOException, InterruptedException {
        String text = textOf(url);
        byte[] init = null;
        List<String> segments = new ArrayList<>();

        for (String line : text.split("\n")) {
            String trimmed = line.trim();

            if (trimmed.startsWith("#EXT-X-MAP")) {
                init = bytesOf(valueOf("URI", trimmed));
            } else if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                segments.add(trimmed);
            }
        }

        if (init == null || segments.isEmpty()) {
            throw new IOException("плейлист пуст");
        }

        return new Playlist(init, segments);
    }

    static byte[] segmentOf(String url) throws IOException, InterruptedException {
        return bytesOf(url);
    }

    static byte[] audioSpecificConfig(byte[] init) throws IOException {
        byte[] stsd = walk(init, new String[]{"moov", "trak", "mdia", "minf", "stbl", "stsd"});

        if (stsd == null) {
            throw new IOException("нет stsd в init");
        }

        byte[] mp4a = mp4aEntry(stsd);
        byte[] esds = contentBox(beyond(mp4a, 28), "esds");

        if (esds == null) {
            throw new IOException("нет esds в mp4a");
        }

        byte[] es = descriptor(beyond(esds, 4), 0x03);
        byte[] config = descriptor(es == null ? null : es, 0x04);
        byte[] asc = descriptor(config == null ? null : config, 0x05);

        if (asc == null || asc.length < 2) {
            throw new IOException("нет конфигурации aac");
        }

        return asc;
    }

    static Plan plan(byte[] segment) {
        byte[] moof = contentBox(segment, "moof");
        byte[] mdat = contentBox(segment, "mdat");

        if (moof == null || mdat == null) {
            return null;
        }

        byte[] traf = contentBox(moof, "traf");

        if (traf == null) {
            return null;
        }

        int[] sizes = null;
        int defaultSize = 0;

        for (Box box : boxes(traf)) {
            byte[] body = payload(traf, box);

            if (box.type().equals("tfhd")) {
                int flags = flags(body);
                int pos = 8;
                if ((flags & 0x1) != 0) pos += 8;
                if ((flags & 0x2) != 0) pos += 4;
                if ((flags & 0x8) != 0) pos += 4;
                if ((flags & 0x20) != 0) defaultSize = readInt(body, pos);
            } else if (box.type().equals("trun")) {
                int count = readInt(body, 4);
                int flags = flags(body);
                int pos = 8;
                if ((flags & 0x1) != 0) pos += 4;
                if ((flags & 0x4) != 0) pos += 4;

                if ((flags & 0x200) != 0) {
                    sizes = new int[Math.min(count, (body.length - pos) / 4)];

                    for (int i = 0; i < sizes.length; i++) {
                        sizes[i] = readInt(body, pos + i * 4);
                    }

                    break;
                }
            }
        }

        if (sizes == null && defaultSize > 0) {
            int count = 0;

            for (Box box : boxes(traf)) {
                if (box.type().equals("trun")) {
                    count += readInt(payload(traf, box), 4);
                }
            }

            sizes = new int[Math.min(count, mdat.length / defaultSize)];
            java.util.Arrays.fill(sizes, defaultSize);
        }

        return sizes == null ? null : new Plan(sizes, mdat);
    }

    private record Box(String type, int from, int head, int size) {
    }

    private static List<Box> boxes(byte[] data) {
        List<Box> out = new ArrayList<>();
        int off = 0;

        while (off + 8 <= data.length) {
            int size = readInt(data, off);
            String type = new String(data, off + 4, 4, StandardCharsets.US_ASCII);
            int head = 8;

            if (size == 1) {
                size = (int) (((long) readInt(data, off + 8) << 32)
                    | Integer.toUnsignedLong(readInt(data, off + 12)));
                head = 16;
            }

            if (size < head || off + size > data.length) {
                break;
            }

            out.add(new Box(type, off, head, size));
            off += size;
        }

        return out;
    }

    private static byte[] payload(byte[] data, Box box) {
        return java.util.Arrays.copyOfRange(data, box.from() + box.head(),
            box.from() + box.size());
    }

    private static byte[] contentBox(byte[] data, String type) {
        for (Box box : boxes(data)) {
            if (box.type().equals(type)) {
                return payload(data, box);
            }
        }

        return null;
    }

    private static byte[] walk(byte[] data, String[] path) {
        byte[] current = data;

        for (String name : path) {
            current = contentBox(current, name);

            if (current == null) {
                return null;
            }
        }

        return current;
    }

    private static byte[] beyond(byte[] data, int offset) {
        return offset >= data.length ? new byte[0]
            : java.util.Arrays.copyOfRange(data, offset, data.length);
    }

    private static byte[] mp4aEntry(byte[] stsd) throws IOException {
        int size = readInt(stsd, 8);
        String type = new String(stsd, 12, 4, StandardCharsets.US_ASCII);

        if (!type.equals("mp4a")) {
            throw new IOException("нет mp4a в stsd");
        }

        return java.util.Arrays.copyOfRange(stsd, 16, Math.min(8 + size, stsd.length));
    }

    private static int flags(byte[] data) {
        return readInt(data, 0) & 0xFFFFFF;
    }

    private static int readInt(byte[] data, int off) {
        return data.length < off + 4 ? 0
            : ((data[off] & 255) << 24) | ((data[off + 1] & 255) << 16)
                | ((data[off + 2] & 255) << 8) | (data[off + 3] & 255);
    }

    private static int descriptorLength(byte[] data, int from, int[] value) {
        int len = 0;
        int i = from;

        while (i < data.length && (data[i] & 128) != 0) {
            len = (len << 7) | (data[i] & 127);
            i++;
        }

        len = (len << 7) | data[i];
        i++;
        value[0] = len;
        return i;
    }

    private static byte[] descriptor(byte[] data, int tag) {
        int i = 0;

        while (i < data.length) {
            if (data[i] == tag) {
                int[] value = new int[1];
                int at = descriptorLength(data, i + 1, value);
                return java.util.Arrays.copyOfRange(data, at, at + value[0]);
            }

            i++;
        }

        return null;
    }

    private static String valueOf(String key, String line) {
        String mark = key + "=\"";
        int at = line.indexOf(mark);

        if (at < 0) {
            return "";
        }

        return line.substring(at + mark.length(), line.indexOf('"', at + mark.length()));
    }

    private static String textOf(String url) throws IOException, InterruptedException {
        HttpResponse<java.io.InputStream> response = send(url);

        try (java.io.InputStream body = response.body()) {
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("плейлист недоступен: " + response.statusCode());
            }

            return new String(body.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static byte[] bytesOf(String url) throws IOException, InterruptedException {
        HttpResponse<byte[]> response = httpClient()
            .send(requestOf(url), HttpResponse.BodyHandlers.ofByteArray());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("сегмент недоступен: " + response.statusCode());
        }

        return response.body();
    }

    private static HttpResponse<java.io.InputStream> send(String url)
        throws IOException, InterruptedException {
        return httpClient().send(requestOf(url),
            HttpResponse.BodyHandlers.ofInputStream());
    }

    private static HttpRequest requestOf(String url) {
        return HttpRequest.newBuilder(URI.create(url)).GET()
            .header("User-Agent", "Vexance/1.0").build();
    }

    private static HttpClient httpClient() {
        HttpClient existing = client;

        if (existing != null) {
            return existing;
        }

        synchronized (Hls.class) {
            if (client == null) {
                client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL).build();
            }

            return client;
        }
    }
}
