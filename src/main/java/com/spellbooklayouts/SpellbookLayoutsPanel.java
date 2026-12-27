package com.spellbooklayouts;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import net.runelite.client.config.Keybind;
import net.runelite.client.ui.PluginPanel;

final class SpellbookLayoutsPanel extends PluginPanel
{
    private final SpellbookLayoutsPlugin plugin;
    private final JComboBox<String> layouts = new JComboBox<>();
    private final SpellGridEditor spellGrid;
    private final SpellGridEditor spellLibrary;
    private final JTabbedPane editorTabs = new JTabbedPane();
    private final JTextField librarySearch = new JTextField();
    private final JLabel status = new JLabel("Open a spellbook to get started");
    private final JComboBox<Integer> spellSize = new JComboBox<>(new Integer[] {75, 100, 125, 150, 200});
    private final JLabel sizeWarning = new JLabel(" ");
    private final JLabel hotkey = new JLabel("Hotkey: None");
    private int book = -1;
    private Map<Integer, String> spellNames = Collections.emptyMap();
    private List<Integer> displayedSpellIds = new ArrayList<>();
    private boolean isRefreshing;

    SpellbookLayoutsPanel(SpellbookLayoutsPlugin plugin)
    {
        super(false);
        this.plugin = plugin;
        spellGrid = new SpellGridEditor(this::moveSpellTo, this::hideSpell, spell -> {}, this::refreshSpellSize);
        spellGrid.setResizeHandler(this::scrollSpellSize);
        spellGrid.setEmptyMessage("Add spells from the Library");
        spellLibrary = new SpellGridEditor((source, target) -> {}, this::addSpell, this::addSpell, () -> {});
        spellLibrary.setEmptyMessage("No matching spells");
        setLayout(new BorderLayout(0, 8));

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.add(status);
        JPanel layoutPicker = new JPanel(new BorderLayout(3, 0));
        layoutPicker.add(layouts, BorderLayout.CENTER);
        JButton newLayout = new JButton("New");
        newLayout.addActionListener(event -> createLayout(false));
        layoutPicker.add(newLayout, BorderLayout.EAST);
        header.add(layoutPicker);
        JPanel layoutActions = new JPanel(new GridLayout(1, 3, 3, 3));
        addButton(layoutActions, "Apply", this::applyLayout);
        addButton(layoutActions, "Default", this::useDefaultLayout);
        JButton manage = new JButton("Manage");
        manage.addActionListener(event ->
        {
            JPopupMenu menu = new JPopupMenu();
            addMenuItem(menu, "Duplicate", () -> createLayout(true));
            addMenuItem(menu, "Rename", this::renameLayout);
            addMenuItem(menu, "Delete", this::deleteLayout);
            menu.show(manage, 0, manage.getHeight());
        });
        layoutActions.add(manage);
        header.add(layoutActions);
        header.add(hotkey);
        JPanel hotkeyActions = new JPanel(new GridLayout(1, 2, 3, 3));
        addButton(hotkeyActions, "Set hotkey", this::setHotkey);
        addButton(hotkeyActions, "Remove hotkey", this::clearHotkey);
        header.add(hotkeyActions);
        add(header, BorderLayout.NORTH);

        JPanel layoutEditor = new JPanel(new BorderLayout(0, 4));
        JPanel layoutTools = new JPanel(new GridLayout(1, 1, 3, 3));
        addButton(layoutTools, "Add spells", () -> editorTabs.setSelectedIndex(1));
        layoutEditor.add(layoutTools, BorderLayout.NORTH);
        layoutEditor.add(new JScrollPane(spellGrid), BorderLayout.CENTER);
        JPanel layoutFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        addButton(layoutFooter, "Clear all", this::clearAllSpells);
        layoutEditor.add(layoutFooter, BorderLayout.SOUTH);
        JPanel libraryEditor = new JPanel(new BorderLayout(0, 4));
        librarySearch.setToolTipText("Search disabled spells");
        librarySearch.putClientProperty("JTextField.placeholderText", "Search spells");
        libraryEditor.add(librarySearch, BorderLayout.NORTH);
        libraryEditor.add(new JScrollPane(spellLibrary), BorderLayout.CENTER);
        JPanel libraryTools = new JPanel(new GridLayout(1, 2, 3, 3));
        addButton(libraryTools, "Add all", this::addAllSpells);
        addButton(libraryTools, "Done", () -> editorTabs.setSelectedIndex(0));
        libraryEditor.add(libraryTools, BorderLayout.SOUTH);
        editorTabs.addTab("Layout", layoutEditor);
        editorTabs.addTab("Library", libraryEditor);
        add(editorTabs, BorderLayout.CENTER);
        librarySearch.getDocument().addDocumentListener(new DocumentListener()
        {
            @Override
            public void insertUpdate(DocumentEvent event)
            {
                refreshSpells();
            }

            @Override
            public void removeUpdate(DocumentEvent event)
            {
                refreshSpells();
            }

            @Override
            public void changedUpdate(DocumentEvent event)
            {
                refreshSpells();
            }
        });
        JPanel spellControls = new JPanel(new GridLayout(0, 1, 0, 4));
        JPanel sizeControl = new JPanel(new GridLayout(1, 2, 3, 3));
        sizeControl.add(new JLabel("Spell size (%)"));
        spellSize.setToolTipText("Sets this spell's size in the active spellbook layout.");
        sizeControl.add(spellSize);
        spellControls.add(sizeControl);
        spellControls.add(sizeWarning);
        JLabel instructions = new JLabel("Right-click to drag · Scroll to resize");
        spellControls.add(instructions);
        editorTabs.addChangeListener(event -> instructions.setText(editorTabs.getSelectedIndex() == 0
            ? "Right-click to drag · Scroll to resize" : "Click a spell to add it"));
        add(spellControls, BorderLayout.SOUTH);
        spellSize.addActionListener(event -> updateSpellSize());
        editorTabs.addChangeListener(event -> refreshSpellSize());
        layouts.addActionListener(event ->
        {
            if (!isRefreshing)
            {
                refreshSpells();
            }
        });
    }

