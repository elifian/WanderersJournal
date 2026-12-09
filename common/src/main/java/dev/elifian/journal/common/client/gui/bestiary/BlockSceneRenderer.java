//#file-if MC >= 26.1
package dev.elifian.journal.common.client.gui.bestiary;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.elifian.journal.common.find.FindEntry;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//#if MC < 26.2
//$$ import net.minecraft.client.renderer.MultiBufferSource;
//$$ import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
//#endif

public final class BlockSceneRenderer extends PictureInPictureRenderer<BlockSceneRenderer.State> {

    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

    private final BlockModelResolver blocks = new BlockModelResolver(Minecraft.getInstance().getModelManager());
    private final BlockModelRenderState model = new BlockModelRenderState();

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    private void submitScene(State scene, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.scale(1.0f, 1.0f, -1.0f);
        poseStack.translate(scene.offsetX(), scene.offsetY(), 0.0f);
        poseStack.scale(scene.size(), -scene.size(), scene.size());
        poseStack.rotate(scene.rotation());
        poseStack.translate(-scene.center().x, -scene.center().y, -scene.center().z);
        for (FindEntry.Placed placed : scene.picture()) {
            poseStack.pushPose();
            poseStack.translate(placed.pos().getX(), placed.pos().getY(), placed.pos().getZ());
            blocks.update(model, placed.state(), DISPLAY);
            model.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0f;
    }

    @Override
    protected String getTextureLabel() {
        return "wanderers_journal_scene";
    }

    public record State(List<FindEntry.Placed> picture, Quaternionf rotation, Vector3f center, float offsetX, float offsetY, float size, int x0, int y0, int x1, int y1, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {

        @Override
        public float scale() {
            return 1.0f;
        }
    }

//#if MC >= 26.2
    @Override
    protected void renderToTexture(State scene, PoseStack poseStack, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
        submitScene(scene, poseStack, collector);
    }
//#else
    //$$ public BlockSceneRenderer(MultiBufferSource.BufferSource bufferSource) {
        //$$ super(bufferSource);
    //$$ }
//$$
    //$$ @Override
    //$$ protected void renderToTexture(State scene, PoseStack poseStack) {
        //$$ Minecraft minecraft = Minecraft.getInstance();
        //$$ minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        //$$ FeatureRenderDispatcher features = minecraft.gameRenderer.getFeatureRenderDispatcher();
        //$$ submitScene(scene, poseStack, features.getSubmitNodeStorage());
        //$$ features.renderAllFeatures();
    //$$ }
//#endif
}
