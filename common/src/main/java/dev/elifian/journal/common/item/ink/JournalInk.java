package dev.elifian.journal.common.item.ink;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.notice.JournalNotice;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.4
//$$ import net.minecraft.util.CommonColors;
//#endif

public record JournalInk(int[] dyes, int universal) {

    private static final int DYE_COUNT = DyeColor.values().length;
    private static final int DROPS_PER_DYE = 16;
    public static final TagKey<Item> PRISMATIC_SOURCES = TagKey.create(Registries.ITEM, WanderersJournal.id("ink/prismatic"));
    private static final List<TagKey<Item>> DYE_SOURCES = Arrays.stream(DyeColor.values()).map(dye -> TagKey.create(Registries.ITEM, WanderersJournal.id("ink/" + dye.getName()))).toList();
    public static final JournalInk EMPTY = new JournalInk(new int[DYE_COUNT], 0);
    public static final Codec<JournalInk> CODEC = Codec.INT.listOf(DYE_COUNT + 1, DYE_COUNT + 1).xmap(JournalInk::fromList, JournalInk::toList);
    public static final StreamCodec<ByteBuf, JournalInk> STREAM_CODEC = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(DYE_COUNT + 1)).map(JournalInk::fromList, JournalInk::toList);

    public static TagKey<Item> sources(DyeColor dye) {
        return DYE_SOURCES.get(dye.getId());
    }

    public static int color(DyeColor dye) {
//#if MC >= 26.4
        //$$ return CommonColors.TEXTURE_TINT_COLORS.pick(dye);
//#else
        return dye.getTextureDiffuseColor();
//#endif
    }

    public static boolean free() {
        return InkSettings.current().mode() == InkMode.FREE;
    }

    public static boolean free(Player player) {
        return free() || player.getAbilities().instabuild;
    }

    public static long drops(long blocks) {
        return Math.ceilDiv(blocks * DROPS_PER_DYE, InkSettings.current().blocksPerDye());
    }

    public static void setFree(boolean free) {
        InkSettings settings = InkSettings.current();
        InkSettings.set(new InkSettings(free ? InkMode.FREE : InkMode.DYE, settings.blocksPerDye(), settings.multiDyeMultiplier()));
    }

    public static JournalInk of(ItemStack journal) {
        return journal.getOrDefault(JournalItems.ink(), EMPTY);
    }

    public static DyeColor nearestDye(int rgb) {
        DyeColor nearest = DyeColor.WHITE;
        long best = Long.MAX_VALUE;
        for (DyeColor dye : DyeColor.values()) {
            long distance = distance(rgb, color(dye));
            if (distance < best) {
                best = distance;
                nearest = dye;
            }
        }
        return nearest;
    }

    public static long distance(int rgb, int other) {
        long red = (rgb >> 16 & 0xFF) - (other >> 16 & 0xFF);
        long green = (rgb >> 8 & 0xFF) - (other >> 8 & 0xFF);
        long blue = (rgb & 0xFF) - (other & 0xFF);
        return red * red + green * green + blue * blue;
    }

    public static int dye(ItemStack journal, DyeColor dye) {
        return of(journal).dyes[dye.getId()];
    }

    public static int universal(ItemStack journal) {
        return of(journal).universal;
    }

    public static int remaining(ItemStack journal, int rgb) {
        if (free()) return Integer.MAX_VALUE;
        JournalInk ink = of(journal);
        return saturate(ink.dyes[nearestDye(rgb).getId()], ink.universal);
    }

    public static boolean consume(ItemStack journal, int rgb, int blocks) {
        if (free()) return true;
        if (remaining(journal, rgb) < blocks) return false;
        JournalInk ink = of(journal);
        int nearest = nearestDye(rgb).getId();
        int[] dyes = ink.dyes.clone();
        int fromDye = Math.min(dyes[nearest], blocks);
        dyes[nearest] -= fromDye;
        journal.set(JournalItems.ink(), new JournalInk(dyes, ink.universal - (blocks - fromDye)));
        return true;
    }

    public static @Nullable Component shortage(Player player, ItemStack journal, int rgb, int blocks) {
        if (journal.isEmpty()) return Component.translatable("message.wanderers_journal.no_journal");
        if (free(player)) return null;
        return remaining(journal, rgb) < blocks ? Component.translatable("message.wanderers_journal.no_ink", drops(blocks)) : null;
    }

    public static boolean spend(ServerPlayer player, int rgb, int blocks) {
        if (blocks == 0) return true;
        ItemStack journal = JournalItems.find(player);
        Component shortage = shortage(player, journal, rgb, blocks);
        if (shortage == null) return free(player) || consume(journal, rgb, blocks);
        JournalNotice.send(player, JournalNotice.Kind.INK, shortage);
        return false;
    }

    public static void add(ItemStack journal, DyeColor dye, int blocks) {
        JournalInk ink = of(journal);
        int[] dyes = ink.dyes.clone();
        dyes[dye.getId()] = saturate(dyes[dye.getId()], blocks);
        journal.set(JournalItems.ink(), new JournalInk(dyes, ink.universal));
    }

    public static void addUniversal(ItemStack journal, int blocks) {
        JournalInk ink = of(journal);
        journal.set(JournalItems.ink(), new JournalInk(ink.dyes, saturate(ink.universal, blocks)));
    }

    private static int saturate(int stock, int blocks) {
        return (int) Math.min((long) stock + blocks, Integer.MAX_VALUE);
    }

    private static JournalInk fromList(List<Integer> list) {
        return new JournalInk(list.subList(0, DYE_COUNT).stream().mapToInt(Integer::intValue).toArray(), list.get(DYE_COUNT));
    }

    private static List<Integer> toList(JournalInk ink) {
        List<Integer> list = new ArrayList<>(Arrays.stream(ink.dyes).boxed().toList());
        list.add(ink.universal);
        return list;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof JournalInk ink && universal == ink.universal && Arrays.equals(dyes, ink.dyes);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(dyes) + universal;
    }
}
