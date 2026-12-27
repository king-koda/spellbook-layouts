package com.spellbooklayouts;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.config.Keybind;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.ImageUtil;

final class SpellbookLayoutsPanel extends PluginPanel
{
    private static final int SPELLBOOK_ACTION_GAP = 4;

    private final SpellbookLayoutsPlugin plugin;
    private final JComboBox<String> layouts = new JComboBox<>();
    private final SpellGridEditor spellGrid;
    private final SpellGridEditor spellLibrary;
    private final CardLayout spellbookCards = new CardLayout();
    private final JPanel spellbookViews = new JPanel(spellbookCards);
    private final JToggleButton layoutTab = new JToggleButton("Layout");
    private final JToggleButton libraryTab = new JToggleButton("Library");
    private final JTextField librarySearch = new JTextField();
    private final JComboBox<Integer> spellSize = new JComboBox<>(new Integer[] {75, 100, 125, 150, 200});
    private final JLabel sizeWarning = new JLabel(" ");
    private final JButton hotkeyButton = new JButton("Hotkey: None");
    private final JPanel spellbookInstructions = new JPanel(new GridLayout(0, 1));
    private int book = -1;
    private Map<Integer, String> spellNames = Collections.emptyMap();
    private List<Integer> displayedSpellIds = new ArrayList<>();
    private boolean isRefreshing;
    private boolean isCapturingHotkey;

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

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(createPluginTitle());

        JPanel layoutSection = createSection("Layout");
        JPanel layoutPicker = new JPanel(new BorderLayout(6, 0));
        layoutPicker.add(new JLabel("Current:"), BorderLayout.WEST);
        layoutPicker.add(layouts, BorderLayout.CENTER);
        layoutSection.add(layoutPicker, BorderLayout.NORTH);
        JPanel layoutActions = new JPanel(new GridLayout(1, 3, 4, 0));
        addButton(layoutActions, "Apply", this::applyLayout);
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
        JButton newLayout = new JButton("New");
        newLayout.addActionListener(event -> createLayout(false));
        layoutActions.add(newLayout);
        layoutSection.add(layoutActions, BorderLayout.CENTER);
        header.add(layoutSection);

        JPanel hotkeySection = createSection("Hotkey");
        hotkeyButton.setToolTipText("Click, then press a key combination. Escape (ESC) clears the hotkey.");
        hotkeyButton.setPreferredSize(new Dimension(220, 54));
        hotkeyButton.setMinimumSize(new Dimension(0, 54));
        hotkeyButton.addActionListener(event -> beginHotkeyCapture());
        hotkeyButton.addKeyListener(new KeyAdapter()
        {
            @Override
            public void keyPressed(KeyEvent event)
            {
                captureHotkey(event);
            }
        });
        hotkeySection.add(hotkeyButton, BorderLayout.CENTER);
        header.add(hotkeySection);
        add(header, BorderLayout.NORTH);

        JPanel layoutEditor = new JPanel();
        layoutEditor.setLayout(new BoxLayout(layoutEditor, BoxLayout.Y_AXIS));
        JPanel sizeControl = new JPanel(new GridLayout(1, 2, 3, 3));
        sizeControl.add(new JLabel("Spell size %"));
        spellSize.setToolTipText("Sets this spell's size in the active spellbook layout.");
        sizeControl.add(spellSize);
        layoutEditor.add(sizeControl);
        layoutEditor.add(sizeWarning);
        layoutEditor.add(javax.swing.Box.createVerticalStrut(SPELLBOOK_ACTION_GAP));
        JScrollPane layoutScrollPane = new JScrollPane(spellGrid);
        layoutScrollPane.setPreferredSize(new Dimension(220, 330));
        layoutScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        layoutEditor.add(layoutScrollPane);
        JPanel layoutFooter = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        addButton(layoutFooter, "Clear all", this::clearAllSpells);
        layoutEditor.add(javax.swing.Box.createVerticalStrut(SPELLBOOK_ACTION_GAP));
        layoutEditor.add(layoutFooter);
        JPanel libraryEditor = new JPanel(new BorderLayout(0, SPELLBOOK_ACTION_GAP));
        librarySearch.setToolTipText("Search disabled spells");
        librarySearch.putClientProperty("JTextField.placeholderText", "Search spells");
        libraryEditor.add(librarySearch, BorderLayout.NORTH);
        libraryEditor.add(new JScrollPane(spellLibrary), BorderLayout.CENTER);
        JPanel libraryTools = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        addButton(libraryTools, "Add all", this::addAllSpells);
        libraryEditor.add(libraryTools, BorderLayout.SOUTH);
        spellbookViews.add(layoutEditor, "layout");
        spellbookViews.add(libraryEditor, "library");

