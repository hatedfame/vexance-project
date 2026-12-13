package wtf.vexance.render.hud;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.impl.combat.Aura;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.item.ItemIcons;
import wtf.vexance.render.layout.HudDrag;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.render.layout.HudLayout.Corner;
import wtf.vexance.render.layout.HudLayout.Slot;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.ui.Modules;

public final class TargetHud {
    private static final float panelWidth = 230.0F;
    private static final float panelPadding = 10.0F;
    private static final float panelRadius = 14.0F;
    private static final float rowGap = 10.0F;

    private static final float headSize = 40.0F;
    private static final float headRadius = 6.0F;
    private static final float headGap = 10.0F;
    private static final float bodyGap = 6.0F;

    private static final float nameSize = 13.0F;
    private static final float hpTextSize = 11.0F;
    private static final float hpGap = 4.0F;
    private static final float barHeight = 5.0F;
    private static final float barRadius = 3.0F;
    private static final float winSize = 11.0F;
    private static final float winMargin = 4.0F;
    private static final String winPrefix = "Шанс: ";
    private static final String winPlaceholder = "Шанс: —";
    private static final char percentSign = '%';

    private static final float slotSize = 24.0F;
    private static final float slotRadius = 7.0F;
    private static final float slotGap = 3.0F;
    private static final float columnGap = 6.0F;
    private static final float itemSize = 17.0F;
    private static final char emptySlotCross = '\uE72B';

    private static final Item[] demoArmor = {
        Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS,
        Items.DIAMOND_BOOTS
    };
    private static final Item[] demoHands = {Items.DIAMOND_SWORD, Items.TOTEM_OF_UNDYING};
    private static final DemoEffect[] demoEffects = {
        new DemoEffect(Identifier.ofVanilla("speed"), 2),
        new DemoEffect(Identifier.ofVanilla("strength"), 4)
    };

    private static final float effectGap = 6.0F;
    private static final float chipHeight = 24.0F;
    private static final float chipRadius = 7.0F;
    private static final float chipPaddingLeft = 4.0F;
    private static final float chipPaddingRight = 6.0F;
    private static final float chipPaddingTop = 4.0F;
    private static final float chipGap = 5.0F;
    private static final float effectIconSize = 16.0F;
    private static final float effectTextSize = 11.0F;
    private static final float levelSize = 10.0F;
    private static final float levelHeight = 14.0F;
    private static final float levelPadding = 4.0F;
    private static final float emptyEffectSize = 11.0F;

    private static float topHeight() {
        float content = nameSize + bodyGap + hpTextSize + hpGap + barHeight;
        if (HudConfig.targetHudShowWinChance) {
            content += hpGap + winMargin + winSize;
        }
        return Math.max(headSize, content);
    }

    private static final float nearbyRange = 8.0F;

    private static final float baseHitChance = 0.85F;
    private static final float minimumHitChance = 0.2F;
    private static final float closeRange = 3.0F;
    private static final float farRange = 12.0F;
    private static final float farPositionFloor = 0.55F;
    private static final float waterPositionFactor = 0.75F;
    private static final float airPositionFactor = 0.85F;
    private static final float sprintPositionFactor = 0.9F;
    private static final float speedHitBonus = 0.05F;
    private static final float minimumDamagePerSecond = 0.01F;

    private static final float strengthDamageBonus = 3.0F;
    private static final float weaknessDamagePenalty = 4.0F;
    private static final float sharpnessBaseBonus = 1.0F;
    private static final float sharpnessLevelBonus = 0.5F;
    private static final float smiteLevelBonus = 2.5F;
    private static final float baneLevelBonus = 2.5F;

    private static final float armorBaseDenominator = 2.0F;
    private static final float armorToughnessDivisor = 4.0F;
    private static final float armorClampRatio = 0.2F;
    private static final float armorDamageCap = 20.0F;
    private static final float armorDamageDivisor = 25.0F;
    private static final float protectionLevelReduction = 0.04F;
    private static final float maximumProtectionReduction = 0.8F;
    private static final float resistanceLevelReduction = 0.2F;
    private static final float maximumResistanceReduction = 1.0F;
    private static final float regenerationPerLevel = 0.4F;
    private static final float totemSpareHealth = 10.0F;

