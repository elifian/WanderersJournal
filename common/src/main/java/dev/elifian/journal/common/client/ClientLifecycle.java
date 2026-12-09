package dev.elifian.journal.common.client;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalData;
import dev.elifian.journal.common.api.TabShapes;
import dev.elifian.journal.common.client.album.ClientAlbum;
import dev.elifian.journal.common.client.catalog.ChapterHatches;
import dev.elifian.journal.common.client.config.ClientServerSettings;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalKeys;
import dev.elifian.journal.common.client.gui.JournalScreen;
import dev.elifian.journal.common.client.gui.NoticeIcons;
import dev.elifian.journal.common.client.gui.OpenJournal;
import dev.elifian.journal.common.client.gui.Typefaces;
import dev.elifian.journal.common.client.hud.Minimap;
import dev.elifian.journal.common.client.local.LocalJournal;
import dev.elifian.journal.common.client.map.BackdropSets;
import dev.elifian.journal.common.client.map.ClientMapCache;
import dev.elifian.journal.common.client.map.MapSearch;
import dev.elifian.journal.common.client.map.MarginNotes;
import dev.elifian.journal.common.client.map.NoteContexts;
import dev.elifian.journal.common.client.map.ScrapCanvas;
import dev.elifian.journal.common.client.map.TileTextures;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.client.marker.ClientTeammates;
import dev.elifian.journal.common.client.marker.MarkerKeys;
import dev.elifian.journal.common.client.marker.MarkerOverlay;
import dev.elifian.journal.common.client.marker.MarkerTarget;
import dev.elifian.journal.common.client.marker.MarkerTypes;
import dev.elifian.journal.common.client.marker.PlayerOverlay;
import dev.elifian.journal.common.client.marker.QuickMarker;
import dev.elifian.journal.common.client.rumor.ClientRumors;
import dev.elifian.journal.common.client.rumor.RumorOverlay;
import dev.elifian.journal.common.client.scrap.ClientScraps;
import dev.elifian.journal.common.client.scrap.ScrapOverlay;
import dev.elifian.journal.common.client.stroke.ClientStrokes;
import dev.elifian.journal.common.client.stroke.PenPalette;
import dev.elifian.journal.common.client.stroke.StrokeOverlay;
import dev.elifian.journal.common.item.InventoryChanged;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.map.ChunkClassifier;
import dev.elifian.journal.common.platform.Services;
import dev.elifian.journal.common.mixin.client.ClientLevelDataAccessor;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
//#if MC >= 26.1
//$$ import com.mojang.serialization.MapCodec;
//$$ import dev.elifian.journal.common.client.gui.OpenJournalProperty;
//$$ import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
//#else
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.elifian.journal.common.client.gui.JournalFont;
import dev.elifian.journal.common.client.gui.PixelArt;
import dev.elifian.journal.common.client.gui.TargetQuad;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryPortraits;
import dev.elifian.journal.common.compat.fallenlib.FallenLibCompat;
import java.io.IOException;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.world.item.Item;
//#endif

/** Client-side lifecycle shared by both loaders; loader classes only forward their events here. */
public final class ClientLifecycle {

    public static final List<KeyMapping> KEY_MAPPINGS = List.of(JournalKeys.MINIMAP, MarkerKeys.QUICK, MarkerKeys.HIDE, JournalKeys.OPEN, JournalKeys.MAP);

    private ClientLifecycle() {
    }

    public static void init() {
        ClientPayloadBindings.install();
        ClientSettings.FILE.load();
        ClientSettings.FILE.watch(task -> Minecraft.getInstance().execute(task));
        InventoryChanged.listen(Minimap::inventoryChanged);
        JournalApi.registerOverlay(new ScrapOverlay());
        JournalApi.registerOverlay(new StrokeOverlay());
        JournalApi.registerOverlay(new RumorOverlay());
        JournalApi.registerOverlay(new MarkerOverlay());
        JournalApi.registerOverlay(new PlayerOverlay());
        JournalGui.registerSections();
        JournalItems.bindScreenOpener(JournalScreen::open);
        JournalItems.bindServerSender(ServerJournal::send);
        JournalItems.bindShiftHeld(() -> Screen.hasShiftDown());
//#if MC < 26.1
        if (Services.PLATFORM.isModLoaded("fallenlib") && hasTipAreas()) FallenLibCompat.install();
//#endif
        ChunkClassifier.bindFlatWorld(level -> ((ClientLevelDataAccessor) level.getLevelData()).wanderersJournal$isFlat());
    }