        JPanel spellbookSection = createSection("Spellbook");
        JPanel editorTabs = new JPanel(new GridLayout(1, 2, 4, 0));
        ButtonGroup editorTabGroup = new ButtonGroup();
        editorTabGroup.add(layoutTab);
        editorTabGroup.add(libraryTab);
        editorTabs.add(layoutTab);
        editorTabs.add(libraryTab);
        spellbookSection.add(editorTabs, BorderLayout.NORTH);
        spellbookSection.add(spellbookViews, BorderLayout.CENTER);

        JPanel spellControls = new JPanel(new GridLayout(1, 1));
        spellbookInstructions.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        spellControls.add(spellbookInstructions);
        spellbookSection.add(spellControls, BorderLayout.SOUTH);
        add(spellbookSection, BorderLayout.CENTER);

        layoutTab.addActionListener(event -> setEditorTab(0));
        libraryTab.addActionListener(event -> setEditorTab(1));
        setEditorTab(0);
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
        spellSize.addActionListener(event -> updateSpellSize());
        layouts.addActionListener(event ->
        {
            if (!isRefreshing)
            {
                isCapturingHotkey = false;
                refreshSpells();
            }
        });
    }

    private JPanel createPluginTitle()
    {
        BufferedImage icon = ImageUtil.loadImageResource(
            SpellbookLayoutsPanel.class,
            "/com/spellbooklayouts/icon.png");
        JPanel title = new JPanel(new BorderLayout(8, 0));
        if (icon != null)
        {
            title.add(new JLabel(new ImageIcon(icon)), BorderLayout.WEST);
            title.add(new JLabel(new ImageIcon(icon)), BorderLayout.EAST);
        }
        JLabel titleText = new JLabel("Spellbook Layouts", SwingConstants.CENTER);
        titleText.setFont(titleText.getFont().deriveFont(java.awt.Font.BOLD));
        title.add(titleText, BorderLayout.CENTER);
        title.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        return title;
    }

    private JPanel createSection(String title)
    {
        JPanel section = new JPanel(new BorderLayout(4, 4));
        section.setBorder(BorderFactory.createTitledBorder(title));
        return section;
    }

    private void setEditorTab(int tabIndex)
    {
        boolean isLibrarySelected = tabIndex == 1;
        layoutTab.setSelected(!isLibrarySelected);
        libraryTab.setSelected(isLibrarySelected);
        spellbookCards.show(spellbookViews, isLibrarySelected ? "library" : "layout");
        spellbookInstructions.removeAll();
        if (isLibrarySelected)
        {
            spellbookInstructions.add(createInstructionLabel("Click a spell to add"));
        }
        else
        {
            spellbookInstructions.add(createInstructionLabel("Click and hold to move or swap"));
            spellbookInstructions.add(createInstructionLabel("Right-click to hide"));
            spellbookInstructions.add(createInstructionLabel("Scroll to resize"));
        }
        spellbookInstructions.revalidate();
        spellbookInstructions.repaint();
        refreshSpellSize();
    }

    private JLabel createInstructionLabel(String instruction)
    {
        JLabel label = new JLabel(instruction, new InstructionBulletIcon(), SwingConstants.CENTER);
        label.setIconTextGap(8);
        return label;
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

    private static final class InstructionBulletIcon implements Icon
    {
        private static final int BULLET_SIZE = 5;

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y)
        {
            graphics.setColor(component.getForeground());
            int bulletY = y + (getIconHeight() - BULLET_SIZE) / 2;
            graphics.fillOval(x, bulletY, BULLET_SIZE, BULLET_SIZE);
        }

        @Override
        public int getIconWidth()
        {
            return BULLET_SIZE;
        }

        @Override
        public int getIconHeight()
        {
            return BULLET_SIZE;
        }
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

    void selectLayout(int layoutIndex)
    {
        if (layoutIndex < 0 || layoutIndex >= layouts.getItemCount())
        {
            return;
        }
        layouts.setSelectedIndex(layoutIndex);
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
        List<Integer> librarySpellIds = new ArrayList<>();
        SpellbookLayout layout = getSelectedLayout();
        if (!isCapturingHotkey)
        {
            if (layout == null || layout.hotkeyCode == 0)
            {
                setHotkeyButtonText("Hotkey: None", "Click to set · ESC to clear");
            }
            else
            {
                setHotkeyButtonText("Hotkey: " + layout.getHotkey(), "Click to change · ESC to clear");
            }
        }
        hotkeyButton.setEnabled(layout != null);
        if (layout == null)
        {
            spellGrid.showSpells(Collections.emptyList(), spellNames, Collections.emptySet());
            spellLibrary.showSpells(Collections.emptyList(), spellNames, Collections.emptySet());
            layoutTab.setText("Layout");
            libraryTab.setText("Library");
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
        layoutTab.setText("Layout (" + displayedSpellIds.size() + ")");
        libraryTab.setText("Library (" + hiddenCount + ")");
    }

    private void refreshSpellSize()
    {
        SpellbookLayout layout = getSelectedLayout();
        Integer spellId = spellGrid.getSelectedSpell();
        boolean wasRefreshing = isRefreshing;
        isRefreshing = true;
        spellSize.setEnabled(!libraryTab.isSelected() && layout != null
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
        setEditorTab(1);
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
        setEditorTab(0);
    }

    private void beginHotkeyCapture()
    {
        if (getSelectedLayout() == null)
        {
            return;
        }
        isCapturingHotkey = true;
        setHotkeyButtonText("Press a key combination", "ESC to clear");
        hotkeyButton.requestFocusInWindow();
    }

    private void setHotkeyButtonText(String firstLine, String secondLine)
    {
        hotkeyButton.setText("<html><center>" + firstLine + "<br>" + secondLine + "</center></html>");
    }

    private void captureHotkey(KeyEvent event)
    {
        if (!isCapturingHotkey)
        {
            return;
        }

        event.consume();
        if (event.getKeyCode() == KeyEvent.VK_ESCAPE)
        {
            saveHotkey(null);
            return;
        }

        if (Keybind.getModifierForKeyCode(event.getKeyCode()) != null)
        {
            return;
        }

        saveHotkey(new Keybind(event));
    }

    private void saveHotkey(Keybind hotkey)
    {
        SpellbookLayout layout = getSelectedLayout();
        if (layout == null)
        {
            isCapturingHotkey = false;
            refreshSpells();
            return;
        }

        if (hotkey != null && isHotkeyAssignedToAnotherLayout(layout, hotkey))
        {
            isCapturingHotkey = false;
            JOptionPane.showMessageDialog(this, "This hotkey is already assigned in this spellbook.");
            refreshSpells();
            return;
        }

        layout.updateHotkey(hotkey);
        isCapturingHotkey = false;
        plugin.saveLayouts();
        refreshSpells();
    }

    private boolean isHotkeyAssignedToAnotherLayout(SpellbookLayout selectedLayout, Keybind hotkey)
    {
        for (SpellbookLayout other : plugin.getBookLayouts(book).layouts)
        {
            if (other != selectedLayout && other.hotkeyCode != 0 && other.getHotkey().equals(hotkey))
            {
                return true;
            }
        }
        return false;
    }
}
