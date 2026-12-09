package dev.elifian.journal.common.client.stroke;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.config.ColorListSetting;
import dev.elifian.journal.common.data.DataFiles;
import dev.elifian.journal.common.item.ink.JournalInk;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.DyeColor;

public final class PenPalette extends SimplePreparableReloadListener<PenPalette.Palette> {

    private static final ResourceLocation FILE = WanderersJournal.id("wanderers_journal/pen_palette.json");

    // Snapshot publication: see ServerSettings.
    private static volatile Palette current = Palette.BUILT_IN;

    public static int defaultRgb() {
        return current.defaultRgb();
    }

    public static int step(int rgb, int step) {
        List<Integer> colors = current.colors();
        int nearest = 0;
        for (int i = 1; i < colors.size(); i++) {
            if (JournalInk.distance(rgb, colors.get(i)) < JournalInk.distance(rgb, colors.get(nearest))) nearest = i;
        }
        return colors.get(Math.floorMod(nearest + step, colors.size()));
    }

    @Override
    protected Palette prepare(ResourceManager manager, ProfilerFiller profiler) {
        return manager.getResource(FILE).map(resource -> DataFiles.read("pen palette", FILE, resource, Palette.CODEC)).orElse(Palette.BUILT_IN);
    }

    @Override
    protected void apply(Palette palette, ResourceManager manager, ProfilerFiller profiler) {
        current = palette;
    }

    record Palette(int defaultRgb, List<Integer> colors) {

        static final Palette BUILT_IN = new Palette(JournalPalette.INK & 0xFFFFFF, Arrays.stream(DyeColor.values()).map(dye -> JournalInk.color(dye) & 0xFFFFFF).toList());
        private static final Codec<Palette> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ColorListSetting.HEX_CODEC.optionalFieldOf("default", BUILT_IN.defaultRgb()).forGetter(Palette::defaultRgb),
                ExtraCodecs.nonEmptyList(ColorListSetting.HEX_CODEC.listOf()).optionalFieldOf("colors", BUILT_IN.colors()).forGetter(Palette::colors)
        ).apply(instance, Palette::new));
    }
}