    /** FallenLib builds older than its TipAreas API stay supported; the compat class must not load against them. */
    private static boolean hasTipAreas() {
        try {
            Class.forName("studio.thefallen.elifian.common.api.tip.client.TipAreas", false, ClientLifecycle.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }

    public static void registerReloadListeners(BiConsumer<ResourceLocation, PreparableReloadListener> registrar) {
        registrar.accept(WanderersJournal.id("tile_textures"), new TileTextures());
        registrar.accept(WanderersJournal.id("chapter_hatches"), new ChapterHatches());
        registrar.accept(WanderersJournal.id("tab_shapes"), new TabShapes());
        registrar.accept(WanderersJournal.id("typefaces"), new Typefaces());
        registrar.accept(WanderersJournal.id("backdrop_sets"), new BackdropSets());
        registrar.accept(WanderersJournal.id("margin_notes"), new MarginNotes());
        registrar.accept(WanderersJournal.id("note_contexts"), new NoteContexts());
        registrar.accept(WanderersJournal.id("notice_icons"), new NoticeIcons());
        registrar.accept(WanderersJournal.id("marker_types"), new MarkerTypes());
        registrar.accept(WanderersJournal.id("pen_palette"), new PenPalette());
    }

    public static void tick(Minecraft minecraft) {
        LocalJournal.tick(minecraft);
        ScrapCanvas.tick();
        QuickMarker.tick(minecraft);
        MarkerTarget.tick(minecraft);
        JournalKeys.tick(minecraft);
    }

    public static void login() {
        ServerJournal.join();
    }

    /** Called from {@code Minecraft.setLevel} on both loaders: on login and on every dimension change. */
    public static void levelChanged(ClientLevel level) {
        ClientMapCache.enter(level.dimension());
        OpenJournal.reset();
    }

    public static void logout() {
        ServerJournal.leave();
        ClientMapCache.clear();
        MapSearch.clear();
        ClientScraps.clear();
        ScrapCanvas.clear();
        ClientStrokes.clear();
        ClientRumors.clear();
        ClientMarkers.clear();
        ClientTeammates.clear();
        ClientServerSettings.clear();
        ClientAlbum.clear();
        for (JournalData<?> data : JournalApi.journalData()) data.receive(Optional.empty());
        JournalGui.reset();
        OpenJournal.reset();
    }

//#if MC >= 26.1
    //$$ public static void registerItemProperties(ItemPropertyRegistrar registrar) {
        //$$ registrar.register(JournalItems.OPEN_PROPERTY, OpenJournalProperty.MAP_CODEC);
    //$$ }
//$$
    //$$ public interface ItemPropertyRegistrar {
//$$
        //$$ void register(ResourceLocation id, MapCodec<? extends ConditionalItemModelProperty> property);
    //$$ }
//#else
    public static void registerShaders(ShaderRegistrar registrar) throws IOException {
        registrar.register(WanderersJournal.id("map_tiles"), DefaultVertexFormat.POSITION_TEX_COLOR, TileTextures::setShader);
        registrar.register(WanderersJournal.id("pixel_art"), DefaultVertexFormat.POSITION_TEX, PixelArt::setShader);
        registrar.register(WanderersJournal.id("bestiary_ink"), DefaultVertexFormat.POSITION_TEX, BestiaryPortraits::setShader);
        registrar.register(WanderersJournal.id("target_blit"), DefaultVertexFormat.POSITION_TEX, TargetQuad::setShader);
        registrar.register(WanderersJournal.id("journal_text"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, JournalFont::setTextShader);
        registrar.register(WanderersJournal.id("journal_text_intensity"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, JournalFont::setIntensityShader);
    }

    /** Needs the journal item bound, so loaders call it after their content registration. */
    public static void registerItemProperties(ItemPropertyRegistrar registrar) {
        registrar.register(JournalItems.journal(), JournalItems.COMPASS_PROPERTY,
                (stack, level, entity, seed) -> JournalItems.hasCompass(stack) ? 1.0f : 0.0f);
        registrar.register(JournalItems.journal(), JournalItems.OPEN_PROPERTY,
                (stack, level, entity, seed) -> OpenJournal.isOpen(stack, entity) ? 1.0f : 0.0f);
    }

    public interface ShaderRegistrar {

        void register(ResourceLocation id, VertexFormat format, Consumer<ShaderInstance> onLoad) throws IOException;
    }

    public interface ItemPropertyRegistrar {

        void register(Item item, ResourceLocation id, ClampedItemPropertyFunction property);
    }
//#endif
}
