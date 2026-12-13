package wtf.vexance.config;

public final class ProtectionInfo {
    private ProtectionInfo() {
    }
   // думал сделать клиент платным но решил опенсурс
   // если будешь ставить на проту - поменяй тут все что надо
   // by t.me/hatedfame | made with love
    public static String getNick() {
        return readEnv("VEXANCE_NICK", "silence");
    }

    public static String getUsername() {
        return readEnv("VEXANCE_USERNAME", getNick());
    }

    public static String getSubscription() {
        return readEnv("VEXANCE_SUB", "2 Декабря 2026");
    }

    public static String getUuid() {
        return readEnv("VEXANCE_UUID", "0000");
    }

    public static boolean hasActiveSub() {
        String sub = getSubscription();
        return !sub.equalsIgnoreCase("free") && !sub.isBlank();
    }

    private static String readEnv(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
