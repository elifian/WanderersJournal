//#file-if MC >= 26.1
package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public final class WidgetClicks {

    private WidgetClicks() {
    }

    public static MouseButtonEvent at(double x, double y, int button) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(button, Minecraft.getInstance().hasShiftDown() ? InputConstants.MOD_SHIFT : 0));
    }

    public static KeyEvent key(int keyCode, int scanCode, int modifiers) {
//#if MC >= 26.4
        return new KeyEvent(keyCode, scanCode, modifiers, false);
//#else
        //$$ return new KeyEvent(keyCode, scanCode, modifiers);
//#endif
    }
}
