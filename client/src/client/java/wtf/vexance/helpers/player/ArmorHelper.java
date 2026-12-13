package wtf.vexance.helpers.player;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import wtf.vexance.helpers.inventory.InventoryHelper;

public final class ArmorHelper {
    public static final EquipmentSlot[] armorSlots = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private ArmorHelper() {
    }

    public static ItemStack equipped(LivingEntity entity, EquipmentSlot slot) {
        return entity == null ? ItemStack.EMPTY : entity.getEquippedStack(slot);
    }

    public static List<ItemStack> armor(LivingEntity entity) {
        List<ItemStack> pieces = new ArrayList<>(armorSlots.length);

        for (EquipmentSlot slot : armorSlots) {
            pieces.add(equipped(entity, slot));
        }

        return pieces;
    }

    public static boolean hasTotem(LivingEntity entity) {
        return entity != null && entity.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
    }

    public static int totemCount(PlayerInventory inventory) {
        return InventoryHelper.count(inventory, Items.TOTEM_OF_UNDYING);
    }

    public static float durabilityRatio(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageable()
            || stack.getMaxDamage() <= 0) {
            return 1.0F;
        }

        return 1.0F - stack.getDamage() / (float) stack.getMaxDamage();
    }

    public static int remainingDurability(ItemStack stack) {
        if (stack == null || !stack.isDamageable()) {
            return 0;
        }

        return stack.getMaxDamage() - stack.getDamage();
    }

    public static float armorValue(LivingEntity entity) {
        return entity == null ? 0.0F : entity.getArmor();
    }

    public static ItemStack weakestPiece(LivingEntity entity) {
        ItemStack weakest = ItemStack.EMPTY;
        float weakestRatio = Float.MAX_VALUE;

        for (ItemStack piece : armor(entity)) {
            if (piece.isEmpty() || !piece.isDamageable()) {
                continue;
            }

            float ratio = durabilityRatio(piece);

            if (ratio < weakestRatio) {
                weakestRatio = ratio;
                weakest = piece;
            }
        }

        return weakest;
    }

    public static boolean hasLowDurability(LivingEntity entity, int threshold) {
        for (ItemStack piece : armor(entity)) {
            if (piece.isDamageable() && remainingDurability(piece) <= threshold) {
                return true;
            }
        }

        return false;
    }

    public static double protection(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0.0D;
        }

        AttributeModifiersComponent modifiers = stack.get(
            DataComponentTypes.ATTRIBUTE_MODIFIERS);

        if (modifiers == null) {
            return 0.0D;
        }

        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        EquipmentSlot slot = equippable == null ? EquipmentSlot.CHEST : equippable.slot();
        return modifiers.applyOperations(EntityAttributes.ARMOR, 0.0D, slot);
    }

    public static int bestSlot(PlayerInventory inventory, EquipmentSlot equipmentSlot) {
        int best = PlayerInventory.NOT_FOUND;
        double bestScore = -1.0D;

        for (int slot = 0; slot < PlayerInventory.MAIN_SIZE; slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isEmpty()) {
                continue;
            }

            EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);

            if (equippable == null || equippable.slot() != equipmentSlot) {
                continue;
            }

            double score = protection(stack) + durabilityRatio(stack);

            if (score > bestScore) {
                bestScore = score;
                best = slot;
            }
        }

        return best;
    }
}
