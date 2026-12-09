package dev.elifian.journal.common.client.map;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.gui.RenderTargets;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.render.GuiTarget;
//$$ import dev.elifian.journal.common.client.render.ImageTextures;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.elifian.journal.common.client.gui.OffscreenPass;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif

final class NoteSheet {

    static final ResourceLocation TEXTURE = WanderersJournal.id("note_sheet");
    static final int WIDTH = 1024;
    static final int HEIGHT = 512;
    private static final int GAP = 2;
    private static final int WHITE = 0xFFFFFFFF;

    private static final Reference2ObjectOpenHashMap<FormattedCharSequence, Entry> ENTRIES = new Reference2ObjectOpenHashMap<>();
    private static final List<FormattedCharSequence> PENDING = new ArrayList<>();
    private static @Nullable RenderTarget canvas;
//#if MC < 26.1
    private static @Nullable DynamicTexture texture;
//#endif
    private static int cursorX = GAP;
    private static int cursorY = GAP;
    private static boolean stale;

    private NoteSheet() {
    }

    static Entry entry(Font font, FormattedCharSequence text) {
        Entry entry = ENTRIES.get(text);
        if (entry != null) return entry;
        int width = font.width(text);
        if (cursorX + width + GAP > WIDTH) {
            cursorX = GAP;
            cursorY += Parchment.NOTE_HEIGHT + GAP;
        }
        if (cursorY + Parchment.NOTE_HEIGHT + GAP > HEIGHT) clear();
        entry = new Entry(cursorX, cursorY, width, Parchment.NOTE_HEIGHT);
        cursorX += width + GAP;
        ENTRIES.put(text, entry);
        PENDING.add(text);
        return entry;
    }

    static void clear() {
        ENTRIES.clear();
        PENDING.clear();
        cursorX = GAP;
        cursorY = GAP;
        stale = true;
    }

    record Entry(int x, int y, int width, int height) {
    }

//#if MC >= 26.1
    //$$ static void upload(GuiGraphics graphics, Font font) {
        //$$ if (PENDING.isEmpty()) return;
        //$$ boolean blank = canvas == null || stale;
        //$$ RenderTarget target = canvas = RenderTargets.sized(canvas, WIDTH, HEIGHT, false);
        //$$ if (blank) {
            //$$ TargetPass.clear(target);
            //$$ stale = false;
        //$$ }
        //$$ GuiTarget.draw(target, 0.0f, 0.0f, WIDTH, HEIGHT, sheet -> drawPending(sheet, font));
        //$$ PENDING.clear();
        //$$ NativeImage pixels = TargetPass.read(target, 0, 0, WIDTH, HEIGHT);
        //$$ ImageTextures.register(TEXTURE, pixels);
    //$$ }
//$$
    //$$ private static void drawPending(GuiGraphics sheet, Font font) {
        //$$ for (FormattedCharSequence text : PENDING) {
            //$$ Entry entry = ENTRIES.get(text);
            //$$ sheet.text(font, text, entry.x(), entry.y() + Parchment.NOTE_TOP, WHITE, false);
        //$$ }
    //$$ }
//#else
    static void upload(GuiGraphics graphics, Font font) {
        if (PENDING.isEmpty()) return;
        graphics.flush();
        Minecraft minecraft = Minecraft.getInstance();
        boolean blank = canvas == null || stale;
        OffscreenPass pass = new OffscreenPass();
        RenderTarget target = canvas = RenderTargets.sized(canvas, WIDTH, HEIGHT, false, GlConst.GL_NEAREST);
        if (blank) {
            target.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
            target.clear(Minecraft.ON_OSX);
            stale = false;
        }
        OffscreenPass.project(0.0f, WIDTH, HEIGHT, 0.0f);
        target.bindWrite(true);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Matrix4f pose = new Matrix4f();
        for (FormattedCharSequence text : PENDING) {
            Entry entry = ENTRIES.get(text);
            font.drawInBatch(text, entry.x(), entry.y() + Parchment.NOTE_TOP, WHITE, false, pose, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
        buffers.endBatch();
        PENDING.clear();
        if (texture == null) {
            texture = new DynamicTexture(WIDTH, HEIGHT, true);
            minecraft.getTextureManager().register(TEXTURE, texture);
        }
        NativeImage pixels = texture.getPixels();
        RenderSystem.bindTexture(target.getColorTextureId());
        pixels.downloadTexture(0, false);
        pixels.flipY();
        texture.upload();
        pass.end();
    }
//#endif
}
