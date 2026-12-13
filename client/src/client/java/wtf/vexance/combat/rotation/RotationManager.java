package wtf.vexance.combat.rotation;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import wtf.vexance.combat.Rotation;

public final class RotationManager {
    private static final RotationManager instance = new RotationManager();

    private float yaw;
    private float pitch;

    private float lastSentYaw;
    private float lastSentPitch;
    private boolean hasSent;

    private float packetYaw;
    private float packetPitch;
    private boolean packetCached;
    private int yawOverrideCooldown;
    private boolean resyncPacketToView;

    private float serverYaw;
    private float serverPitch;
    private boolean hasServerAngle;

    private int ticksSinceHit = 99;

    private long resetStartTime = -1;
    private long resetDuration;
    private float startYaw;
    private float startPitch;
    private float returnYaw;
    private float returnPitch;
    private boolean resetting;

    private boolean controlling;
    private boolean swapped;
    private boolean visible;
    private int aimAge = -1;

    private float preYaw;
    private float prePitch;

    private float movementYaw;

    private float visualHeadYaw;
    private float visualHeadPitch;
    private float visualBodyYaw;
    private float prevVisualHeadYaw;
    private float prevVisualHeadPitch;
    private float prevVisualBodyYaw;

    private RotationManager() {
    }

    public static RotationManager get() {
        return instance;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public Float getPacketYaw() {
        if (yawOverrideCooldown > 0 || !isControlling()) {
            return null;
        }
        updatePacketCache();
        return packetYaw;
    }

    public float getPacketPitch() {
        updatePacketCache();
        return packetPitch;
    }

    public void onLookPacketSent(float sentYaw, float sentPitch) {
        lastSentYaw = sentYaw;
        lastSentPitch = sentPitch;
        hasSent = true;
        serverYaw = sentYaw;
        serverPitch = sentPitch;
        hasServerAngle = true;
        packetYaw = sentYaw;
        packetPitch = sentPitch;
        packetCached = true;
    }

    public void markHit() {
        ticksSinceHit = 0;
    }

    public int ticksSinceHit() {
        return ticksSinceHit;
    }

    public boolean hasServerAngle() {
        return hasServerAngle;
    }

    public float serverYaw() {
        return serverYaw;
    }

    public float serverPitch() {
        return serverPitch;
    }

    public void onClientTickStart() {
        if (yawOverrideCooldown > 0) {
            --yawOverrideCooldown;
        }
        if (ticksSinceHit < 100) {
            ++ticksSinceHit;
        }
    }

    public void set(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = MathHelper.clamp(pitch, -89.9F, 89.9F);
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            aimAge = player.age;
            if (visible) {
                player.setYaw(this.yaw);
                player.setPitch(this.pitch);
            } else if (!controlling && !resetting) {
                player.lastYaw = this.yaw + 180.0F;
                player.lastPitch = this.pitch - 45.0F;
            }
        }
        controlling = true;
        resetting = false;
        resetStartTime = -1;
        invalidatePacketCache();
    }

    public void setSmooth(float targetYaw, float targetPitch, float smooth, float maxYawStep,
        float maxPitchStep, boolean applyGcd) {
        targetPitch = MathHelper.clamp(targetPitch, -89.9F, 89.9F);
        float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
        float dPitch = targetPitch - pitch;

        float moveYaw = dYaw * smooth;
        float movePitch = dPitch * smooth;
        if (Math.abs(moveYaw) > maxYawStep) {
            moveYaw = Math.copySign(maxYawStep, moveYaw);
        }
        if (Math.abs(movePitch) > maxPitchStep) {
            movePitch = Math.copySign(maxPitchStep, movePitch);
        }

        if (applyGcd) {
            float gcd = Rotation.gcd();
            if (gcd > 1.0E-6F) {
                int stepsYaw = Math.round(moveYaw / gcd);
                if (stepsYaw == 0 && Math.abs(dYaw) >= gcd * 0.5F) {
                    stepsYaw = dYaw > 0.0F ? 1 : -1;
                }
                int stepsPitch = Math.round(movePitch / gcd);
                if (stepsPitch == 0 && Math.abs(dPitch) >= gcd * 0.5F) {
                    stepsPitch = dPitch > 0.0F ? 1 : -1;
                }
                moveYaw = stepsYaw * gcd;
                movePitch = stepsPitch * gcd;
            }
        }

        if (Math.abs(moveYaw) < 1.0E-4F && Math.abs(movePitch) < 1.0E-4F) {
            controlling = true;
            markAimTick();
            invalidatePacketCache();
            return;
        }

        set(yaw + moveYaw, pitch + movePitch);
    }

