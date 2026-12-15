package wtf.vexance.modules.impl.render;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import wtf.vexance.config.EspConfig;
import wtf.vexance.config.NametagConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.hud.HudSkin;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;

public final class Nametag extends Module {
    private static final float tagTextSize = 7.5F;
    private static final float modernPadX = 5.0F;
    private static final float modernPadY = 3.0F;
    private static final float modernGap = 4.0F;
    private static final float modernRound = 6.0F;

    public Nametag() {
        super(7, "Nametag", "Кастомные неймтеги над сущностями", 0xE26B, false,
            Setting.check("Показывать донат (префикс)", true),
            Setting.check("Показывать HP", true),
            Setting.check("Показывать суффикс", true),
            Setting.check("Показывать голову", false),
            Setting.choice("Тип", "Классический", "Классический", "Современный"),
            Setting.check("Фон неймтега", true),
            Setting.check("Пинг", false));

        settings.get(5).visibleWhen(() -> settings.get(4).selected.contains("Классический"));
    }

    @Override
    protected void sync() {
        NametagConfig.enabled = enabled;
        NametagConfig.showPrefix = checked("Показывать донат (префикс)");
        NametagConfig.showHp = checked("Показывать HP");
        NametagConfig.showSuffix = checked("Показывать суффикс");
        NametagConfig.showHead = checked("Показывать голову");
        NametagConfig.modern = choice("Тип").equals("Современный");
        NametagConfig.tagBackground = checked("Фон неймтега");
        NametagConfig.ping = checked("Пинг");

        EspConfig.hpText = NametagConfig.showHp;
        EspConfig.tagBackground = NametagConfig.tagBackground;
        EspConfig.ping = NametagConfig.ping;
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!NametagConfig.enabled || !Esp.renderingScreen(client)) {
            return;
        }

