package wtf.vexance.modules;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.render.Motion;

public abstract class Module {
    public final String name;
    public final String description;
    public final String icon;
    public final int category;
    public final List<Setting> settings = new ArrayList<>();

    public int bind = GLFW.GLFW_KEY_UNKNOWN;
    public boolean enabled;
    public boolean bindDown;
    public boolean expanded;
    public float toggle;
    public float hover;
    public float expand;
    public final Motion.Spring toggleSpring = new Motion.Spring();
    public final Motion.Spring expandSpring = new Motion.Spring();

    protected Module(int category, String name, String description, int icon, boolean enabled,
        Setting... settings) {
        this.category = category;
        this.name = name;
        this.description = description;
        this.icon = String.valueOf((char) icon);
        this.enabled = enabled;
        this.toggle = enabled ? 1.0F : 0.0F;
        this.toggleSpring.set(this.toggle);
        this.settings.addAll(List.of(settings));
    }

    public void tick(MinecraftClient client) {
        sync();
    }

    public void preTick(MinecraftClient client) {
    }

    protected void sync() {
    }

    public void renderWorld(WorldRenderContext context) {
    }

    public void renderMain(WorldRenderContext context) {
    }

    public void onAttack(Entity entity) {
    }
}
