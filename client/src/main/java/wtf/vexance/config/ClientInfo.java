package wtf.vexance.config;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

public final class ClientInfo {
    public static final String clientName = "Vexance";
    public static final String version = "1.0.0";

    public static final String type = "alpha";
    private static final String[] months = {"Января", "Февраля", "Марта", "Апреля", "Мая", "Июня",
        "Июля", "Августа", "Сентября", "Октября", "Ноября", "Декабря"};
    public static final String buildDate = buildDate();
    public static final List<String> buildFlavors = List.of("free", "recode", "beta", "release");

    public static final List<String> developers = List.of("silence");
    public static final String minecraftTarget = "1.21.11";

    private ClientInfo() {
    }

    public static String fullTitle() {
        return clientName + " " + version + " [" + type + "]";
    }

    public static String windowTitle() {
        return "Vexance " + version + type + "  •  " + buildDate;
    }

    public static boolean isFree() {
        return type.equalsIgnoreCase("free") || buildFlavors.contains("free");
    }

    private static String buildDate() {
        try (InputStream inputstream = ClientInfo.class.getResourceAsStream("/assets/vexance/buildstamp.txt")) {
            return new String(inputstream.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (Exception exception) {
            LocalDate date = LocalDate.now();
            return date.getDayOfMonth() + " " + months[date.getMonthValue() - 1] + " " + date.getYear();
        }
    }
}
