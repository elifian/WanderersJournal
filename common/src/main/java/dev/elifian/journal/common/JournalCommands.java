package dev.elifian.journal.common;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.elifian.journal.common.album.AlbumService;
import dev.elifian.journal.common.bestiary.BestiaryCatalog;
import dev.elifian.journal.common.bestiary.BestiaryService;
import dev.elifian.journal.common.find.FindEntry;
import dev.elifian.journal.common.find.FindFiles;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.map.KnowledgeMode;
import dev.elifian.journal.common.map.MapOwners;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.map.ServerMapSettings;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerService;
import dev.elifian.journal.common.marker.MarkerTypeIds;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.migration.AtlasStacks;
import dev.elifian.journal.common.rumor.RumorCommand;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
//#if MC >= 26.1
//$$ import net.minecraft.server.permissions.PermissionCheck;
//#endif
//#if MC >= 26.3
//$$ import net.minecraft.util.Prediction;
//#endif
//#if MC >= 26.4
//$$ import net.minecraft.commands.CommandPermissionLevels;
//$$ import net.minecraft.commands.suggestions.SuggestionProviders;
//#endif

public final class JournalCommands {

//#if MC >= 26.1
    //$$ private static final PermissionCheck PERMISSION = Commands.LEVEL_GAMEMASTERS;
//#else
    private static final int PERMISSION = 2;
//#endif
    private static final int MAX_REVEAL_RADIUS = 128;
//#if MC >= 26.4
    //$$ private static final SuggestionProvider<CommandSourceStack> MARKER_TYPES = SuggestionProviders.serverOnly((server, context, builder) -> SharedSuggestionProvider.suggestResource(MarkerTypeIds.own(), builder));
//#else
    private static final SuggestionProvider<CommandSourceStack> MARKER_TYPES = (context, builder) -> SharedSuggestionProvider.suggestResource(MarkerTypeIds.own(), builder);
//#endif
    private static final DynamicCommandExceptionType TAG_TOO_LONG = new DynamicCommandExceptionType(limit -> Component.translatable("commands.wanderers_journal.marker.tag_too_long", limit));
    private static final DynamicCommandExceptionType DUPLICATE = new DynamicCommandExceptionType(tag -> Component.translatable("commands.wanderers_journal.marker.duplicate", tag));
    private static final SimpleCommandExceptionType MISSING = new SimpleCommandExceptionType(Component.translatable("commands.wanderers_journal.marker.missing"));
    private static final SimpleCommandExceptionType IGNORED_DIMENSION = new SimpleCommandExceptionType(Component.translatable("commands.wanderers_journal.map.ignored_dimension"));
    private static final SimpleCommandExceptionType MAP_NOT_READY = new SimpleCommandExceptionType(Component.translatable("commands.wanderers_journal.map.not_ready"));
    private static final SimpleCommandExceptionType NO_JOURNAL = new SimpleCommandExceptionType(Component.translatable("message.wanderers_journal.no_journal"));