    private void addButton(JPanel parent, String name, Runnable action)
    {
        JButton button = new JButton(name);
        button.addActionListener(event -> action.run());
        parent.add(button);
    }

    private void addMenuItem(JPopupMenu menu, String name, Runnable action)
    {
        javax.swing.JMenuItem item = new javax.swing.JMenuItem(name);
        item.addActionListener(event -> action.run());
        menu.add(item);
    }

    void showSizeWarning(boolean isGridTooLarge)
    {
        sizeWarning.setText(isGridTooLarge ? "Layout exceeds the game grid." : " ");
    }

    void showBook(int book, Map<Integer, String> spellNames)
    {
        if (book < 0 || spellNames.isEmpty())
        {
            return;
        }
        this.book = book;
        this.spellNames = new LinkedHashMap<>(spellNames);
        plugin.loadSpellIcons(book);
        status.setText("Editing current spellbook");
        refresh();
    }

    void setSpellIcon(int book, int spellId, BufferedImage image)
    {
        if (this.book == book)
        {
            spellGrid.setSpellIcon(spellId, image);
            spellLibrary.setSpellIcon(spellId, image);
        }
    }

    void refresh()
    {
        if (book < 0)
        {
            return;
        }
        BookLayouts bookLayouts = plugin.getBookLayouts(book);
        int selectedIndex = layouts.getSelectedIndex();
        isRefreshing = true;
        layouts.removeAllItems();
        for (SpellbookLayout layout : bookLayouts.layouts)
        {
            layouts.addItem(layout.name);
        }
        if (!bookLayouts.layouts.isEmpty())
        {
            int index = selectedIndex >= 0 && selectedIndex < bookLayouts.layouts.size()
                ? selectedIndex : Math.max(0, bookLayouts.activeLayoutIndex);
            layouts.setSelectedIndex(index);
        }
        isRefreshing = false;
        refreshSpells();
    }

    private SpellbookLayout getSelectedLayout()
    {
        int index = layouts.getSelectedIndex();
        if (book < 0 || index < 0)
        {
            return null;
        }
        return plugin.getBookLayouts(book).layouts.get(index);
    }