    private static final float percentageScale = 100.0F;
    private static final int minimumWinChance = 1;
    private static final int maximumWinChance = 99;
    private static final EquipmentSlot[] armorSlots = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static MsdfFont textFont;
    private static MsdfFont iconFont;
    private static float appear;
    private static long lastNanos;

    private static LivingEntity displayTarget;
    private static float health;
    private static float absorption;
    private static float displayedHealth;

    private static float x;
    private static float y;
    private static float targetX;
    private static float targetY;
    private static boolean placed;

    private TargetHud() {
    }

    private record EffectChip(Identifier id, String name, String level, float width,
        float levelWidth, float offsetX, float offsetY) {
    }

    private record EffectInfo(Identifier id, String name, String level) {
    }

    private record DemoEffect(Identifier id, int level) {
    }

    private record EffectLayout(List<EffectChip> chips, float height) {
    }

    private record Fighter(float health, float damage, float hitChance, float armorReduction,
        float healing, float position) {
        private float damagePerSecond() {
            return damage * hitChance * position;
        }

        private float timeToKill(Fighter foe) {
            float effectiveDamage = damagePerSecond() * (1.0F - foe.armorReduction())
                - foe.healing();
            return foe.health() / Math.max(minimumDamagePerSecond, effectiveDamage);
        }
    }

    public static float positionX() {
        return x;
    }

    public static float positionY() {
        float scale = HudSkin.scale();
        float drawH = panelHeight(currentEffectsHeight(scale), scale);
        return y + (1.0F - smooth(appear)) * 8.0F * scale + drawH;
    }

    public static float positionTop() {
        return y + (1.0F - smooth(appear)) * 8.0F * HudSkin.scale();
    }

    private static float currentEffectsHeight(float scale) {
        if (!HudConfig.targetHudShowEffects) {
            return 0.0F;
        }
        float contentWidth = panelWidth * scale - 2.0F * panelPadding * scale;
        LivingEntity shown = resolveTarget(MinecraftClient.getInstance());
        boolean stub = MinecraftClient.getInstance().currentScreen instanceof ChatScreen;
        return layoutEffects(shown, stub, contentWidth, scale).height();
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            resetFrame();
            return;
        }

        LivingEntity target = resolveTarget(client);
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        boolean enabled = HudConfig.hudEnabled && HudConfig.targetHudEnabled
            && client.world != null && client.player != null;
        boolean stub = client.currentScreen instanceof ChatScreen;
        boolean visible = enabled && (stub || target != null || displayTarget != null);

        appear = Motion.damp(appear, visible ? 1.0F : 0.0F, 9.0F, delta);

        if (visible && target != null) {
            if (target != displayTarget) {
                float max = Math.max(1.0F, target.getMaxHealth());
                health = target.getHealth() / max;
                absorption = target.getAbsorptionAmount() / max;
                displayedHealth = target.getHealth();
            }
            displayTarget = target;
            float maxHealth = Math.max(1.0F, displayTarget.getMaxHealth());
            float hp = Math.max(0.0F, displayTarget.getHealth());
            float absorb = Math.max(0.0F, displayTarget.getAbsorptionAmount());
            health = Motion.damp(health, hp / maxHealth, 9.0F, delta);
            absorption = Motion.damp(absorption, absorb / maxHealth, 9.0F, delta);
            displayedHealth = hp;
        }

        if (stub) {
            health = 1.0F;
            absorption = 0.0F;
            displayedHealth = 20.0F;
        }

        if (!visible && appear < 0.02F) {
            displayTarget = null;
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
        }
        if (iconFont == null) {
            iconFont = Msdf.font("icons");
        }
        if (textFont == null || iconFont == null) {
            return;
        }

