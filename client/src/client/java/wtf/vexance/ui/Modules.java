package wtf.vexance.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.Category;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.impl.combat.AimAssist;
import wtf.vexance.modules.impl.combat.AutoClicker;
import wtf.vexance.modules.impl.combat.AutoSoup;
import wtf.vexance.modules.impl.combat.AutoTotem;
import wtf.vexance.modules.impl.combat.BackTrack;
import wtf.vexance.modules.impl.combat.Aura;
import wtf.vexance.modules.impl.combat.ElytraTarget;
import wtf.vexance.modules.impl.combat.HitboxExpand;
import wtf.vexance.modules.impl.combat.NeuroAura;
import wtf.vexance.modules.impl.combat.Reach;
import wtf.vexance.modules.impl.combat.TriggerBot;
import wtf.vexance.modules.impl.combat.Velocity;
import wtf.vexance.modules.impl.hud.Hud;
import wtf.vexance.modules.impl.hud.HitMarkerModule;
import wtf.vexance.modules.impl.hud.HotBar;
import wtf.vexance.modules.impl.hud.TntTimer;
import wtf.vexance.modules.impl.movement.ElytraFly;
import wtf.vexance.modules.impl.movement.FastClimb;
import wtf.vexance.modules.impl.movement.Flight;
import wtf.vexance.modules.impl.movement.Jesus;
import wtf.vexance.modules.impl.movement.NoFall;
import wtf.vexance.modules.impl.movement.NoSlow;
import wtf.vexance.modules.impl.movement.Phase;
import wtf.vexance.modules.impl.movement.SafeWalk;
import wtf.vexance.modules.impl.movement.Speed;
import wtf.vexance.modules.impl.movement.Spider;
import wtf.vexance.modules.impl.player.AutoEat;
import wtf.vexance.modules.impl.player.AttackRange;
import wtf.vexance.modules.impl.player.ChinaHat;
import wtf.vexance.modules.impl.player.AutoSwap;
import wtf.vexance.modules.impl.player.ClickPearl;
import wtf.vexance.modules.impl.player.FakeDonate;
import wtf.vexance.modules.impl.pve.BaseFinder;
import wtf.vexance.modules.impl.pve.ClanUpgrade;
import wtf.vexance.modules.impl.player.Fullbright;
import wtf.vexance.modules.impl.player.Irc;
import wtf.vexance.modules.impl.player.MissDetector;
import wtf.vexance.modules.impl.player.NoDelay;
import wtf.vexance.modules.impl.player.NoJumpDelay;
import wtf.vexance.modules.impl.player.ShulkerPreview;
import wtf.vexance.modules.impl.player.Sprint;
import wtf.vexance.modules.impl.render.Atmosphere;
import wtf.vexance.modules.impl.render.Chams;
import wtf.vexance.modules.impl.render.Crosshair;
import wtf.vexance.modules.impl.render.Esp;
import wtf.vexance.modules.impl.render.Nametag;
import wtf.vexance.modules.impl.combat.AimAssist;
import wtf.vexance.modules.impl.render.HandShader;
import wtf.vexance.render.handfx.HandAnchors;
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.modules.impl.render.JumpCircle;
import wtf.vexance.modules.impl.render.Optimization;
import wtf.vexance.modules.impl.render.Removals;
import wtf.vexance.modules.impl.render.Sky;
import wtf.vexance.modules.impl.render.Trail;
import wtf.vexance.modules.impl.render.TargetEsp;
import wtf.vexance.modules.impl.render.Trajectory;
import wtf.vexance.modules.impl.render.Sounds;
import wtf.vexance.modules.impl.render.VolumetricFog;
import wtf.vexance.modules.impl.world.CameraClip;
import wtf.vexance.modules.impl.world.FakePlayer;
import wtf.vexance.modules.impl.world.NoWeather;
import wtf.vexance.modules.impl.world.Freecam;
import wtf.vexance.modules.impl.world.FtRegions;
import wtf.vexance.modules.impl.world.Hitboxes;
import wtf.vexance.Vexance;
import wtf.vexance.modules.impl.world.KillEffect;
import wtf.vexance.modules.impl.world.Particles;

public final class Modules {
    public static final List<Category> categories = new ArrayList<>();
    public static final List<Module> all = new ArrayList<>();

    public static Module aura;
    public static Module neuroAura;
    public static Module elytraTarget;
    public static Module autoTotem;
    public static Module autoSoup;
    public static Module autoClicker;
    public static Module backTrack;
    public static Module reach;
    public static final Module velocity;
    public static final Module hitboxExpand;
    public static final Module triggerBot;
    public static final Module aimAssist;
    public static final Module speed;
    public static final Module elytraFly;
    public static final Module flight;
    public static final Module safeWalk;
    public static final Module noSlow;
    public static final Module fastClimb;
    public static final Module spider;
    public static final Module jesus;
    public static final Module noFall;
    public static final Module phase;
    public static final Module hud;
    public static final Module hotBar;
    public static final Module hitMarker;
    public static final Module tntTimer;
    public static final Module sprint;
    public static final Module noJumpDelay;
    public static final Module noDelay;
    public static final Module fullbright;
    public static final Module irc;
    public static final Module autoEat;
    public static final Module missDetector;
    public static final Module attackRange;
    public static final Module chinaHat;
    public static final Module autoSwap;
    public static final Module clickPearl;
    public static final Module shulkerPreview;
    public static final Module fakeDonate;
    public static final Module particles;
    public static final Module killEffect;
    public static final Module hitboxes;
    public static final Module ftRegions;
    public static final Module freecam;
    public static final Module cameraClip;
    public static final Module noWeather;
    public static final Module fakePlayer;
    public static final Module crosshair;
    public static final Module removals;
    public static final Module optimization;
    public static final Module jumpCircle;
    public static final Module trail;
    public static final Module trajectory;
    public static final Module targetEsp;
    public static final Module sky;
    public static final Module volumetricFog;
    public static final Module esp;
    public static final Module nametag;
    public static final Module chams;
    public static final Module atmosphere;
    public static final Module handShader;
    public static final Module sounds;
    public static final Module clanUpgrade;
    public static final Module baseFinder;
    public static final int espCategory;