    public void setFixedStep(float targetYaw, float targetPitch, float maxStep) {
        targetPitch = MathHelper.clamp(targetPitch, -90.0F, 90.0F);
        float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
        float dPitch = targetPitch - pitch;
        float total = Math.abs(dYaw) + Math.abs(dPitch);
        if (total < 1.0E-4F) {
            set(targetYaw, targetPitch);
            return;
        }
        float budget = Math.max(0.0F, maxStep);
        float stepYaw = Math.abs(dYaw) / total * budget;
        float stepPitch = Math.abs(dPitch) / total * budget;
        float moveYaw = MathHelper.clamp(dYaw, -stepYaw, stepYaw);
        float movePitch = MathHelper.clamp(dPitch, -stepPitch, stepPitch);
        float gcd = Rotation.gcd();
        if (gcd > 1.0E-6F) {
            int stepsYaw = Math.round(moveYaw / gcd);
            if (stepsYaw == 0 && Math.abs(moveYaw) >= gcd * 0.5F) {
                stepsYaw = moveYaw > 0.0F ? 1 : -1;
            }
            int stepsPitch = Math.round(movePitch / gcd);
            if (stepsPitch == 0 && Math.abs(movePitch) >= gcd * 0.5F) {
                stepsPitch = movePitch > 0.0F ? 1 : -1;
            }
            moveYaw = stepsYaw * gcd;
            movePitch = stepsPitch * gcd;
        }
        set(yaw + moveYaw, MathHelper.clamp(pitch + movePitch, -90.0F, 90.0F));
    }

    public void smoothReturn(long durationMs) {
        smoothReturn(durationMs, false);
    }

