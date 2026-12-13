package wtf.vexance.helpers.inventory;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;

public final class SlotHelper {
    public static final int hotbarScreenStart = PlayerScreenHandler.HOTBAR_START;
    public static final int armorScreenStart = PlayerScreenHandler.EQUIPMENT_START;
    public static final int offhandScreenSlot = PlayerScreenHandler.OFFHAND_ID;

    private SlotHelper() {
    }

    public static int hotbarScreenSlot(int hotbarIndex) {
        return hotbarScreenStart + hotbarIndex;
    }

    public static int toScreenSlot(int inventorySlot) {
        if (inventorySlot < PlayerInventory.HOTBAR_SIZE) {
            return hotbarScreenSlot(inventorySlot);
        }

        if (inventorySlot < PlayerInventory.MAIN_SIZE) {
            return inventorySlot;
        }

        EquipmentSlot equipmentSlot = equipmentSlot(inventorySlot);
        return equipmentSlot == null ? inventorySlot : armorScreenSlot(equipmentSlot);
    }

    public static int toInventorySlot(int screenSlot) {
        if (isHotbarScreenSlot(screenSlot)) {
            return screenSlot - hotbarScreenStart;
        }

        if (screenSlot == offhandScreenSlot) {
            return PlayerInventory.OFF_HAND_SLOT;
        }

        if (screenSlot >= armorScreenStart && screenSlot < armorScreenStart + 4) {
            return PlayerInventory.MAIN_SIZE + (screenSlot - armorScreenStart);
        }

        return screenSlot;
    }

    public static boolean isHotbarScreenSlot(int screenSlot) {
        return screenSlot >= hotbarScreenStart
            && screenSlot < hotbarScreenStart + PlayerInventory.HOTBAR_SIZE;
    }

    public static int armorScreenSlot(EquipmentSlot equipmentSlot) {
        return switch (equipmentSlot) {
            case HEAD -> armorScreenStart;
            case CHEST -> armorScreenStart + 1;
            case LEGS -> armorScreenStart + 2;
            case FEET -> armorScreenStart + 3;
            case OFFHAND -> offhandScreenSlot;
            default -> -1;
        };
    }

    public static EquipmentSlot equipmentSlot(int inventorySlot) {
        return switch (inventorySlot - PlayerInventory.MAIN_SIZE) {
            case 0 -> EquipmentSlot.HEAD;
            case 1 -> EquipmentSlot.CHEST;
            case 2 -> EquipmentSlot.LEGS;
            case 3 -> EquipmentSlot.FEET;
            case 4 -> EquipmentSlot.OFFHAND;
            default -> null;
        };
    }
}