        float scale = HudSkin.scale();
        float ease = smooth(appear);
        float drawW = panelWidth * scale;
        float contentWidth = drawW - 2.0F * panelPadding * scale;
        LivingEntity shown = stub ? null : displayTarget;
        EffectLayout effects = layoutEffects(shown, stub, contentWidth, scale);
        float drawH = panelHeight(effects.height(), scale);

        HudLayout.installIfAbsent("target", Slot.screen(Corner.center, 0.0F, 40.0F));
        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();
        float[] slotPos = HudLayout.resolve("target", drawW, drawH, screenWidth, screenHeight);
        targetX = MathHelper.clamp(slotPos[0], 0.0F, Math.max(0.0F, screenWidth - drawW));
        targetY = MathHelper.clamp(slotPos[1], 0.0F, Math.max(0.0F, screenHeight - drawH));

        if (!placed || HudDrag.active("target")) {
            x = targetX;
            y = targetY;
            placed = true;
        } else {
            x = Motion.damp(x, targetX, 20.0F, delta);
            y = Motion.damp(y, targetY, 20.0F, delta);
        }
        x = MathHelper.clamp(x, 0.0F, Math.max(0.0F, screenWidth - drawW));
        y = MathHelper.clamp(y, 0.0F, Math.max(0.0F, screenHeight - drawH));

