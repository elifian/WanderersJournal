package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.s2c.TeammateSyncS2CPacket.Teammate;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PlayerOverlay implements MapOverlay {

    private static final ResourceLocation PLAYER = WanderersJournal.id("textures/gui/player.png");
    private static final ResourceLocation TEAMMATE = WanderersJournal.id("textures/gui/teammate.png");
    private static final int ICON_WIDTH = 7;
    private static final int ICON_HEIGHT = 8;
    private static final float ROTATION_STEPS = 16.0f;
    private static final int[] PALETTE = {0x468CDC, 0xDC5046, 0x46AA5A, 0xE6A028, 0xA05AD2, 0x28AAB4, 0xDC64AA, 0x8C6E46};
    private static final float NAME_SHADE = 0.45f;

    @Override
    public void render(GuiGraphics graphics, MapProjection projection, int mouseX, int mouseY, float partialTick) {
        if (projection.kind() == MapKind.SCRAP) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer self = minecraft.player;
        if (ClientModules.enabled(JournalModule.TEAMMATES)) {
            for (Teammate teammate : ClientTeammates.all()) {
                if (teammate.dim().equals(projection.dimension())) {
                    drawTeammate(graphics, projection, JournalFonts.font(), teammate, partialTick);
                }
            }
        }
        if (!self.level().dimension().equals(projection.dimension())) return;
        Vec3 position = self.getPosition(partialTick);
        float width = ICON_WIDTH * MarkerOverlay.unit(projection);
        float height = ICON_HEIGHT * MarkerOverlay.unit(projection);
        drawIcon(graphics, PLAYER, projection.screenXNearest(position.x), projection.screenYNearest(position.z), width, height, self.getViewYRot(partialTick));
    }

    @Override
    public List<Component> tooltip(MapProjection projection, int mouseX, int mouseY) {
        if (projection.compact() || !ClientModules.enabled(JournalModule.TEAMMATES)) return List.of();
        Minecraft minecraft = Minecraft.getInstance();
        float width = ICON_WIDTH * MarkerOverlay.unit(projection) * (float) MarkerClientSettings.teammateScale;
        for (Teammate teammate : ClientTeammates.all()) {
            if (!teammate.dim().equals(projection.dimension())) continue;
            Player live = minecraft.level.getPlayerByUUID(teammate.id());
            double x = live == null ? teammate.x() + 0.5 : live.getX();
            double z = live == null ? teammate.z() + 0.5 : live.getZ();
            if (Math.abs(projection.screenXNearest(x) - mouseX) <= width / 2 && Math.abs(projection.screenYNearest(z) - mouseY) <= width / 2) {
                return List.of(Component.literal(teammate.name()));
            }
        }
        return List.of();
    }

    private static void drawTeammate(GuiGraphics graphics, MapProjection projection, Font font, Teammate teammate, float partialTick) {
        Player live = Minecraft.getInstance().level.getPlayerByUUID(teammate.id());
        Vec3 position = live == null ? new Vec3(teammate.x() + 0.5, 0.0, teammate.z() + 0.5) : live.getPosition(partialTick);
        float yaw = live == null ? teammate.yaw() : live.getViewYRot(partialTick);
        int rgb = PALETTE[Math.floorMod(teammate.name().hashCode(), PALETTE.length)];
        float scale = MarkerOverlay.unit(projection) * (float) MarkerClientSettings.teammateScale;
        float width = ICON_WIDTH * scale;
        float height = ICON_HEIGHT * scale;
        double x = projection.screenXNearest(position.x);
        double y = projection.screenYNearest(position.z);
        JournalSprites.shade(graphics, (rgb >> 16 & 0xFF) / 255.0f, (rgb >> 8 & 0xFF) / 255.0f, (rgb & 0xFF) / 255.0f, 1.0f);
        drawIcon(graphics, TEAMMATE, x, y, width, height, yaw);
        JournalSprites.unshade(graphics);
        float nameScale = (float) MarkerClientSettings.teammateNameScale * MarkerOverlay.unit(projection);
        if (nameScale <= 0.0f) return;
        int shaded = 0xFF000000 | Math.round((rgb >> 16 & 0xFF) * NAME_SHADE) << 16 | Math.round((rgb >> 8 & 0xFF) * NAME_SHADE) << 8 | Math.round((rgb & 0xFF) * NAME_SHADE);
        graphics.pose().pushPose();
        JournalGui.translate(graphics, (float) x, (float) (y + height / 2.0 + 1.0));
        JournalGui.scale(graphics, nameScale, nameScale);
        int nameWidth = MarkerArt.letteringWidth(font, teammate.name(), false);
        int left = -nameWidth / 2;
        graphics.fill(left - 1, -1, left + nameWidth + 1, MarkerOverlay.GLYPH_HEIGHT + 1, JournalPalette.PAPER_VEIL);
        MarkerArt.lettering(graphics, font, teammate.name(), left, 0, shaded, false);
//#if MC < 26.1
        graphics.flush();
//#endif
        graphics.pose().popPose();
    }

    private static void drawIcon(GuiGraphics graphics, ResourceLocation texture, double x, double y, float width, float height, float yaw) {
        float steps = Math.round(Mth.wrapDegrees(yaw) / 360.0f * ROTATION_STEPS);
        graphics.pose().pushPose();
        JournalGui.translate(graphics, (float) x, (float) y);
        JournalGui.rotate(graphics, 180.0f + steps / ROTATION_STEPS * 360.0f);
        JournalSprites.blit(graphics, texture, -width / 2.0f, -height / 2.0f, width, height, ICON_WIDTH * JournalSprites.ART_SCALE, ICON_HEIGHT * JournalSprites.ART_SCALE);
        graphics.pose().popPose();
    }
}
