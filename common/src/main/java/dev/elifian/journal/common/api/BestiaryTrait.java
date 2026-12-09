package dev.elifian.journal.common.api;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

/** A combat weakness or immunity shown on a bestiary page; {@code translationKey} names the cause. */
public enum BestiaryTrait {
    SMITE(true, "enchantment.minecraft.smite"),
    BANE_OF_ARTHROPODS(true, "enchantment.minecraft.bane_of_arthropods"),
    IMPALING(true, "enchantment.minecraft.impaling"),
    HEALING_HARMS(true, "journal.wanderers_journal.bestiary.trait.healing"),
    WATER(true, "journal.wanderers_journal.bestiary.trait.water"),
    FREEZING_HURTS(true, "journal.wanderers_journal.bestiary.trait.freezing"),
    FIRE_IMMUNE(false, "journal.wanderers_journal.bestiary.trait.fire"),
    FREEZE_IMMUNE(false, "journal.wanderers_journal.bestiary.trait.freezing"),
    FALL_IMMUNE(false, "journal.wanderers_journal.bestiary.trait.fall"),
    POISON_IMMUNE(false, "journal.wanderers_journal.bestiary.trait.poison"),
    DEFLECTS_PROJECTILES(false, "journal.wanderers_journal.bestiary.trait.projectiles");

    public static final StreamCodec<ByteBuf, BestiaryTrait> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(BestiaryTrait::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), BestiaryTrait::ordinal);

    private final boolean weakness;
    private final String translationKey;

    BestiaryTrait(boolean weakness, String translationKey) {
        this.weakness = weakness;
        this.translationKey = translationKey;
    }

    public boolean weakness() {
        return weakness;
    }

    public String translationKey() {
        return translationKey;
    }
}
