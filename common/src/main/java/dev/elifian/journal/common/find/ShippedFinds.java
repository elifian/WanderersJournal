package dev.elifian.journal.common.find;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.data.DataFiles;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

public final class ShippedFinds {

    private ShippedFinds() {
    }

    /** {@code template} names a structure template that {@link FindFiles} places as the picture at load time. */
    private record ShippedFind(FindEntry entry, Optional<ResourceLocation> template) {

        private static final Codec<ShippedFind> CODEC = FindEntry.CODEC.xmap(entry -> new ShippedFind(entry, Optional.empty()), ShippedFind::entry);
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.DATA_PACK, "wanderers_journal/finds", ShippedFind.CODEC, ShippedFinds::fileForm, ShippedFinds::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, ShippedFind> finds) {
        ResourceLocation roseBush = BuiltInRegistries.BLOCK.getKey(Blocks.ROSE_BUSH);
        List<FindEntry.Placed> roseBushPicture = List.of(new FindEntry.Placed(BlockPos.ZERO, Blocks.GRASS_BLOCK.defaultBlockState()), new FindEntry.Placed(new BlockPos(0, 1, 0), Blocks.ROSE_BUSH.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER)), new FindEntry.Placed(new BlockPos(0, 2, 0), Blocks.ROSE_BUSH.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER)));
        finds.accept(roseBush, new ShippedFind(new FindEntry(roseBush, WanderersJournal.id("plants"), Optional.empty(), Optional.of("find.minecraft.rose_bush.description"), List.of(new ExtraCodecs.TagOrElementLocation(roseBush, false)), List.of(), List.of(), List.of(), roseBushPicture), Optional.empty()));
        ResourceLocation village = ResourceLocation.withDefaultNamespace("village");
//#if MC >= 26.1
        //$$ List<ResourceLocation> villages = List.of(BuiltinStructures.VILLAGE_PLAINS.identifier(), BuiltinStructures.VILLAGE_DESERT.identifier(), BuiltinStructures.VILLAGE_SAVANNA.identifier(), BuiltinStructures.VILLAGE_SNOWY.identifier(), BuiltinStructures.VILLAGE_TAIGA.identifier());
//#else
        List<ResourceLocation> villages = List.of(BuiltinStructures.VILLAGE_PLAINS.location(), BuiltinStructures.VILLAGE_DESERT.location(), BuiltinStructures.VILLAGE_SAVANNA.location(), BuiltinStructures.VILLAGE_SNOWY.location(), BuiltinStructures.VILLAGE_TAIGA.location());
//#endif
        finds.accept(village, new ShippedFind(new FindEntry(village, WanderersJournal.id("structures"), Optional.of("find.minecraft.village"), Optional.of("find.minecraft.village.description"), List.of(), villages, List.of(), List.of(), List.of()), Optional.of(ResourceLocation.withDefaultNamespace("village/plains/houses/plains_small_house_1"))));
    }

    private static void fileForm(ShippedFind find, JsonElement json) {
        DataFiles.removeId(json);
        find.template().ifPresent(template -> ((JsonObject) json).addProperty("picture", template.toString()));
    }
}
