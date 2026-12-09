package dev.elifian.journal.common.client.gui.photo;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonStyle;
import dev.elifian.journal.common.client.gui.JournalButton;
import dev.elifian.journal.common.client.gui.JournalControls;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalIcon;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.Tween;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryTip;
import dev.elifian.journal.common.client.marker.MarkerArt;
import dev.elifian.journal.common.client.photo.ClientPhotos;
import dev.elifian.journal.common.client.photo.ClientPhotos.InventoryPhoto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class PhotoTray {

    public record Target(Component title, Component none, Function<InventoryPhoto, List<Choice>> choices, @Nullable Predicate<ResourceLocation> filled) {

        public static Target single(Component title, Component none, Function<InventoryPhoto, List<Choice>> choices) {
            return new Target(title, none, choices, null);
        }

        public static Target batch(Component title, Component none, Function<InventoryPhoto, List<Choice>> choices, Predicate<ResourceLocation> filled) {
            return new Target(title, none, choices, filled);
        }
    }

    public record Choice(ResourceLocation key, Component name, Runnable attach) {
    }

    private record Offer(InventoryPhoto photo, List<Choice> choices) {
    }

    private static final int INSET = 6;
    private static final int BUTTON_HEIGHT = 14;
    private static final int BUTTON_GAP = 3;
    private static final int TITLE_HEIGHT = 14;
    private static final int TRAY_PHOTO = 34;
    private static final int TRAY_PITCH = 42;
    private static final int HOVER_GROWTH = 4;
    private static final int HELD_PHOTO = 46;
    private static final int JITTER = 2;
    private static final int CHOICE_PITCH = 18;
    private static final int NAME_INSET = 4;
    private static final int PILE_SHOWN = 3;
    private static final int PILE_STEP = 2;
    private static final int PILE_TEXT_GAP = 4;
    private static final double DRAG_START = 3.0;
    private static final float HOVER_LIFT = 0.4f;
    private static final float RETURN_SECONDS = 0.2f;
    private static final int[] TRAY_TILTS = {-7, -4, -2, 3, 5, 8};
    private static final Component DRAG_HINT = WanderersJournal.text("photos.drag").withStyle(style -> style.withColor(JournalPalette.INK_SOFT));
    private static final Component PICK_HINT = WanderersJournal.text("photos.pick").withStyle(style -> style.withColor(JournalPalette.INK_SOFT));
    private static final Component PILE_DRAG = WanderersJournal.text("photos.pile_drag");
    private static final Component PILE_RETURN = WanderersJournal.text("photos.pile_return").withStyle(style -> style.withColor(JournalPalette.INK_SOFT));
    private static final Component PILE_SCROLL = WanderersJournal.text("photos.pile_scroll").withStyle(style -> style.withColor(JournalPalette.INK_SOFT));

    private final PhotoPeel peel;
    private final Tween returning = new Tween();
    private final Tween flight = new Tween();
    private final List<Offer> pile = new ArrayList<>();
    private List<Offer> offers = List.of();
    private List<Offer> loose = List.of();
    private @Nullable Target target;
    private Area drop = Area.EMPTY;
    private boolean overDrop;
    private @Nullable Offer chosen;
    private boolean open;
    private int anchor;
    private int scroll;
    private int held = -1;
    private boolean carryingPile;
    private int returned = -1;
    private boolean dragging;
    private double pressX;
    private double pressY;
    private double originX;
    private double originY;
    private double returnX;
    private double returnY;
    private double flightX;
    private double flightY;

    public PhotoTray(PhotoPeel peel) {
        this.peel = peel;
    }

    public boolean isOpen() {
        return open;
    }

    public int anchor() {
        return anchor;
    }

    public void open(Target target, int anchorPage, Area dropFrame) {
        this.target = target;
        anchor = anchorPage;
        drop = dropFrame;
        chosen = null;
        scroll = 0;
        held = -1;
        carryingPile = false;
        open = true;
        pile.clear();
        offers = new ArrayList<>();
        for (InventoryPhoto photo : ClientPhotos.carried(Minecraft.getInstance().player)) {
            List<Choice> choices = target.choices().apply(photo);
            if (!choices.isEmpty()) offers.add(new Offer(photo, choices));
        }
        sortOut();
    }

    public void close() {
        open = false;
        chosen = null;
        held = -1;
        carryingPile = false;
        pile.clear();
        offers = List.of();
        loose = List.of();
    }

    public void render(GuiGraphics graphics, Font font, Area page, int ax, int ay, BestiaryTip tip) {
        JournalControls controls = JournalGui.controls();
        controls.modal();
        controls.region(graphics, page);
        MarkerArt.panel(graphics, page.x(), page.y(), page.width(), page.height());
        Area inner = inner(page);
        graphics.drawString(font, title(), inner.x(), inner.y(), JournalPalette.INK, false);
        MarkerArt.underline(graphics, inner.x(), inner.y() + font.lineHeight + 1, inner.width(), true);
        int top = list(page).y();
        if (chosen == null && offers.isEmpty()) {
            BestiaryArt.draw(graphics, font, BestiaryArt.lines(font, target.none(), inner.width(), 6), inner.x(), top + 2, JournalPalette.INK_SOFT);
        } else if (chosen == null) {
            renderTray(graphics, font, page, ax, ay, tip);
        } else {
            renderChoices(graphics, font, page);
        }
        if (chosen == null) return;
        Area back = back(page);
        JournalButton backButton = controls.artButton(graphics, back, this::back);
        backButton.draw(graphics, JournalIcon.BACK.framed());
        if (backButton.hovered()) tip.show(WanderersJournal.text("photos.back"));
    }

    public boolean mouseClicked(Area page, double ax, double ay) {
        if (!page.contains(ax, ay)) {
            close();
            return true;
        }
        if (chosen == null) press(page, ax, ay);
        return true;
    }

    private void back() {
        JournalSounds.click();
        chosen = null;
        scroll = 0;
    }

    public boolean mouseDragged(double ax, double ay) {
        if (!holding()) return false;
        if (Math.hypot(ax - pressX, ay - pressY) >= DRAG_START) dragging = true;
        return true;
    }

    public boolean mouseReleased(double ax, double ay) {
        if (!holding()) return false;
        double x = ax + originX - pressX;
        double y = ay + originY - pressY;
        if (carryingPile) {
            carryingPile = false;
            if (dragging && drop.contains(ax, ay)) attachPile();
            else if (dragging) fly(x, y);
            return true;
        }
        if (!dragging || drop.contains(ax, ay)) {
            place(loose.get(held), x, y);
        } else {
            returned = held;
            returnX = x - originX;
            returnY = y - originY;
            returning.start(RETURN_SECONDS);
        }
        held = -1;
        return true;
    }

    public boolean mouseScrolled(Area page, double ax, double ay, double scrollY) {
        if (holding()) return true;
        if (chosen == null && pile.size() > 1 && overPile(pileRow(page), ax, ay)) {
            Collections.rotate(pile, scrollY > 0 ? 1 : -1);
            flight.stop();
            JournalSounds.select();
            return true;
        }
        Area list = list(page);
        int step = chosen == null ? columns(list) : 1;
        scroll = Math.clamp(scroll + (scrollY > 0 ? -step : step), 0, lastScroll(list));
        return true;
    }

    public boolean keyPressed(int keyCode) {
        if (keyCode != InputConstants.KEY_ESCAPE) return false;
        close();
        return true;
    }

    private void renderTray(GuiGraphics graphics, Font font, Area page, int ax, int ay, BestiaryTip tip) {
        Area list = list(page);
        for (int i = 0; i < visible(list) && scroll + i < loose.size(); i++) {
            int index = scroll + i;
            if (index == held) continue;
            Offer offer = loose.get(index);
            double x = slotX(list, i, offer);
            double y = slotY(list, i, offer);
            float lift = index == returned && returning.running() ? 1.0f - returning.value(Tween.Ease.SINE_OUT) : 0.0f;
            boolean hovered = !holding() && lift == 0.0f && Math.abs(ax - x) <= TRAY_PHOTO / 2.0 && Math.abs(ay - y) <= TRAY_PHOTO / 2.0;
            PhotoArt.loose(graphics, offer.photo().stack(), x + returnX * lift, y + returnY * lift, hovered ? TRAY_PHOTO + HOVER_GROWTH : TRAY_PHOTO, tilt(offer), hovered ? HOVER_LIFT : lift);
            if (hovered) {
                tip.showLines(piles() ? List.of(names(offer.choices()), DRAG_HINT, PICK_HINT) : List.of(names(offer.choices()), DRAG_HINT));
            }
        }
        if (!pile.isEmpty()) renderPileRow(graphics, font, page, ax, ay, tip);
        overDrop = holding() && JournalGui.controls().region(graphics, drop);
    }

    private void renderPileRow(GuiGraphics graphics, Font font, Area page, int ax, int ay, BestiaryTip tip) {
        Area row = pileRow(page);
        double x = pileX(row);
        double y = pileY(row);
        boolean hovered = !holding() && overPile(row, ax, ay);
        if (!carryingPile) {
            float flown = flight.running() ? flight.value(Tween.Ease.SINE_OUT) : 1.0f;
            double topX = Mth.lerp(flown, flightX, x);
            double topY = Mth.lerp(flown, flightY, y);
            Offer top = pile.getLast();
            renderPile(graphics, x, y, topX, topY, hovered ? TRAY_PHOTO + HOVER_GROWTH : TRAY_PHOTO, tilt(top), hovered || flown < 1.0f ? HOVER_LIFT : 0.0f);
        }
        int textX = row.x() + TRAY_PITCH + PILE_SHOWN * PILE_STEP + PILE_TEXT_GAP;
        Component count = WanderersJournal.text("photos.pile", pile.size());
        graphics.drawString(font, count, textX, row.y() + PILE_TEXT_GAP, JournalPalette.INK, false);
        BestiaryArt.draw(graphics, font, BestiaryArt.lines(font, PILE_DRAG, row.right() - textX, 2), textX, row.y() + PILE_TEXT_GAP + font.lineHeight + 2, JournalPalette.INK_SOFT);
        if (hovered) {
            tip.showLines(pile.size() > 1 ? List.of(count, PILE_SCROLL, PILE_RETURN) : List.of(count, PILE_RETURN));
        }
    }

    private void renderPile(GuiGraphics graphics, double x, double y, double topX, double topY, int size, float topTilt, float lift) {
        int shown = Math.min(pile.size(), PILE_SHOWN);
        for (int depth = shown - 1; depth > 0; depth--) {
            Offer offer = pile.get(pile.size() - 1 - depth);
            PhotoArt.loose(graphics, offer.photo().stack(), x + depth * PILE_STEP, y + depth * PILE_STEP, size, tilt(offer), lift);
        }
        PhotoArt.loose(graphics, pile.getLast().photo().stack(), topX, topY, size, topTilt, lift);
    }

    public void renderHeld(GuiGraphics graphics, int ax, int ay) {
        if (!holding() || chosen != null) return;
        double x = ax + originX - pressX;
        double y = ay + originY - pressY;
        boolean straight = drop.contains(ax, ay);
        if (carryingPile) {
            renderPile(graphics, x, y, x, y, HELD_PHOTO, straight ? 0.0f : tilt(pile.getLast()), 1.0f);
            return;
        }
        Offer offer = loose.get(held);
        PhotoArt.loose(graphics, offer.photo().stack(), x, y, HELD_PHOTO, straight ? 0.0f : tilt(offer), 1.0f);
    }

    public boolean holding() {
        return held >= 0 || carryingPile;
    }

    public boolean dropsOn(Area frame) {
        return holding() && overDrop && drop.equals(frame);
    }

    private void renderChoices(GuiGraphics graphics, Font font, Area page) {
        Area list = list(page);
        List<Choice> choices = chosen.choices();
        for (int i = 0; i < visible(list) && scroll + i < choices.size(); i++) {
            Area row = row(list, i);
            Choice choice = choices.get(scroll + i);
            if (JournalGui.controls().button(graphics, row, () -> attach(choice))) {
                ButtonStyle.HOVER_FRAME.draw(graphics, row);
            }
            BestiaryArt.draw(graphics, font, BestiaryArt.lines(font, choice.name(), row.width() - 2 * NAME_INSET, 1), row.x() + NAME_INSET, row.y() + (row.height() - font.lineHeight) / 2 + 1, JournalPalette.INK);
        }
    }

    private void press(Area page, double ax, double ay) {
        Area row = pileRow(page);
        if (!pile.isEmpty() && overPile(row, ax, ay)) {
            if (Screen.hasShiftDown()) {
                pile.removeLast();
                flight.stop();
                sortOut();
                clampScroll(page);
                JournalSounds.click();
            } else {
                carryingPile = true;
                grab(ax, ay, pileX(row), pileY(row));
                JournalSounds.select();
            }
            return;
        }
        Area list = list(page);
        for (int i = 0; i < visible(list) && scroll + i < loose.size(); i++) {
            Offer offer = loose.get(scroll + i);
            double x = slotX(list, i, offer);
            double y = slotY(list, i, offer);
            if (Math.abs(ax - x) > TRAY_PHOTO / 2.0 || Math.abs(ay - y) > TRAY_PHOTO / 2.0) continue;
            if (piles() && Screen.hasShiftDown()) {
                pile.add(offer);
                sortOut();
                fly(x, y);
                clampScroll(page);
                JournalSounds.click();
                return;
            }
            held = scroll + i;
            grab(ax, ay, x, y);
            JournalSounds.select();
            return;
        }
    }

    private void grab(double ax, double ay, double x, double y) {
        returned = -1;
        dragging = false;
        pressX = ax;
        pressY = ay;
        originX = x;
        originY = y;
    }

    private void fly(double x, double y) {
        flightX = x;
        flightY = y;
        flight.start(RETURN_SECONDS);
    }

    private void sortOut() {
        loose = offers.stream().filter(offer -> !pile.contains(offer)).toList();
        returned = -1;
    }

    private void place(Offer offer, double x, double y) {
        if (offer.choices().size() > 1) {
            chosen = offer;
            scroll = 0;
            return;
        }
        Choice choice = offer.choices().getFirst();
        peel.tuckIn(choice.key(), x - (drop.x() + drop.width() / 2.0), y - (drop.y() + drop.height() / 2.0));
        attach(choice);
    }

    private void attach(Choice choice) {
        JournalSounds.place();
        choice.attach().run();
        close();
    }

    private void attachPile() {
        List<Offer> batch = new ArrayList<>(pile);
        batch.sort(Comparator.comparingInt((Offer offer) -> offer.photo().slot()).thenComparing(Comparator.comparingInt((Offer offer) -> offer.photo().index()).reversed()));
        Set<ResourceLocation> pages = new HashSet<>();
        int pasted = 0;
        for (Offer offer : batch) {
            for (Choice choice : offer.choices()) {
                if (target.filled().test(choice.key()) || !pages.add(choice.key())) continue;
                choice.attach().run();
                pasted++;
                break;
            }
        }
        JournalSounds.place();
        Component result = pasted > 0 ? WanderersJournal.text("photos.batch_done", pasted) : WanderersJournal.text("photos.batch_none");
//#if MC >= 26.2
        //$$ SystemToast.addOrUpdate(Minecraft.getInstance().gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, WanderersJournal.text("photos.batch_title"), result);
//#else
        SystemToast.addOrUpdate(Minecraft.getInstance().getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, WanderersJournal.text("photos.batch_title"), result);
//#endif
        close();
    }

    private boolean piles() {
        return target.filled() != null;
    }

    private Component title() {
        return chosen == null ? target.title() : WanderersJournal.text("photos.which");
    }

    private void clampScroll(Area page) {
        scroll = Math.clamp(scroll, 0, lastScroll(list(page)));
    }

    private int lastScroll(Area list) {
        int count = chosen == null ? loose.size() : chosen.choices().size();
        int step = chosen == null ? columns(list) : 1;
        return Mth.positiveCeilDiv(Math.max(0, count - visible(list)), step) * step;
    }

    private int visible(Area list) {
        if (chosen != null) return Math.max(1, list.height() / CHOICE_PITCH);
        return columns(list) * Math.max(1, list.height() / TRAY_PITCH);
    }

    private static int columns(Area list) {
        return Math.max(1, list.width() / TRAY_PITCH);
    }

    private static double slotX(Area list, int index, Offer offer) {
        int columns = columns(list);
        return list.x() + (list.width() - columns * TRAY_PITCH) / 2.0 + index % columns * TRAY_PITCH + TRAY_PITCH / 2.0 + jitter(offer, 0);
    }

    private static double slotY(Area list, int index, Offer offer) {
        return list.y() + index / columns(list) * TRAY_PITCH + TRAY_PITCH / 2.0 + jitter(offer, 1);
    }

    private static int jitter(Offer offer, int axis) {
        return Math.floorMod(offer.photo().slot() * 7 + offer.photo().index() * 11 + axis * 3, 2 * JITTER + 1) - JITTER;
    }

    private static float tilt(Offer offer) {
        return TRAY_TILTS[Math.floorMod(offer.photo().slot() * 5 + offer.photo().index() * 3, TRAY_TILTS.length)];
    }

    private static double pileX(Area row) {
        return row.x() + TRAY_PITCH / 2.0;
    }

    private static double pileY(Area row) {
        return row.y() + TRAY_PITCH / 2.0;
    }

    private static boolean overPile(Area row, double ax, double ay) {
        double reach = TRAY_PHOTO / 2.0 + (PILE_SHOWN - 1) * PILE_STEP;
        return Math.abs(ax - pileX(row)) <= reach && Math.abs(ay - pileY(row)) <= reach;
    }

    private static Area row(Area list, int index) {
        return new Area(list.x(), list.y() + index * CHOICE_PITCH, list.width(), CHOICE_PITCH - 2);
    }

    private static Component names(List<Choice> choices) {
        return ComponentUtils.formatList(choices, BestiaryArt.LIST_SEPARATOR, Choice::name);
    }

    private static Area inner(Area page) {
        return new Area(page.x() + INSET, page.y() + INSET, page.width() - 2 * INSET, page.height() - 2 * INSET);
    }

    private static Area back(Area page) {
        Area inner = inner(page);
        return new Area(inner.x(), inner.bottom() - BUTTON_HEIGHT, JournalIcon.SIZE, BUTTON_HEIGHT);
    }

    private static Area pileRow(Area page) {
        Area inner = inner(page);
        return new Area(inner.x(), inner.y() + TITLE_HEIGHT, inner.width(), TRAY_PITCH);
    }

    private Area list(Area page) {
        Area inner = inner(page);
        int top = chosen == null && !pile.isEmpty() ? pileRow(page).bottom() + BUTTON_GAP : inner.y() + TITLE_HEIGHT;
        int bottom = chosen == null ? inner.bottom() : back(page).y() - BUTTON_GAP;
        return new Area(inner.x(), top, inner.width(), bottom - top);
    }
}
