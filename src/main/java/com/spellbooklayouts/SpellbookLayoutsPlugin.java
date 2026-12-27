package com.spellbooklayouts;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.ParamID;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetPositionMode;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@PluginDescriptor(
    name = "Spellbook Layouts",
    description = "Create spellbook layouts and switch between them with hotkeys",
    tags = {"spellbook", "spells", "layouts"},
    conflicts = {"Spellbook"},
    enabledByDefault = false
)
public class SpellbookLayoutsPlugin extends Plugin implements KeyListener
{
    private static final Logger LOG = Logger.getLogger(SpellbookLayoutsPlugin.class.getName());
    private static final String CONFIG_GROUP = "spellbooklayouts";
    private static final String LAYOUTS_KEY = "layouts";
    private static final int NAVIGATION_ICON_SIZE = 24;
    private static final Set<Integer> SPELLBOOK_TAB_WIDGET_IDS = Set.of(
        InterfaceID.Toplevel.STONE6,
        InterfaceID.ToplevelOsrsStretch.STONE6,
        InterfaceID.ToplevelPreEoc.ICON6);
    private static final Type LAYOUTS_TYPE = new TypeToken<Map<Integer, BookLayouts>>() {}.getType();

    @Inject private Client client;
    @Inject private ClientThread clientThread;
    @Inject private ConfigManager configManager;
    @Inject private KeyManager keyManager;
    @Inject private SpriteManager spriteManager;
    @Inject private ClientToolbar clientToolbar;
    @Inject private Gson gson;

    // Layout editing and persistence run on the Swing thread.
    private Map<Integer, BookLayouts> layoutsByBook = new HashMap<>();
    private SpellbookLayoutsPanel panel;
    private NavigationButton navigationButton;
    private volatile int currentBook = -1;
    private volatile boolean isRunning;
    private volatile Map<Integer, SpellbookLayout> activeLayouts = Collections.emptyMap();
    private volatile List<HotkeyBinding> hotkeyBindings = Collections.emptyList();
    private volatile Map<Integer, List<String>> layoutNamesByBook = Collections.emptyMap();
    private volatile Set<Integer> currentSpellWidgetIds = Collections.emptySet();
    private int pressedKey;
    private final List<Widget> hiddenWidgets = new ArrayList<>();
    private final List<WidgetGeometry> positionedWidgets = new ArrayList<>();
    private int gridRevision;
    private boolean isGridTooLarge;
    private volatile Map<Integer, String> currentSpellNames = Collections.emptyMap();
    private volatile Map<Integer, Integer> currentSpellSprites = Collections.emptyMap();

    @Override
    protected void startUp()
    {
        isRunning = true;
        loadLayouts();
        publishLayouts();
        keyManager.registerKeyListener(this);
        SwingUtilities.invokeLater(() ->
        {
            if (!isRunning)
            {
                return;
            }
            panel = new SpellbookLayoutsPanel(this);
            BufferedImage icon = ImageUtil.loadImageResource(
                SpellbookLayoutsPlugin.class,
                "/com/spellbooklayouts/icon.png");
            if (icon == null)
            {
                icon = createFallbackNavigationIcon();
            }
            navigationButton = NavigationButton.builder().tooltip("Spellbook Layouts")
                .icon(icon).panel(panel).build();
            clientToolbar.addNavigation(navigationButton);
            panel.showBook(currentBook, currentSpellNames);
        });
        redrawSpellbook();
    }