    private JournalCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("journal")
                .requires(source -> source.hasPermission(PERMISSION))
                .then(markers())
                .then(atlases())
                .then(map())
                .then(bestiary())
                .then(finds())
                .then(album())
                .then(RumorCommand.rumors()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> markers() {
        return Commands.literal("marker")
                .then(Commands.literal("add").then(Commands.argument("type", ResourceLocationArgument.id()).suggests(MARKER_TYPES).then(Commands.argument("pos", ColumnPosArgument.columnPos())
                        .then(tail(Commands.literal("world"), context -> List.of(Marker.SERVER_OWNER), Visibility.PUBLIC))
                        .then(playerOwners()))))
                .then(Commands.literal("remove").then(Commands.argument("id", UuidArgument.uuid()).executes(JournalCommands::remove)))
                .then(Commands.literal("clear").then(Commands.argument("tag", StringArgumentType.word())
                        .executes(context -> clear(context, owner -> true))
                        .then(Commands.literal("world").executes(context -> clear(context, Marker.SERVER_OWNER::equals)))
                        .then(Commands.argument("owners", EntityArgument.players()).executes(context -> clear(context, Set.copyOf(owners(context))::contains)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> playerOwners() {
        RequiredArgumentBuilder<CommandSourceStack, ?> owners = Commands.argument("owners", EntityArgument.players());
        for (Visibility visibility : Visibility.values()) {
            owners.then(tail(Commands.literal(visibility.getSerializedName()), JournalCommands::owners, visibility));
        }
        return owners;
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T tail(T node, Owners owners, Visibility visibility) {
        return node.executes(context -> add(context, owners, visibility, "", ""))
                .then(Commands.argument("tag", StringArgumentType.word())
                        .executes(context -> add(context, owners, visibility, StringArgumentType.getString(context, "tag"), ""))
                        .then(Commands.argument("label", StringArgumentType.greedyString()).executes(context -> add(context, owners, visibility, StringArgumentType.getString(context, "tag"), StringArgumentType.getString(context, "label")))));
    }

    private static List<UUID> owners(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return EntityArgument.getPlayers(context, "owners").stream().map(Entity::getUUID).toList();
    }

    private static int add(CommandContext<CommandSourceStack> context, Owners owners, Visibility visibility, String tag, String label) throws CommandSyntaxException {
        if (tag.length() > Marker.MAX_TAG) throw TAG_TOO_LONG.create(Marker.MAX_TAG);
        CommandSourceStack source = context.getSource();
        ResourceLocation type = ResourceLocationArgument.getId(context, "type");
        ColumnPos pos = ColumnPosArgument.getColumnPos(context, "pos");
        List<UUID> placed = new ArrayList<>();
        for (UUID owner : owners.get(context)) {
            UUID marker = MarkerService.place(source.getLevel(), owner, type, label, tag, pos.x(), pos.z(), visibility);
            if (marker != null) placed.add(marker);
        }
        if (placed.isEmpty()) throw DUPLICATE.create(tag);
        if (placed.size() == 1) {
            source.sendSuccess(() -> Component.translatable("commands.wanderers_journal.marker.added", ComponentUtils.copyOnClickText(placed.getFirst().toString())), false);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.wanderers_journal.marker.added_many", placed.size()), false);
        }
        return placed.size();
    }

    private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (!MarkerService.remove(context.getSource().getServer(), UuidArgument.getUuid(context, "id"))) {
            throw MISSING.create();
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.marker.removed"), false);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context, Predicate<UUID> owner) {
        String tag = StringArgumentType.getString(context, "tag");
        int removed = MarkerService.removeAll(context.getSource().getServer(),
                marker -> marker.tag().equals(tag) && owner.test(marker.owner()));
        context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.marker.cleared", removed), false);
        return removed;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> atlases() {
        return Commands.literal("atlas")
                .then(Commands.literal("give").then(Commands.argument("targets", EntityArgument.players()).then(Commands.argument("id", IntegerArgumentType.integer(0)).executes(JournalCommands::giveAtlas))));
    }

    private static int giveAtlas(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int id = IntegerArgumentType.getInteger(context, "id");
        for (ServerPlayer player : targets) {
            ItemStack journal = new ItemStack(JournalItems.journal());
            AtlasStacks.bind(journal, id);
//#if MC >= 26.3
            //$$ if (!player.getInventory().add(journal)) player.drop(journal, false, Prediction.SERVER_ONLY);
//#else
            if (!player.getInventory().add(journal)) player.drop(journal, false);
//#endif
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.atlas.given", id, targets.size()), true);
        return targets.size();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> map() {
        return Commands.literal("map")
                .then(Commands.literal("reveal").then(Commands.argument("radius", IntegerArgumentType.integer(1, MAX_REVEAL_RADIUS)).executes(JournalCommands::reveal)));
    }

    private static int reveal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (ServerMapSettings.current().ignoredDimensions().contains(player.level().dimension().location())) throw IGNORED_DIMENSION.create();
        int radius = IntegerArgumentType.getInteger(context, "radius");
        MinecraftServer server = source.getServer();
        UUID id = player.getUUID();
        MapOwners.Kind owner = MapServer.current().reveal(player, radius, revealed -> server.getPlayerList().getPlayer(id).sendSystemMessage(Component.translatable("commands.wanderers_journal.map.revealed", revealed)));
        if (owner == null) throw ServerMapSettings.current().knowledge() == KnowledgeMode.JOURNAL ? NO_JOURNAL.create() : MAP_NOT_READY.create();
        int chunks = (2 * radius + 1) * (2 * radius + 1);
        String key = switch (owner) {
            case PLAYER -> "commands.wanderers_journal.map.reveal";
            case TEAM -> "commands.wanderers_journal.map.reveal_team";
            case SERVER -> "commands.wanderers_journal.map.reveal_server";
        };
        source.sendSuccess(() -> Component.translatable(key, chunks), false);
        return chunks;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> bestiary() {
        return CatalogCommand.named("bestiary", "entity")
                .catalog(() -> BestiaryCatalog.entries().keySet())
                .chapters(JournalCommands::habitats, JournalCommands::habitatName)
                .names(JournalCommands::creatureName)
                .found(BestiaryService::discovered)
                .discover((player, entity) -> BestiaryService.discover(player, BuiltInRegistries.ENTITY_TYPE.get(entity)))
                .forget(BestiaryService::forget)
                .build();
    }

    private static List<ResourceLocation> habitats(ResourceLocation entity) {
        List<ResourceLocation> dimensions = BestiaryCatalog.entry(entity).dimensions();
        return dimensions.isEmpty() ? List.of(BestiaryCatalog.OTHER_CHAPTER) : dimensions;
    }

    private static Component habitatName(ResourceLocation chapter) {
        if (chapter.equals(BestiaryCatalog.OTHER_CHAPTER)) return WanderersJournal.text("bestiary.progress_other");
        return Component.translatableWithFallback("journal.wanderers_journal.dimension." + chapter.getNamespace() + "." + chapter.getPath(), chapter.getPath());
    }

    private static Component creatureName(ResourceLocation entity) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entity).map(EntityType::getDescription).orElseGet(() -> Component.literal(entity.toString()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> finds() {
        return CatalogCommand.named("finds", "find")
                .catalog(() -> FindFiles.current().keySet())
                .chapters(find -> List.of(FindFiles.current().get(find).kind()),
                        kind -> Component.translatableWithFallback("journal.wanderers_journal.finds.kind." + kind.getNamespace() + "." + kind.getPath(), kind.getPath()))
                .names(JournalCommands::findName)
                .found(FindService::found)
                .discover(FindService::discover)
                .forget(FindService::forget)
                .build();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> album() {
        return Commands.literal("album").then(Commands.literal("forget").then(Commands.argument("targets", EntityArgument.players()).executes(JournalCommands::forgetAlbum)));
    }

    private static int forgetAlbum(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int total = 0;
        for (ServerPlayer player : targets) total += AlbumService.forget(player);
        int forgotten = total;
        context.getSource().sendSuccess(() -> Component.translatable("commands.wanderers_journal.album.forgotten", forgotten, CatalogCommand.players(targets)), false);
        return total;
    }

    private static Component findName(ResourceLocation find) {
        FindEntry entry = FindFiles.current().get(find);
        return entry == null ? Component.literal(find.toString()) : FindService.name(entry);
    }

    @FunctionalInterface
    private interface Owners {
        List<UUID> get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }
}
