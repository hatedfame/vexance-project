package wtf.vexance.modules.impl.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Box;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Ui;

public final class BackTrack extends Module {
    public static final BackTrack instance = new BackTrack();

    private static final double trackRadiusSquared = 64.0D * 64.0D;
    private static final long historyExtraMillis = 300L;

    private final Map<Integer, Deque<Sample>> history = new HashMap<>();

    public BackTrack() {
        super(0, "BackTrack", "Бьёт по прошлым позициям целей", 0xE64C, false,
            Setting.slider("Задержка", 0.0F, 1000.0F, 10.0F, 180.0F, "мс"),
            Setting.check("Только игроки", true),
            Setting.check("Показывать копии", true),
            Setting.color("Цвет копий", 0xFF57A6FF));

        settings.get(3).visibleWhen(() -> settings.get(2).checked);
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!enabled || client.player == null || client.world == null) {
            history.clear();
            return;
        }

        long now = System.currentTimeMillis();
        long lifetime = (long) settings.get(0).number + historyExtraMillis;
        List<Integer> live = new ArrayList<>();

        for (Entity entity : client.world.getEntities()) {
            if (!tracked(entity) || entity.squaredDistanceTo(client.player) > trackRadiusSquared) {
                continue;
            }

            live.add(entity.getId());
            Deque<Sample> samples = history.computeIfAbsent(entity.getId(), key -> new ArrayDeque<>());
            samples.addLast(new Sample(now, entity.getBoundingBox()));

            while (!samples.isEmpty() && now - samples.peekFirst().time() > lifetime) {
                samples.removeFirst();
            }
        }

        history.keySet().removeIf(id -> !live.contains(id));
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        if (!enabled || !settings.get(2).checked) {
            return;
        }

        long cutoff = System.currentTimeMillis() - (long) settings.get(0).number;
        int color = Ui.withAlpha(settings.get(3).color, 150);

        for (Deque<Sample> samples : history.values()) {
            Sample sample = sampleAt(samples, cutoff);

            if (sample != null) {
                GizmoDrawing.box(sample.box(), DrawStyle.stroked(color, 1.0F));
            }
        }
    }

    public static Box delayedBox(Entity entity) {
        if (!instance.enabled
            || entity instanceof PlayerEntity && entity == MinecraftClient.getInstance().player) {
            return null;
        }

        Sample sample = instance.sampleAt(instance.history.get(entity.getId()),
            System.currentTimeMillis() - (long) instance.settings.get(0).number);
        return sample == null ? null : sample.box();
    }

    private boolean tracked(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity == MinecraftClient.getInstance().player) {
            return false;
        }

        return !settings.get(1).checked || entity instanceof PlayerEntity;
    }

    private Sample sampleAt(Deque<Sample> samples, long cutoff) {
        if (samples == null || samples.isEmpty()) {
            return null;
        }

        Sample result = samples.peekFirst();

        for (Sample sample : samples) {
            if (sample.time() > cutoff) {
                break;
            }

            result = sample;
        }

        return result;
    }

    private record Sample(long time, Box box) {
    }
}
