package dev.elifian.journal.common.migration;

import dev.elifian.journal.common.map.MapServer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

final class AtlasImport {

    private static final int GROUP_SIDE = 16;
    private static final int GROUP_CHUNKS = GROUP_SIDE * GROUP_SIDE;

    private record WorldTiles(ResourceKey<Level> dimension, ListTag groups) {
    }

    final int atlasId;
    final UUID player;
    int chunks;
    int unmapped;
    private final List<WorldTiles> worlds = new ArrayList<>();
    private int world;
    private int group;

    AtlasImport(int atlasId, UUID player, List<AaFiles.DimensionFile> files) {
        this.atlasId = atlasId;
        this.player = player;
        for (AaFiles.DimensionFile file : files) {
            CompoundTag data = AaFiles.read(file.path());
            if (data == null || data.getInt("aaVersion") < 4) continue;
//#if MC >= 26.1
            //$$ for (Tag entry : data.getListOrEmpty("qWorldMap")) {
//#else
            for (Tag entry : data.getList("qWorldMap", Tag.TAG_COMPOUND)) {
//#endif
                CompoundTag worldTag = (CompoundTag) entry;
//#if MC >= 26.1
                //$$ ResourceLocation id = ResourceLocation.tryParse(worldTag.getStringOr("qWorldID", ""));
//#else
                ResourceLocation id = ResourceLocation.tryParse(worldTag.getString("qWorldID"));
//#endif
                if (id != null) {
//#if MC >= 26.1
                    //$$ worlds.add(new WorldTiles(ResourceKey.create(Registries.DIMENSION, id), worldTag.getListOrEmpty("qVisitedChunks")));
//#else
                    worlds.add(new WorldTiles(ResourceKey.create(Registries.DIMENSION, id), worldTag.getList("qVisitedChunks", Tag.TAG_COMPOUND)));
//#endif
                }
            }
        }
    }

    boolean step(MinecraftServer server, AaTileMapping mapping, int groups) {
        MapServer map = MapServer.current();
        ServerPlayer holder = server.getPlayerList().getPlayer(player);
        if (map == null || holder == null || map.owner(holder) == null) return false;
        for (int budget = groups; budget > 0 && world < worlds.size(); budget--) {
            WorldTiles tiles = worlds.get(world);
            if (group >= tiles.groups().size()) {
                world++;
                group = 0;
                continue;
            }
            ServerLevel level = server.getLevel(tiles.dimension());
            if (level != null) importGroup(map, holder, level, mapping, tiles.groups().getCompound(group));
            group++;
        }
        return world >= worlds.size();
    }

    private void importGroup(MapServer map, ServerPlayer holder, ServerLevel level, AaTileMapping mapping, CompoundTag group) {
//#if MC >= 26.1
        //$$ int[] origin = group.getIntArray("p").orElse(new int[0]);
//#else
        int[] origin = group.getIntArray("p");
//#endif
//#if MC >= 26.1
        //$$ ListTag tiles = group.getListOrEmpty("t");
//#else
        ListTag tiles = group.getList("t", Tag.TAG_STRING);
//#endif
        if (origin.length < 2) return;
        for (int i = 0; i < Math.min(GROUP_CHUNKS, tiles.size()); i++) {
//#if MC >= 26.1
            //$$ String tile = tiles.getStringOr(i, "");
//#else
            String tile = tiles.getString(i);
//#endif
            if (tile.isEmpty()) continue;
            ResourceLocation mapped = mapping.resolve(tile);
            map.importKnowledge(holder, level, origin[0] + i % GROUP_SIDE, origin[1] + i / GROUP_SIDE, mapped);
            chunks++;
            if (mapped == null) unmapped++;
        }
    }
}
