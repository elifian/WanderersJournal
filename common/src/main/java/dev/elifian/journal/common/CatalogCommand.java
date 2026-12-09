package dev.elifian.journal.common;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
//#if MC >= 26.4
//$$ import net.minecraft.commands.suggestions.SuggestionProviders;
//#endif

final class CatalogCommand {

    private static final int LISTED = 40;
    private static final int NAMED_PLAYERS = 3;

    private final String name;
    private final String argument;
    private final DynamicCommandExceptionType unknownEntry;
    private final DynamicCommandExceptionType unknownChapter;
    private Supplier<Set<ResourceLocation>> catalog;
    private Function<ResourceLocation, List<ResourceLocation>> chapters;
    private Function<ResourceLocation, Component> names;
    private Function<ResourceLocation, Component> chapterNames;
    private Function<ServerPlayer, ? extends Collection<ResourceLocation>> found;
    private BiPredicate<ServerPlayer, ResourceLocation> discover;
    private BiConsumer<ServerPlayer, Collection<ResourceLocation>> forget;

    private CatalogCommand(String name, String argument) {
        this.name = name;
        this.argument = argument;
        this.unknownEntry = new DynamicCommandExceptionType(id -> Component.translatable(key("unknown"), String.valueOf(id)));
        this.unknownChapter = new DynamicCommandExceptionType(id -> Component.translatable(key("unknown_chapter"), String.valueOf(id)));
    }

    static CatalogCommand named(String name, String argument) {
        return new CatalogCommand(name, argument);
    }

    CatalogCommand catalog(Supplier<Set<ResourceLocation>> catalog) {
        this.catalog = catalog;
        return this;
    }

    CatalogCommand chapters(Function<ResourceLocation, List<ResourceLocation>> chapters, Function<ResourceLocation, Component> chapterNames) {
        this.chapters = chapters;
        this.chapterNames = chapterNames;
        return this;
    }

    CatalogCommand names(Function<ResourceLocation, Component> names) {
        this.names = names;
        return this;
    }

    CatalogCommand found(Function<ServerPlayer, ? extends Collection<ResourceLocation>> found) {
        this.found = found;
        return this;
    }

    CatalogCommand discover(BiPredicate<ServerPlayer, ResourceLocation> discover) {
        this.discover = discover;
        return this;
    }

    CatalogCommand forget(BiConsumer<ServerPlayer, Collection<ResourceLocation>> forget) {
        this.forget = forget;
        return this;
    }

    LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(name)
                .then(operation(Operation.DISCOVER))
                .then(operation(Operation.FORGET))
                .then(Commands.literal("list").then(Commands.argument("target", EntityArgument.player())
                        .executes(context -> list(context, Operation.FORGET))
                        .then(Commands.literal("found").executes(context -> list(context, Operation.FORGET)))
                        .then(Commands.literal("missing").executes(context -> list(context, Operation.DISCOVER)))))
                .then(Commands.literal("count").then(Commands.argument("target", EntityArgument.player()).executes(this::count)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> operation(Operation operation) {
        return Commands.literal(operation.literal).then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.literal("all").executes(context -> run(context, new Scope.All(), operation)))
                .then(Commands.literal("chapter").then(Commands.argument("chapter", ResourceLocationArgument.id()).suggests(chapterSuggestions()).executes(context -> run(context, new Scope.Chapter(chapter(context)), operation))))
                .then(Commands.argument(argument, ResourceLocationArgument.id()).suggests(entrySuggestions(operation)).executes(context -> run(context, new Scope.Entry(entry(context)), operation))));
    }