    private void refreshSpells()
    {
        displayedSpellIds.clear();
        if (book >= 0)
        {
            SpellbookLayout activeLayout = plugin.getBookLayouts(book).getActiveLayout();
            String activeName = activeLayout == null ? "Default" : activeLayout.name;
            status.setText("Active: " + activeName);
            status.setToolTipText(status.getText());
        }
        List<Integer> librarySpellIds = new ArrayList<>();
        SpellbookLayout layout = getSelectedLayout();
        hotkey.setText(layout == null || layout.hotkeyCode == 0 ? "Hotkey: None" : "Hotkey: " + layout.getHotkey());
        if (layout == null)
        {
            spellGrid.showSpells(Collections.emptyList(), spellNames, Collections.emptySet());
            spellLibrary.showSpells(Collections.emptyList(), spellNames, Collections.emptySet());
            editorTabs.setTitleAt(0, "Layout");
            editorTabs.setTitleAt(1, "Library");
            refreshSpellSize();
            return;
        }

        List<Integer> orderedSpells = new ArrayList<>();
        for (int spellId : layout.spellIds)
        {
            if (spellNames.containsKey(spellId) && !orderedSpells.contains(spellId))
            {
                orderedSpells.add(spellId);
            }
        }
        for (int spellId : spellNames.keySet())
        {
            if (!orderedSpells.contains(spellId))
            {
                orderedSpells.add(spellId);
            }
        }

        String search = librarySearch.getText().trim().toLowerCase(java.util.Locale.ROOT);
        int hiddenCount = 0;
        for (int spellId : orderedSpells)
        {
            if (!layout.hiddenSpellIds.contains(spellId))
            {
                displayedSpellIds.add(spellId);
                continue;
            }
            hiddenCount++;
            if (spellNames.getOrDefault(spellId, "").toLowerCase(java.util.Locale.ROOT).contains(search))
            {
                librarySpellIds.add(spellId);
            }
        }
        Map<Integer, Integer> positions = layout.getVisiblePositions(new ArrayList<>(spellNames.keySet()));
        spellGrid.showPositionedSpells(displayedSpellIds, spellNames, layout.spellSizes, positions);
        refreshSpellSize();
        spellLibrary.showSpells(librarySpellIds, spellNames, Collections.emptySet());
        editorTabs.setTitleAt(0, "Layout (" + displayedSpellIds.size() + ")");
        editorTabs.setTitleAt(1, "Library (" + hiddenCount + ")");
    }

    private void refreshSpellSize()
    {
        SpellbookLayout layout = getSelectedLayout();
        Integer spellId = spellGrid.getSelectedSpell();
        boolean wasRefreshing = isRefreshing;
        isRefreshing = true;
        spellSize.setEnabled(editorTabs.getSelectedIndex() == 0 && layout != null
            && spellId != null && displayedSpellIds.contains(spellId));
        if (spellSize.isEnabled())
        {
            spellSize.setSelectedItem(layout.getSpellSize(spellId));
        }
        isRefreshing = wasRefreshing;
    }

    private void updateSpellSize()
    {
        if (isRefreshing)
        {
            return;
        }
        SpellbookLayout layout = getSelectedLayout();
        Integer spellId = spellGrid.getSelectedSpell();
        Integer size = (Integer) spellSize.getSelectedItem();
        if (layout != null && spellId != null && size != null)
        {
            setSpellSize(layout, spellId, size);
        }
    }

