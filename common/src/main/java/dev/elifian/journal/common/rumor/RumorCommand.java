package dev.elifian.journal.common.rumor;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.ToIntFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
//#if MC >= 26.4
//$$ import net.minecraft.commands.suggestions.SuggestionProviders;
//#endif

public final class RumorCommand {

//#if MC >= 26.4
    //$$ private static final SuggestionProvider<CommandSourceStack> RUMORS = SuggestionProviders.serverOnly((server, context, builder) -> SharedSuggestionProvider.suggestResource(RumorFiles.current().keySet(), builder));
//#else
    private static final SuggestionProvider<CommandSourceStack> RUMORS = (context, builder) -> SharedSuggestionProvider.suggestResource(RumorFiles.current().keySet(), builder);
//#endif
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(rumor -> Component.translatable("commands.wanderers_journal.rumors.unknown", String.valueOf(rumor)));
    private static final SimpleCommandExceptionType NO_FILES = new SimpleCommandExceptionType(Component.translatable("commands.wanderers_journal.rumors.no_files"));

    private RumorCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> rumors() {
        return Commands.literal("rumors")
                .then(Commands.literal("tell").then(Commands.argument("targets", EntityArgument.players()).then(Commands.argument("rumor", ResourceLocationArgument.id()).suggests(RUMORS).executes(RumorCommand::tell))))
                .then(Commands.literal("forget").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("all").executes(context -> forget(context, RumorService::forgetAll)))
                        .then(Commands.argument("rumor", ResourceLocationArgument.id()).suggests(RUMORS).executes(RumorCommand::forgetOne))))
                .then(Commands.literal("list").then(Commands.argument("target", EntityArgument.player()).executes(RumorCommand::list)));
    }

    private static int tell(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation rumor = ResourceLocationArgument.getId(context, "rumor");
        if (!RumorFiles.current().containsKey(rumor)) {
            throw RumorFiles.current().isEmpty() ? NO_FILES.create() : UNKNOWN.create(rumor);
        }
        CommandSourceStack source = context.getSource();
        int told = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) {
            if (RumorService.tell(player, rumor,
                    (target, entry, distance, maxDistance) -> reportSearch(source, target, entry, distance, maxDistance))) {
                told++;
            }
        }
        int count = told;
        if (count == 0) {
            context.getSource().sendFailure(Component.translatable("commands.wanderers_journal.rumors.not_told", rumor.toString()));
        } else {
            context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.rumors.told", rumor.toString(), count), false);
        }
        return count;
    }

    private static void reportSearch(CommandSourceStack source, ServerPlayer player, RumorEntry entry, OptionalInt distance, int maxDistance) {
        if (source.getEntity() instanceof ServerPlayer caller && caller.hasDisconnected()) return;
        String rumor = entry.id().toString();
        if (distance.isPresent()) {
            source.sendSuccess(() -> Component.translatable("commands.wanderers_journal.rumors.placed", rumor, player.getDisplayName(), distance.getAsInt()), false);
        } else if (entry.maxDistance().orElse(Integer.MAX_VALUE) > maxDistance) {
            source.sendFailure(Component.translatable("commands.wanderers_journal.rumors.not_placed_capped", rumor, entry.minDistance(), maxDistance, player.getDisplayName()));
        } else {
            source.sendFailure(Component.translatable("commands.wanderers_journal.rumors.not_placed", rumor, entry.minDistance(), maxDistance, player.getDisplayName()));
        }
    }

    private static int forgetOne(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation rumor = ResourceLocationArgument.getId(context, "rumor");
        return forget(context, player -> RumorService.forget(player, rumor) ? 1 : 0);
    }

    private static int forget(CommandContext<CommandSourceStack> context, ToIntFunction<ServerPlayer> forget) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        int forgotten = 0;
        for (ServerPlayer player : players) forgotten += forget.applyAsInt(player);
        int count = forgotten;
        context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.rumors.forgotten", count), false);
        return count;
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        List<Component> entries = new ArrayList<>();
        for (Rumor rumor : RumorService.rumors(player)) {
            entries.add(Component.translatable("commands.wanderers_journal.rumors.entry", rumor.id().toString(), rumor.x(), rumor.z(), rumor.dimension().location().toString()));
        }
        for (ResourceLocation rumor : RumorService.pending(player)) {
            entries.add(Component.translatable("commands.wanderers_journal.rumors.pending", rumor.toString()));
        }
        if (entries.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.rumors.none", player.getDisplayName()), false);
        } else {
            context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.rumors.list", player.getDisplayName(), entries.size(), ComponentUtils.formatList(entries, Component.literal(", "))), false);
        }
        return entries.size();
    }
}
