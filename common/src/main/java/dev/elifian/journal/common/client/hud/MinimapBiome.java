package dev.elifian.journal.common.client.hud;

import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.map.MapSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

final class MinimapBiome {

    private static final float NONE = -1.0f;
    private static final float SETTLE_TICKS = 10.0f;
    private static final float SHOWN_TICKS = 60.0f;
    private static final float FADE_TICKS = 6.0f;
    private static final int PADDING_X = 5;
    private static final int PADDING_Y = 4;
    private static final int RGB = 0xFFFFFF;
    private static final int GAP = 3;
    private static final float HOP = 6.0f;
    private static final float HOP_TICKS = 7.0f;
    private static final float OVERSHOOT = 1.7f;
    private static final float MIN_SCALE = 0.75f;
    private static final float MAX_SCALE = 2.0f;
    private static final float REFERENCE_WIDTH = 176.0f;
    private static final int MIN_ALPHA = 8;
    private static final int MAX_ALPHA = 255;

    private static Holder<Biome> current;
    private static Holder<Biome> candidate;
    private static float candidateTicks;
    private static float age = NONE;
    private static String text = "";

    private MinimapBiome() {
    }

    static void reset() {
        current = null;
        candidate = null;
        age = NONE;
    }

    static void track(ClientLevel level, LocalPlayer player, float ticks) {
        if (age != NONE) {
            age += ticks;
            if (age >= SHOWN_TICKS) age = NONE;
        }
        Holder<Biome> here = level.getBiome(player.blockPosition());
        if (here == current) {
            candidate = null;
            return;
        }
        if (here != candidate) {
            candidate = here;
            candidateTicks = 0.0f;
        }
        candidateTicks += ticks;
        if (candidateTicks < SETTLE_TICKS) return;
        current = here;
        candidate = null;
        if (MapSettings.minimapBiomeName) start(here);
    }

    static void draw(GuiGraphics graphics, Font font, int left, int top, int width, int height) {
        if (age == NONE) return;
        float visible = Math.clamp(Math.min(age, SHOWN_TICKS - age) / FADE_TICKS, 0.0f, 1.0f);
        int alpha = Math.round(visible * MAX_ALPHA);
        if (alpha < MIN_ALPHA) return;
        int guiWidth = graphics.guiWidth();
        int guiHeight = graphics.guiHeight();
        float scale = Math.clamp(width / REFERENCE_WIDTH, MIN_SCALE, MAX_SCALE);
        int labelWidth = font.width(text) + PADDING_X * 2;
        int labelHeight = font.lineHeight + PADDING_Y * 2;
        int boxWidth = Math.round(labelWidth * scale);
        int boxHeight = Math.round(labelHeight * scale);
        int boxLeft = Math.clamp(left + (width - boxWidth) / 2, GAP, Math.max(GAP, guiWidth - boxWidth - GAP));
        int below = top + height + GAP;
        boolean lowerHalf = top + height / 2 > guiHeight / 2;
        boolean above = lowerHalf || below + boxHeight + GAP > guiHeight;
        float hop = HOP * scale * (1.0f - backOut(Math.min(1.0f, age / HOP_TICKS)));
        float boxTop = above ? Math.max(GAP, top - GAP - boxHeight) - hop : below + hop;
        MinimapFrame.label(graphics, boxLeft, boxTop, boxWidth, boxHeight, scale, alpha);
        graphics.pose().pushPose();
        JournalGui.translate(graphics, boxLeft, boxTop);
        JournalGui.scale(graphics, scale, scale);
        graphics.drawString(font, text, PADDING_X, PADDING_Y, (alpha << 24) | (JournalPalette.INK & RGB), false);
        graphics.pose().popPose();
    }

    private static float backOut(float progress) {
        float rest = progress - 1.0f;
        return 1.0f + (OVERSHOOT + 1.0f) * rest * rest * rest + OVERSHOOT * rest * rest;
    }

    private static void start(Holder<Biome> biome) {
        ResourceLocation id = biome.unwrapKey().orElseThrow().location();
        text = Component.translatableWithFallback("biome." + id.getNamespace() + "." + id.getPath().replace('/', '.'), id.getPath()).getString();
        age = 0.0f;
    }
}
