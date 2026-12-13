package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class CritBrain {
    public enum Mode {
        packet, jump, lowHop, vanilla
    }

    public enum Verdict {
        hit,
        hitPacket,
        wait,
        jump
    }

    public static final class Input {
        public Mode mode = Mode.vanilla;
        public boolean strict;
        public float cooldown;
        public float needFall;
        public boolean attackReady;
        public boolean rangeEdge;
        public boolean canHitWhileUsing;
    }

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static int jumpWaitTicks;

    private CritBrain() {
    }

    public static Mode modeOf(String name) {
        return switch (name == null ? "" : name) {
            case "Пакет" -> Mode.packet;
            case "Прыжок" -> Mode.jump;
            case "Лоу-хоп" -> Mode.lowHop;
            default -> Mode.vanilla;
        };
    }

    public static Verdict evaluate(Input input) {
        ClientPlayerEntity player = mc.player;
        if (player == null || player.getEntityWorld() == null) {
            return Verdict.wait;
        }
        if (player.isUsingItem() && !input.canHitWhileUsing) {
            return Verdict.wait;
        }

        CritClock clock = CritClock.get();
        clock.update(player);

        if (!player.isOnGround()) {
            jumpWaitTicks = 0;
        }

        if (Crits.isRestricted()) {
            if (input.strict) {
                return Verdict.wait;
            }
            return input.cooldown >= 0.95F ? Verdict.hit : Verdict.wait;
        }

        boolean ground = player.isOnGround();

        return switch (input.mode) {
            case packet -> packetVerdict(input, clock, ground);
            case jump, lowHop -> motionVerdict(input, clock, ground);
            default -> vanillaVerdict(input, clock, ground);
        };
    }

    private static Verdict packetVerdict(Input input, CritClock clock, boolean ground) {
        ClientPlayerEntity player = mc.player;
        if (ground) {
            if (player.fallDistance > 0.0D) {
                return Verdict.wait;
            }
            if (input.cooldown < 0.9F) {
                return Verdict.wait;
            }
            if (!input.strict && jumpImminent(player)) {
                if (input.rangeEdge && input.cooldown >= 0.9F) {
                    jumpWaitTicks = 0;
                    return Verdict.hitPacket;
                }
                if (++jumpWaitTicks <= 10) {
                    return Verdict.wait;
                }
                jumpWaitTicks = 0;
            }
            return Verdict.hitPacket;
        }
        if (clock.canCritNow(0.0F)) {
            return input.cooldown >= 0.9F ? Verdict.hit : Verdict.wait;
        }
        if (!input.strict && input.rangeEdge && input.cooldown >= 0.9F) {
            return Verdict.hit;
        }
        return Verdict.wait;
    }

    private static Verdict vanillaVerdict(Input input, CritClock clock, boolean ground) {
        ClientPlayerEntity player = mc.player;
        if (ground) {
            if (input.strict) {
                return Verdict.wait;
            }
            if (jumpImminent(player)) {
                if (input.rangeEdge && input.cooldown >= 0.9F) {
                    jumpWaitTicks = 0;
                    return Verdict.hit;
                }
                if (++jumpWaitTicks <= 10) {
                    return Verdict.wait;
                }
                jumpWaitTicks = 0;
            }
            return input.cooldown >= 0.95F ? Verdict.hit : Verdict.wait;
        }
        float need = input.strict ? input.needFall : 0.0F;
        if (clock.canCritNow(need)) {
            if (clock.ticksInAir() < 1) {
                return Verdict.wait;
            }
            return input.cooldown >= 0.9F ? Verdict.hit : Verdict.wait;
        }
        if (input.strict) {
            return Verdict.wait;
        }
        if (input.rangeEdge && input.cooldown >= 0.9F) {
            return Verdict.hit;
        }
        return Verdict.wait;
    }

    private static boolean jumpImminent(ClientPlayerEntity player) {
        if (player == null) {
            return false;
        }
        if (mc.options.jumpKey.isPressed()) {
            return true;
        }
        return player.getVelocity().y > 0.05D;
    }

    private static Verdict motionVerdict(Input input, CritClock clock, boolean ground) {
        ClientPlayerEntity player = mc.player;
        if (ground) {
            if (input.attackReady && input.cooldown >= 0.85F
                && !mc.options.jumpKey.isPressed()
                && (!player.isUsingItem() || input.canHitWhileUsing)) {
                return Verdict.jump;
            }
            if (input.strict) {
                return Verdict.wait;
            }
            return input.cooldown >= 0.95F ? Verdict.hit : Verdict.wait;
        }
        float need = input.strict ? input.needFall : 0.0F;
        if (clock.canCritNow(need)) {
            if (clock.ticksInAir() < 1) {
                return Verdict.wait;
            }
            return input.cooldown >= 0.9F ? Verdict.hit : Verdict.wait;
        }
        if (!input.strict && input.rangeEdge && input.cooldown >= 0.9F) {
            return Verdict.hit;
        }
        return Verdict.wait;
    }

    public static void doMotionJump(Mode mode) {
        ClientPlayerEntity player = mc.player;
        if (player == null || !player.isOnGround()) {
            return;
        }
        if (player.isSprinting()) {
            player.setSprinting(false);
        }
        player.jump();
    }
}