    private BufferedImage createFallbackNavigationIcon()
    {
        BufferedImage icon = new BufferedImage(NAVIGATION_ICON_SIZE, NAVIGATION_ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = icon.createGraphics();
        graphics.setColor(new java.awt.Color(110, 75, 170));
        graphics.fillRoundRect(3, 2, 18, 20, 4, 4);
        graphics.setColor(new java.awt.Color(235, 215, 160));
        graphics.drawLine(7, 8, 17, 8);
        graphics.drawLine(7, 12, 17, 12);
        graphics.drawLine(7, 16, 17, 16);
        graphics.dispose();
        return icon;
    }

    @Override
    protected void shutDown()
    {
        isRunning = false;
        keyManager.unregisterKeyListener(this);
        activeLayouts = Collections.emptyMap();
        hotkeyBindings = Collections.emptyList();
        layoutNamesByBook = Collections.emptyMap();
        currentSpellWidgetIds = Collections.emptySet();
        currentBook = -1;
        currentSpellNames = Collections.emptyMap();
        currentSpellSprites = Collections.emptyMap();
        pressedKey = 0;
        clientThread.invokeLater(() ->
        {
            restoreWidgetGeometry();
            restoreHiddenWidgets();
            redrawSpellbookOnClientThread();
        });
        SwingUtilities.invokeLater(() ->
        {
            if (navigationButton != null)
            {
                clientToolbar.removeNavigation(navigationButton);
            }
            navigationButton = null;
            panel = null;
        });
    }

    private void loadLayouts()
    {
        String savedLayouts = configManager.getConfiguration(CONFIG_GROUP, LAYOUTS_KEY);
        if (savedLayouts == null)
        {
            layoutsByBook = new HashMap<>();
            return;
        }
        try
        {
            Map<Integer, BookLayouts> loadedLayouts = gson.fromJson(savedLayouts, LAYOUTS_TYPE);
            layoutsByBook = loadedLayouts == null ? new HashMap<>() : loadedLayouts;
            for (BookLayouts book : layoutsByBook.values())
            {
                for (SpellbookLayout layout : book.layouts)
                {
                    if (layout.spellSizes == null)
                    {
                        layout.spellSizes = new HashMap<>();
                    }
                    if (layout.spellPositions == null)
                    {
                        layout.spellPositions = new HashMap<>();
                    }
                }
            }
        }
        catch (JsonParseException exception)
        {
            LOG.log(Level.WARNING, "Could not read spellbook layouts", exception);
            layoutsByBook = new HashMap<>();
        }
    }

    BookLayouts getBookLayouts(int book)
    {
        BookLayouts bookLayouts = layoutsByBook.get(book);
        if (bookLayouts != null)
        {
            return bookLayouts;
        }

        BookLayouts newBookLayouts = new BookLayouts();
        layoutsByBook.put(book, newBookLayouts);
        publishLayouts();
        return newBookLayouts;
    }

    int getCurrentBook()
    {
        return currentBook;
    }

    void saveLayouts()
    {
        configManager.setConfiguration(CONFIG_GROUP, LAYOUTS_KEY, gson.toJson(layoutsByBook, LAYOUTS_TYPE));
        publishLayouts();
        redrawSpellbook();
    }

    private void publishLayouts()
    {
        Map<Integer, SpellbookLayout> publishedLayouts = new HashMap<>();
        List<HotkeyBinding> publishedBindings = new ArrayList<>();
        Map<Integer, List<String>> publishedLayoutNames = new HashMap<>();
        layoutsByBook.forEach((book, bookLayouts) ->
        {
            List<String> layoutNames = new ArrayList<>();
            for (int index = 0; index < bookLayouts.layouts.size(); index++)
            {
                SpellbookLayout layout = bookLayouts.layouts.get(index);
                layoutNames.add(layout.name);
                if (layout.hotkeyCode != 0)
                {
                    publishedBindings.add(new HotkeyBinding(book, index, layout.getHotkey()));
                }
            }
            publishedLayoutNames.put(book, Collections.unmodifiableList(layoutNames));

            SpellbookLayout activeLayout = bookLayouts.getActiveLayout();
            if (activeLayout != null)
            {
                SpellbookLayout snapshot = activeLayout.copy(activeLayout.name);
                snapshot.hiddenSpellIds.addAll(activeLayout.hiddenSpellIds);
                publishedLayouts.put(book, snapshot);
            }
        });
        activeLayouts = publishedLayouts;
        hotkeyBindings = publishedBindings;
        layoutNamesByBook = publishedLayoutNames;
    }

    @Subscribe(priority = -100)
    public void onScriptCallbackEvent(ScriptCallbackEvent event)
    {
        if (!isRunning || !"spellbookSort".equals(event.getEventName()))
        {
            return;
        }

        int[] stack = client.getIntStack();
        int stackSize = client.getIntStackSize();
        if (stackSize < 3)
        {
            return;
        }
        int book = stack[stackSize - 3];
        int[] spellIndexes = client.getArray(stack[stackSize - 2]);
        int spellCount = stack[stackSize - 1];
        EnumComposition spellbook = client.getEnum(book);
        if (spellbook == null || spellIndexes == null || spellCount < 0 || spellCount > spellIndexes.length)
        {
            return;
        }

        Map<Integer, String> spellNames = new LinkedHashMap<>();
        Map<Integer, Integer> spellSprites = new HashMap<>();
        List<Integer> availableSpellIds = new ArrayList<>();
        Map<Integer, Integer> indexesBySpell = new HashMap<>();
        Set<Integer> spellWidgetIds = new HashSet<>();
        for (int index = 0; index < spellCount; index++)
        {
            int spellIndex = spellIndexes[index];
            int spellId = spellbook.getIntValue(spellIndex);
            ItemComposition spell = client.getItemDefinition(spellId);
            if (spell == null)
            {
                return;
            }
            availableSpellIds.add(spellId);
            indexesBySpell.put(spellId, spellIndex);
            spellNames.put(spellId, spell.getStringValue(ParamID.SPELL_NAME));
            int widgetId = spell.getIntValue(ParamID.SPELL_BUTTON);
            spellWidgetIds.add(widgetId);
            int iconId = SpellIconIds.getIconId(widgetId);
            if (iconId < 0)
            {
                iconId = SpellIconIds.getWidgetSpriteId(client.getWidget(widgetId));
            }
            if (iconId >= 0)
            {
                spellSprites.put(spellId, iconId);
            }
        }

        currentSpellWidgetIds = Collections.unmodifiableSet(spellWidgetIds);
        gridRevision++;
        restoreWidgetGeometry();
        restoreHiddenWidgets();
        boolean hasSpellbookChanged = currentBook != book;
        boolean haveSpellNamesChanged = !currentSpellNames.equals(spellNames);
        boolean haveSpellIconsChanged = !currentSpellSprites.equals(spellSprites);
        if (hasSpellbookChanged || haveSpellNamesChanged || haveSpellIconsChanged)
        {
            currentSpellNames = spellNames;
            currentSpellSprites = spellSprites;
            currentBook = book;
            SwingUtilities.invokeLater(() ->
            {
                if (!isRunning || currentBook != book || panel == null)
                {
                    return;
                }

                if (hasSpellbookChanged || haveSpellNamesChanged)
                {
                    panel.showBook(book, spellNames);
                    return;
                }

                loadSpellIcons(book);
            });
        }

        SpellbookLayout layout = activeLayouts.get(book);
        if (layout == null)
        {
            updateGridWarning(false);
            return;
        }

        List<Integer> visibleSpells = layout.orderVisibleSpells(availableSpellIds);
        for (int spellId : availableSpellIds)
        {
            if (!layout.hiddenSpellIds.contains(spellId))
            {
                continue;
            }
            ItemComposition spell = client.getItemDefinition(spellId);
            Widget widget = client.getWidget(spell.getIntValue(ParamID.SPELL_BUTTON));
            if (widget != null && !widget.isSelfHidden())
            {
                hiddenWidgets.add(widget);
                widget.setHidden(true);
            }
        }
        for (int index = 0; index < visibleSpells.size(); index++)
        {
            spellIndexes[index] = indexesBySpell.get(visibleSpells.get(index));
        }
        stack[stackSize - 1] = visibleSpells.size();
        if (visibleSpells.isEmpty())
        {
            updateGridWarning(false);
            return;
        }
        int revision = gridRevision;
        Map<Integer, Integer> positions = layout.getVisiblePositions(availableSpellIds);
        clientThread.invokeLater(() ->
        {
            if (isRunning && revision == gridRevision && activeLayouts.get(book) == layout)
            {
                positionSpellGrid(visibleSpells, layout, positions);
            }
        });
    }

    @Subscribe
    public void onMenuEntryAdded(MenuEntryAdded event)
    {
        int spellbook = currentBook >= 0 ? currentBook : getCurrentSpellbookId();
        if (!isRunning || spellbook < 0 || !isSpellWidgetMenuEntry(event)
            || hasSpellbookLayoutsMenuEntry())
        {
            return;
        }

        List<String> layoutNames = layoutNamesByBook.get(spellbook);
        if (layoutNames == null || layoutNames.isEmpty())
        {
            return;
        }

        MenuEntry layoutsMenuEntry = client.getMenu().createMenuEntry(-1)
            .setOption("Spellbook layouts")
            .setType(MenuAction.RUNELITE);
        Menu layoutsSubmenu = layoutsMenuEntry.createSubMenu();
        layoutsSubmenu.createMenuEntry(-1)
            .setOption("Default")
            .setType(MenuAction.RUNELITE)
            .onClick(menuEntry -> activateLayoutFromMenu(spellbook, -1));

        for (int layoutIndex = 0; layoutIndex < layoutNames.size(); layoutIndex++)
        {
            int selectedLayoutIndex = layoutIndex;
            layoutsSubmenu.createMenuEntry(-1)
                .setOption(layoutNames.get(layoutIndex))
                .setType(MenuAction.RUNELITE)
                .onClick(menuEntry -> activateLayoutFromMenu(spellbook, selectedLayoutIndex));
        }
    }

    private boolean isSpellWidgetMenuEntry(MenuEntryAdded event)
    {
        MenuEntry menuEntry = event.getMenuEntry();
        Widget menuWidget = menuEntry.getWidget();
        if (menuWidget != null && isSpellbookMenuWidgetId(menuWidget.getId()))
        {
            return true;
        }

        int parentWidgetId = event.getActionParam1();
        if (isSpellbookMenuWidgetId(parentWidgetId) || currentSpellWidgetIds.contains(parentWidgetId))
        {
            return true;
        }

        int childWidgetId = (parentWidgetId & 0xffff0000) | (event.getActionParam0() & 0xffff);
        return isSpellbookMenuWidgetId(childWidgetId) || currentSpellWidgetIds.contains(childWidgetId);
    }

    static boolean isSpellbookMenuWidgetId(int widgetId)
    {
        return widgetId >>> 16 == InterfaceID.MAGIC_SPELLBOOK
            || SPELLBOOK_TAB_WIDGET_IDS.contains(widgetId);
    }

    private int getCurrentSpellbookId()
    {
        EnumComposition spellbooks = client.getEnum(EnumID.SPELLBOOKS_SUB);
        if (spellbooks == null)
        {
            return -1;
        }
        return spellbooks.getIntValue(client.getVarbitValue(VarbitID.SPELLBOOK_SUBLIST));
    }

    private boolean hasSpellbookLayoutsMenuEntry()
    {
        for (MenuEntry menuEntry : client.getMenu().getMenuEntries())
        {
            if ("Spellbook layouts".equals(menuEntry.getOption()))
            {
                return true;
            }
        }
        return false;
    }

    private void activateLayoutFromMenu(int spellbook, int layoutIndex)
    {
        if (!isRunning)
        {
            return;
        }

        SwingUtilities.invokeLater(() ->
        {
            if (!isRunning || layoutIndex < -1)
            {
                return;
            }

            BookLayouts bookLayouts = getBookLayouts(spellbook);
            if (layoutIndex >= bookLayouts.layouts.size())
            {
                return;
            }

            bookLayouts.activeLayoutIndex = layoutIndex;
            saveLayouts();
            if (panel != null)
            {
                panel.refresh();
                if (layoutIndex >= 0)
                {
                    panel.selectLayout(layoutIndex);
                }
            }
        });
    }

    void loadSpellIcons(int book)
    {
        if (book != currentBook)
        {
            return;
        }
        Map<Integer, Integer> sprites = currentSpellSprites;
        sprites.forEach((spellId, spriteId) ->
            spriteManager.getSpriteAsync(spriteId, 0, image ->
                SwingUtilities.invokeLater(() ->
                {
                    if (isRunning && panel != null && currentBook == book)
                    {
                        panel.setSpellIcon(book, spellId, image);
                    }
                })));
    }

    private void positionSpellGrid(List<Integer> spellIds, SpellbookLayout layout, Map<Integer, Integer> positions)
    {
        List<Widget> widgets = new ArrayList<>();
        Widget parent = null;
        for (int spellId : spellIds)
        {
            ItemComposition spell = client.getItemDefinition(spellId);
            if (spell == null)
            {
                return;
            }
            Widget widget = client.getWidget(spell.getIntValue(ParamID.SPELL_BUTTON));
            if (widget == null || widget.getWidth() <= 0 || widget.getHeight() <= 0)
            {
                return;
            }
            Widget widgetParent = widget.getParent();
            if (widgetParent == null || (parent != null && parent.getId() != widgetParent.getId()))
            {
                return;
            }
            parent = widgetParent;
            widgets.add(widget);

        }

        int cellSize = Math.min(parent.getWidth() / SpellbookLayout.GRID_COLUMNS,
            parent.getHeight() / SpellbookLayout.GRID_ROWS);
        if (cellSize <= 0 || positions.size() != spellIds.size())
        {
            updateGridWarning(true);
            return;
        }
        for (int index = 0; index < spellIds.size(); index++)
        {
            int spellId = spellIds.get(index);
            int position = positions.get(spellId);
            int span = layout.getCellSpan(spellId);
            if ((position / SpellbookLayout.GRID_COLUMNS + span) * cellSize > parent.getHeight())
            {
                updateGridWarning(true);
                return;
            }
        }
        updateGridWarning(false);
        int left = (parent.getWidth() - cellSize * SpellbookLayout.GRID_COLUMNS) / 2;
        int top = (parent.getHeight() - cellSize * SpellbookLayout.GRID_ROWS) / 2;

        for (int index = 0; index < widgets.size(); index++)
        {
            int spellId = spellIds.get(index);
            Widget widget = widgets.get(index);
            WidgetGeometry originalGeometry = new WidgetGeometry(widget);
            positionedWidgets.add(originalGeometry);
            int sizePercentage = layout.getSpellSize(spellId);
            widget.setOriginalWidth(scaleWidgetDimension(originalGeometry.originalWidth, sizePercentage));
            widget.setOriginalHeight(scaleWidgetDimension(originalGeometry.originalHeight, sizePercentage));
            widget.revalidate();

            int position = positions.get(spellId);
            int span = layout.getCellSpan(spellId);
            int insetX = (span * cellSize - widget.getWidth()) / 2;
            int insetY = (span * cellSize - widget.getHeight()) / 2;
            widget.setPos(left + position % SpellbookLayout.GRID_COLUMNS * cellSize + insetX,
                top + position / SpellbookLayout.GRID_COLUMNS * cellSize + insetY,
                WidgetPositionMode.ABSOLUTE_LEFT, WidgetPositionMode.ABSOLUTE_TOP);
            widget.revalidate();
        }
    }

    private static int scaleWidgetDimension(int originalDimension, int sizePercentage)
    {
        return Math.max(1, originalDimension * sizePercentage / 100);
    }

    private void updateGridWarning(boolean isTooLarge)
    {
        if (isGridTooLarge == isTooLarge)
        {
            return;
        }
        isGridTooLarge = isTooLarge;
        SwingUtilities.invokeLater(() ->
        {
            if (panel != null)
            {
                panel.showSizeWarning(isTooLarge);
            }
        });
    }

    private void restoreWidgetGeometry()
    {
        for (WidgetGeometry geometry : positionedWidgets)
        {
            geometry.restore();
        }
        positionedWidgets.clear();
    }

    private static final class WidgetGeometry
    {
        private final Widget widget;
        private final int x;
        private final int y;
        private final int xMode;
        private final int yMode;
        private final int originalWidth;
        private final int originalHeight;

        private WidgetGeometry(Widget widget)
        {
            this.widget = widget;
            x = widget.getOriginalX();
            y = widget.getOriginalY();
            xMode = widget.getXPositionMode();
            yMode = widget.getYPositionMode();
            originalWidth = widget.getOriginalWidth();
            originalHeight = widget.getOriginalHeight();
        }

        private void restore()
        {
            widget.setPos(x, y, xMode, yMode);
            widget.setOriginalWidth(originalWidth);
            widget.setOriginalHeight(originalHeight);
            widget.revalidate();
        }
    }

    private void restoreHiddenWidgets()
    {
        for (Widget widget : hiddenWidgets)
        {
            widget.setHidden(false);
        }
        hiddenWidgets.clear();
    }

    private void redrawSpellbook()
    {
        clientThread.invokeLater(this::redrawSpellbookOnClientThread);
    }

    private void redrawSpellbookOnClientThread()
    {
        Widget spellbook = client.getWidget(InterfaceID.MagicSpellbook.UNIVERSE);
        if (spellbook == null)
        {
            return;
        }
        Object[] listener = spellbook.getOnInvTransmitListener();
        if (listener != null)
        {
            client.createScriptEventBuilder(listener).setSource(spellbook).build().run();
        }
    }

    @Subscribe
    public void onProfileChanged(ProfileChanged event)
    {
        SwingUtilities.invokeLater(() ->
        {
            if (!isRunning)
            {
                return;
            }
            loadLayouts();
            publishLayouts();
            if (panel != null)
            {
                panel.refresh();
            }
            redrawSpellbook();
        });
    }

    @Override
    public void keyPressed(KeyEvent event)
    {
        if (!isRunning || pressedKey == event.getKeyCode())
        {
            return;
        }

        HotkeyBinding matchedBinding = hotkeyBindings.stream()
            .filter(binding -> binding.hotkey.matches(event))
            .findFirst()
            .orElse(null);
        if (matchedBinding == null)
        {
            return;
        }

        pressedKey = event.getKeyCode();
        clientThread.invokeLater(() -> activateHotkeyOnClientThread(matchedBinding));
    }

    private void activateHotkeyOnClientThread(HotkeyBinding binding)
    {
        if (!isRunning || client.getGameState() != GameState.LOGGED_IN)
        {
            return;
        }
        if (client.getVarcIntValue(net.runelite.api.VarClientInt.INPUT_TYPE) != 0)
        {
            return;
        }

        EnumComposition spellbooks = client.getEnum(EnumID.SPELLBOOKS_SUB);
        if (spellbooks == null)
        {
            return;
        }
        int currentSpellbook = spellbooks.getIntValue(client.getVarbitValue(VarbitID.SPELLBOOK_SUBLIST));
        if (binding.book != currentSpellbook)
        {
            return;
        }

        SwingUtilities.invokeLater(() -> activateHotkeyOnSwingThread(binding));
    }

    private void activateHotkeyOnSwingThread(HotkeyBinding binding)
    {
        if (!isRunning)
        {
            return;
        }

        BookLayouts bookLayouts = getBookLayouts(binding.book);
        if (binding.layoutIndex >= bookLayouts.layouts.size())
        {
            return;
        }

        bookLayouts.activeLayoutIndex = binding.layoutIndex;
        saveLayouts();
        if (panel != null)
        {
            panel.refresh();
        }
    }

    @Override
    public void keyReleased(KeyEvent event)
    {
        if (pressedKey == event.getKeyCode())
        {
            pressedKey = 0;
        }
    }

    @Override
    public void keyTyped(KeyEvent event)
    {
    }

    @Override
    public void focusLost()
    {
        pressedKey = 0;
    }

    private static final class HotkeyBinding
    {
        private final int book;
        private final int layoutIndex;
        private final net.runelite.client.config.Keybind hotkey;

        private HotkeyBinding(int book, int layoutIndex, net.runelite.client.config.Keybind hotkey)
        {
            this.book = book;
            this.layoutIndex = layoutIndex;
            this.hotkey = hotkey;
        }
    }
}
