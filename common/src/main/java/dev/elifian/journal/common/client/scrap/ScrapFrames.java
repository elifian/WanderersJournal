package dev.elifian.journal.common.client.scrap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.map.ScrapCanvas;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.item.MapScrap;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.scrap.ScrapArea;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//#if MC >= 26.1
//$$ import net.minecraft.client.renderer.SubmitNodeCollector;
//$$ import net.minecraft.client.renderer.rendertype.RenderTypes;
//#else
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//#endif
//#if MC >= 26.2
//$$ import net.minecraft.world.entity.EntityTypes;
//#else
import net.minecraft.world.entity.EntityType;
//#endif

public final class ScrapFrames {

    private static final int GLOW_LIGHT = 0xF000D2;
    private static final float LIFT = -1.01f / 128.0f;
    private static final float LAYER = -0.1f / 128.0f;
    private static final float QUARTER_DEGREES = 90.0f;
    private static final float EIGHTH_DEGREES = 45.0f;
    private static final Spare SPARE = new Spare();
    private static final Int2ObjectOpenHashMap<Placement> PLACEMENTS = new Int2ObjectOpenHashMap<>();
    private static @Nullable Level placedLevel;
    private static long placedTime;

    private ScrapFrames() {
    }

    static void clear() {
        PLACEMENTS.clear();
        placedLevel = null;
    }

    public static @Nullable Drawing prepare(ItemFrame frame, ItemStack stack) {
        MapScrap scrap = stack.get(JournalItems.mapScrap());
        if (scrap == null || !ClientModules.enabled(JournalModule.SCRAPS)) return null;
        Placement placement = ScrapClientSettings.joinFrames ? placement(frame, scrap) : null;
        ScrapCanvas.Picture picture = ScrapCanvas.picture(scrap.id());
        if (!(placement instanceof Joined) && picture == null) return null;
        return new Drawing(placement, picture, frame.getRotation(), frame.getType() == EntityType.GLOW_ITEM_FRAME);
    }

