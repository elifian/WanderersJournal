package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.api.JournalSection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class CompassWidget {

    private static final float STIFFNESS = 0.22f;
    private static final float DRAG = 0.65f;
    private static final float IDLE_SWAY = 2.5f;
    private static final float WALK_SWAY = 4.0f;
    private static final float FULL_BOB = 0.1f;
    private static final float WOBBLE_PULL = 0.1f;
    private static final float WOBBLE_DRAG = 0.8f;

    private final JournalArt art;
    private final ResourceLocation letters = JournalSprites.compassLetters();
    private float angle;
    private float previousAngle;
    private float velocity;
    private int age;
    private float wobbleRotation;
    private float wobbleVelocity;
    private long wobbleTick = -1L;

    /** Leaves the compass out of sections that ask for it with {@link JournalSection#hidesCompass}. */
    public static boolean hideOverSections = true;

    public CompassWidget(JournalArt art) {
        this.art = art;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) angle = facingAngle(player);
        previousAngle = angle;
    }

    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) return;
        previousAngle = angle;
        age++;
//#if MC >= 26.1
        //$$ if (level.getRespawnData().dimension() == level.dimension()) {
//#else
        if (level.dimensionType().natural()) {
//#endif
            velocity = (velocity + Mth.wrapDegrees(facingAngle(player) + sway(player) - angle) * STIFFNESS) * DRAG;
            angle += velocity;
        } else {
            angle = wobble(level.getGameTime());
        }
    }

    private float sway(LocalPlayer player) {
        float idle = IDLE_SWAY * (Mth.sin(age * 0.11f) + 0.6f * Mth.sin(age * 0.047f + 1.3f)) / 1.6f;
//#if MC >= 26.1
        //$$ float walk = WALK_SWAY * Math.clamp(player.avatarState().getInterpolatedBob(1.0f) / FULL_BOB, 0.0f, 1.0f) * Mth.sin(player.avatarState().getInterpolatedWalkDistance(1.0f) * Mth.PI);
//#else
        float walk = WALK_SWAY * Math.clamp(player.bob / FULL_BOB, 0.0f, 1.0f) * Mth.sin(player.walkDist * Mth.PI);
//#endif
        return idle + walk;
    }

    public void render(GuiGraphics graphics, JournalLayout layout, float partialTick) {
        layout.begin(graphics);
        Area compass = art.compass();
        JournalSprites.blit(graphics, JournalSprites.COMPASS, compass.x(), compass.y(), compass.width(), compass.height(), compass.width() * JournalSprites.ART_SCALE, compass.height() * JournalSprites.ART_SCALE);
        JournalSprites.blit(graphics, letters, compass.x(), compass.y(), compass.width(), compass.height(), compass.width() * JournalSprites.ART_SCALE, compass.height() * JournalSprites.ART_SCALE);
        needle(graphics, Mth.rotLerp(partialTick, previousAngle, angle));
        layout.end(graphics);
    }

    private void needle(GuiGraphics graphics, float degrees) {
        graphics.pose().pushPose();
        JournalGui.translate(graphics, art.needle().x() + art.needlePivotX(), art.needle().y() + art.needlePivotY());
        JournalGui.rotate(graphics, degrees);
        JournalSprites.blit(graphics, JournalSprites.COMPASS_NEEDLE, -art.needlePivotX(), -art.needlePivotY(), art.needle().width(), art.needle().height(), art.needle().width() * JournalSprites.ART_SCALE, art.needle().height() * JournalSprites.ART_SCALE);
        graphics.pose().popPose();
    }

    private static float facingAngle(LocalPlayer player) {
        return player.getYRot() - 180.0f;
    }

    private float wobble(long gameTime) {
        if (gameTime != wobbleTick) {
            wobbleTick = gameTime;
            double pull = Mth.positiveModulo(Math.random() - wobbleRotation + 0.5, 1.0) - 0.5;
            wobbleVelocity += (float) pull * WOBBLE_PULL;
            wobbleVelocity *= WOBBLE_DRAG;
            wobbleRotation = Mth.positiveModulo(wobbleRotation + wobbleVelocity, 1.0f);
        }
        return wobbleRotation * 360.0f;
    }
}
