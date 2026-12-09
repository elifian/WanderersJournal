package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.2
//$$ import com.mojang.blaze3d.GpuFormat;
//#endif
//#if MC < 26.1
import net.minecraft.client.Minecraft;
//#endif

public final class RenderTargets {

    private RenderTargets() {
    }

//#if MC >= 26.3
    //$$ public static RenderTarget sized(@Nullable RenderTarget existing, int width, int height, boolean depth) {
        //$$ RenderTarget target = existing == null ? new TextureTarget("Wanderer's Journal", width, height, GpuFormat.RGBA8_UNORM, depth ? GpuFormat.D32_FLOAT : null) : existing;
        //$$ if (target.width != width || target.height != height) target.resize(width, height);
        //$$ return target;
    //$$ }
//#elseif MC >= 26.2
    //$$ public static RenderTarget sized(@Nullable RenderTarget existing, int width, int height, boolean depth) {
        //$$ RenderTarget target = existing == null ? new TextureTarget("Wanderer's Journal", width, height, depth, GpuFormat.RGBA8_UNORM) : existing;
        //$$ if (target.width != width || target.height != height) target.resize(width, height);
        //$$ return target;
    //$$ }
//#elseif MC >= 26.1
    //$$ public static RenderTarget sized(@Nullable RenderTarget existing, int width, int height, boolean depth) {
        //$$ RenderTarget target = existing == null ? new TextureTarget("Wanderer's Journal", width, height, depth) : existing;
        //$$ if (target.width != width || target.height != height) target.resize(width, height);
        //$$ return target;
    //$$ }
//#else
    public static RenderTarget sized(@Nullable RenderTarget existing, int width, int height, boolean depth, int filter) {
        RenderTarget target = existing == null ? new TextureTarget(width, height, depth, Minecraft.ON_OSX) : existing;
        if (target.width != width || target.height != height) target.resize(width, height, Minecraft.ON_OSX);
        target.setFilterMode(filter);
        return target;
    }
//#endif
}
