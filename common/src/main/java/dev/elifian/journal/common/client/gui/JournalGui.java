package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.client.bestiary.ClientBestiary;
import dev.elifian.journal.common.client.find.ClientFinds;
import dev.elifian.journal.common.client.scrap.Scissors;
import dev.elifian.journal.common.client.stroke.PenTool;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
//#if MC >= 26.1
//$$ import org.joml.Matrix3x2f;
//#else
import com.mojang.math.Axis;
import org.joml.Matrix4f;
//#endif

public final class JournalGui {

    public static final MapSection MAP = new MapSection();
    public static final BestiarySection BESTIARY = new BestiarySection();
    public static final FindsSection FINDS = new FindsSection();
    public static final MarkersSection MARKERS = new MarkersSection();
    public static final AlbumSection ALBUM = new AlbumSection();

    private static final JournalControls CONTROLS = new JournalControls();
    private static JournalLayout layout;

    private JournalGui() {
    }

    public static void registerSections() {
        MAP.addTool(new PenTool());
        MAP.addTool(new Scissors());
        JournalApi.registerSection(MAP);
        JournalApi.registerSection(BESTIARY);
        JournalApi.registerSection(FINDS);
        JournalApi.registerSection(MARKERS);
        JournalApi.registerSection(ALBUM);
    }

    public static JournalLayout layout() {
        return layout;
    }

    public static void setLayout(JournalLayout value) {
        layout = value;
    }

    public static JournalControls controls() {
        return CONTROLS;
    }

    public static int scale() {
        return layout == null ? 1 : layout.scale();
    }

    public static Area onScreen(GuiGraphics graphics, Area area) {
//#if MC >= 26.1
        //$$ Matrix3x2f pose = graphics.pose();
//#else
        Matrix4f pose = graphics.pose().last().pose();
//#endif
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            float cornerX = corner % 2 == 0 ? area.x() : area.right();
            float cornerY = corner < 2 ? area.y() : area.bottom();
//#if MC >= 26.1
            //$$ float screenX = pose.m00() * cornerX + pose.m10() * cornerY + pose.m20();
//#else
            float screenX = pose.m00() * cornerX + pose.m10() * cornerY + pose.m30();
//#endif
//#if MC >= 26.1
            //$$ float screenY = pose.m01() * cornerX + pose.m11() * cornerY + pose.m21();
//#else
            float screenY = pose.m01() * cornerX + pose.m11() * cornerY + pose.m31();
//#endif
            left = Math.min(left, screenX);
            top = Math.min(top, screenY);
            right = Math.max(right, screenX);
            bottom = Math.max(bottom, screenY);
        }
        int x = Mth.floor(left);
        int y = Mth.floor(top);
        return new Area(x, y, Mth.ceil(right) - x, Mth.ceil(bottom) - y);
    }

    public static void reset() {
        MAP.reset();
        ClientBestiary.clear();
        ClientFinds.clear();
        JournalScreen.forget();
    }

//#if MC >= 26.1
    //$$ public static void translate(GuiGraphics graphics, float x, float y) {
        //$$ graphics.pose().translate(x, y);
    //$$ }
//$$
    //$$ public static void scale(GuiGraphics graphics, float x, float y) {
        //$$ graphics.pose().scale(x, y);
    //$$ }
//$$
    //$$ public static void rotate(GuiGraphics graphics, float degrees) {
        //$$ graphics.pose().rotate(degrees * Mth.DEG_TO_RAD);
    //$$ }
//$$
    //$$ public static void lift(GuiGraphics graphics, float z) {
        //$$ graphics.nextStratum();
    //$$ }
//$$
    //$$ public static void scissor(GuiGraphics graphics, int left, int top, int right, int bottom) {
        //$$ graphics.enableScissor(left, top, right, bottom);
    //$$ }
//#else
    public static void translate(GuiGraphics graphics, float x, float y) {
        graphics.pose().translate(x, y, 0.0f);
    }

    public static void scale(GuiGraphics graphics, float x, float y) {
        graphics.pose().scale(x, y, 1.0f);
    }

    public static void rotate(GuiGraphics graphics, float degrees) {
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    public static void lift(GuiGraphics graphics, float z) {
        graphics.pose().translate(0.0f, 0.0f, z);
    }

    public static void scissor(GuiGraphics graphics, int left, int top, int right, int bottom) {
        Area screen = onScreen(graphics, new Area(left, top, right - left, bottom - top));
        graphics.enableScissor(screen.x(), screen.y(), screen.right(), screen.bottom());
    }
//#endif
}
