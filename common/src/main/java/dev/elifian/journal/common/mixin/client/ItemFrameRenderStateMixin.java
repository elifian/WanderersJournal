//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.scrap.FramedScrap;
import dev.elifian.journal.common.client.scrap.ScrapFrames;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemFrameRenderState.class)
abstract class ItemFrameRenderStateMixin implements FramedScrap {

    @Unique
    private ScrapFrames.@Nullable Drawing wanderersJournal$scrap;

    @Override
    public ScrapFrames.@Nullable Drawing wanderersJournal$scrap() {
        return wanderersJournal$scrap;
    }

    @Override
    public void wanderersJournal$setScrap(ScrapFrames.@Nullable Drawing scrap) {
        wanderersJournal$scrap = scrap;
    }
}
