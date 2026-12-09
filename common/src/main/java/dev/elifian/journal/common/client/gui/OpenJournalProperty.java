//#file-if MC >= 26.1
package dev.elifian.journal.common.client.gui;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public record OpenJournalProperty() implements ConditionalItemModelProperty {

    public static final MapCodec<OpenJournalProperty> MAP_CODEC = MapCodec.unit(new OpenJournalProperty());

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext context) {
        return OpenJournal.isOpen(stack, entity);
    }

    @Override
    public MapCodec<OpenJournalProperty> type() {
        return MAP_CODEC;
    }
}
