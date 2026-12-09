//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
//#if MC >= 26.4
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//#else
//$$ import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif

public final class ImageTextures {

//#if MC >= 26.4
    private static final Map<Identifier, TextureResources> OWNED = new HashMap<>();
//#endif

    private ImageTextures() {
    }

//#if MC >= 26.4
    public static void register(Identifier id, NativeImage image) {
        TextureResources resources = TextureResources.from2dImage(id::toString, image);
        image.close();
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
        TextureResources replaced = OWNED.put(id, resources);
        if (replaced != null) replaced.close();
    }

    public static void release(Identifier id) {
        Minecraft.getInstance().getTextureManager().release(id);
        OWNED.remove(id).close();
    }

    public static GpuTextureView view(TextureHandle texture) {
        return texture.textureView();
    }

    public static GpuSampler sampler(TextureHandle texture) {
        return texture.sampler();
    }
//#else
    //$$ public static void register(Identifier id, NativeImage image) {
        //$$ Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
    //$$ }
//$$
    //$$ public static void release(Identifier id) {
        //$$ Minecraft.getInstance().getTextureManager().release(id);
    //$$ }
//$$
    //$$ public static GpuTextureView view(TextureHandle texture) {
        //$$ return texture.getTextureView();
    //$$ }
//$$
    //$$ public static GpuSampler sampler(TextureHandle texture) {
        //$$ return texture.getSampler();
    //$$ }
//#endif
}
