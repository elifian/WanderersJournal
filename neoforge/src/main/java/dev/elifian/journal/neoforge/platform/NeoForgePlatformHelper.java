package dev.elifian.journal.neoforge.platform;

import dev.elifian.journal.common.platform.services.PlatformHelper;
import dev.elifian.journal.neoforge.NeoForgeJournalItem;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.CommonHooks;
//#if MC >= 26.3
//$$ import net.minecraft.world.attribute.EnvironmentAttributeMap;
//$$ import net.minecraft.world.level.biome.Biome;
//$$ import net.neoforged.neoforge.resource.JarContentsPackResources;
//#else
import net.neoforged.neoforge.resource.ResourcePackLoader;
//#endif

public final class NeoForgePlatformHelper implements PlatformHelper {

    @Override
    public Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public String modName(String modId) {
        return ModList.get().getModContainerById(modId).map(container -> container.getModInfo().getDisplayName()).orElse(modId);
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public Map<EntityType<? extends LivingEntity>, AttributeSupplier> livingAttributes() {
        Map<EntityType<? extends LivingEntity>, AttributeSupplier> attributes = new HashMap<>(DefaultAttributes.SUPPLIERS);
        attributes.putAll(CommonHooks.getAttributesView());
        return attributes;
    }

    @Override
    public boolean hasChannel(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection.hasChannel(type);
    }

    @Override
    public boolean serverHasChannel(CustomPacketPayload.Type<?> type) {
        return Minecraft.getInstance().getConnection().hasChannel(type);
    }

    @Override
    public List<PackResources> modPacks(String modId, PackLocationInfo location) {
//#if MC >= 26.3
        //$$ return List.of(new JarContentsPackResources(location, ModList.get().getModFileById(modId).getFile().getContents(), ""));
//#else
        return List.of(ResourcePackLoader.createPackForMod(ModList.get().getModFileById(modId)).openPrimary(location));
//#endif
    }

    @Override
    public void setTextShadow(EditBox box, boolean shadow) {
        box.setTextShadow(shadow);
    }

    @Override
    public Item journalItem(Item.Properties properties) {
        return new NeoForgeJournalItem(properties);
    }
//#if MC >= 26.3
//$$
    //$$ @Override
    //$$ public EnvironmentAttributeMap biomeAttributes(Biome biome) {
        //$$ return biome.getModifiedEnvironmentAttributes();
    //$$ }
//#endif
}
