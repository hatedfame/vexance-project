package wtf.vexance.modules.impl.pve;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.pathfinder.Pathfinder;
import wtf.vexance.render.Ui;
import wtf.vexance.render.hud.Notifications;

public final class BaseFinder extends Module {
    private static final int icon = 0xE72E;
    private static final int edgeAlpha = 230;
    private static final int lineAlpha = 190;
    private static final int noticeAlpha = 255;
    private static final int chunksPerTick = 8;
    private static final int sectionsPerTick = 8;
    private static final int sectionChunkRadius = 3;
    private static final int rescanInterval = 40;
    private static final int pathRetryInterval = 60;
    private static final int digRetryInterval = 80;
    private static final int digNoticeCooldownTicks = 220;
    private static final int digRadius = 4;
    private static final int digDepthMargin = 6;
    private static final int digStep = 8;
    private static final int maxBoxes = 512;
    private static final float edgeWidth = 1.5F;
    private static final float lineWidth = 1.2F;
    private static final double boxPadding = 0.002;
    private static final double clusterRadius = 48.0;
    private static final int clusterCell = 64;
    private static final String targetIds = String.join(",", List.of(
        "minecraft:shulker_box", "minecraft:beacon", "minecraft:ender_chest",
        "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel",
        "minecraft:brewing_stand", "minecraft:enchanting_table", "minecraft:hopper",
        "minecraft:respawn_anchor", "minecraft:lodestone", "minecraft:conduit",
        "minecraft:nether_portal", "minecraft:end_portal_frame",
        "minecraft:crafting_table", "minecraft:anvil", "minecraft:bookshelf",
        "minecraft:sponge", "minecraft:iron_door", "minecraft:tnt",
        "minecraft:diamond_block", "minecraft:netherite_block"));

    private final Map<Long, Set<BlockPos>> foundByChunk = new HashMap<>();
    private final Set<Long> blockEntityScanned = new HashSet<>();
    private final Set<Long> sectionScanned = new HashSet<>();
    private final Set<Long> queuedChunks = new HashSet<>();
    private final Set<Long> notifiedClusters = new HashSet<>();
    private final Set<Long> completedClusters = new HashSet<>();
    private final Map<Long, Set<Integer>> scannedSections = new HashMap<>();
    private final ArrayDeque<Long> chunkQueue = new ArrayDeque<>();
    private final ArrayDeque<SectionRef> sectionQueue = new ArrayDeque<>();
    private final Set<SectionRef> queuedSections = new HashSet<>();
    private Set<Block> targets = Set.of();
    private String parsedText;
    private ClientWorld scannedWorld;
    private BlockPos pathTarget;
    private boolean needsRescan = true;
    private boolean pathing;
    private int refreshCooldown;
    private int noticeCooldown;
    private int pathRetryCooldown;
    private int pathNoticeCooldown;
    private boolean digging;
    private int digPhase;
    private BlockPos digTarget;
    private BlockPos digAnchor;
    private Direction digDirection;
    private int digRetryCooldown;
    private int digNoticeCooldown;
    private int digSearchY;

    public BaseFinder() {
        super(6, "BaseFinder", "Ищет базы по целевым блокам", icon, false,
            Setting.block("Блоки", targetIds),
            Setting.slider("Радиус", 16.0F, 512.0F, 16.0F, 192.0F, "блоков"),
            Setting.check("Заливка", true),
            Setting.check("Трассеры", false),
            Setting.check("Автопуть к базе", false),
            Setting.color("Цвет", 0xFF8B7BFF),
            Setting.check("Выключать у базы", true),
            Setting.slider("Дистанция подхода", 2.0F, 24.0F, 1.0F, 8.0F, "блоков"),
            Setting.slider("Дальность отрисовки", 32.0F, 512.0F, 16.0F, 256.0F, "блоков"),
            Setting.slider("Мин. дистанция пути", 0.0F, 256.0F, 4.0F, 12.0F, "блоков"),
            Setting.check("Копать если база не видна", false));

        settings.get(6).visibleWhen(() -> settings.get(4).checked);
        settings.get(7).visibleWhen(() -> settings.get(4).checked);
        settings.get(9).visibleWhen(() -> settings.get(4).checked);
        settings.get(10).visibleWhen(() -> settings.get(4).checked);
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!enabled || client.world == null || client.player == null) {
            stopPathing();
            stopDigging();
            clearScan();
            return;
        }

