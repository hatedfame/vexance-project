package wtf.vexance.modules.impl.world;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class FakePlayer extends Module {
    private static final int walkSetting = 0;
    private static final int jumpSetting = 1;
    private static final int lookSetting = 2;
    private static final int noKnockbackSetting = 3;
    private static final int armorSetting = 4;
    private static final int armorProtectionLevel = 5;
    private static final int armorUnbreakingLevel = 3;
    private static final int armorThornsLevel = 1;
    private static final int armorMendingLevel = 1;
    private static final String name = "FakePlayer";
    private static final double followDistance = 3.0;
    private static final double circleDistance = 2.6;
    private static final double knockbackStrength = 0.35;
    private static final float hitSoundVolume = 0.9F;
    private static final float nameTextSize = 7.5F;
    private static final float tagPadding = 4.0F;

    private FakePlayerEntity fakePlayer;
    private PlayerListEntry tabListEntry;
    private ClientWorld activeWorld;
    private boolean armorShown;

    public FakePlayer() {
        super(4, "FakePlayer", "Фейковый игрок для тренировки", 0xE4D4, false,
            Setting.check("Ходит", true),
            Setting.check("Прыгает", true),
            Setting.check("Смотрит на меня", true),
            Setting.check("Не откидывать", false),
            Setting.check("Броня", false));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!enabled || client.world == null || client.player == null) {
            remove(client);
            return;
        }

        if (fakePlayer == null || fakePlayer.isRemoved() || fakePlayer.getEntityWorld() != client.world) {
            remove(client);
            spawn(client);
        }

        if (fakePlayer != null) {
            drive(client.player, fakePlayer);

            if (settings.get(armorSetting).checked != armorShown) {
                applyArmor();
            }
        }
    }

    @Override
    public void onAttack(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!enabled || client.player == null || entity != fakePlayer
            || client.world == null) {
            return;
        }

        fakePlayer.animateDamage(0.45F);
        Vec3d push = fakePlayer.getEntityPos().subtract(client.player.getEntityPos());

        if (!settings.get(noKnockbackSetting).checked
            && push.horizontalLengthSquared() > 0.0001) {
            push = push.normalize().multiply(knockbackStrength);
            fakePlayer.addVelocity(push.x, 0.16, push.z);
        }

        client.world.playSoundClient(fakePlayer.getX(), fakePlayer.getY(), fakePlayer.getZ(),
            net.minecraft.sound.SoundEvents.ENTITY_PLAYER_HURT, net.minecraft.sound.SoundCategory.PLAYERS, hitSoundVolume, 1.0F,
            false);
    }

    public PlayerListEntry getTabListEntry() {
        if (!enabled || fakePlayer == null || fakePlayer.isRemoved() || tabListEntry == null) {
            return null;
        }

        return tabListEntry;
    }

    public boolean isTabListEntry(PlayerListEntry entry) {
        return tabListEntry != null && tabListEntry == entry;
    }

    @Override
    public void renderMain(WorldRenderContext context) {
    }

    private void spawn(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        double angle = Math.toRadians(player.getYaw());
        double spawnX = player.getX() - Math.sin(angle) * circleDistance;
        double spawnZ = player.getZ() + Math.cos(angle) * circleDistance;
        FakePlayerEntity created = new FakePlayerEntity(client.world,
            new GameProfile(UUID.randomUUID(), name));
        place(client.world, player, created, spawnX, spawnZ);
        created.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, player.getEyePos());
        client.world.addEntity(created);
        fakePlayer = created;
        applyArmor();
        tabListEntry = new PlayerListEntry(created.getGameProfile(), true);
        tabListEntry.setDisplayName(Text.literal(name));
        activeWorld = client.world;
    }

    private void place(ClientWorld world, PlayerEntity player, FakePlayerEntity fake,
        double spawnX, double spawnZ) {
        double startY = player.getY();

        for (int attempt = 0; attempt < 6; attempt++) {
            fake.setPosition(spawnX, startY + attempt * 0.65, spawnZ);

            if (world.isSpaceEmpty(fake)) {
                return;
            }
        }

        double surfaceY = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING,
            MathHelper.floor(spawnX), MathHelper.floor(spawnZ));

        if (Math.abs(surfaceY - startY) <= 6.0) {
            fake.setPosition(spawnX, surfaceY, spawnZ);
        }
    }

    private void drive(PlayerEntity player, FakePlayerEntity fake) {
        boolean looking = settings.get(lookSetting).checked;
        boolean walking = settings.get(walkSetting).checked;
        fake.setJumping(settings.get(jumpSetting).checked);

        if (looking) {
            fake.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, player.getEyePos());
        }

        Vec3d offset = player.getEntityPos().subtract(fake.getEntityPos());
        double distance = offset.horizontalLength();
        float yawRadians = (float) Math.toRadians(fake.getYaw());
        float forwardX = -MathHelper.sin(yawRadians);
        float forwardZ = MathHelper.cos(yawRadians);
        float leftX = MathHelper.cos(yawRadians);
        float leftZ = MathHelper.sin(yawRadians);
        double directionX = 0.0;
        double directionZ = 0.0;

        if (walking && distance > followDistance) {
            directionX = distance > 0.001 ? offset.x / distance : 0.0;
            directionZ = distance > 0.001 ? offset.z / distance : 0.0;
        } else if (walking && distance > 0.001) {
            directionX = -offset.z / distance;
            directionZ = offset.x / distance;
        }

        fake.forwardSpeed = (float) (directionX * forwardX + directionZ * forwardZ);
        fake.sidewaysSpeed = (float) (directionX * leftX + directionZ * leftZ);

        if (settings.get(noKnockbackSetting).checked) {
            fake.setVelocity(0.0, fake.getVelocity().y, 0.0);
        }
    }

    private void applyArmor() {
        boolean armor = settings.get(armorSetting).checked;
        armorShown = armor;
        fakePlayer.equipStack(EquipmentSlot.HEAD,
            armor ? enchantedArmor(Items.NETHERITE_HELMET) : ItemStack.EMPTY);
        fakePlayer.equipStack(EquipmentSlot.CHEST,
            armor ? enchantedArmor(Items.NETHERITE_CHESTPLATE) : ItemStack.EMPTY);
        fakePlayer.equipStack(EquipmentSlot.LEGS,
            armor ? enchantedArmor(Items.NETHERITE_LEGGINGS) : ItemStack.EMPTY);
        fakePlayer.equipStack(EquipmentSlot.FEET,
            armor ? enchantedArmor(Items.NETHERITE_BOOTS) : ItemStack.EMPTY);
    }

    private ItemStack enchantedArmor(Item item) {
        ItemStack stack = new ItemStack(item);
        Registry<Enchantment> enchantments = fakePlayer.getEntityWorld().getRegistryManager()
            .getOrThrow(RegistryKeys.ENCHANTMENT);
        enchant(stack, enchantments, Enchantments.PROTECTION, armorProtectionLevel);
        enchant(stack, enchantments, Enchantments.UNBREAKING, armorUnbreakingLevel);
        enchant(stack, enchantments, Enchantments.THORNS, armorThornsLevel);
        enchant(stack, enchantments, Enchantments.MENDING, armorMendingLevel);
        return stack;
    }

    private void enchant(ItemStack stack, Registry<Enchantment> enchantments,
        RegistryKey<Enchantment> enchantment, int level) {
        stack.addEnchantment(enchantments.getEntry(enchantments.get(enchantment)), level);
    }

    private void remove(MinecraftClient client) {
        if (fakePlayer != null) {
            if (activeWorld != null && !fakePlayer.isRemoved()) {
                activeWorld.removeEntity(fakePlayer.getId(), Entity.RemovalReason.DISCARDED);
            }

            fakePlayer = null;
        }

        tabListEntry = null;
        activeWorld = null;
    }
}
