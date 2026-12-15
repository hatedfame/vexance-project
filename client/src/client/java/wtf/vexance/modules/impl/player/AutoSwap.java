package wtf.vexance.modules.impl.player;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import net.minecraft.util.PlayerInput;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.AutoSwapScreen;

public final class AutoSwap extends Module {
    public static final int maxEntries = 8;

    private static final int openSetting = 0;
    private static final int modeSetting = 1;
    private static final int delaySetting = 2;
    private static final String legitMode = "Legit";
    private static final int offhandSwapButton = 40;
    private static final int offhandSlot = 40;
    private static final String fileName = "autoswap.json";

    public record WheelEntry(String itemId, String customName) {
    }

    private final List<WheelEntry> wheel = new ArrayList<>();
    private boolean wasHeld;
    private boolean loaded;
    private boolean frozen;
    private long unfreezeAtNanos;
    private float lockedYaw;
    private float lockedPitch;

    public AutoSwap() {
        super(3, "AutoSwap", "Колесо свапа предмета в запасной руке", 0xE5C3, false,
            Setting.bind("Открывать", -4),
            Setting.choice("Режим", "Legit", "Legit", "Rage"),
            Setting.slider("Задержка", 50.0F, 800.0F, 10.0F, 250.0F, "мс"));

        settings.get(2).visibleWhen(() -> settings.get(modeSetting).selected.contains(legitMode));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ensureLoaded();

        if (frozen) {
            applyFreeze(client);
        }

        if (!enabled || client.player == null || client.world == null
            || client.currentScreen != null) {
            wasHeld = false;
            return;
        }

        boolean held = bindHeld(client);

        if (held && !wasHeld) {
            client.setScreen(new AutoSwapScreen(this));
        }

        wasHeld = held;
    }

    public boolean bindHeld(MinecraftClient client) {
        int code = settings.get(openSetting).code;

        if (code >= 0) {
            return InputUtil.isKeyPressed(client.getWindow(), code);
        }

        int button = -1 - code;
        return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
    }

    public List<WheelEntry> entries() {
        return wheel;
    }

    public WheelEntry entryAt(int index) {
        return index >= 0 && index < wheel.size() ? wheel.get(index) : null;
    }

    public ItemStack representativeStack(WheelEntry entry) {
        ItemStack found = findInInventory(entry, true);

        if (found != null) {
            return found;
        }

        Item item = Registries.ITEM.get(Identifier.of(entry.itemId()));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    public void confirmSelection(int hovered, boolean deleteMode) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null) {
            return;
        }

        if (hovered >= 0 && hovered < wheel.size()) {
            if (deleteMode) {
                removeEntry(hovered);
                return;
            }

            if (isLegit()) {
                lockedYaw = client.player.getYaw();
                lockedPitch = client.player.getPitch();
                frozen = true;
                swapToIndex(hovered);
                float baseDelay = settings.get(delaySetting).number;
                float factor = 0.8F + ThreadLocalRandom.current().nextFloat() * 0.4F;
                unfreezeAtNanos = System.nanoTime()
                    + (long) (baseDelay * factor * 1_000_000.0D);
            } else {
                swapToIndex(hovered);
            }

            return;
        }

        addCurrentHandItem();
    }

    public void swapToIndex(int index) {
        MinecraftClient client = MinecraftClient.getInstance();
        WheelEntry entry = entryAt(index);

        if (client.player == null || client.interactionManager == null || entry == null) {
            return;
        }

        PlayerInventory inventory = client.player.getInventory();

        for (int slot = 0; slot < inventory.size(); slot++) {
            if (slot == offhandSlot || !matches(inventory.getStack(slot), entry)) {
                continue;
            }

            int handlerSlot = slot < 9 ? slot + 36 : slot <= 35 ? slot : slot - 31;
            client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                handlerSlot, offhandSwapButton, SlotActionType.SWAP, client.player);
            return;
        }
    }

    public void removeEntry(int index) {
        if (index < 0 || index >= wheel.size()) {
            return;
        }

        wheel.remove(index);
        saveWheel();
    }

    public void addCurrentHandItem() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || wheel.size() >= maxEntries) {
            return;
        }

        ItemStack hand = client.player.getMainHandStack();

        if (hand.isEmpty()) {
            return;
        }

        String customName = hand.get(DataComponentTypes.CUSTOM_NAME) != null
            ? hand.getName().getString() : "";
        WheelEntry entry = new WheelEntry(
            Registries.ITEM.getId(hand.getItem()).toString(), customName);

        if (wheel.contains(entry)) {
            return;
        }

        wheel.add(entry);
        saveWheel();
    }

    private boolean isLegit() {
        return legitMode.equals(settings.get(modeSetting).selected.get(0));
    }

    private void applyFreeze(MinecraftClient client) {
        if (client.player == null) {
            frozen = false;
            return;
        }

        client.player.input.playerInput = PlayerInput.DEFAULT;
        client.player.setVelocity(0.0, client.player.getVelocity().y, 0.0);
        client.player.setYaw(lockedYaw);
        client.player.setPitch(lockedPitch);

        if (System.nanoTime() >= unfreezeAtNanos) {
            frozen = false;
        }
    }

    private ItemStack findInInventory(WheelEntry entry, boolean includeOffhand) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || entry == null) {
            return null;
        }

        PlayerInventory inventory = client.player.getInventory();

        for (int slot = 0; slot < inventory.size(); slot++) {
            if (!includeOffhand && slot == offhandSlot) {
                continue;
            }

            ItemStack stack = inventory.getStack(slot);

            if (matches(stack, entry)) {
                return stack;
            }
        }

        return null;
    }

    private boolean matches(ItemStack stack, WheelEntry entry) {
        return !stack.isEmpty()
            && Registries.ITEM.getId(stack.getItem()).toString().equals(entry.itemId())
            && (entry.customName().isEmpty()
                || stack.getName().getString().equals(entry.customName()));
    }

    private void ensureLoaded() {
        if (loaded) {
            return;
        }

        loaded = true;

        try {
            Path file = wheelFile();

            if (!Files.isRegularFile(file)) {
                return;
            }

            JsonElement root = JsonParser.parseString(
                Files.readString(file, StandardCharsets.UTF_8));

            if (root == null || !root.isJsonArray()) {
                return;
            }

            List<JsonObject> objects = new ArrayList<>();

            for (JsonElement element : root.getAsJsonArray()) {
                if (element.isJsonObject() && element.getAsJsonObject().has("id")) {
                    objects.add(element.getAsJsonObject());
                }
            }

            objects.sort(Comparator.comparingInt(object ->
                object.has("slot") ? object.get("slot").getAsInt() : 0));

            for (JsonObject object : objects) {
                if (wheel.size() >= maxEntries) {
                    break;
                }

                String name = object.has("name") ? object.get("name").getAsString() : "";
                wheel.add(new WheelEntry(object.get("id").getAsString(), name));
            }
        } catch (Exception ignored) {
        }
    }

    private void saveWheel() {
        try {
            JsonArray array = new JsonArray();

            for (WheelEntry entry : wheel) {
                JsonObject object = new JsonObject();
                object.addProperty("id", entry.itemId());
                object.addProperty("name", entry.customName());
                array.add(object);
            }

            Path file = wheelFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, array.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static Path wheelFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("vexance").resolve(fileName);
    }
}
