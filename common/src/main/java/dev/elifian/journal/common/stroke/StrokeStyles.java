package dev.elifian.journal.common.stroke;

import dev.elifian.journal.common.data.DataFiles;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.StrokeStylesS2CPacket;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class StrokeStyles extends SimplePreparableReloadListener<List<StrokeStyle>> {

    private static final Comparator<StrokeStyle> ORDER = Comparator.comparingInt(StrokeStyle::order).thenComparing(StrokeStyle::id);
    private static final FileToIdConverter FILES = FileToIdConverter.json("wanderers_journal/stroke_styles");

    // Snapshot publication: see ServerSettings.
    private static volatile List<StrokeStyle> current = StrokeStyle.BUILT_IN;

    public static void sync(ServerPlayer player) {
        NetworkProtocol.send(player, new StrokeStylesS2CPacket(current));
    }

    public static Stroke checked(Stroke stroke) {
        for (StrokeStyle style : current) if (style.id().equals(stroke.style())) return stroke;
        return stroke.with(stroke.rgb(), stroke.width(), StrokeStyle.SOLID.id(), stroke.visibility());
    }

    @Override
    protected List<StrokeStyle> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, StrokeStyle> styles = new LinkedHashMap<>();
        for (StrokeStyle style : StrokeStyle.BUILT_IN) styles.put(style.id(), style);
        DataFiles.load(manager, FILES, "stroke style", StrokeStyle.CODEC, DataFiles::writeId, styles::put);
        return styles.values().stream().sorted(ORDER).toList();
    }

    @Override
    protected void apply(List<StrokeStyle> styles, ResourceManager manager, ProfilerFiller profiler) {
        current = styles;
    }
}
