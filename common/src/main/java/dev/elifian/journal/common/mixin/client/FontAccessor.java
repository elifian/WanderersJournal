package dev.elifian.journal.common.mixin.client;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if MC < 26.1
import java.util.function.Function;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
//#endif

@Mixin(Font.class)
public interface FontAccessor {

//#if MC >= 26.1
    //$$ @Accessor("provider")
    //$$ Font.Provider wanderersJournal$provider();
//#else
    @Accessor("fonts")
    Function<ResourceLocation, FontSet> wanderersJournal$fonts();
//#endif
}
