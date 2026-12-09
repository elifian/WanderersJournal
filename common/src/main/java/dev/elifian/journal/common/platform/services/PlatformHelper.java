package dev.elifian.journal.common.platform.services;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
//#if MC >= 26.3
//$$ import net.minecraft.world.attribute.EnvironmentAttributeMap;
//$$ import net.minecraft.world.level.biome.Biome;
//#endif

public interface PlatformHelper {

    Path configDirectory();

    String modName(String modId);

    boolean isModLoaded(String modId);

    Map<EntityType<? extends LivingEntity>, AttributeSupplier> livingAttributes();

    boolean hasChannel(ServerPlayer player, CustomPacketPayload.Type<?> type);

    boolean serverHasChannel(CustomPacketPayload.Type<?> type);

    List<PackResources> modPacks(String modId, PackLocationInfo location);

    void setTextShadow(EditBox box, boolean shadow);

    /** The journal item with the loader's hook that keeps the hand still while its components change. */
    Item journalItem(Item.Properties properties);
//#if MC >= 26.3
//$$
    //$$ EnvironmentAttributeMap biomeAttributes(Biome biome);
//#endif
}