    static {
        categories.add(new Category("Combat", glyph(0xE64C)));
        categories.add(new Category("Movement", glyph(0xE275)));
        categories.add(new Category("HUD", glyph(0xE3A1)));
        categories.add(new Category("Player", glyph(0xE6DD)));
        categories.add(new Category("World", glyph(0xE31F)));
        categories.add(new Category("Render", glyph(0xE02C)));
        categories.add(new Category("PvE", glyph(0xE4D4)));
        categories.add(new Category("Esp", glyph(0xE26B)));
        espCategory = categories.size() - 1;

        aura = register(Aura.instance);
        if (Vexance.neuroAuraEnabled) {
            neuroAura = register(NeuroAura.instance);
        }
        elytraTarget = register(new ElytraTarget());
        velocity = register(new Velocity());
        hitboxExpand = register(new HitboxExpand());
        triggerBot = register(new TriggerBot());
        aimAssist = register(new AimAssist());
        autoTotem = register(AutoTotem.instance);
        autoSoup = register(AutoSoup.instance);
        autoClicker = register(AutoClicker.instance);
        backTrack = register(BackTrack.instance);
        reach = register(Reach.instance);
        speed = register(new Speed());
        elytraFly = register(new ElytraFly());
        flight = register(Flight.instance);
        safeWalk = register(SafeWalk.instance);
        noSlow = register(NoSlow.instance);
        fastClimb = register(FastClimb.instance);
        spider = register(Spider.instance);
        jesus = register(Jesus.instance);
        noFall = register(NoFall.instance);
        phase = register(Phase.instance);
        hud = register(new Hud());
        hotBar = register(new HotBar());
        hitMarker = register(HitMarkerModule.instance);
        tntTimer = register(new TntTimer());
        sprint = register(new Sprint());
        noJumpDelay = register(NoJumpDelay.instance);
        noDelay = register(NoDelay.instance);
        fullbright = register(new Fullbright());
        irc = new Irc();
        all.add(irc);
        autoEat = register(AutoEat.instance);
        missDetector = register(new MissDetector());
        attackRange = register(new AttackRange());
        chinaHat = register(new ChinaHat());
        autoSwap = register(new AutoSwap());
        clickPearl = register(new ClickPearl());
        shulkerPreview = register(new ShulkerPreview());
        fakeDonate = register(new FakeDonate());
        particles = register(new Particles());
        killEffect = register(new KillEffect());
        hitboxes = register(new Hitboxes());
        ftRegions = register(new FtRegions());
        freecam = register(Freecam.instance);
        cameraClip = register(CameraClip.instance);
        noWeather = register(NoWeather.instance);
        fakePlayer = register(new FakePlayer());
        crosshair = register(new Crosshair());
        removals = register(new Removals());
        optimization = register(new Optimization());
        jumpCircle = register(new JumpCircle());
        trail = register(new Trail());
        trajectory = register(new Trajectory());
        targetEsp = register(new TargetEsp());
        sounds = register(new Sounds());
        sky = register(new Sky());
        volumetricFog = register(new VolumetricFog());
        esp = register(new Esp());
        nametag = register(new Nametag());
        chams = register(new Chams());
        atmosphere = register(new Atmosphere());
        handShader = register(new HandShader());
        clanUpgrade = register(new ClanUpgrade());
        baseFinder = register(new BaseFinder());
    }

    private Modules() {
    }

    private static <T extends Module> T register(T module) {
        categories.get(module.category).modules.add(module);
        all.add(module);
        return module;
    }

    public static List<Module> visible(int category, String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<Module> result = new ArrayList<>();

        for (Module module : categories.get(category).modules) {
            if (needle.isEmpty() || module.name.toLowerCase(Locale.ROOT).contains(needle)
                || module.description.toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(module);
            }
        }

        return result;
    }

    public static void tick(MinecraftClient client) {
        boolean interactive = client.currentScreen == null;

        for (Module module : all) {
            if (module.bind > 0) {
                boolean down = InputUtil.isKeyPressed(client.getWindow(), module.bind);

                if (down && !module.bindDown && interactive) {
                    module.enabled = !module.enabled;
                    VexanceSounds.moduleToggle(module.enabled);
                }

                module.bindDown = down;
            }

            module.tick(client);
        }
    }

    public static void preTick(MinecraftClient client) {
        for (Module module : all) {
            module.preTick(client);
        }
    }

    public static void afterEntities(WorldRenderContext context) {
        for (Module module : all) {
            if (module.enabled) {
                module.renderWorld(context);
            }
        }
    }

    public static void frame() {
        if (aimAssist instanceof AimAssist module) {
            module.frameAssist();
        }
    }

    public static void drawHandFx() {
        if (handShader instanceof HandShader shader) {
            shader.drawAfterHand();
        }

        HandAnchors.reset();
    }

    public static void endMain(WorldRenderContext context) {
        for (Module module : all) {
            if (module.enabled) {
                module.renderMain(context);
            }
        }
    }

    public static void onAttack(Entity entity) {
        for (Module module : all) {
            module.onAttack(entity);
        }
    }

    private static String glyph(int codepoint) {
        return String.valueOf((char) codepoint);
    }
}