        float partial = client.getRenderTickCounter().getTickProgress(false);
        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();
        Matrix4f matrix = RenderUtil.projection();
        double zoneSq = (double) EspConfig.distance * EspConfig.distance;
        Esp.initProjection(client, partial);
        Esp.screenClip(width, height);

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof EnderDragonPart || !Esp.matchesTargets(entity)) {
                continue;
            }

            if (entity == client.player && !camera.isThirdPerson()) {
                continue;
            }

            Vec3d current = entity.getLerpedPos(partial);

            if (current.squaredDistanceTo(cameraPos) > zoneSq) {
                continue;
            }

            renderOne(matrix, entity, current, width, height);
        }
    }

    private static void renderOne(Matrix4f matrix, Entity entity, Vec3d current, float screenW,
        float screenH) {
        float[] rect = Esp.paddedEntityBox(entity, current, screenW, screenH);

        if (rect == null || rect[2] < 3.0F || rect[3] < 3.0F) {
            return;
        }

        float boxX = rect[0];
        float boxY = rect[1];
        float boxW = rect[2];
        float boxH = rect[3];
        String name = nameWithAffixes(entity);
        String hp = "";
        String pingText = "";
        int pingColor = 0;

        if (entity instanceof LivingEntity living && NametagConfig.showHp) {
            hp = Esp.fastHp(living.getHealth());
        }

        if (NametagConfig.ping && entity instanceof PlayerEntity player) {
            int latency = Esp.ping(player);

            if (latency >= 0) {
                pingText = latency + " мс";
                pingColor = Esp.pingColor(latency);
            }
        }

        GpuTextureView headTexture = NametagConfig.showHead ? headTexture(entity) : null;
        int color = Esp.edgeColor(entity);

        if (NametagConfig.modern) {
            renderModern(matrix, name, hp, pingText, pingColor, headTexture, boxX, boxY, boxW,
                boxH, screenW, screenH, entity);
        } else {
            Esp.drawTag(matrix, boxX, boxY, boxW, boxH, color, name, hp, pingText, pingColor,
                headTexture, entity);
        }
    }

    private static void renderModern(Matrix4f matrix, String name, String hp, String pingText,
        int pingColor, GpuTextureView headTexture, float boxX, float boxY, float boxW, float boxH,
        float screenW, float screenH, Entity entity) {
        MsdfFont font = Msdf.font("comfortaa");

        if (font == null || name.isEmpty()) {
            return;
        }

        ModernMetrics metrics = modernMetrics(font, name, hp, pingText, headTexture);
        float[] rect = placeTag(boxX, boxY, boxW, boxH, metrics.width(), metrics.height(), 0.0F,
            0.0F, screenW, screenH);
        renderModernAt(matrix, font, name, hp, pingText, pingColor, headTexture, rect, metrics, entity);
    }

    private static void renderModernAt(Matrix4f matrix, MsdfFont font, String name, String hp,
        String pingText, int pingColor, GpuTextureView headTexture, float[] rect,
        ModernMetrics metrics, Entity entity) {
        float x = rect[0];
        float y = rect[1];
        float panelW = metrics.width();
        float panelH = metrics.height();
        float round = Math.min(modernRound, panelH * 0.5F);

        HudSkin.drawPanel(matrix, x, y, panelW, panelH, round, 1.0F);
        ShapePipeline.outline(matrix, x, y, panelW, panelH, round, 0.5F,
            Ui.withAlpha(Theme.hudBorder(), 175));

        float contentX = x + modernPadX;
        float centerY = y + panelH * 0.5F;

        if (headTexture != null) {
            drawHead(matrix, headTexture, contentX, centerY - metrics.headSize() * 0.5F,
                metrics.headSize());
            contentX += metrics.headSize() + metrics.headGap();
        }

        float textY = Ui.textTop(font, centerY, tagTextSize);
        Text displayName = entity instanceof PlayerEntity player ? player.getName() : Text.literal(name);
        wtf.vexance.irc.IrcNames.drawMinecraftLabel(matrix, font, displayName, contentX,
            textY, tagTextSize, Ui.withAlpha(Theme.hudText(), 255), true);
        contentX += wtf.vexance.irc.IrcNames.labelWidth(font, displayName.getString(), tagTextSize);

        if (!hp.isEmpty()) {
            contentX += modernGap;
            Msdf.text(matrix, font, hp, contentX, textY, tagTextSize,
                Ui.withAlpha(Theme.accent(), 240));
            contentX += metrics.hpWidth();
        }

        if (!pingText.isEmpty()) {
            contentX += modernGap;
            Msdf.text(matrix, font, pingText, contentX, textY, tagTextSize,
                Ui.withAlpha(pingColor == 0 ? Theme.hudTextDim() : pingColor, 230));
        }
    }

    private static ModernMetrics modernMetrics(MsdfFont font, String name, String hp,
        String pingText, GpuTextureView headTexture) {
        float headSize = headTexture == null ? 0.0F : tagTextSize + 3.0F;
        float headGap = headTexture == null ? 0.0F : modernGap;
        float nameWidth = wtf.vexance.irc.IrcNames.isMarkedName(name)
            ? wtf.vexance.irc.IrcNames.labelWidth(font, name, tagTextSize)
            : Msdf.width(font, name, tagTextSize);
        float hpWidth = hp.isEmpty() ? 0.0F : Msdf.width(font, hp, tagTextSize);
        float pingWidth = pingText.isEmpty() ? 0.0F : Msdf.width(font, pingText, tagTextSize);
        float width = modernPadX * 2.0F + headSize + headGap + nameWidth
            + (hpWidth <= 0.0F ? 0.0F : modernGap + hpWidth)
            + (pingWidth <= 0.0F ? 0.0F : modernGap + pingWidth);
        float height = Math.max(tagTextSize + modernPadY * 2.0F, headSize + modernPadY * 2.0F);
        return new ModernMetrics(width, height, nameWidth, hpWidth, headSize, headGap);
    }

    private record ModernMetrics(float width, float height, float nameWidth, float hpWidth,
        float headSize, float headGap) {
    }

    private static float[] placeTag(float boxX, float boxY, float boxW, float boxH, float width,
        float height, float clipMinX, float clipMinY, float clipMaxX, float clipMaxY) {
        float preferredX = boxX + boxW * 0.5F - width * 0.5F + EspConfig.tagOffsetX;
        float above = boxY - height - 4.0F + EspConfig.tagOffsetY;
        float below = boxY + boxH + 5.0F + EspConfig.tagOffsetY;
        float preferredY = above;

        if (above < clipMinY && below + height <= clipMaxY) {
            preferredY = below;
        }

        float x = clamp(preferredX, clipMinX, Math.max(clipMinX, clipMaxX - width));
        float y = clamp(preferredY, clipMinY, Math.max(clipMinY, clipMaxY - height));
        return new float[]{x, y, width, height};
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void drawHead(Matrix4f matrix, GpuTextureView headTexture, float x, float y,
        float size) {
        ImagePipeline.drawRegion(headTexture, matrix, x, y, size, size,
            0.125F, 0.125F, 0.25F, 0.25F, 1.0F, 1.0F, FilterMode.NEAREST);
        ImagePipeline.drawRegion(headTexture, matrix, x, y, size, size,
            0.625F, 0.125F, 0.75F, 0.25F, 1.0F, 1.0F, FilterMode.NEAREST);
    }

    private static GpuTextureView headTexture(Entity entity) {
        if (!(entity instanceof AbstractClientPlayerEntity player)) {
            return null;
        }

        Identifier id = player.getSkin().body().texturePath();
        var texture = MinecraftClient.getInstance().getTextureManager().getTexture(id);
        return texture instanceof AbstractTexture loaded ? loaded.getGlTextureView() : null;
    }

    private static String nameWithAffixes(Entity entity) {
        String name = nameCore(entity);

        if (!(entity instanceof PlayerEntity player)) {
            return name;
        }

        Team team = player.getScoreboardTeam();
        String prefix = NametagConfig.showPrefix && team != null ? teamPart(team.getPrefix()) : "";
        String suffix = NametagConfig.showSuffix && team != null ? teamPart(team.getSuffix()) : "";
        return prefix + name + suffix;
    }

    private static String nameCore(Entity entity) {
        if (entity instanceof PlayerEntity player) {
            return player.getName().getString();
        }

        return Esp.name(entity);
    }

    private static String teamPart(Text text) {
        return text == null ? "" : text.getString();
    }

    private boolean checked(String name) {
        return setting(name).checked;
    }

    private String choice(String name) {
        Setting setting = setting(name);
        return setting.selected.isEmpty() ? setting.options[0] : setting.selected.get(0);
    }

    private Setting setting(String name) {
        for (Setting setting : settings) {
            if (setting.name.equals(name)) {
                return setting;
            }
        }

        throw new IllegalArgumentException(name);
    }

    public static float[] previewTagRect(float boxX, float boxY, float boxW, float boxH) {
        if (!NametagConfig.enabled) {
            return null;
        }

        if (!NametagConfig.modern) {
            return Esp.previewClassicTagRect(boxX, boxY, boxW, boxH);
        }

        MsdfFont font = Msdf.font("comfortaa");

        if (font == null) {
            return null;
        }

        ModernMetrics metrics = previewMetrics(font);
        float[] clip = Esp.previewClip();
        return placeTag(boxX, boxY, boxW, boxH, metrics.width(), metrics.height(), clip[0],
            clip[1], clip[2], clip[3]);
    }

    public static float[] previewTagPartRect(int part, float boxX, float boxY, float boxW,
        float boxH) {
        if (!NametagConfig.enabled || NametagConfig.modern) {
            return null;
        }

        return Esp.previewClassicPartRect(part, boxX, boxY, boxW, boxH);
    }

    public static void swapTagParts(int first, int second) {
        Esp.swapTagParts(first, second);
    }

    public static void drawPreviewTag(Matrix4f matrix, float boxX, float boxY, float boxW,
        float boxH) {
        if (!NametagConfig.enabled) {
            return;
        }

        if (!NametagConfig.modern) {
            Esp.drawTag(matrix, boxX, boxY, boxW, boxH, Esp.previewTagColor(),
                Esp.previewTagName(), Esp.previewTagHp(), Esp.previewTagPing(),
                Esp.previewTagPingColor());
            return;
        }

        MsdfFont font = Msdf.font("comfortaa");
        float[] rect = previewTagRect(boxX, boxY, boxW, boxH);

        if (font == null || rect == null) {
            return;
        }

        ModernMetrics metrics = previewMetrics(font);
        renderModernAt(matrix, font, Esp.previewTagName(), Esp.previewTagHp(),
            Esp.previewTagPing(), Esp.previewTagPingColor(), null, rect, metrics, null);
    }

    private static ModernMetrics previewMetrics(MsdfFont font) {
        return modernMetrics(font, Esp.previewTagName(), Esp.previewTagHp(),
            Esp.previewTagPing(), null);
    }

    public static boolean handles(Entity entity) {
        return NametagConfig.enabled && Esp.matchesTargets(entity);
    }
}
