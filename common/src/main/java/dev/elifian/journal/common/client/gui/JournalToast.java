package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.network.s2c.NoticeS2CPacket;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class JournalToast implements Toast {

    private static final NineSlice PANEL = NineSlice.ui("frames/tooltip");
    private static final long DISPLAY_MILLIS = 4000L;
    private static final long SHINE_MILLIS = 700L;
    private static final int SHINE_WIDTH = 10;
    private static final int SHINE = 0x70FFF2C8;
    private static final int ICON_X = 6;
    private static final int TEXT_X = 26;
    private static final int TEXT_PAD = 6;
    private static final int TITLE_Y = 5;
    private static final int TEXT_Y = 15;
    private static final int BOTTOM_PAD = 4;
    private static final int MAX_LINES = 3;
    private static final int MIN_WIDTH = 150;
    private static final int MAX_WIDTH = 190;
    private static final int BAR_BOTTOM = 3;
    private static final int BAR_HEIGHT = 2;
    private static final float RISE_SECONDS = 0.25f;

    private final Icon icon;
    private final Object token;
    private final boolean chime;
    private final int lineCount;
    private final int height;
    private final int width;
    private final Component title;
    private final Tween rising = new Tween();
    private List<FormattedCharSequence> lines;
    private boolean lasting;
    private float progress;
    private boolean restarted;
    private boolean closed;
    private long shownFrom;
    private float riseFrom;
    private boolean chimed;
//#if MC >= 26.1
    //$$ private Visibility wanted = Visibility.HIDE;
//#endif

    private JournalToast(Icon icon, Component title, Component text, Object token, boolean chime) {
        this.icon = icon;
        this.token = token;
        this.chime = chime;
        this.title = title;
        Font font = JournalFonts.font();
        width = Math.clamp(TEXT_X + Math.max(font.width(title), font.width(text)) + TEXT_PAD, MIN_WIDTH, MAX_WIDTH);
        retext(text);
        lineCount = Math.min(MAX_LINES, lines.size());
        height = TEXT_Y + lineCount * font.lineHeight + BOTTOM_PAD;
    }

    @FunctionalInterface
    public interface Icon {

        void draw(GuiGraphics graphics, int x, int y);

        static Icon item(ItemLike item) {
            ItemStack stack = new ItemStack(item);
            return (graphics, x, y) -> graphics.renderFakeItem(stack, x, y);
        }

        static Icon sprite(ResourceLocation sprite) {
            return (graphics, x, y) -> JournalSprites.icon(graphics, sprite, x, y, JournalSprites.ICON_SIZE);
        }
    }

    private record Token(Component title, Component text) {
    }

    public static void discovery(Component title, Component name) {
        show(NoticeIcons.discovery(), title, name, true);
    }

    public static void notice(JournalNotice.Kind kind, Component text) {
        if (kind.tone() == JournalNotice.Tone.REFUSAL) JournalSounds.cancel();
        show(NoticeIcons.notice(kind), WanderersJournal.text("notice." + kind.key()), text, kind.tone() == JournalNotice.Tone.CHIME);
    }

    public static void accept(NoticeS2CPacket packet) {
        notice(packet.kind(), packet.text());
    }

    public static JournalToast lasting(Icon icon, Component title, Component text) {
        JournalToast toast = new JournalToast(icon, title, text, new Object(), false);
        toast.lasting = true;
//#if MC >= 26.2
        //$$ Minecraft.getInstance().gui.toastManager().addToast(toast);
//#else
        Minecraft.getInstance().getToasts().addToast(toast);
//#endif
        return toast;
    }

    private static void show(Icon icon, Component title, Component text, boolean chime) {
//#if MC >= 26.2
        //$$ ToastComponent toasts = Minecraft.getInstance().gui.toastManager();
//#else
        ToastComponent toasts = Minecraft.getInstance().getToasts();
//#endif
        Token token = new Token(title, text);
        JournalToast shown = toasts.getToast(JournalToast.class, token);
        if (shown != null) shown.restarted = true;
        else toasts.addToast(new JournalToast(icon, title, text, token, chime));
    }

    public void progress(Component text, float share) {
        retext(text);
        progress = share;
    }

    public void close() {
        lasting = false;
        closed = true;
    }

    public void rise(int pixels) {
        riseFrom = rising.running() ? pixels + riseFrom * (1.0f - rising.value(Tween.Ease.SINE_OUT)) : pixels;
        rising.start(RISE_SECONDS);
    }

    @Override
    public Object getToken() {
        return token;
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    private Visibility tick(ToastComponent toasts, long time) {
        if (chime && !chimed) {
            chimed = true;
            JournalSounds.discover();
        }
        if (restarted) {
            restarted = false;
            shownFrom = time;
        }
        if (closed) return Visibility.HIDE;
        return lasting || time - shownFrom < DISPLAY_MILLIS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }

    private void draw(GuiGraphics graphics, long time) {
        long shown = time - shownFrom;
        Font font = JournalFonts.font();
        graphics.pose().pushPose();
        if (rising.running()) {
//#if MC >= 26.1
            //$$ graphics.pose().translate(0.0f, riseFrom * (1.0f - rising.value(Tween.Ease.SINE_OUT)));
//#else
            graphics.pose().translate(0.0f, riseFrom * (1.0f - rising.value(Tween.Ease.SINE_OUT)), 0.0f);
//#endif
        }
        PANEL.draw(graphics, 0, 0, width, height);
        icon.draw(graphics, ICON_X, (height - JournalSprites.ICON_SIZE) / 2);
        graphics.drawString(font, clip(font, title), TEXT_X, TITLE_Y, JournalPalette.INK_SOFT, false);
        for (int line = 0; line < Math.min(lineCount, lines.size()); line++) {
            graphics.drawString(font, lines.get(line), TEXT_X, TEXT_Y + line * font.lineHeight, JournalPalette.INK, false);
        }
        if (lasting) drawBar(graphics);
        if (shown < SHINE_MILLIS) {
            int x = (int) (shown * (width + SHINE_WIDTH) / SHINE_MILLIS) - SHINE_WIDTH;
            int left = Math.clamp(x, 2, width - 2);
            int right = Math.clamp(x + SHINE_WIDTH, 2, width - 2);
            if (right > left) graphics.fill(left, 2, right, height - 2, SHINE);
        }
        graphics.pose().popPose();
    }

    private void drawBar(GuiGraphics graphics) {
        int right = width - TEXT_PAD;
        int bottom = height - BAR_BOTTOM;
        graphics.fill(TEXT_X, bottom - 1, right, bottom, JournalPalette.INK_FADED);
        graphics.fill(TEXT_X, bottom - BAR_HEIGHT, TEXT_X + Math.round((right - TEXT_X) * progress), bottom, JournalPalette.INK);
    }

    private void retext(Component text) {
        lines = JournalFonts.font().split(text, width - TEXT_X - TEXT_PAD);
    }

    private FormattedCharSequence clip(Font font, Component text) {
        return Language.getInstance().getVisualOrder(font.substrByWidth(text, width - TEXT_X - TEXT_PAD));
    }

//#if MC >= 26.1
    //$$ @Override
    //$$ public Visibility getWantedVisibility() {
        //$$ return wanted;
    //$$ }
//$$
    //$$ @Override
    //$$ public void update(ToastComponent toasts, long time) {
        //$$ wanted = tick(toasts, time);
    //$$ }
//$$
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphics graphics, Font font, long time) {
        //$$ draw(graphics, time);
    //$$ }
//#else
    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long time) {
        Visibility visibility = tick(toasts, time);
        draw(graphics, time);
        return visibility;
    }
//#endif
}
