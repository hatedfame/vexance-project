package wtf.vexance.render.hud;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import wtf.vexance.render.image.ImagePipeline;

public final class NotificationItems {
    private static final String[][] itemDefinitions = {
        {"Сфера Афины", "athena"},
        {"Сфера Титана", "titan"},
        {"Сфера Хаоса", "chaos"},
        {"Сфера Сатира", "satir"},
        {"Сфера Бестии", "bestia"},
        {"Сфера Ареса", "ares"},
        {"Сфера Гидры", "gidra"},
        {"Сфера Икара", "ikar"},
        {"Сфера Эрида", "erida"},
        {"Талисман Крушителя", "crusher"},
        {"Талисман Карателя", "punisher"},
        {"Талисман Раздора", "discord"},
        {"Талисман Тирана", "tyrant"},
        {"Талисман Ярости", "echidna"},
        {"Талисман Вихря", "edge"},
        {"Талисман Мрака", "harmony"},
        {"Талисман Демона", "triton"}
    };

    private static final int textureSize = 128;
    private static final int sampleSize = 96;
    private static final int binCount = 4096;
    private static final int minimumAlpha = 128;
    private static final float minimumSaturation = 0.30F;
    private static final float fallbackSaturation = 0.15F;
    private static final int minimumChannelMaximum = 64;
    private static final float minimumHueDifference = 30.0F;
    private static final int brightChannelMaximum = 170;

    private static final Map<String, Entry> entriesByName = new LinkedHashMap<>();
    private static boolean initialized;

    private NotificationItems() {
    }

    public record Entry(String itemName, GpuTextureView texture, int gradientFirst, int gradientSecond) {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }

        initialized = true;

