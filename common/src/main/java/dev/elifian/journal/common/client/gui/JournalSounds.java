package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.sound.JournalSoundEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
//#if MC >= 26.4
//$$ import net.minecraft.core.Holder;
//#endif

public final class JournalSounds {

    private static final long PAGE_BURST_MILLIS = 250L;
    private static final long DELETE_BURST_MILLIS = 120L;
    private static final float[] PAGE_TONES = {0.8f, 0.9f, 1.0f, 1.12f, 1.25f};
    private static final float PAGE_JITTER = 0.02f;
    private static final float WRITE_PITCH = 1.1f;
    private static final float WRITE_JITTER = 0.2f;
    private static final RandomSource RANDOM = RandomSource.create();

    private static long lastPage;
    private static long lastDelete;
    private static int lastTone;

    private JournalSounds() {
    }

    public static void click() {
        play(JournalSoundEvents.UI_CLICK);
    }

    public static void toggle() {
        play(JournalSoundEvents.UI_TOGGLE);
    }

    public static void tab() {
        play(JournalSoundEvents.UI_TAB);
    }

    public static void page() {
        long now = Util.getMillis();
        boolean burst = now - lastPage < PAGE_BURST_MILLIS;
        lastPage = now;
        if (burst) return;
        int tone = RANDOM.nextInt(PAGE_TONES.length - 1);
        lastTone = tone >= lastTone ? tone + 1 : tone;
        play(JournalSoundEvents.UI_PAGE, PAGE_TONES[lastTone] + (RANDOM.nextFloat() * 2.0f - 1.0f) * PAGE_JITTER);
    }

    public static void write() {
        play(JournalSoundEvents.UI_WRITE, WRITE_PITCH + (RANDOM.nextFloat() * 2.0f - 1.0f) * WRITE_JITTER);
    }

    public static void select() {
        play(JournalSoundEvents.UI_SELECT);
    }

    public static void place() {
        play(JournalSoundEvents.UI_PLACE);
    }

    public static void save() {
        play(JournalSoundEvents.UI_SAVE);
    }

    public static void cancel() {
        play(JournalSoundEvents.UI_CANCEL);
    }

    public static void delete() {
        long now = Util.getMillis();
        boolean burst = now - lastDelete < DELETE_BURST_MILLIS;
        lastDelete = now;
        if (burst) return;
        play(JournalSoundEvents.UI_DELETE);
    }

    public static void open() {
        play(JournalSoundEvents.JOURNAL_OPEN);
    }

    public static void close() {
        play(JournalSoundEvents.JOURNAL_CLOSE);
    }

    public static void discover() {
        play(JournalSoundEvents.JOURNAL_DISCOVER);
    }

    private static void play(SoundEvent sound) {
        play(sound, 1.0f);
    }

    private static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 1.0f));
    }
}
