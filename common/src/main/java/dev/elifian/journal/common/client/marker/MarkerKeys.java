package dev.elifian.journal.common.client.marker;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.JournalKeys;
//#endif

public final class MarkerKeys {

    public static final KeyMapping QUICK = new KeyMapping("key.wanderers_journal.quick_marker", InputConstants.KEY_N, "key.categories.wanderers_journal");
    public static final KeyMapping HIDE = new KeyMapping("key.wanderers_journal.hide_markers", InputConstants.KEY_H, "key.categories.wanderers_journal");

    private MarkerKeys() {
    }
}
