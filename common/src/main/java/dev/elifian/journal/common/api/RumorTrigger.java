package dev.elifian.journal.common.api;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;

/**
 * An event in the {@code triggers} of a rumour file that tells the rumour; {@code chance} from 0 to 1 is how often it does.
 * Types are added with {@link JournalApi#registerRumorTrigger} and fired with {@link JournalApi#fireRumorTrigger}.
 */
public interface RumorTrigger {

    Codec<Float> CHANCE = Codec.floatRange(0.0f, 1.0f);

    ResourceLocation type();

    /** Probability from 0 to 1 that a fired trigger tells the rumour. */
    float chance();
}
