package dev.elifian.journal.fabric.platform;

import dev.elifian.journal.common.platform.services.PlatformHelper;
import dev.elifian.journal.fabric.item.FabricJournalItem;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
//#if MC < 26.1
import dev.elifian.journal.fabric.client.ShadowedEditBox;
//#endif
//#if MC >= 26.3
//$$ import net.minecraft.world.attribute.EnvironmentAttributeMap;
//$$ import net.minecraft.world.level.biome.Biome;
//#endif

public final class FabricPlatformHelper implements PlatformHelper {

    @Override
    public Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public String modName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> container.getMetadata().getName()).orElse(modId);
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Map<EntityType<? extends LivingEntity>, AttributeSupplier> livingAttributes() {
        return new HashMap<>(DefaultAttributes.SUPPLIERS);
    }

    @Override
    public boolean hasChannel(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return ServerPlayNetworking.canSend(player, type);
    }

    @Override
    public boolean serverHasChannel(CustomPacketPayload.Type<?> type) {
        return ClientPlayNetworking.canSend(type);
    }

    @Override
    public List<PackResources> modPacks(String modId, PackLocationInfo location) {
        return FabricLoader.getInstance().getModContainer(modId).orElseThrow().getRootPaths().stream().<PackResources>map(root -> new PathPackResources(location, root)).toList();
    }

    @Override
    public void setTextShadow(EditBox box, boolean shadow) {
//#if MC >= 26.1
        //$$ box.setTextShadow(shadow);
//#else
        ((ShadowedEditBox) box).wanderersJournal$setTextShadow(shadow);
//#endif
    }

    @Override
    public Item journalItem(Item.Properties properties) {
        return new FabricJournalItem(properties);
    }
//#if MC >= 26.3
//$$
    //$$ @Override
    //$$ public EnvironmentAttributeMap biomeAttributes(Biome biome) {
        //$$ return biome.getAttributes();
    //$$ }
//#endif
}