    private ResourceLocation entry(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, argument);
        if (!catalog.get().contains(id)) throw unknownEntry.create(id);
        return id;
    }

    private ResourceLocation chapter(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation chapter = ResourceLocationArgument.getId(context, "chapter");
        if (!chapterIds().contains(chapter)) throw unknownChapter.create(chapter);
        return chapter;
    }

    private Set<ResourceLocation> chapterIds() {
        return catalog.get().stream().flatMap(id -> chapters.apply(id).stream()).collect(Collectors.toCollection(TreeSet::new));
    }

    private CompletableFuture<Suggestions> suggestEntries(EntitySelector targets, CommandSourceStack source, SuggestionsBuilder builder, Operation operation) {
        Collection<ResourceLocation> suggested;
        try {
            List<ServerPlayer> players = targets.findPlayers(source);
            suggested = players.isEmpty() ? catalog.get() : candidates(players.getFirst(), operation);
        } catch (CommandSyntaxException exception) {
            suggested = catalog.get();
        }
        return SharedSuggestionProvider.suggestResource(suggested, builder);
    }

    private List<ResourceLocation> candidates(ServerPlayer player, Operation operation) {
        Collection<ResourceLocation> known = found.apply(player);
        return catalog.get().stream().filter(id -> known.contains(id) == (operation == Operation.FORGET)).sorted().toList();
    }

    private boolean covers(Scope scope, ResourceLocation id) {
        return switch (scope) {
            case Scope.All() -> true;
            case Scope.Chapter(ResourceLocation chapter) -> catalog.get().contains(id) && chapters.apply(id).contains(chapter);
            case Scope.Entry(ResourceLocation entry) -> entry.equals(id);
        };
    }

    private int run(CommandContext<CommandSourceStack> context, Scope scope, Operation operation) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        Set<ResourceLocation> entries = new HashSet<>();
        List<ServerPlayer> changed = new ArrayList<>();
        int changes = 0;
        for (ServerPlayer player : targets) {
            List<ResourceLocation> ids = operation == Operation.DISCOVER ? discover(player, scope) : forget(player, scope);
            if (ids.isEmpty()) continue;
            entries.addAll(ids);
            changed.add(player);
            changes += ids.size();
        }
        CommandSourceStack source = context.getSource();
        if (changes == 0) {
            source.sendFailure(failure(scope, operation, targets));
            return 0;
        }
        int total = changes;
        if (entries.size() == 1) {
            ResourceLocation only = entries.iterator().next();
            source.sendSuccess(() -> Component.translatable(key(operation.done + "_one"), entryName(only), players(changed)), false);
        } else {
            source.sendSuccess(() -> Component.translatable(key(operation.done), total, players(changed)), false);
        }
        return total;
    }

    private List<ResourceLocation> discover(ServerPlayer player, Scope scope) {
        List<ResourceLocation> recorded = new ArrayList<>();
        for (ResourceLocation id : catalog.get()) {
            if (covers(scope, id) && discover.test(player, id)) recorded.add(id);
        }
        return recorded;
    }

    private List<ResourceLocation> forget(ServerPlayer player, Scope scope) {
        List<ResourceLocation> known = found.apply(player).stream().filter(id -> covers(scope, id)).toList();
        forget.accept(player, known);
        return known;
    }

    private Component failure(Scope scope, Operation operation, Collection<ServerPlayer> targets) {
        Component players = players(targets);
        return switch (scope) {
            case Scope.All() -> Component.translatable(key(operation.exhausted), players);
            case Scope.Chapter(ResourceLocation chapter) -> Component.translatable(key("chapter_" + operation.exhausted), players, labelled(chapterNames.apply(chapter), chapter));
            case Scope.Entry(ResourceLocation entry) -> Component.translatable(key(operation.unchanged), entryName(entry), players);
        };
    }

    private int list(CommandContext<CommandSourceStack> context, Operation operation) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        List<ResourceLocation> entries = candidates(player, operation);
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.translatable(key(operation.list), player.getDisplayName(), entries.size(), catalog.get().size()), false);
        if (!entries.isEmpty()) {
            source.sendSuccess(() -> ComponentUtils.formatList(entries.subList(0, Math.min(LISTED, entries.size())),
                    id -> listed(player, id, operation)), false);
        }
        if (entries.size() > LISTED) {
            source.sendSuccess(() -> Component.translatable("commands.wanderers_journal.more", entries.size() - LISTED), false);
        }
        return entries.size();
    }

    private Component listed(ServerPlayer player, ResourceLocation id, Operation operation) {
        String command = "/journal " + name + " " + operation.literal + " " + player.getScoreboardName() + " " + id;
//#if MC >= 26.1
        //$$ return entryName(id).withStyle(style -> style.withClickEvent(new ClickEvent.SuggestCommand(command)));
//#else
        return entryName(id).withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command)));
//#endif
    }

    private int count(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        int recorded = found.apply(player).size();
        context.getSource().sendSuccess(() -> Component.translatable(key("count"), player.getDisplayName(), recorded, catalog.get().size()), false);
        return recorded;
    }

    private MutableComponent entryName(ResourceLocation id) {
        return labelled(names.apply(id), id);
    }

    private static MutableComponent labelled(Component name, ResourceLocation id) {
//#if MC >= 26.1
        //$$ return name.copy().withStyle(style -> style.withHoverEvent(new HoverEvent.ShowText(Component.literal(id.toString()))));
//#else
        return name.copy().withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(id.toString()))));
//#endif
    }

    static Component players(Collection<ServerPlayer> players) {
        if (players.size() > NAMED_PLAYERS) {
            return Component.translatable("commands.wanderers_journal.players", players.size());
        }
        return ComponentUtils.formatList(players, ServerPlayer::getDisplayName);
    }

    private String key(String outcome) {
        return "commands.wanderers_journal." + name + "." + outcome;
    }

    private enum Operation {
        DISCOVER("discover", "discovered", "already_known", "complete", "list_missing"),
        FORGET("forget", "forgotten", "not_known", "empty", "list_found");

        private final String literal;
        private final String done;
        private final String unchanged;
        private final String exhausted;
        private final String list;

        Operation(String literal, String done, String unchanged, String exhausted, String list) {
            this.literal = literal;
            this.done = done;
            this.unchanged = unchanged;
            this.exhausted = exhausted;
            this.list = list;
        }
    }

    private sealed interface Scope {

        record All() implements Scope {
        }

        record Chapter(ResourceLocation chapter) implements Scope {
        }

        record Entry(ResourceLocation entry) implements Scope {
        }
    }
//#if MC >= 26.4
    //$$ private SuggestionProvider<CommandSourceStack> chapterSuggestions() {
        //$$ return SuggestionProviders.serverOnly((server, context, builder) -> SharedSuggestionProvider.suggestResource(chapterIds(), builder));
    //$$ }
//$$
    //$$ private SuggestionProvider<CommandSourceStack> entrySuggestions(Operation operation) {
        //$$ return SuggestionProviders.serverOnly((server, context, builder) -> suggestEntries(context.getArgument("targets", EntitySelector.class), context.getSource().entity() instanceof ServerPlayer player ? player.createCommandSourceStack() : server.createCommandSourceStack(server.overworld()), builder, operation));
    //$$ }
//#else

    private SuggestionProvider<CommandSourceStack> chapterSuggestions() {
        return (context, builder) -> SharedSuggestionProvider.suggestResource(chapterIds(), builder);
    }

    private SuggestionProvider<CommandSourceStack> entrySuggestions(Operation operation) {
        return (context, builder) -> suggestEntries(context.getArgument("targets", EntitySelector.class), context.getSource(), builder, operation);
    }
//#endif
}