        float panelY = y + (1.0F - ease) * 8.0F * scale;
        HudLayout.report("target", x, panelY, drawW, drawH);
        HudDrag.click("target", TargetHudSettings::toggle);
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix, x, panelY, drawW, drawH, ease, shown, stub,
            effects));
        RenderUtil.submit(() -> TargetHudSettings.draw(matrix));
    }

    private static void draw(Matrix4f matrix, float x, float y, float width, float height,
        float ease, LivingEntity target, boolean demo, EffectLayout effects) {
        float scale = HudSkin.scale();
        float pad = panelPadding * scale;
        HudSkin.drawPanel(matrix, x, y, width, height, panelRadius * scale, ease);

        float topY = y + pad;
        float headY = topY + (topHeight() * scale - headSize * scale) / 2.0F;
        drawHead(matrix, target, x + pad, headY, headSize * scale, ease);

        float bodyX = x + pad + headSize * scale + headGap * scale;
        float bodyRight = x + width - pad;
        drawBody(matrix, target, bodyX, bodyRight, topY, ease);

        float slotsY = topY + topHeight() * scale + rowGap * scale;
        drawSlots(matrix, target, demo, x + pad, slotsY, ease);

        if (HudConfig.targetHudShowEffects) {
            float effectsY = slotsY + slotSize * scale + rowGap * scale;
            drawEffects(matrix, effects.chips(), x + pad, effectsY, ease);
        }
    }

    private static void drawHead(Matrix4f matrix, LivingEntity target, float x, float y,
        float size, float ease) {
        float radius = headRadius * HudSkin.scale();
        GpuTextureView skin = target == null ? null : skinTexture(target);

        if (skin != null) {
            ImagePipeline.drawRegion(skin, matrix, x, y, size, size,
                8.0F / 64.0F, 8.0F / 64.0F, 16.0F / 64.0F, 16.0F / 64.0F, radius, ease,
                FilterMode.NEAREST);
            ImagePipeline.drawRegion(skin, matrix, x, y, size, size,
                40.0F / 64.0F, 8.0F / 64.0F, 48.0F / 64.0F, 16.0F / 64.0F, radius, ease,
                FilterMode.NEAREST);
        } else {
            String nick = target == null ? "" : nameOf(target);
            RenderUtil.drawRoundedRect(matrix, x, y, size, size, radius,
                faded(Theme.hudKeyBg(), ease));
            String letter = nick.isEmpty() ? "?"
                : nick.substring(0, 1).toUpperCase(Locale.ROOT);
            float letterSize = HudSkin.m(13.0F, 24.0F) * HudSkin.scale();
            Ui.text(matrix, textFont, letter, x + size / 2.0F
                - Ui.width(textFont, letter, letterSize) / 2.0F,
                Ui.textTop(textFont, y + size / 2.0F, letterSize), letterSize,
                faded(Theme.hudText(), ease));
        }

        float hurt = target == null ? 0.0F
            : MathHelper.clamp(target.hurtTime / 10.0F, 0.0F, 1.0F);
        if (hurt > 0.02F) {
            RenderUtil.drawRoundedRect(matrix, x, y, size, size, radius,
                Ui.withAlpha(Theme.danger(), Math.round(hurt * 0.6F * 255.0F * ease)));
        }
    }

    private static void drawBody(Matrix4f matrix, LivingEntity target, float x, float right,
        float top, float ease) {
        float scale = HudSkin.scale();
        float width = right - x;
        String name = target == null ? "Цель" : nameOf(target);
        float nameFont = nameSize * scale;
        String fitted = Ui.ellipsize(textFont, name, nameFont, width);
        Ui.text(matrix, textFont, fitted, x, Ui.textTopAt(textFont, top, nameFont), nameFont,
            faded(Theme.hudText(), ease));

        float hpRowY = top + (nameSize + bodyGap) * scale;
        float hpFont = hpTextSize * scale;
        String hpValue = formatted(displayedHealth) + " / "
            + formatted(target == null ? 20.0F : Math.max(1.0F, target.getMaxHealth()));
        Ui.text(matrix, textFont, "HP", x, Ui.textTopAt(textFont, hpRowY, hpFont), hpFont,
            faded(Theme.hudText(), 0.8F * ease));
        float hpWidth = Ui.width(textFont, hpValue, hpFont);
        Ui.text(matrix, textFont, hpValue, right - hpWidth,
            Ui.textTopAt(textFont, hpRowY, hpFont), hpFont,
            faded(Theme.hudText(), 0.8F * ease));

        float barY = hpRowY + (hpTextSize + hpGap) * scale;
        drawBar(matrix, x, barY, width, ease);

        if (HudConfig.targetHudShowWinChance) {
            float winY = barY + (barHeight + hpGap + winMargin) * scale;
            float winFont = winSize * scale;
            Ui.text(matrix, textFont, winText(target), x, Ui.textTopAt(textFont, winY, winFont),
                winFont, faded(Theme.hudText(), 0.85F * ease));
        }
    }

    private static void drawBar(Matrix4f matrix, float x, float top, float width, float ease) {
        float scale = HudSkin.scale();
        float bar = barHeight * scale;
        float radius = barRadius * scale;
        RenderUtil.drawRoundedRect(matrix, x, top, width, bar, radius,
            Ui.withAlpha(Theme.hudText(), Math.round(38.0F * ease)));

        float fillWidth = width * MathHelper.clamp(health, 0.0F, 1.0F);
        if (fillWidth > 0.5F) {
            RenderUtil.drawRoundedRect(matrix, x, top, fillWidth, bar, radius,
                faded(Theme.hudText(), ease));
        }

        float absorbWidth = width * MathHelper.clamp(absorption, 0.0F, 1.0F);
        if (absorbWidth > 0.3F && absorbWidth > width - fillWidth) {
            float start = Math.min(fillWidth + 0.5F, width);
            float left = Math.min(absorbWidth, width - start);
            if (left > 0.3F) {
                RenderUtil.drawRoundedRect(matrix, x + start, top, left, bar, radius,
                    faded(Theme.accent(), ease));
            }
        }
    }

    private static void drawSlots(Matrix4f matrix, LivingEntity target, boolean demo, float x,
        float top, float ease) {
        float scale = HudSkin.scale();
        float slot = slotSize * scale;
        float step = slot + slotGap * scale;
        boolean showDemo = target == null && demo;
        ItemStack[] armor = showDemo ? demoStacks(demoArmor) : new ItemStack[]{
            equipped(target, EquipmentSlot.HEAD),
            equipped(target, EquipmentSlot.CHEST),
            equipped(target, EquipmentSlot.LEGS),
            equipped(target, EquipmentSlot.FEET)
        };

        for (int index = 0; index < armor.length; index++) {
            drawSlot(matrix, armor[index], x + index * step, top, slot, ease);
        }

        ItemStack mainHand = showDemo ? new ItemStack(demoHands[0])
            : equipped(target, EquipmentSlot.MAINHAND);
        ItemStack offHand = showDemo ? new ItemStack(demoHands[1])
            : equipped(target, EquipmentSlot.OFFHAND);
        float handsX = x + armor.length * slot + (armor.length - 1) * slotGap * scale
            + columnGap * scale;
        drawSlot(matrix, mainHand, handsX, top, slot, ease);
        drawSlot(matrix, offHand, handsX + step, top, slot, ease);
    }

    private static ItemStack[] demoStacks(Item[] items) {
        ItemStack[] stacks = new ItemStack[items.length];

        for (int index = 0; index < items.length; index++) {
            stacks[index] = new ItemStack(items[index]);
        }

        return stacks;
    }

    private static void drawSlot(Matrix4f matrix, ItemStack stack, float x, float y, float size,
        float ease) {
        float scale = HudSkin.scale();
        RenderUtil.drawRoundedRect(matrix, x, y, size, size, slotRadius * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(20.0F * ease)));

        if (stack.isEmpty()) {
            Ui.glyph(matrix, iconFont, String.valueOf(emptySlotCross), x + size / 2.0F,
                y + size / 2.0F, 12.0F * scale,
                Ui.withAlpha(Theme.hudText(), Math.round(71.0F * ease)));
            return;
        }

        float icon = itemSize * scale;
        ItemIcons.draw(matrix, stack, x + (size - icon) / 2.0F, y + (size - icon) / 2.0F, icon);
    }

    private static void drawEffects(Matrix4f matrix, List<EffectChip> chips, float x, float y,
        float ease) {
        float scale = HudSkin.scale();
        if (chips.isEmpty()) {
            float size = emptyEffectSize * scale;
            Ui.text(matrix, textFont, "эффектов нету", x, Ui.textTopAt(textFont, y, size), size,
                faded(Theme.hudText(), 0.5F * ease));
            return;
        }

        for (EffectChip chip : chips) {
            drawChip(matrix, chip, x, y, ease);
        }
    }

    private static void drawChip(Matrix4f matrix, EffectChip chip, float x, float y,
        float ease) {
        float scale = HudSkin.scale();
        float chipX = x + chip.offsetX();
        float chipY = y + chip.offsetY();
        float height = chipHeight * scale;
        float centerY = chipY + height / 2.0F;
        float textSize = effectTextSize * scale;

        RenderUtil.drawRoundedRect(matrix, chipX, chipY, chip.width(), height,
            chipRadius * scale, Ui.withAlpha(Theme.hudText(), Math.round(20.0F * ease)));

        float icon = effectIconSize * scale;
        float iconX = chipX + chipPaddingLeft * scale;
        float iconY = chipY + chipPaddingTop * scale;
        GpuTextureView view = effectIcon(chip.id());
        if (view != null) {
            ImagePipeline.drawTexture(view, matrix, iconX, iconY, icon, icon,
                3.0F * scale, ease);
        } else {
            RenderUtil.drawRoundedRect(matrix, iconX, iconY, icon, icon, 3.0F * scale,
                Ui.withAlpha(Theme.hudText(), Math.round(36.0F * ease)));
        }

        float nameX = iconX + icon + chipGap * scale;
        Ui.text(matrix, textFont, chip.name(), nameX, Ui.textTop(textFont, centerY, textSize),
            textSize, faded(Theme.hudText(), ease));

        float levelX = nameX + Ui.width(textFont, chip.name(), textSize) + chipGap * scale;
        float pillHeight = levelHeight * scale;
        RenderUtil.drawRoundedRect(matrix, levelX, centerY - pillHeight / 2.0F,
            chip.levelWidth(), pillHeight, 4.0F * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(36.0F * ease)));
        float levelFont = levelSize * scale;
        float levelTextWidth = Ui.width(textFont, chip.level(), levelFont);
        Ui.text(matrix, textFont, chip.level(),
            levelX + (chip.levelWidth() - levelTextWidth) / 2.0F,
            Ui.textTop(textFont, centerY, levelFont), levelFont, faded(Theme.hudText(), ease));
    }

    private static EffectLayout layoutEffects(LivingEntity target, boolean stub,
        float contentWidth, float scale) {
        if (!HudConfig.targetHudShowEffects) {
            return new EffectLayout(List.of(), 0.0F);
        }

        List<EffectInfo> effects = effectList(target, stub);

        if (effects.isEmpty()) {
            return new EffectLayout(List.of(), emptyEffectSize * scale);
        }

        float textSize = effectTextSize * scale;
        float levelFont = levelSize * scale;
        float levelPad = levelPadding * scale;
        float chrome = (chipPaddingLeft + effectIconSize + chipGap + chipGap
            + chipPaddingRight) * scale;
        List<EffectChip> measured = new ArrayList<>();

        for (EffectInfo effect : effects) {
            float levelWidth = Ui.width(textFont, effect.level(), levelFont) + levelPad * 2.0F;
            float nameBudget = Math.max(0.0F, contentWidth - chrome - levelWidth);
            String fitted = Ui.ellipsize(textFont, effect.name(), textSize, nameBudget);
            float width = chrome + levelWidth + Ui.width(textFont, fitted, textSize);
            measured.add(new EffectChip(effect.id(), fitted, effect.level(), width, levelWidth,
                0.0F, 0.0F));
        }

        float gap = effectGap * scale;
        float rowHeight = chipHeight * scale;
        float cursorX = 0.0F;
        float cursorY = 0.0F;
        List<EffectChip> placed = new ArrayList<>();

        for (EffectChip chip : measured) {
            if (cursorX > 0.0F && cursorX + chip.width() > contentWidth) {
                cursorX = 0.0F;
                cursorY += rowHeight + gap;
            }
            placed.add(new EffectChip(chip.id(), chip.name(), chip.level(), chip.width(),
                chip.levelWidth(), cursorX, cursorY));
            cursorX += chip.width() + gap;
        }

        return new EffectLayout(placed, cursorY + rowHeight);
    }

    private static List<EffectInfo> effectList(LivingEntity target, boolean stub) {
        List<EffectInfo> effects = new ArrayList<>();

        if (target != null) {
            for (StatusEffectInstance instance : target.getStatusEffects()) {
                Identifier id = Registries.STATUS_EFFECT.getId(instance.getEffectType().value());

                if (id == null) {
                    continue;
                }

                effects.add(new EffectInfo(id,
                    instance.getEffectType().value().getName().getString(),
                    roman(instance.getAmplifier() + 1)));
            }

            return effects;
        }

        if (stub) {
            for (DemoEffect demo : demoEffects) {
                effects.add(new EffectInfo(demo.id(), effectName(demo.id()),
                    roman(demo.level())));
            }
        }

        return effects;
    }

    private static String effectName(Identifier id) {
        StatusEffect effect = Registries.STATUS_EFFECT.get(id);
        return effect == null ? id.getPath() : effect.getName().getString();
    }

    private static float panelHeight(float effectsHeight, float scale) {
        float content = topHeight() + rowGap + slotSize;
        if (HudConfig.targetHudShowEffects) {
            content += rowGap + effectsHeight / scale;
        }
        return (panelPadding * 2.0F + content) * scale;
    }

    private static ItemStack equipped(LivingEntity target, EquipmentSlot slot) {
        return target == null ? ItemStack.EMPTY : target.getEquippedStack(slot);
    }

    private static GpuTextureView effectIcon(Identifier id) {
        return ImagePipeline.load(Identifier.of(id.getNamespace(),
            "textures/mob_effect/" + id.getPath() + ".png"));
    }

    private static String roman(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(value);
        };
    }

    private static GpuTextureView skinTexture(LivingEntity target) {
        if (!(target instanceof AbstractClientPlayerEntity player)) {
            return null;
        }
        var texture = MinecraftClient.getInstance().getTextureManager()
            .getTexture(player.getSkin().body().texturePath());
        return texture instanceof AbstractTexture loaded ? loaded.getGlTextureView() : null;
    }

    private static String nameOf(LivingEntity target) {
        return target instanceof AbstractClientPlayerEntity player
            ? player.getNameForScoreboard() : target.getName().getString();
    }

    private static String winText(LivingEntity target) {
        if (!HudConfig.targetHudShowWinChance) {
            return "";
        }

        PlayerEntity player = MinecraftClient.getInstance().player;
        return target == null || player == null ? winPlaceholder
            : winPrefix + winChance(target, player) + percentSign;
    }

    private static int winChance(LivingEntity target, PlayerEntity player) {
        float myDamage = attackDamage(player, target);
        float foeDamage = attackDamage(target, player);
        Fighter me = fighter(player, target, myDamage, armorReduction(player, foeDamage));
        Fighter foe = fighter(target, player, foeDamage, armorReduction(target, myDamage));
        float myTime = me.timeToKill(foe);
        float foeTime = foe.timeToKill(me);
        return MathHelper.clamp(Math.round(foeTime / (myTime + foeTime) * percentageScale),
            minimumWinChance, maximumWinChance);
    }

    private static Fighter fighter(LivingEntity entity, LivingEntity opponent, float damage,
        float armorReduction) {
        return new Fighter(effectiveHealth(entity), damage, hitChance(entity), armorReduction,
            healing(entity), positionFactor(entity, opponent));
    }

    private static float attackDamage(LivingEntity attacker, LivingEntity defender) {
        ItemStack weapon = attacker.getMainHandStack();
        var attackAttribute = attacker.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        float damage = attackAttribute == null ? 1.0F : (float) attackAttribute.getValue();
        damage += sharpnessDamage(weapon);

        if (defender.getType().isIn(EntityTypeTags.SENSITIVE_TO_SMITE)) {
            damage += smiteLevelBonus * enchantmentLevel(weapon, Enchantments.SMITE);
        }

        if (defender.getType().isIn(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            damage += baneLevelBonus * enchantmentLevel(weapon, Enchantments.BANE_OF_ARTHROPODS);
        }

        return Math.max(0.0F, damage + strengthDamage(attacker));
    }

    private static float sharpnessDamage(ItemStack weapon) {
        int level = enchantmentLevel(weapon, Enchantments.SHARPNESS);
        return level == 0 ? 0.0F : sharpnessBaseBonus + sharpnessLevelBonus * (level - 1);
    }

    private static int enchantmentLevel(ItemStack stack, RegistryKey<Enchantment> enchantment) {
        if (stack.isEmpty()) {
            return 0;
        }

        ItemEnchantmentsComponent enchantments = EnchantmentHelper.getEnchantments(stack);

        for (RegistryEntry<Enchantment> entry : enchantments.getEnchantments()) {
            if (entry.matchesKey(enchantment)) {
                return enchantments.getLevel(entry);
            }
        }

        return 0;
    }

    private static float strengthDamage(LivingEntity entity) {
        float damage = 0.0F;
        StatusEffectInstance strength = entity.getStatusEffect(StatusEffects.STRENGTH);
        StatusEffectInstance weakness = entity.getStatusEffect(StatusEffects.WEAKNESS);

        if (strength != null) {
            damage += strengthDamageBonus * (strength.getAmplifier() + 1);
        }

        if (weakness != null) {
            damage -= weaknessDamagePenalty * (weakness.getAmplifier() + 1);
        }

        return damage;
    }

    private static float armorReduction(LivingEntity defender, float incomingDamage) {
        float armor = defender.getArmor();
        float toughness = (float) defender.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
        float denominator = armorBaseDenominator + toughness / armorToughnessDivisor;
        float effectiveArmor = MathHelper.clamp(armor - incomingDamage / denominator,
            armor * armorClampRatio, armorDamageCap);
        float armorFactor = 1.0F - effectiveArmor / armorDamageDivisor;
        float protectionFactor = 1.0F - Math.min(maximumProtectionReduction,
            protectionLevel(defender) * protectionLevelReduction);
        float resistanceFactor = 1.0F - Math.min(maximumResistanceReduction,
            resistanceLevel(defender) * resistanceLevelReduction);
        return 1.0F - armorFactor * protectionFactor * resistanceFactor;
    }

    private static int protectionLevel(LivingEntity entity) {
        int level = 0;

        for (EquipmentSlot slot : armorSlots) {
            level += enchantmentLevel(entity.getEquippedStack(slot), Enchantments.PROTECTION);
        }

        return level;
    }

    private static int resistanceLevel(LivingEntity entity) {
        StatusEffectInstance resistance = entity.getStatusEffect(StatusEffects.RESISTANCE);
        return resistance == null ? 0 : resistance.getAmplifier() + 1;
    }

    private static float effectiveHealth(LivingEntity entity) {
        float health = Math.max(0.0F, entity.getHealth())
            + Math.max(0.0F, entity.getAbsorptionAmount());

        if (entity.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            health += totemSpareHealth;
        }

        return Math.max(1.0F, health);
    }

    private static float healing(LivingEntity entity) {
        StatusEffectInstance regeneration = entity.getStatusEffect(StatusEffects.REGENERATION);
        return regeneration == null ? 0.0F
            : regenerationPerLevel * (regeneration.getAmplifier() + 1);
    }

    private static float hitChance(LivingEntity entity) {
        float chance = baseHitChance;
        StatusEffectInstance speed = entity.getStatusEffect(StatusEffects.SPEED);
        StatusEffectInstance slowness = entity.getStatusEffect(StatusEffects.SLOWNESS);

        if (speed != null) {
            chance *= 1.0F + speedHitBonus * (speed.getAmplifier() + 1);
        }

        if (slowness != null) {
            chance *= Math.max(minimumHitChance,
                1.0F - speedHitBonus * (slowness.getAmplifier() + 1));
        }

        return MathHelper.clamp(chance, minimumHitChance, 1.0F);
    }

    private static float positionFactor(LivingEntity entity, LivingEntity opponent) {
        float span = Math.max(0.001F, farRange - closeRange);
        float factor = MathHelper.clamp(
            1.0F - (entity.distanceTo(opponent) - closeRange) / span * (1.0F - farPositionFloor),
            farPositionFloor, 1.0F);

        if (entity.isTouchingWater()) {
            factor *= waterPositionFactor;
        }

        if (!entity.isOnGround()) {
            factor *= airPositionFactor;
        }

        if (entity.isSprinting()) {
            factor *= sprintPositionFactor;
        }

        return factor;
    }

    private static LivingEntity resolveTarget(MinecraftClient client) {
        LivingEntity auraTarget = Modules.aura instanceof Aura aura && aura.enabled
            && aura.currentTarget() != null ? aura.currentTarget() : null;
        if (valid(auraTarget, client)) {
            return auraTarget;
        }
        return nearestNearby(client);
    }

    private static LivingEntity nearestNearby(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            return null;
        }
        LivingEntity best = null;
        double bestDistance = nearbyRange * nearbyRange;
        var box = client.player.getBoundingBox().expand(nearbyRange);
        for (LivingEntity candidate : client.world.getEntitiesByClass(LivingEntity.class, box,
            entity -> entity.isAlive() && !entity.isRemoved() && entity != client.player
                && (entity instanceof PlayerEntity
                || entity instanceof MobEntity))) {
            double distance = candidate.squaredDistanceTo(client.player);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private static boolean valid(LivingEntity entity, MinecraftClient client) {
        return entity != null && client.world != null && client.player != null
            && entity.isAlive() && !entity.isRemoved()
            && entity.getEntityWorld() == client.world
            && entity != client.player
            && entity.squaredDistanceTo(client.player) < 128.0D * 128.0D;
    }

    private static String formatted(float value) {
        int whole = Math.round(value);
        return Math.abs(value - whole) < 0.05F
            ? String.valueOf(whole) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static void resetFrame() {
        appear = 0.0F;
        lastNanos = 0L;
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static int faded(int color, float fade) {
        return Ui.withAlpha(color, Math.round((color >>> 24) * fade));
    }
}