    private void scrollSpellSize(int spellId, int direction)
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null || direction == 0)
        {
            return;
        }
        List<Integer> sizes = java.util.Arrays.asList(75, 100, 125, 150, 200);
        int index = sizes.indexOf(layout.getSpellSize(spellId));
        int nextIndex = Math.max(0, Math.min(sizes.size() - 1, index + Integer.signum(direction)));
        setSpellSize(layout, spellId, sizes.get(nextIndex));
    }

    private void setSpellSize(SpellbookLayout layout, int spellId, int size)
    {
        List<Integer> availableSpells = new ArrayList<>(spellNames.keySet());
        if (!layout.canResizeSpell(spellId, size, availableSpells))
        {
            sizeWarning.setText("No room here. Move the spell first.");
            refreshSpellSize();
            return;
        }
        layout.spellPositions.putAll(layout.getVisiblePositions(availableSpells));
        layout.updateSpellSize(spellId, size);
        sizeWarning.setText(" ");
        plugin.saveLayouts();
        refreshSpells();
    }

    private void createLayout(boolean duplicate)
    {
        if (book < 0 || (duplicate && getSelectedLayout() == null))
        {
            return;
        }
        String name = askForName(duplicate ? getSelectedLayout().name + " copy" : "New layout");
        if (name == null)
        {
            return;
        }
        BookLayouts bookLayouts = plugin.getBookLayouts(book);
        SpellbookLayout layout = duplicate ? getSelectedLayout().copy(name)
            : new SpellbookLayout(name, getDefaultSpellOrder());
        bookLayouts.layouts.add(layout);
        plugin.saveLayouts();
        refresh();
        layouts.setSelectedIndex(bookLayouts.layouts.size() - 1);
    }

    private List<Integer> getDefaultSpellOrder()
    {
        return new ArrayList<>(spellNames.keySet());
    }

    private String askForName(String initialName)
    {
        String name = JOptionPane.showInputDialog(this, "Layout name", initialName);
        return name == null || name.trim().isEmpty() ? null : name.trim();
    }

    private void renameLayout()
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null)
        {
            return;
        }
        String name = askForName(layout.name);
        if (name == null)
        {
            return;
        }
        layout.name = name;
        plugin.saveLayouts();
        refresh();
    }

    private void deleteLayout()
    {
        if (getSelectedLayout() == null)
        {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete this layout?", "Delete layout",
            JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
        {
            return;
        }
        BookLayouts bookLayouts = plugin.getBookLayouts(book);
        int index = layouts.getSelectedIndex();
        bookLayouts.layouts.remove(index);
        if (bookLayouts.activeLayoutIndex == index)
        {
            bookLayouts.activeLayoutIndex = -1;
        }
        else if (bookLayouts.activeLayoutIndex > index)
        {
            bookLayouts.activeLayoutIndex--;
        }
        plugin.saveLayouts();
        refresh();
    }

    private void applyLayout()
    {
        if (getSelectedLayout() == null)
        {
            return;
        }
        plugin.getBookLayouts(book).activeLayoutIndex = layouts.getSelectedIndex();
        plugin.saveLayouts();
        refreshSpells();
    }

    private void useDefaultLayout()
    {
        if (book < 0)
        {
            return;
        }
        plugin.getBookLayouts(book).activeLayoutIndex = -1;
        plugin.saveLayouts();
        refreshSpells();
    }

    private void moveSpellTo(int spellId, int position)
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null || !displayedSpellIds.contains(spellId))
        {
            return;
        }
        if (!layout.moveSpell(spellId, position, new ArrayList<>(spellNames.keySet())))
        {
            sizeWarning.setText("These spells cannot fit in those spaces.");
            return;
        }
        sizeWarning.setText(" ");
        plugin.saveLayouts();
        refreshSpells();
        spellGrid.selectSpell(spellId);
    }

    private void hideSpell(int spellId)
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null || !displayedSpellIds.contains(spellId))
        {
            return;
        }
        layout.spellPositions.putAll(layout.getVisiblePositions(new ArrayList<>(spellNames.keySet())));
        layout.hideSpell(spellId);
        plugin.saveLayouts();
        refreshSpells();
    }

    private void addSpell(int spellId)
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null || !spellNames.containsKey(spellId))
        {
            return;
        }
        layout.spellPositions.putAll(layout.getVisiblePositions(new ArrayList<>(spellNames.keySet())));
        layout.addSpell(spellId);
        plugin.saveLayouts();
        refreshSpells();
    }

    private void clearAllSpells()
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null)
        {
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(this,
            "Remove every spell from this layout? You can add spells again from Library.",
            "Clear all spells?", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmation != JOptionPane.OK_OPTION)
        {
            return;
        }

        layout.hideAllSpells(new ArrayList<>(spellNames.keySet()));
        plugin.saveLayouts();
        refreshSpells();
        editorTabs.setSelectedIndex(1);
    }

    private void addAllSpells()
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null)
        {
            return;
        }
        layout.spellPositions.putAll(layout.getVisiblePositions(new ArrayList<>(spellNames.keySet())));
        List<Integer> availableSpells = new ArrayList<>(layout.spellIds);
        for (int spellId : spellNames.keySet())
        {
            if (!availableSpells.contains(spellId))
            {
                availableSpells.add(spellId);
            }
        }
        for (int spellId : availableSpells)
        {
            if (spellNames.containsKey(spellId))
            {
                layout.addSpell(spellId);
            }
        }
        plugin.saveLayouts();
        refreshSpells();
        editorTabs.setSelectedIndex(0);
    }

    private void setHotkey()
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null)
        {
            return;
        }
        JTextField capture = new JTextField("Press a key combination");
        Keybind[] capturedHotkey = new Keybind[1];
        capture.addKeyListener(new KeyAdapter()
        {
            @Override
            public void keyPressed(KeyEvent event)
            {
                if (Keybind.getModifierForKeyCode(event.getKeyCode()) == null)
                {
                    capturedHotkey[0] = new Keybind(event);
                    capture.setText(capturedHotkey[0].toString());
                }
                event.consume();
            }

            @Override
            public void keyTyped(KeyEvent event)
            {
                event.consume();
            }
        });
        if (JOptionPane.showConfirmDialog(this, capture, "Set hotkey",
            JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION || capturedHotkey[0] == null)
        {
            return;
        }
        for (SpellbookLayout other : plugin.getBookLayouts(book).layouts)
        {
            if (other != layout && other.hotkeyCode != 0 && other.getHotkey().equals(capturedHotkey[0]))
            {
                JOptionPane.showMessageDialog(this, "This hotkey is already assigned in this spellbook.");
                return;
            }
        }
        layout.updateHotkey(capturedHotkey[0]);
        plugin.saveLayouts();
        refreshSpells();
    }

    private void clearHotkey()
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null)
        {
            return;
        }
        layout.updateHotkey(null);
        plugin.saveLayouts();
        refreshSpells();
    }
}
