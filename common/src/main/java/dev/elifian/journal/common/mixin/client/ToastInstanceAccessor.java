package dev.elifian.journal.common.mixin.client;

import net.minecraft.client.gui.components.toasts.Toast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

//#if MC >= 26.1
//$$ @Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager$ToastInstance")
//#else
@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastComponent$ToastInstance")
//#endif
public interface ToastInstanceAccessor {

    @Invoker("getToast")
    Toast wanderersJournal$toast();

//#if MC >= 26.1
    //$$ @Accessor("firstSlotIndex")
//#else
    @Accessor("index")
//#endif
    int wanderersJournal$index();

    @Mutable
//#if MC >= 26.1
    //$$ @Accessor("firstSlotIndex")
//#else
    @Accessor("index")
//#endif
    void wanderersJournal$setIndex(int index);

//#if MC >= 26.1
    //$$ @Accessor("occupiedSlotCount")
//#else
    @Accessor("slotCount")
//#endif
    int wanderersJournal$slotCount();
}
