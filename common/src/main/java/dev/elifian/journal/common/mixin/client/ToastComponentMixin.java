package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.gui.JournalToast;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC < 26.1
import net.minecraft.client.gui.GuiGraphics;
//#endif

@Mixin(ToastComponent.class)
public abstract class ToastComponentMixin {

//#if MC >= 26.1
    //$$ @Shadow
    //$$ @Final
    //$$ private List<?> visibleToasts;
//#else
    @Shadow
    @Final
    private List<?> visible;
//#endif

    @Shadow
    @Final
    private BitSet occupiedSlots;

    // TAIL: reorders slots after vanilla has laid out the toasts.
//#if MC >= 26.1
    //$$ @Inject(method = "update", at = @At("TAIL"))
//#else
    @Inject(method = "render", at = @At("TAIL"))
//#endif
//#if MC >= 26.1
    //$$ private void wanderersJournal$raiseJournalToasts(CallbackInfo callback) {
//#else
    private void wanderersJournal$raiseJournalToasts(GuiGraphics graphics, CallbackInfo callback) {
//#endif
        List<?> visible = wanderersJournal$visible();
        boolean journal = false;
        for (Object instance : visible) {
            journal |= ((ToastInstanceAccessor) instance).wanderersJournal$toast() instanceof JournalToast;
        }
        if (!journal) return;
        List<ToastInstanceAccessor> instances = new ArrayList<>(visible.size());
        for (Object instance : visible) instances.add((ToastInstanceAccessor) instance);
        instances.sort(Comparator.comparingInt(ToastInstanceAccessor::wanderersJournal$index));
        for (ToastInstanceAccessor instance : instances) {
            if (!(instance.wanderersJournal$toast() instanceof JournalToast toast)) continue;
            int index = instance.wanderersJournal$index();
            int target = index;
            while (target > 0 && !occupiedSlots.get(target - 1)) target--;
            if (target == index) continue;
            int slots = instance.wanderersJournal$slotCount();
            occupiedSlots.clear(index, index + slots);
            occupiedSlots.set(target, target + slots);
            instance.wanderersJournal$setIndex(target);
            toast.rise((index - target) * Toast.SLOT_HEIGHT);
        }
    }

//#if MC >= 26.1
    //$$ private List<?> wanderersJournal$visible() {
        //$$ return visibleToasts;
    //$$ }
//#else
    private List<?> wanderersJournal$visible() {
        return visible;
    }
//#endif
}
