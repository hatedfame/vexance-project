package wtf.vexance.render.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.TntEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class TntTimer {
    private static final float maxFuse = 80.0F;
    private static final double range = 72.0;
    private static final int hot = 0xFFFF5C5C;
    private static final int warm = 0xFFFFA34F;

    private static MsdfFont font;

    private TntTimer() {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudConfig.tntTimerEnabled || client.world == null || client.player == null
            || !HudScreens.visible(client.currentScreen)) {
            return;
        }

        if (font == null) {
            font = Msdf.font("unbounded");
        }

        if (font == null || !font.isLoaded()) {
            return;
        }

        List<Entry> entries = collect(client);

        if (entries.isEmpty()) {
            return;
        }

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix, entries));
    }

    private static List<Entry> collect(MinecraftClient client) {
        List<Entry> result = new ArrayList<>();

        if (client.player == null || client.world == null) {
            return result;
        }

        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        Quaternionf cameraRotation = new Quaternionf(camera.getRotation()).conjugate();
        Matrix4f view = new Matrix4f()
            .rotation(cameraRotation)
            .translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
        float fovRad = (float) Math.toRadians(client.options.getFov().getValue());
        float aspect = client.getWindow().getFramebufferWidth()
            / (float) Math.max(client.getWindow().getFramebufferHeight(), 1);
        Matrix4f projection = new Matrix4f().perspective(fovRad, aspect, 0.05F, 640.0F)
            .mul(view);
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();
        long now = System.nanoTime();

        for (TntEntity tnt : client.world.getEntitiesByClass(TntEntity.class,
            client.player.getBoundingBox().expand(range), entity -> true)) {
            int fuse = tnt.getFuse();

            if (fuse <= 0 || fuse > 200) {
                continue;
            }

            Vec3d pos = tnt.getLerpedPos(1.0F).add(0.0, tnt.getHeight() + 0.38, 0.0);
            Vector4f projected = new Vector4f((float) pos.x, (float) pos.y, (float) pos.z, 1.0F)
                .mul(projection);

            if (projected.w <= 0.001F) {
                continue;
            }

            float screenX = (projected.x / projected.w * 0.5F + 0.5F) * width;
            float screenY = (1.0F - (projected.y / projected.w * 0.5F + 0.5F)) * height;

            if (screenX < -100.0F || screenX > width + 100.0F
                || screenY < -60.0F || screenY > height + 60.0F) {
                continue;
            }

            result.add(new Entry(screenX, screenY, fuse, now));
        }

        result.sort((left, right) -> Float.compare(left.y, right.y));
        return result;
    }

    private static void draw(Matrix4f matrix, List<Entry> entries) {
        float unit = HudSkin.scale();
        float timeSize = 8.4F * unit;
        float tagSize = 6.2F * unit;
        float pad = 5.5F * unit;
        float gap = 4.0F * unit;
        float panelH = 18.0F * unit;
        float barH = 2.2F * unit;
        boolean system = HudSkin.system();
        float tagChipH = 11.0F * unit;
        float tagGap = 3.0F * unit;
        float head = system ? tagChipH + tagGap : 0.0F;
        long now = System.nanoTime();

        for (Entry entry : entries) {
            float seconds = Math.max(0.0F, entry.fuse / 20.0F);
            String time = String.format(Locale.ROOT, "%.1f", seconds) + " с";
            String tag = "TNT";
            float timeWidth = Ui.width(font, time, timeSize);
            float tagWidth = Ui.width(font, tag, tagSize);
            float contentW = system ? pad * 2.0F + timeWidth : pad * 2.0F + tagWidth + gap + timeWidth;
            float panelW = Math.max(contentW, system ? pad * 2.0F + tagWidth : contentW);
            float x = clamp(entry.x - panelW / 2.0F, 5.0F * unit,
                RenderUtil.scaledWidth() - panelW - 5.0F * unit);
            float y = clamp(entry.y - head - panelH, 5.0F * unit,
                RenderUtil.scaledHeight() - panelH - 5.0F * unit);
            float heat = 1.0F - clamp01(entry.fuse / maxFuse);
            float pulse = 0.78F + 0.22F * (float) Math.sin(now / 1.0E9 * (5.5 + heat * 9.0));
            float alpha = entry.fuse < 12 ? 0.78F + 0.22F * pulse : 1.0F;
            int accent = Ui.mix(warm, hot, heat);
            int border = Ui.mix(Theme.hudBorder(), accent, heat * 0.8F);

            if (system) {
                float chipW = pad * 2.0F + tagWidth;
                float chipX = clamp(entry.x - chipW / 2.0F, 5.0F * unit,
                    RenderUtil.scaledWidth() - chipW - 5.0F * unit);
                float chipY = y - head;
                HudSkin.drawPanel(matrix, chipX, chipY, chipW, tagChipH, 4.0F * unit, alpha);
                Ui.text(matrix, font, tag, chipX + pad, Ui.textTop(font,
                    chipY + tagChipH / 2.0F, tagSize), tagSize,
                    Ui.withAlpha(accent, Math.round(235.0F * alpha)));
            }

            if (heat > 0.62F) {
                RenderUtil.drawRoundedRect(matrix, x - 2.0F * unit, y - 2.0F * unit,
                    panelW + 4.0F * unit, panelH + 4.0F * unit, 7.0F * unit,
                    Ui.withAlpha(accent, Math.round(20.0F * alpha * pulse)));
            }

            RenderUtil.drawRoundedRect(matrix, x, y, panelW, panelH, 5.0F * unit,
                Ui.withAlpha(border, Math.round(210.0F * alpha)));
            RenderUtil.drawRoundedRect(matrix, x + unit, y + unit,
                panelW - 2.0F * unit, panelH - 2.0F * unit, 4.0F * unit,
                Ui.withAlpha(Theme.hudSurface(), Math.round(218.0F * alpha)));

            float textY = y + panelH / 2.0F - 0.4F * unit;

            if (!system) {
                Ui.text(matrix, font, tag, x + pad, Ui.textTop(font, textY, tagSize), tagSize,
                    Ui.withAlpha(accent, Math.round(235.0F * alpha)));
            }

            Ui.text(matrix, font, time, system ? x + pad : x + pad + tagWidth + gap,
                Ui.textTop(font, textY, timeSize), timeSize,
                Ui.withAlpha(Theme.hudText(), Math.round(255.0F * alpha)));

            float fraction = clamp01(entry.fuse / maxFuse);
            float trackX = x + pad;
            float trackW = panelW - pad * 2.0F;
            float trackY = y + panelH - barH - 2.0F * unit;
            RenderUtil.drawRoundedRect(matrix, trackX, trackY, trackW, barH, barH / 2.0F,
                Ui.withAlpha(0xFF171920, Math.round(180.0F * alpha)));

            if (fraction > 0.001F) {
                RenderUtil.drawRoundedRect(matrix, trackX, trackY, trackW * fraction, barH,
                    barH / 2.0F, Ui.withAlpha(accent, Math.round(235.0F * alpha)));
            }

            RenderUtil.drawRoundedRect(matrix, entry.x - 1.8F * unit, y + panelH,
                3.6F * unit, 3.6F * unit, 0.8F * unit,
                Ui.withAlpha(border, Math.round(210.0F * alpha)));
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private record Entry(float x, float y, int fuse, long now) {
    }
}
