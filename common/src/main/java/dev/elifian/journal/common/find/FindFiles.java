package dev.elifian.journal.common.find;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import dev.elifian.journal.common.data.DataFiles;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
//#if MC < 26.1
import net.minecraft.nbt.Tag;
//#endif

public final class FindFiles extends SimplePreparableReloadListener<Map<ResourceLocation, FindEntry>> {

    private static final FileToIdConverter FILES = FileToIdConverter.json("wanderers_journal/finds");
    private static final int MAX_TEMPLATE_BLOCKS = 4096;

    // Snapshot publication: see ServerSettings.
    private static volatile Map<ResourceLocation, FindEntry> current = Map.of();

    public static Map<ResourceLocation, FindEntry> current() {
        return current;
    }

    @Override
    protected Map<ResourceLocation, FindEntry> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, FindEntry> finds = new LinkedHashMap<>();
        DataFiles.load(manager, FILES, "find", FindEntry.CODEC, (id, json) -> placePicture(manager, id, json), finds::put);
        return finds;
    }

    private static void placePicture(ResourceManager manager, ResourceLocation id, JsonElement json) throws IOException {
        DataFiles.writeId(id, json);
        if (json instanceof JsonObject object && object.get("picture") instanceof JsonPrimitive template && template.isString()) {
            object.add("picture", FindEntry.Placed.CODEC.listOf().encodeStart(JsonOps.INSTANCE, template(manager, ResourceLocation.parse(template.getAsString()))).getOrThrow());
        }
    }

    private static List<FindEntry.Placed> template(ResourceManager manager, ResourceLocation template) throws IOException {
        Resource resource = manager.getResource(template.withPath(path -> "structure/" + path + ".nbt")).orElseThrow(() -> new IOException("No structure template " + template));
        CompoundTag nbt;
        try (InputStream input = resource.open()) {
            nbt = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
        }
//#if MC >= 26.1
        //$$ ListTag paletteTag = nbt.contains("palette") ? nbt.getListOrEmpty("palette") : nbt.getListOrEmpty("palettes").getListOrEmpty(0);
//#else
        ListTag paletteTag = nbt.contains("palette") ? nbt.getList("palette", Tag.TAG_COMPOUND) : nbt.getList("palettes", Tag.TAG_LIST).getList(0);
//#endif
        List<BlockState> palette = new ArrayList<>();
        for (int i = 0; i < paletteTag.size(); i++) {
//#if MC >= 26.1
            //$$ palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, paletteTag.getCompound(i)));
//#else
            palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), paletteTag.getCompound(i)));
//#endif
        }
//#if MC >= 26.1
        //$$ ListTag blocks = nbt.getListOrEmpty("blocks");
//#else
        ListTag blocks = nbt.getList("blocks", Tag.TAG_COMPOUND);
//#endif
        List<FindEntry.Placed> placed = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
//#if MC >= 26.1
            //$$ BlockState state = palette.get(block.getIntOr("state", 0));
//#else
            BlockState state = palette.get(block.getInt("state"));
//#endif
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID) || state.is(Blocks.JIGSAW)) continue;
//#if MC >= 26.1
            //$$ ListTag pos = block.getListOrEmpty("pos");
//#else
            ListTag pos = block.getList("pos", Tag.TAG_INT);
//#endif
//#if MC >= 26.1
            //$$ placed.add(new FindEntry.Placed(new BlockPos(pos.getIntOr(0, 0), pos.getIntOr(1, 0), pos.getIntOr(2, 0)), state));
//#else
            placed.add(new FindEntry.Placed(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)), state));
//#endif
        }
        if (placed.size() > MAX_TEMPLATE_BLOCKS) {
            throw new IOException("Structure template " + template + " has " + placed.size() + " blocks, more than " + MAX_TEMPLATE_BLOCKS);
        }
        return placed;
    }

    @Override
    protected void apply(Map<ResourceLocation, FindEntry> finds, ResourceManager manager, ProfilerFiller profiler) {
        current = Map.copyOf(finds);
    }
}