    private static void draw(Drawing drawing, PoseStack poseStack, Sheets sheets, int packedLight) {
        int rotation = drawing.rotation();
        int light = drawing.glowing() ? GLOW_LIGHT : packedLight;
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotation % 4 * QUARTER_DEGREES - rotation * EIGHTH_DEGREES + 2.0f * QUARTER_DEGREES));
        switch (drawing.placement()) {
            case Joined joined -> drawJoined(sheets, joined, light);
            case Poster poster -> drawPoster(sheets, drawing.picture(), poster, light);
            case Spare spare -> drawAlone(sheets, drawing.picture(), light);
            case null -> drawAlone(sheets, drawing.picture(), light);
        }
        poseStack.popPose();
    }

    private static void drawAlone(Sheets sheets, ScrapCanvas.Picture picture, int light) {
        float halfWidth = ScrapClientSettings.frameSize * picture.width() / Math.max(picture.width(), picture.height()) / 2.0f;
        float halfHeight = ScrapClientSettings.frameSize * picture.height() / Math.max(picture.width(), picture.height()) / 2.0f;
        sheets.draw(picture.texture(), (pose, consumer) -> quad(consumer, pose, -halfWidth, -halfHeight, halfWidth, halfHeight, LIFT, 0.0f, 0.0f, 1.0f, 1.0f, light));
    }

    private static void drawPoster(Sheets sheets, ScrapCanvas.Picture picture, Poster poster, int light) {
        int u = poster.column();
        int v = poster.row();
        paper(sheets, u, v, light);
        float edge = ScrapCanvas.PAPER.border() * ScrapCanvas.PAPER_TEXEL;
        int mapWidth = picture.width() - 2 * picture.edge();
        int mapHeight = picture.height() - 2 * picture.edge();
        float scale = Math.min((poster.columns() - 2.0f * edge) / mapWidth, (poster.rows() - 2.0f * edge) / mapHeight);
        float left = (poster.columns() - mapWidth * scale) / 2.0f - u;
        float top = (poster.rows() - mapHeight * scale) / 2.0f - v;
        float x0 = Math.max(left, 0.0f);
        float y0 = Math.max(top, 0.0f);
        float x1 = Math.min(left + mapWidth * scale, 1.0f);
        float y1 = Math.min(top + mapHeight * scale, 1.0f);
        if (x0 < x1 && y0 < y1) {
            sheets.draw(picture.texture(), (pose, consumer) -> quad(consumer, pose, x0 - 0.5f, y0 - 0.5f, x1 - 0.5f, y1 - 0.5f, LIFT + LAYER, (picture.edge() + (x0 - left) / scale) / picture.width(), (picture.edge() + (y0 - top) / scale) / picture.height(), (picture.edge() + (x1 - left) / scale) / picture.width(), (picture.edge() + (y1 - top) / scale) / picture.height(), light));
        }
        boolean west = u == 0;
        boolean east = u == poster.columns() - 1;
        boolean north = v == 0;
        boolean south = v == poster.rows() - 1;
        sheets.draw(ScrapCanvas.PAPER.texture(), (pose, consumer) -> paperEdge(consumer, pose, u, v, west, east, north, south, light));
    }

    private static void drawJoined(Sheets sheets, Joined placement, int light) {
        Group group = placement.group();
        int u = placement.u();
        int v = placement.v();
        paper(sheets, u, v, light);
        double windowX = group.originX() + u * (double) group.side();
        double windowZ = group.originZ() + v * (double) group.side();
        for (Member member : group.members()) {
            ScrapArea area = member.area();
            double left = Math.max(area.x(), windowX);
            double top = Math.max(area.z(), windowZ);
            double right = Math.min(area.x() + area.width(), windowX + group.side());
            double bottom = Math.min(area.z() + area.height(), windowZ + group.side());
            if (left >= right || top >= bottom) continue;
            ScrapCanvas.Picture picture = ScrapCanvas.picture(member.id());
            if (picture == null) continue;
            sheets.draw(picture.texture(), (pose, consumer) -> quad(consumer, pose, local(left, windowX, group), local(top, windowZ, group), local(right, windowX, group), local(bottom, windowZ, group), LIFT + LAYER, picture.u(left), picture.v(top), picture.u(right), picture.v(bottom), light));
        }
        boolean west = !group.has(u - 1, v);
        boolean east = !group.has(u + 1, v);
        boolean north = !group.has(u, v - 1);
        boolean south = !group.has(u, v + 1);
        sheets.draw(ScrapCanvas.PAPER.texture(), (pose, consumer) -> paperEdge(consumer, pose, u, v, west, east, north, south, light));
    }

    private static void paper(Sheets sheets, int u, int v, int light) {
        NineSlice paper = ScrapCanvas.PAPER;
        int border = paper.border();
        int centre = paper.size() - 2 * border;
        sheets.draw(paper.texture(), (pose, consumer) -> tile(consumer, pose, u, v, u, v, u + 1, v + 1, border, border, centre, centre, LIFT, light));
    }

    private static void paperEdge(VertexConsumer consumer, Matrix4f pose, int u, int v, boolean west, boolean east, boolean north, boolean south, int light) {
        NineSlice paper = ScrapCanvas.PAPER;
        int border = paper.border();
        int far = paper.size() - border;
        int centre = far - border;
        double edge = border * ScrapCanvas.PAPER_TEXEL;
        double innerLeft = west ? u + edge : u;
        double innerRight = east ? u + 1 - edge : u + 1;
        double innerTop = north ? v + edge : v;
        double innerBottom = south ? v + 1 - edge : v + 1;
        float lift = LIFT + 2.0f * LAYER;
        if (north) {
            tile(consumer, pose, u, v, innerLeft, v, innerRight, innerTop, border, 0, centre, border, lift, light);
        }
        if (south) {
            tile(consumer, pose, u, v, innerLeft, innerBottom, innerRight, v + 1, border, far, centre, border, lift, light);
        }
        if (west) {
            tile(consumer, pose, u, v, u, innerTop, innerLeft, innerBottom, 0, border, border, centre, lift, light);
        }
        if (east) {
            tile(consumer, pose, u, v, innerRight, innerTop, u + 1, innerBottom, far, border, border, centre, lift, light);
        }
        if (north && west) {
            tile(consumer, pose, u, v, u, v, innerLeft, innerTop, 0, 0, border, border, lift, light);
        }
        if (north && east) {
            tile(consumer, pose, u, v, innerRight, v, u + 1, innerTop, far, 0, border, border, lift, light);
        }
        if (south && west) {
            tile(consumer, pose, u, v, u, innerBottom, innerLeft, v + 1, 0, far, border, border, lift, light);
        }
        if (south && east) {
            tile(consumer, pose, u, v, innerRight, innerBottom, u + 1, v + 1, far, far, border, border, lift, light);
        }
    }

    private static float local(double world, double window, Group group) {
        return (float) ((world - window) / group.side() - 0.5);
    }

    private static void tile(VertexConsumer consumer, Matrix4f pose, int u, int v, double left, double top, double right, double bottom, int regionU, int regionV, int regionWidth, int regionHeight, float lift, int light) {
        NineSlice paper = ScrapCanvas.PAPER;
        double tileWidth = regionWidth * (double) ScrapCanvas.PAPER_TEXEL;
        double tileHeight = regionHeight * (double) ScrapCanvas.PAPER_TEXEL;
        for (long row = (long) Math.floor(top / tileHeight); row * tileHeight < bottom; row++) {
            double y0 = Math.max(row * tileHeight, top);
            double y1 = Math.min((row + 1) * tileHeight, bottom);
            float v0 = (float) ((regionV + (y0 - row * tileHeight) / tileHeight * regionHeight) / paper.size());
            float v1 = (float) ((regionV + (y1 - row * tileHeight) / tileHeight * regionHeight) / paper.size());
            for (long column = (long) Math.floor(left / tileWidth); column * tileWidth < right; column++) {
                double x0 = Math.max(column * tileWidth, left);
                double x1 = Math.min((column + 1) * tileWidth, right);
                float u0 = (float) ((regionU + (x0 - column * tileWidth) / tileWidth * regionWidth) / paper.size());
                float u1 = (float) ((regionU + (x1 - column * tileWidth) / tileWidth * regionWidth) / paper.size());
                quad(consumer, pose, (float) (x0 - u - 0.5), (float) (y0 - v - 0.5), (float) (x1 - u - 0.5), (float) (y1 - v - 0.5), lift, u0, v0, u1, v1, light);
            }
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f pose, float left, float top, float right, float bottom, float lift, float u0, float v0, float u1, float v1, int light) {
        consumer.addVertex(pose, left, bottom, lift).setColor(-1).setUv(u0, v1).setLight(light);
        consumer.addVertex(pose, right, bottom, lift).setColor(-1).setUv(u1, v1).setLight(light);
        consumer.addVertex(pose, right, top, lift).setColor(-1).setUv(u1, v0).setLight(light);
        consumer.addVertex(pose, left, top, lift).setColor(-1).setUv(u0, v0).setLight(light);
    }

    private static @Nullable Placement placement(ItemFrame frame, MapScrap scrap) {
        Level level = frame.level();
        if (level != placedLevel || level.getGameTime() != placedTime) {
            PLACEMENTS.clear();
            placedLevel = level;
            placedTime = level.getGameTime();
        }
        if (!PLACEMENTS.containsKey(frame.getId()) && !poster(frame, scrap)) join(frame, scrap);
        return PLACEMENTS.get(frame.getId());
    }

    private static boolean poster(ItemFrame start, MapScrap scrap) {
        if (PLACEMENTS.containsKey(start.getId())) {
            Placement known = PLACEMENTS.get(start.getId());
            return known instanceof Poster || known instanceof Spare;
        }
        Wall wall = Wall.of(start);
        IntList frames = new IntArrayList();
        Long2IntOpenHashMap cells = new Long2IntOpenHashMap();
        IntSet seen = new IntOpenHashSet();
        ArrayDeque<ItemFrame> queue = new ArrayDeque<>();
        seen.add(start.getId());
        queue.add(start);
        while (!queue.isEmpty()) {
            ItemFrame frame = queue.poll();
            BlockPos pos = frame.getPos();
            frames.add(frame.getId());
            cells.putIfAbsent(ChunkPos.asLong(wall.u(pos), wall.v(pos)), frame.getId());
            for (ItemFrame next : frame.level().getEntitiesOfClass(ItemFrame.class, new AABB(pos).inflate(1.0),
                    candidate -> !seen.contains(candidate.getId()) && wall.beside(candidate.getPos(), pos) && wall.holds(candidate) && holds(candidate, scrap.id()))) {
                seen.add(next.getId());
                queue.add(next);
            }
        }
        if (frames.size() < 2) return false;
        for (int i = 0; i < frames.size(); i++) PLACEMENTS.put(frames.getInt(i), SPARE);
        Rectangle rectangle = Rectangle.largest(cells.keySet());
        for (int row = 0; row < rectangle.rows(); row++) {
            for (int column = 0; column < rectangle.columns(); column++) {
                PLACEMENTS.put(cells.get(ChunkPos.asLong(rectangle.u() + column, rectangle.v() + row)), new Poster(column, row, rectangle.columns(), rectangle.rows()));
            }
        }
        return true;
    }

    private static boolean holds(ItemFrame frame, UUID id) {
        MapScrap held = frame.getItem().get(JournalItems.mapScrap());
        return held != null && held.id().equals(id);
    }

    private static void join(ItemFrame start, MapScrap scrap) {
        Wall wall = Wall.of(start);
        int reach = ScrapClientSettings.joinGap + 1;
        int side = side(scrap.area());
        List<Member> members = new ArrayList<>();
        IntSet seen = new IntOpenHashSet();
        ArrayDeque<ItemFrame> queue = new ArrayDeque<>();
        seen.add(start.getId());
        queue.add(start);
        while (!queue.isEmpty()) {
            ItemFrame frame = queue.poll();
            BlockPos pos = frame.getPos();
            MapScrap held = frame.getItem().get(JournalItems.mapScrap());
            members.add(new Member(frame.getId(), wall.u(pos), wall.v(pos), held.id(), held.area()));
            for (ItemFrame next : frame.level().getEntitiesOfClass(ItemFrame.class, new AABB(pos).inflate(reach),
                    candidate -> !seen.contains(candidate.getId()) && wall.near(candidate.getPos(), pos, reach) && joins(wall, candidate, scrap.area().dimension(), side))) {
                seen.add(next.getId());
                queue.add(next);
            }
        }
        if (members.size() < 2) {
            PLACEMENTS.put(start.getId(), null);
            return;
        }
        Group group = Group.of(members, side);
        for (Member member : members) PLACEMENTS.put(member.frame(), new Joined(group, member.u(), member.v()));
    }

    private static boolean joins(Wall wall, ItemFrame frame, ResourceKey<Level> dimension, int side) {
        MapScrap held = frame.getItem().get(JournalItems.mapScrap());
        return held != null && wall.holds(frame) && held.area().dimension().equals(dimension) && side(held.area()) == side && !poster(frame, held);
    }

    private static int side(ScrapArea area) {
        return Math.max(area.width(), area.height());
    }

    private sealed interface Placement permits Poster, Spare, Joined {
    }

    private record Poster(int column, int row, int columns, int rows) implements Placement {
    }

    private record Spare() implements Placement {
    }

    private record Joined(Group group, int u, int v) implements Placement {
    }

    private record Rectangle(int u, int v, int columns, int rows) {

        static Rectangle largest(LongSet cells) {
            Rectangle best = null;
            LongIterator iterator = cells.iterator();
            while (iterator.hasNext()) {
                long cell = iterator.nextLong();
                int u = ChunkPos.getX(cell);
                int v = ChunkPos.getZ(cell);
                int columns = Integer.MAX_VALUE;
                for (int rows = 1; cells.contains(ChunkPos.asLong(u, v + rows - 1)); rows++) {
                    int run = 1;
                    while (run < columns && cells.contains(ChunkPos.asLong(u + run, v + rows - 1))) run++;
                    columns = run;
                    Rectangle candidate = new Rectangle(u, v, columns, rows);
                    if (best == null || candidate.beats(best)) best = candidate;
                }
            }
            return best;
        }

        private boolean beats(Rectangle other) {
            if (columns * rows != other.columns * other.rows) return columns * rows > other.columns * other.rows;
            if (v != other.v) return v < other.v;
            if (u != other.u) return u < other.u;
            return columns > other.columns;
        }
    }

    private record Member(int frame, int u, int v, UUID id, ScrapArea area) {
    }

    private record Group(int side, double originX, double originZ, LongSet cells, List<Member> members) {

        static Group of(List<Member> members, int side) {
            LongSet cells = new LongOpenHashSet();
            int minU = Integer.MAX_VALUE;
            int maxU = Integer.MIN_VALUE;
            int minV = Integer.MAX_VALUE;
            int maxV = Integer.MIN_VALUE;
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (Member member : members) {
                cells.add(ChunkPos.asLong(member.u(), member.v()));
                minU = Math.min(minU, member.u());
                maxU = Math.max(maxU, member.u());
                minV = Math.min(minV, member.v());
                maxV = Math.max(maxV, member.v());
                minX = Math.min(minX, member.area().x());
                maxX = Math.max(maxX, member.area().x() + member.area().width());
                minZ = Math.min(minZ, member.area().z());
                maxZ = Math.max(maxZ, member.area().z() + member.area().height());
            }
            double originX = (minX + (double) maxX) / 2.0 - (minU + maxU + 1) / 2.0 * side;
            double originZ = (minZ + (double) maxZ) / 2.0 - (minV + maxV + 1) / 2.0 * side;
            return new Group(side, originX, originZ, cells, members);
        }

        boolean has(int u, int v) {
            return cells.contains(ChunkPos.asLong(u, v));
        }
    }

    private record Wall(Direction facing, int plane, int quarter, boolean invisible, Vec3i right, Vec3i down) {

        static Wall of(ItemFrame frame) {
            Quaternionf turn = Axis.XP.rotationDegrees(frame.getXRot()).mul(Axis.YP.rotationDegrees(2.0f * QUARTER_DEGREES - frame.getYRot())).mul(Axis.ZP.rotationDegrees(frame.getRotation() % 4 * QUARTER_DEGREES + 2.0f * QUARTER_DEGREES));
            return new Wall(frame.getDirection(), frame.getPos().get(frame.getDirection().getAxis()), frame.getRotation() % 4, frame.isInvisible(), step(turn.transform(new Vector3f(1.0f, 0.0f, 0.0f))), step(turn.transform(new Vector3f(0.0f, 1.0f, 0.0f))));
        }

        private static Vec3i step(Vector3f axis) {
            return new Vec3i(Math.round(axis.x), Math.round(axis.y), Math.round(axis.z));
        }

        boolean holds(ItemFrame frame) {
            return frame.getDirection() == facing && frame.getRotation() % 4 == quarter && frame.isInvisible() == invisible && frame.getPos().get(facing.getAxis()) == plane;
        }

        boolean beside(BlockPos pos, BlockPos from) {
            return Math.abs(u(pos) - u(from)) + Math.abs(v(pos) - v(from)) == 1;
        }

        boolean near(BlockPos pos, BlockPos from, int reach) {
            return Math.abs(u(pos) - u(from)) <= reach && Math.abs(v(pos) - v(from)) <= reach;
        }

        int u(BlockPos pos) {
            return pos.getX() * right.getX() + pos.getY() * right.getY() + pos.getZ() * right.getZ();
        }

        int v(BlockPos pos) {
            return pos.getX() * down.getX() + pos.getY() * down.getY() + pos.getZ() * down.getZ();
        }
    }

    public record Drawing(@Nullable Placement placement, @Nullable ScrapCanvas.Picture picture, int rotation, boolean glowing) {
    }

    @FunctionalInterface
    private interface Sheet {

        void quads(Matrix4f pose, VertexConsumer consumer);
    }

    @FunctionalInterface
    private interface Sheets {

        void draw(ResourceLocation texture, Sheet sheet);
    }

//#if MC >= 26.1
    //$$ public static void submit(Drawing drawing, PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        //$$ draw(drawing, poseStack, (texture, sheet) -> collector.submitCustomGeometry(poseStack, RenderTypes.text(texture), (pose, consumer) -> sheet.quads(pose.pose(), consumer)), packedLight);
    //$$ }
//#else
    public static boolean render(ItemFrame frame, ItemStack stack, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        Drawing drawing = prepare(frame, stack);
        if (drawing == null) return false;
        draw(drawing, poseStack, (texture, sheet) -> sheet.quads(poseStack.last().pose(), buffers.getBuffer(RenderType.text(texture))), packedLight);
        return true;
    }
//#endif
}