        if (client.world != scannedWorld) {
            completedClusters.clear();
            clearScan();
            scannedWorld = client.world;
        }

        parseTargets();

        if (needsRescan || refreshCooldown++ >= rescanInterval) {
            refreshCooldown = 0;
            refreshQueue(client);
        }

        if (noticeCooldown > 0) {
            noticeCooldown--;
        }

        if (pathRetryCooldown > 0) {
            pathRetryCooldown--;
        }

        if (pathNoticeCooldown > 0) {
            pathNoticeCooldown--;
        }

        if (digRetryCooldown > 0) {
            digRetryCooldown--;
        }

        if (digNoticeCooldown > 0) {
            digNoticeCooldown--;
        }

        scanChunks(client);
        scanSections(client);
        updatePath(client);
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || targets.isEmpty()) {
            return;
        }

        List<Box> boxes = visibleBoxes(client);

        if (boxes.isEmpty()) {
            return;
        }

        DrawStyle style = boxStyle();

        for (Box box : boxes) {
            GizmoDrawing.box(box, style);
        }

        if (settings.get(3).checked) {
            drawTracers(client, boxes);
        }
    }

    private void parseTargets() {
        String text = settings.get(0).text;

        if (text.equals(parsedText)) {
            return;
        }

        parsedText = text;
        Set<Block> parsed = new HashSet<>();

        for (String entry : text.split(",")) {
            String id = entry.trim();

            if (id.startsWith("b:")) {
                id = id.substring(2);
            }

            Identifier identifier = Identifier.tryParse(id);

            if (identifier == null || !Registries.BLOCK.containsId(identifier)) {
                continue;
            }

            Block block = Registries.BLOCK.get(identifier);
            parsed.add(block);

            if (block instanceof ShulkerBoxBlock) {
                for (Block candidate : Registries.BLOCK) {
                    if (candidate instanceof ShulkerBoxBlock) {
                        parsed.add(candidate);
                    }
                }
            }
        }

        targets = parsed;
        needsRescan = true;
    }

    private void refreshQueue(MinecraftClient client) {
        if (needsRescan) {
            clearScan();
            needsRescan = false;
        }

        BlockPos playerPos = client.player.getBlockPos();
        int centerChunkX = playerPos.getX() >> 4;
        int centerChunkZ = playerPos.getZ() >> 4;
        int chunkRadius = Math.max(1,
            (int) Math.ceil(settings.get(1).number / 16.0F));

        foundByChunk.keySet()
            .removeIf(key -> outOfRange(key, centerChunkX, centerChunkZ, chunkRadius));
        blockEntityScanned.removeIf(
            key -> outOfRange(key, centerChunkX, centerChunkZ, chunkRadius));
        sectionScanned.removeIf(
            key -> outOfRange(key, centerChunkX, centerChunkZ, chunkRadius));
        queuedChunks.removeIf(
            key -> outOfRange(key, centerChunkX, centerChunkZ, chunkRadius));
        scannedSections.keySet().removeIf(
            key -> outOfRange(key, centerChunkX, centerChunkZ, chunkRadius));
        chunkQueue.removeIf(
            key -> outOfRange(key, centerChunkX, centerChunkZ, chunkRadius));
        sectionQueue.removeIf(ref -> outOfRange(ref.chunkKey(), centerChunkX, centerChunkZ,
            chunkRadius));
        queuedSections.removeIf(ref -> outOfRange(ref.chunkKey(), centerChunkX, centerChunkZ,
            chunkRadius));

        List<Long> loaded = new ArrayList<>();

        for (int deltaX = -chunkRadius; deltaX <= chunkRadius; deltaX++) {
            for (int deltaZ = -chunkRadius; deltaZ <= chunkRadius; deltaZ++) {
                int chunkX = centerChunkX + deltaX;
                int chunkZ = centerChunkZ + deltaZ;

                if (!isLoaded(client, chunkX, chunkZ)) {
                    continue;
                }

                long key = ChunkPos.toLong(chunkX, chunkZ);
                int distance = chunkDistance(key, centerChunkX, centerChunkZ);

                if (!blockEntityScanned.contains(key) && queuedChunks.add(key)) {
                    loaded.add(key);
                }

                if (!sectionScanned.contains(key)
                    && Math.abs(deltaX) <= sectionChunkRadius
                    && Math.abs(deltaZ) <= sectionChunkRadius) {
                    enqueueSections(client, chunkX, chunkZ, key);
                }
            }
        }

        loaded.sort(Comparator.comparingInt(key -> chunkDistance(key, centerChunkX, centerChunkZ)));
        chunkQueue.addAll(loaded);
    }

    private void enqueueSections(MinecraftClient client, int chunkX, int chunkZ, long key) {
        Chunk chunk = client.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);

        if (chunk == null) {
            return;
        }

        Set<Integer> done = scannedSections.computeIfAbsent(key, ignored -> new HashSet<>());
        int count = chunk.getSectionArray().length;

        for (int index = 0; index < count; index++) {
            SectionRef ref = new SectionRef(key, chunkX, chunkZ, index);

            if (!done.contains(index) && queuedSections.add(ref)) {
                sectionQueue.add(ref);
            }
        }
    }

    private void scanChunks(MinecraftClient client) {
        if (targets.isEmpty()) {
            return;
        }

        for (int scanned = 0; scanned < chunksPerTick && !chunkQueue.isEmpty(); scanned++) {
            long key = chunkQueue.removeFirst();
            queuedChunks.remove(key);

            int chunkX = ChunkPos.getPackedX(key);
            int chunkZ = ChunkPos.getPackedZ(key);
            Chunk chunk = client.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);

            if (chunk == null) {
                continue;
            }

            blockEntityScanned.add(key);

            if (!(chunk instanceof WorldChunk worldChunk)) {
                continue;
            }

            List<BlockPos> hits = scanBlockEntities(client, worldChunk);

            if (!hits.isEmpty()) {
                addHits(key, hits);
            }
        }
    }

    private void scanSections(MinecraftClient client) {
        if (targets.isEmpty()) {
            return;
        }

        for (int scanned = 0; scanned < sectionsPerTick && !sectionQueue.isEmpty(); scanned++) {
            SectionRef ref = sectionQueue.removeFirst();
            queuedSections.remove(ref);

            Chunk chunk = client.world.getChunk(ref.chunkX(), ref.chunkZ(), ChunkStatus.FULL, false);

            if (chunk == null) {
                continue;
            }

            ChunkSection[] sections = chunk.getSectionArray();
            List<BlockPos> hits = new ArrayList<>();

            if (ref.index() < sections.length) {
                scanSection(chunk, sections[ref.index()], ref.index(), hits);
            }

            if (!hits.isEmpty()) {
                addHits(ref.chunkKey(), hits);
            }

            int progress = scannedSections.getOrDefault(ref.chunkKey(), Set.of()).size();
            scannedSections.computeIfAbsent(ref.chunkKey(), ignored -> new HashSet<>())
                .add(ref.index());
            progress++;

            if (progress >= sections.length) {
                scannedSections.remove(ref.chunkKey());
                sectionScanned.add(ref.chunkKey());
            }
        }
    }

    private List<BlockPos> scanBlockEntities(MinecraftClient client, WorldChunk chunk) {
        List<BlockPos> hits = new ArrayList<>();

        for (BlockPos pos : chunk.getBlockEntities().keySet()) {
            if (targets.contains(client.world.getBlockState(pos).getBlock())) {
                hits.add(pos.toImmutable());
            }
        }

        return hits;
    }

    private void scanSection(Chunk chunk, ChunkSection section, int index, List<BlockPos> hits) {
        if (section == null || section.isEmpty()) {
            return;
        }

        ChunkPos chunkPos = chunk.getPos();
        int sectionY = chunk.getBottomY() + (index << 4);

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    if (targets.contains(section.getBlockState(x, y, z).getBlock())) {
                        hits.add(new BlockPos((chunkPos.x << 4) + x, sectionY + y,
                            (chunkPos.z << 4) + z));
                    }
                }
            }
        }
    }

    private void addHits(long chunkKey, List<BlockPos> hits) {
        Set<BlockPos> known = foundByChunk.computeIfAbsent(chunkKey, key -> new HashSet<>());
        BlockPos fresh = null;

        for (BlockPos pos : hits) {
            if (known.add(pos)) {
                fresh = pos;
            }
        }

        if (fresh == null || noticeCooldown > 0) {
            return;
        }

        BaseStats stats = baseStats(fresh);

        if (stats.chests + stats.shulkers == 0) {
            return;
        }

        long cluster = clusterKey(fresh);

        if (!notifiedClusters.add(cluster)) {
            return;
        }

        noticeCooldown = rescanInterval;
        notifyBase(fresh, stats);
    }

    private void notifyBase(BlockPos origin, BaseStats stats) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null) {
            return;
        }

        int distance = (int) Math.round(
            Math.sqrt(client.player.getBlockPos().getSquaredDistance(origin)));
        String message = "База в " + distance + " м: сундуков " + stats.chests
            + ", шалкеров " + stats.shulkers + " · " + formatScore(stats.score) + "/10";
        Notifications.post((char) icon, Ui.withAlpha(settings.get(5).color, noticeAlpha),
            message);
    }

    private BaseStats baseStats(BlockPos origin) {
        int chests = 0;
        int shulkers = 0;
        double weight = 0.0;

        for (BlockPos pos : clusterHits(origin)) {
            BlockState state = MinecraftClient.getInstance().world.getBlockState(pos);
            Block block = state.getBlock();

            if (!targets.contains(block)) {
                continue;
            }

            if (block instanceof ShulkerBoxBlock) {
                shulkers++;
            } else if (isChest(block)) {
                chests++;
            }

            weight += blockWeight(block);
        }

        double score = Math.min(10.0, Math.pow(weight, 0.62) * 1.8);
        return new BaseStats(chests, shulkers, Math.round(score * 2.0) / 2.0);
    }

    private String formatScore(double score) {
        return score == Math.rint(score) ? String.valueOf((int) score) : String.valueOf(score);
    }

    private List<BlockPos> clusterHits(BlockPos origin) {
        List<BlockPos> cluster = new ArrayList<>();
        double radiusSquared = clusterRadius * clusterRadius;
        long originKey = clusterKey(origin);

        for (Set<BlockPos> hits : foundByChunk.values()) {
            for (BlockPos pos : hits) {
                if (clusterKey(pos) == originKey
                    && origin.getSquaredDistance(pos) <= radiusSquared) {
                    cluster.add(pos);
                }
            }
        }

        return cluster;
    }

    private BlockPos clusterCenter(BlockPos origin) {
        List<BlockPos> cluster = clusterHits(origin);

        if (cluster.isEmpty()) {
            return origin;
        }

        long x = 0;
        long y = 0;
        long z = 0;

        for (BlockPos pos : cluster) {
            x += pos.getX();
            y += pos.getY();
            z += pos.getZ();
        }

        int size = cluster.size();
        return new BlockPos((int) (x / size), (int) (y / size), (int) (z / size));
    }

    private List<Box> visibleBoxes(MinecraftClient client) {
        List<Box> boxes = new ArrayList<>();
        BlockPos playerPos = client.player.getBlockPos();
        double limit = settings.get(8).number;
        double limitSquared = limit * limit;

        for (Set<BlockPos> hits : foundByChunk.values()) {
            for (BlockPos pos : hits) {
                if (playerPos.getSquaredDistance(pos) > limitSquared) {
                    continue;
                }

                BlockState state = client.world.getBlockState(pos);

                if (!targets.contains(state.getBlock()))
                    continue;

                boxes.add(highlightBox(client, pos, state));
            }
        }

        if (boxes.size() > maxBoxes) {
            boxes.sort(Comparator.comparingDouble(box -> box.getCenter().squaredDistanceTo(
                client.player.getEyePos())));
            return new ArrayList<>(boxes.subList(0, maxBoxes));
        }

        return boxes;
    }

    private static Box highlightBox(MinecraftClient client, BlockPos pos, BlockState state) {
        VoxelShape shape = state.getOutlineShape(client.world, pos);

        return shape.isEmpty()
            ? new Box(pos).expand(boxPadding)
            : shape.getBoundingBox().offset(pos).expand(boxPadding);
    }

    private DrawStyle boxStyle() {
        int color = settings.get(5).color;
        int edge = Ui.withAlpha(color, edgeAlpha);

        if (settings.get(2).checked) {
            return DrawStyle.filledAndStroked(edge, edgeWidth, Ui.withAlpha(color, 90));
        }

        return DrawStyle.stroked(edge, edgeWidth);
    }

    private void drawTracers(MinecraftClient client, List<Box> boxes) {
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        int color = Ui.withAlpha(settings.get(5).color, lineAlpha);

        for (Box box : boxes) {
            GizmoDrawing.line(cameraPos, box.getCenter(), color, lineWidth);
        }
    }

    private void updatePath(MinecraftClient client) {
        if (!settings.get(4).checked) {
            pathTarget = null;
            stopPathing();
            stopDigging();
            return;
        }

        if (!Pathfinder.available()) {
            stopPathing();
            stopDigging();
            pathNotice("Путь недоступен: Baritone не загружен");
            return;
        }

        BlockPos playerPos = client.player.getBlockPos();
        int approach = Math.round(settings.get(7).number);

        if (pathTarget != null) {
            stopDigging();

            if (playerPos.getSquaredDistance(pathTarget) <= (double) approach * approach) {
                arrive(client);
                return;
            }

            if (!Pathfinder.isPathing() && pathRetryCooldown == 0) {
                pathRetryCooldown = pathRetryInterval;
                pathing = Pathfinder.pathNear(pathTarget, approach);

                if (!pathing) {
                    pathNotice("Не удалось построить путь к базе");
                }
            }

            return;
        }

        double minimum = settings.get(9).number;
        BlockPos nearest = nearestHit(playerPos, minimum * minimum);

        if (nearest != null) {
            stopDigging();
            pathTarget = nearest.up();
            pathing = Pathfinder.pathNear(pathTarget, approach);

            if (pathing) {
                int distance = (int) Math.round(
                    Math.sqrt(playerPos.getSquaredDistance(pathTarget)));
                pathNotice("Путь к базе: " + distance + " м");
            } else {
                pathTarget = null;
                pathNotice("Не удалось построить путь к базе");
            }

            return;
        }

        stopPathing();

        if (!settings.get(10).checked) {
            stopDigging();
            pathNotice("База для автопути не найдена");
            return;
        }

        updateDigging(client, playerPos);
    }

    private void updateDigging(MinecraftClient client, BlockPos playerPos) {
        if (digPhase == 0 && digRetryCooldown > 0) {
            return;
        }

        if (digPhase == 0) {
            startDescent(client, playerPos);
        } else if (digPhase == 1) {
            updateDescent(client, playerPos);
        } else {
            updateTunnel(playerPos);
        }
    }

    private void startDescent(MinecraftClient client, BlockPos playerPos) {
        if (!digging) {
            digging = true;
            digSearchY = Math.min(playerPos.getY() - digDepthMargin,
                client.world.getHeight() - digDepthMargin - 1);
        }

        int bottom = client.world.getBottomY() + digRadius + 2;

        if (digSearchY < bottom) {
            digNotice("Не нашли сплошной участок под землёй");
            digRetryCooldown = digRetryInterval * 3;
            stopDigging();
            return;
        }

        BlockPos candidate = new BlockPos(playerPos.getX(), digSearchY, playerPos.getZ());

        if (!solidPocket(client, candidate)) {
            digSearchY--;
            return;
        }

        digTarget = candidate;
        digPhase = 1;
        digRetryCooldown = digRetryInterval;
        Pathfinder.pathTo(candidate);
        digNotice("Копаем вниз: " + (playerPos.getY() - digSearchY) + " м");
    }

    private void updateDescent(MinecraftClient client, BlockPos playerPos) {
        if (digTarget == null) {
            stopDigging();
            return;
        }

        if (playerPos.getSquaredDistance(digTarget) <= 4.0D) {
            digDirection = horizontalDirection(client.player.getYaw());
            digAnchor = playerPos.toImmutable().offset(digDirection, digStep);
            digPhase = 2;
            digRetryCooldown = 0;
            digNotice("Копаем прямо в поисках базы");
            return;
        }

        if (!Pathfinder.isPathing() && digRetryCooldown == 0) {
            digRetryCooldown = digRetryInterval;
            Pathfinder.pathTo(digTarget);
        }
    }

    private void updateTunnel(BlockPos playerPos) {
        if (digAnchor == null || digDirection == null) {
            stopDigging();
            return;
        }

        if (nearestHit(playerPos, 4096.0D) != null) {
            digNotice("Нашли базу, прекращаем копать");
            stopDigging();
            return;
        }

        if (playerPos.getSquaredDistance(digAnchor) <= 4.0D) {
            digAnchor = digAnchor.offset(digDirection, digStep);
        }

        if (!Pathfinder.isPathing() && digRetryCooldown == 0) {
            digRetryCooldown = digRetryInterval;
            Pathfinder.tunnelTo(digAnchor);
        }
    }

    private boolean solidPocket(MinecraftClient client, BlockPos center) {
        BlockPos.Mutable cursor = new BlockPos.Mutable();

        for (int offsetX = -digRadius; offsetX <= digRadius; offsetX++) {
            for (int offsetY = -digRadius; offsetY <= digRadius; offsetY++) {
                for (int offsetZ = -digRadius; offsetZ <= digRadius; offsetZ++) {
                    cursor.set(center.getX() + offsetX, center.getY() + offsetY,
                        center.getZ() + offsetZ);

                    if (client.world.getBlockState(cursor).isAir()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static Direction horizontalDirection(float yaw) {
        int sector = Math.floorMod((int) yaw + 45, 360) / 90;

        return switch (sector) {
            case 0 -> Direction.SOUTH;
            case 1 -> Direction.WEST;
            case 2 -> Direction.NORTH;
            default -> Direction.EAST;
        };
    }

    private void digNotice(String message) {
        if (digNoticeCooldown > 0) {
            return;
        }

        digNoticeCooldown = digNoticeCooldownTicks;
        Notifications.post((char) icon, Ui.withAlpha(settings.get(5).color, noticeAlpha),
            message);
    }

    private void stopDigging() {
        if (!digging) {
            return;
        }

        digging = false;
        digPhase = 0;
        digTarget = null;
        digAnchor = null;
        digDirection = null;
        Pathfinder.stop();
    }

    private void pathNotice(String message) {
        if (pathNoticeCooldown > 0) {
            return;
        }

        pathNoticeCooldown = 200;
        Notifications.post((char) icon, Ui.withAlpha(settings.get(5).color, noticeAlpha),
            message);
    }

    private void arrive(MinecraftClient client) {
        BlockPos center = pathTarget;
        stopPathing();
        pathTarget = null;

        if (center != null) {
            completedClusters.add(clusterKey(center));
            BaseStats stats = baseStats(center);
            String message = "База достигнута: сундуков " + stats.chests + ", шалкеров "
                + stats.shulkers + " · " + formatScore(stats.score) + "/10";
            Notifications.post((char) icon, Ui.withAlpha(settings.get(5).color, noticeAlpha),
                message);
        }

        if (settings.get(6).checked) {
            enabled = false;
        }
    }

    private BlockPos nearestHit(BlockPos playerPos, double minDistanceSquared) {
        BlockPos nearestContainer = null;
        BlockPos nearestAny = null;
        double containerDistance = Double.MAX_VALUE;
        double anyDistance = Double.MAX_VALUE;
        MinecraftClient client = MinecraftClient.getInstance();

        for (Set<BlockPos> hits : foundByChunk.values()) {
            for (BlockPos pos : hits) {
                double distance = playerPos.getSquaredDistance(pos);
                Block block = client.world.getBlockState(pos).getBlock();

                if (!targets.contains(block) || distance < minDistanceSquared
                    || completedClusters.contains(clusterKey(pos))) {
                    continue;
                }

                if (distance < anyDistance) {
                    anyDistance = distance;
                    nearestAny = pos;
                }

                if ((block instanceof ShulkerBoxBlock || isChest(block))
                    && distance < containerDistance) {
                    containerDistance = distance;
                    nearestContainer = pos;
                }
            }
        }

        return nearestContainer != null ? nearestContainer : nearestAny;
    }

    private void stopPathing() {
        if (!pathing) {
            return;
        }

        pathing = false;
        Pathfinder.stop();
    }

    private void clearScan() {
        foundByChunk.clear();
        blockEntityScanned.clear();
        sectionScanned.clear();
        queuedChunks.clear();
        scannedSections.clear();
        chunkQueue.clear();
        sectionQueue.clear();
        queuedSections.clear();
        notifiedClusters.clear();
        pathTarget = null;
        pathRetryCooldown = 0;
        refreshCooldown = 0;
        digging = false;
        digPhase = 0;
        digTarget = null;
        digAnchor = null;
        digDirection = null;
        needsRescan = true;
    }

    private static long clusterKey(BlockPos pos) {
        long cellX = Math.floorDiv(pos.getX(), clusterCell);
        long cellZ = Math.floorDiv(pos.getZ(), clusterCell);
        return (cellX & 0xFFFFFFFFL) << 32 | (cellZ & 0xFFFFFFFFL);
    }

    private static boolean isChest(Block block) {
        return block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST
            || block == Blocks.BARREL || block == Blocks.ENDER_CHEST;
    }

    private static double blockWeight(Block block) {
        if (block instanceof ShulkerBoxBlock) {
            return 1.2;
        }

        if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST || block == Blocks.BARREL) {
            return 0.8;
        }

        if (block == Blocks.ENDER_CHEST) {
            return 1.5;
        }

        if (block == Blocks.BEACON) {
            return 2.5;
        }

        if (block == Blocks.RESPAWN_ANCHOR) {
            return 1.2;
        }

        if (block == Blocks.ENCHANTING_TABLE) {
            return 1.5;
        }

        if (block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL
            || block == Blocks.DAMAGED_ANVIL) {
            return 0.8;
        }

        if (block == Blocks.HOPPER) {
            return 0.5;
        }

        if (block == Blocks.DIAMOND_BLOCK) {
            return 1.4;
        }

        if (block == Blocks.NETHERITE_BLOCK) {
            return 3.0;
        }

        if (block == Blocks.LODESTONE || block == Blocks.CONDUIT) {
            return 1.0;
        }

        return 0.3;
    }

    private static boolean isLoaded(MinecraftClient client, int chunkX, int chunkZ) {
        return client.world.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) != null;
    }

    private static boolean outOfRange(long key, int centerChunkX, int centerChunkZ,
        int chunkRadius) {
        return Math.abs(ChunkPos.getPackedX(key) - centerChunkX) > chunkRadius
            || Math.abs(ChunkPos.getPackedZ(key) - centerChunkZ) > chunkRadius;
    }

    private static int chunkDistance(long key, int centerChunkX, int centerChunkZ) {
        int deltaX = ChunkPos.getPackedX(key) - centerChunkX;
        int deltaZ = ChunkPos.getPackedZ(key) - centerChunkZ;
        return deltaX * deltaX + deltaZ * deltaZ;
    }

    private record SectionRef(long chunkKey, int chunkX, int chunkZ, int index) {
    }

    private record BaseStats(int chests, int shulkers, double score) {
    }
}