    public void smoothReturn(long durationMs, boolean force) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        if (!force && aimAge == player.age) {
            return;
        }
        if (resetting) {
            returnYaw = player.getYaw();
            returnPitch = player.getPitch();
            return;
        }
        resetStartTime = System.currentTimeMillis();
        resetDuration = Math.max(1L, durationMs);
        startYaw = yaw;
        startPitch = pitch;
        returnYaw = player.getYaw();
        returnPitch = player.getPitch();
        resetting = true;
        controlling = true;
        invalidatePacketCache();
    }

    private void onUpdate() {
        if (!resetting) {
            return;
        }
        long elapsed = System.currentTimeMillis() - resetStartTime;
        float progress = Math.min(1.0F, elapsed / (float) resetDuration);
        float eased = (float) (1.0D - Math.pow(1.0D - progress, 3));
        float delta = MathHelper.wrapDegrees(returnYaw - startYaw);
        yaw = startYaw + delta * eased;
        pitch = startPitch + (returnPitch - startPitch) * eased;
        invalidatePacketCache();
        if (progress >= 1.0F) {
            resetting = false;
            resetStartTime = -1;
            yaw = startYaw + delta;
            pitch = returnPitch;
            controlling = false;
            invalidatePacketCache();
        }
    }

    public boolean isControlling() {
        return resetting || controlling;
    }

    public void setVisible(boolean value) {
        if (visible == value) {
            return;
        }

        visible = value;

        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            yaw = player.getYaw();
            pitch = player.getPitch();
        }
        swapped = false;
        invalidatePacketCache();
    }

    public boolean isVisible() {
        return visible;
    }

    public boolean isResetting() {
        return resetting;
    }

    public void stopRotation() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null && aimAge == player.age) {
            return;
        }
        resetting = false;
        resetStartTime = -1;
        controlling = false;
        if (player != null) {
            yaw = player.getYaw();
            pitch = player.getPitch();
        }
        invalidatePacketCache();
    }

    public void onSendMovementPackets(ClientPlayerEntity player) {
        onUpdate();

        if (visible) {
            yaw = player.getYaw();
            pitch = player.getPitch();
            swapped = false;
            movementYaw = player.getYaw();
            invalidatePacketCache();
            return;
        }

        if (!controlling && !resetting) {
            float view = player.getYaw();
            if (hasSent) {
                view = lastSentYaw + MathHelper.wrapDegrees(view - lastSentYaw);
            }
            yaw = view;
            pitch = player.getPitch();
            invalidatePacketCache();
        }

        Float silentYaw = getPacketYaw();
        if (silentYaw != null) {
            preYaw = player.getYaw();
            prePitch = player.getPitch();
            player.setYaw(silentYaw);
            player.setPitch(getPacketPitch());
            swapped = true;
        } else {
            swapped = false;
        }

        movementYaw = player.getYaw();
    }

    public void afterSendMovementPackets(ClientPlayerEntity player) {
        if (swapped) {
            player.setYaw(preYaw);
            player.setPitch(prePitch);
            swapped = false;
        }

        prevVisualHeadYaw = visualHeadYaw;
        prevVisualHeadPitch = visualHeadPitch;
        prevVisualBodyYaw = visualBodyYaw;

        boolean aimActive = controlling && !resetting;
        visualHeadYaw = aimActive ? yaw : player.getYaw();
        visualHeadPitch = aimActive ? pitch : player.getPitch();
        visualBodyYaw = aimActive ? computeBodyYawTo(yaw) : computeBodyYaw(player);
    }

    private float computeBodyYawTo(float aimYaw) {
        float deltaBodyYaw = MathHelper.clamp(MathHelper.wrapDegrees(
            aimYaw - (visualBodyYaw + MathHelper.wrapDegrees(aimYaw - visualBodyYaw) * 0.3F)),
            -45.0F, 75.0F);
        return (deltaBodyYaw > 50.0F ? deltaBodyYaw * 0.2F : 0.0F) + aimYaw - deltaBodyYaw;
    }

    public float movementYaw() {
        return movementYaw;
    }

    private float computeBodyYaw(ClientPlayerEntity player) {
        double dx = player.getX() - player.lastX;
        double dz = player.getZ() - player.lastZ;

        float offset = visualBodyYaw;
        if ((dx * dx + dz * dz) > 0.0025F) {
            offset = (float) (MathHelper.atan2(dz, dx) * (180.0F / Math.PI)) - 90.0F;
        }

        float lastYaw = player.lastYaw;
        if (player.handSwingProgress > 0.0F) {
            offset = lastYaw;
        }

        float deltaBodyYaw = MathHelper.clamp(MathHelper.wrapDegrees(
            lastYaw - (visualBodyYaw + MathHelper.wrapDegrees(offset - visualBodyYaw) * 0.3F)),
            -45.0F, 75.0F);

        return (deltaBodyYaw > 50.0F ? deltaBodyYaw * 0.2F : 0.0F) + lastYaw - deltaBodyYaw;
    }

    private void markAimTick() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            aimAge = player.age;
        }
    }

    public void onServerPositionLook(ClientPlayerEntity player, float serverYaw, float serverPitch) {
        this.serverYaw = serverYaw;
        this.serverPitch = serverPitch;
        this.hasServerAngle = true;
        this.yawOverrideCooldown = 4;
        this.resyncPacketToView = true;
        this.packetCached = false;
    }

    public boolean shouldOverrideVisuals() {
        return controlling && !resetting;
    }

    public float visualHeadYaw() {
        return visualHeadYaw;
    }

    public float visualPrevHeadYaw() {
        return prevVisualHeadYaw;
    }

    public float visualHeadPitch() {
        return visualHeadPitch;
    }

    public float visualPrevHeadPitch() {
        return prevVisualHeadPitch;
    }

    public float visualBodyYaw() {
        return visualBodyYaw;
    }

    public float visualPrevBodyYaw() {
        return prevVisualBodyYaw;
    }

    private void updatePacketCache() {
        if (packetCached && !resyncPacketToView) {
            return;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        if (resyncPacketToView) {
            packetYaw = player.getYaw();
            packetPitch = player.getPitch();
            resyncPacketToView = false;
            packetCached = true;
            if (!isControlling()) {
                return;
            }
        }
        float targetYaw = isControlling() ? yaw : player.getYaw();
        float targetPitch = isControlling() ? pitch : player.getPitch();
        float dYaw = MathHelper.wrapDegrees(targetYaw - packetYaw);
        float dPitch = targetPitch - packetPitch;
        float gcd = Rotation.gcd();
        if (gcd > 1.0E-6F) {
            dYaw = Math.round(dYaw / gcd) * gcd;
            dPitch = Math.round(dPitch / gcd) * gcd;
            yaw = packetYaw + dYaw;
            pitch = MathHelper.clamp(packetPitch + dPitch, -89.9F, 89.9F);
        }
        packetYaw = yaw;
        packetPitch = MathHelper.clamp(pitch, -90.0F, 90.0F);
        packetCached = true;
    }

    private void invalidatePacketCache() {
        packetCached = false;
    }
}
