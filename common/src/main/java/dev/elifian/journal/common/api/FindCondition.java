package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceLocation;

/** A requirement on the spot and moment a find is seen; a find counts only where all of its conditions hold. Types are added with {@link JournalApi#registerFindCondition}. */
public interface FindCondition {

    ResourceLocation type();

    /** Called on the server when a find is checked and on the client while photographs are matched to finds, so it must not touch server-only state. */
    boolean test(Sight sight);
}