        for (String[] definition : itemDefinitions) {
            Entry entry = loadEntry(definition[0], definition[1]);

            if (entry != null) {
                entriesByName.put(entry.itemName(), entry);
            }
        }
    }

    public static Entry find(String itemName) {
        if (!initialized || itemName == null || itemName.isEmpty()) {
            return null;
        }

        Entry exact = entriesByName.get(itemName);

        if (exact != null) {
            return exact;
        }

        for (Entry entry : entriesByName.values()) {
            String knownName = entry.itemName();

            if (itemName.length() > knownName.length()
                && itemName.startsWith(knownName)
                && (itemName.charAt(knownName.length()) == ' '
                    || itemName.charAt(knownName.length()) == '+')) {
                return entry;
            }
        }

        return null;
    }

    private static Entry loadEntry(String itemName, String fileStem) {
        Identifier textureId = Identifier.of("vexance", "textures/notifications/" + fileStem + ".png");

        try (InputStream inputStream = MinecraftClient.getInstance().getResourceManager()
                .getResource(textureId).orElseThrow().getInputStream()) {
            NativeImage source = NativeImage.read(inputStream);
            int[] gradient = dominantGradient(source);
            NativeImage scaled = downscaled(source, textureSize);
            GpuTextureView texture = ImagePipeline.upload(scaled, "notifications-" + fileStem, 1);

            if (texture == null || gradient == null) {
                return null;
            }

            return new Entry(itemName, texture, gradient[0], gradient[1]);
        } catch (Exception exception) {
            return null;
        }
    }

    private static int[] dominantGradient(NativeImage image) {
        int longestSide = Math.max(image.getWidth(), image.getHeight());
        int step = Math.max(1, longestSide / sampleSize);
        int[] counts = new int[binCount];
        int[] redSums = new int[binCount];
        int[] greenSums = new int[binCount];
        int[] blueSums = new int[binCount];

        for (int y = 0; y < image.getHeight(); y += step) {
            for (int x = 0; x < image.getWidth(); x += step) {
                int color = image.getColorArgb(x, y);

                if ((color >>> 24) < minimumAlpha) {
                    continue;
                }

                int red = color >> 16 & 0xFF;
                int green = color >> 8 & 0xFF;
                int blue = color & 0xFF;
                int binIndex = (red >> 4) << 8 | (green >> 4) << 4 | blue >> 4;
                counts[binIndex]++;
                redSums[binIndex] += red;
                greenSums[binIndex] += green;
                blueSums[binIndex] += blue;
            }
        }

        int[] averagedColors = new int[binCount];
        float[] scores = new float[binCount];
        float[] hues = new float[binCount];
        int bestIndex = -1;
        float bestScore = -1.0F;
        int secondIndex = -1;
        float secondScore = -1.0F;
        int fallbackIndex = -1;
        int fallbackCount = -1;

        for (int binIndex = 0; binIndex < binCount; binIndex++) {
            int count = counts[binIndex];

            if (count == 0) {
                continue;
            }

            int red = Math.round(redSums[binIndex] / (float) count);
            int green = Math.round(greenSums[binIndex] / (float) count);
            int blue = Math.round(blueSums[binIndex] / (float) count);
            int color = 0xFF000000 | red << 16 | green << 8 | blue;
            int channelMaximum = Math.max(red, Math.max(green, blue));
            int channelMinimum = Math.min(red, Math.min(green, blue));
            float saturation = channelMaximum == 0 ? 0.0F
                : (channelMaximum - channelMinimum) / (float) channelMaximum;

            averagedColors[binIndex] = color;
            hues[binIndex] = hueDegrees(red, green, blue);

            if (saturation >= fallbackSaturation && count > fallbackCount) {
                fallbackIndex = binIndex;
                fallbackCount = count;
            }

            if (saturation < minimumSaturation || channelMaximum < minimumChannelMaximum) {
                continue;
            }

            float score = count * saturation;
            scores[binIndex] = score;

            if (score > bestScore) {
                secondIndex = bestIndex;
                secondScore = bestScore;
                bestIndex = binIndex;
                bestScore = score;
            } else if (score > secondScore) {
                secondIndex = binIndex;
                secondScore = score;
            }
        }

        if (bestIndex < 0) {
            if (fallbackIndex < 0) {
                return null;
            }

            int fallbackColor = brightenedColor(averagedColors[fallbackIndex]);
            return new int[]{fallbackColor, fallbackColor};
        }

        int diverseIndex = -1;
        float diverseScore = -1.0F;

        for (int binIndex = 0; binIndex < binCount; binIndex++) {
            if (binIndex == bestIndex || scores[binIndex] <= 0.0F) {
                continue;
            }

            if (hueDifference(hues[binIndex], hues[bestIndex]) < minimumHueDifference) {
                continue;
            }

            if (scores[binIndex] > diverseScore) {
                diverseIndex = binIndex;
                diverseScore = scores[binIndex];
            }
        }

        int secondChosenIndex = diverseIndex >= 0 ? diverseIndex
            : (secondIndex >= 0 ? secondIndex : bestIndex);

        return new int[]{
            brightenedColor(averagedColors[bestIndex]),
            brightenedColor(averagedColors[secondChosenIndex])
        };
    }

    private static NativeImage downscaled(NativeImage image, int targetSize) {
        int longestSide = Math.max(image.getWidth(), image.getHeight());

        if (longestSide <= targetSize) {
            return image;
        }

        float scaleFactor = targetSize / (float) longestSide;
        int targetWidth = Math.max(1, Math.round(image.getWidth() * scaleFactor));
        int targetHeight = Math.max(1, Math.round(image.getHeight() * scaleFactor));
        NativeImage result = new NativeImage(targetWidth, targetHeight, false);

        for (int targetY = 0; targetY < targetHeight; targetY++) {
            int sourceYStart = targetY * image.getHeight() / targetHeight;
            int sourceYEnd = Math.max(sourceYStart + 1,
                (targetY + 1) * image.getHeight() / targetHeight);

            for (int targetX = 0; targetX < targetWidth; targetX++) {
                int sourceXStart = targetX * image.getWidth() / targetWidth;
                int sourceXEnd = Math.max(sourceXStart + 1,
                    (targetX + 1) * image.getWidth() / targetWidth);
                int alphaSum = 0;
                int redSum = 0;
                int greenSum = 0;
                int blueSum = 0;
                int sampleCount = 0;

                for (int sourceY = sourceYStart; sourceY < sourceYEnd; sourceY++) {
                    for (int sourceX = sourceXStart; sourceX < sourceXEnd; sourceX++) {
                        int color = image.getColorArgb(sourceX, sourceY);
                        alphaSum += color >>> 24 & 0xFF;
                        redSum += color >> 16 & 0xFF;
                        greenSum += color >> 8 & 0xFF;
                        blueSum += color & 0xFF;
                        sampleCount++;
                    }
                }

                result.setColorArgb(targetX, targetY,
                    (alphaSum / sampleCount) << 24
                        | (redSum / sampleCount) << 16
                        | (greenSum / sampleCount) << 8
                        | blueSum / sampleCount);
            }
        }

        image.close();
        return result;
    }

    private static float hueDegrees(int red, int green, int blue) {
        int channelMaximum = Math.max(red, Math.max(green, blue));
        int channelMinimum = Math.min(red, Math.min(green, blue));
        int delta = channelMaximum - channelMinimum;

        if (delta == 0) {
            return 0.0F;
        }

        float hue;

        if (channelMaximum == red) {
            hue = (green - blue) / (float) delta;
        } else if (channelMaximum == green) {
            hue = (blue - red) / (float) delta + 2.0F;
        } else {
            hue = (red - green) / (float) delta + 4.0F;
        }

        hue *= 60.0F;
        return hue < 0.0F ? hue + 360.0F : hue;
    }

    private static float hueDifference(float first, float second) {
        float difference = Math.abs(first - second) % 360.0F;
        return Math.min(difference, 360.0F - difference);
    }

    private static int brightenedColor(int color) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        int channelMaximum = Math.max(red, Math.max(green, blue));

        if (channelMaximum == 0 || channelMaximum >= brightChannelMaximum) {
            return 0xFF000000 | color & 0xFFFFFF;
        }

        float factor = brightChannelMaximum / (float) channelMaximum;
        int brightRed = Math.min(255, Math.round(red * factor));
        int brightGreen = Math.min(255, Math.round(green * factor));
        int brightBlue = Math.min(255, Math.round(blue * factor));
        return 0xFF000000 | brightRed << 16 | brightGreen << 8 | brightBlue;
    }
}
