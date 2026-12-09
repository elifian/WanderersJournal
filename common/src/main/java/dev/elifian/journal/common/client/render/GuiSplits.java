//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.4
import net.minecraft.client.gui.GuiPipeline;
//#else
//$$ import com.mojang.blaze3d.pipeline.RenderPipeline;
//#endif

public final class GuiSplits {

    private static final List<Runnable> JOBS = new ArrayList<>();
    private static final IntArrayList DRAWS = new IntArrayList();
    private static int executed;

    private GuiSplits() {
    }

    public static void split(GuiGraphicsExtractor graphics, Runnable job) {
        graphics.nextStratum();
        ((ElementSink) graphics).wanderersJournal$submit(new Marker(job));
        graphics.nextStratum();
    }

    public static boolean isMarker(GuiElementRenderState element) {
        return element instanceof Marker;
    }

    public static void mark(GuiElementRenderState marker, int draw) {
        JOBS.add(((Marker) marker).job());
        DRAWS.add(draw);
    }

    public static int next(int end) {
        return executed < DRAWS.size() && DRAWS.getInt(executed) < end ? DRAWS.getInt(executed) : -1;
    }

    public static void run() {
        JOBS.get(executed++).run();
    }

    public static void finish() {
        while (executed < JOBS.size()) run();
        JOBS.clear();
        DRAWS.clear();
        executed = 0;
    }

    private record Marker(Runnable job) implements GuiElementRenderState {

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public @Nullable ScreenRectangle scissorArea() {
            return null;
        }

        @Override
        public ScreenRectangle bounds() {
            return ScreenRectangle.empty();
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
        }

//#if MC >= 26.4
        @Override
        public GuiPipeline pipeline() {
            return GuiPipeline.DEFAULT;
        }
//#else
        //$$ @Override
        //$$ public RenderPipeline pipeline() {
            //$$ return JournalPipelines.GUI;
        //$$ }
//#endif
    }
}
