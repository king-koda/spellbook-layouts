package com.spellbooklayouts;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

final class SpellGridEditor extends JComponent implements Scrollable
{
    private static final int TILE_SIZE = 34;
    private static final int GAP = 3;
    private static final int PADDING = 5;
    private static final Color BACKGROUND = new Color(45, 39, 31);
    private static final Color TILE_BACKGROUND = new Color(65, 55, 42);
    private static final Color SELECTED_BORDER = new Color(235, 194, 102);

    private final BiConsumer<Integer, Integer> onMove;
    private final IntConsumer onToggle;
    private final IntConsumer onClick;
    private final Runnable onSelectionChanged;
    private final Map<Integer, BufferedImage> icons = new HashMap<>();
    private List<Integer> spellIds = new ArrayList<>();
    private Map<Integer, String> spellNames = new HashMap<>();
    private Set<Integer> hiddenSpells = new HashSet<>();
    private Integer selectedSpell;
    private Integer draggedSpell;
    private Point dragStart;
    private Point dragPosition;
    private boolean isRightClickPressed;
    private int lastWidth;
    private String emptyMessage = "";
    private Map<Integer, Integer> positions;
    private Map<Integer, Integer> sizes = new HashMap<>();
    private BiConsumer<Integer, Integer> onResize = (spell, direction) -> {};

    SpellGridEditor(BiConsumer<Integer, Integer> onMove, IntConsumer onToggle, IntConsumer onClick, Runnable onSelectionChanged)
    {
        this.onMove = onMove;
        this.onToggle = onToggle;
        this.onClick = onClick;
        this.onSelectionChanged = onSelectionChanged;
        setOpaque(true);
        setFont(javax.swing.UIManager.getFont("Label.font"));
        setToolTipText("");
        addComponentListener(new ComponentAdapter()
        {
            @Override
            public void componentResized(ComponentEvent event)
            {
                if (lastWidth != getWidth())
                {
                    lastWidth = getWidth();
                    revalidate();
                }
            }
        });
        MouseAdapter mouse = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent event)
            {
                Integer spell = spellAt(event.getPoint());
                if (spell == null)
                {
                    if (positions != null && SwingUtilities.isLeftMouseButton(event))
                    {
                        selectedSpell = null;
                        onSelectionChanged.run();
                        repaint();
                    }
                    return;
                }
                selectedSpell = spell;
                onSelectionChanged.run();
                repaint();
                if (SwingUtilities.isRightMouseButton(event))
                {
                    isRightClickPressed = true;
                    draggedSpell = spell;
                    dragStart = event.getPoint();
                    return;
                }
                if (SwingUtilities.isLeftMouseButton(event))
                {
                    isRightClickPressed = false;
                    draggedSpell = spell;
                    dragStart = event.getPoint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent event)
            {
                if (draggedSpell != null && dragStart != null && dragStart.distance(event.getPoint()) > 4)
                {
                    dragPosition = event.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent event)
            {
                Integer destination = spellAt(event.getPoint());
                if (draggedSpell != null && dragPosition != null)
                {
                    if (positions != null)
                    {
                        Integer cell = cellAt(event.getPoint());
                        if (cell != null)
                        {
                            onMove.accept(draggedSpell, cell);
                        }
                    }
                    else if (destination != null && !draggedSpell.equals(destination))
                    {
                        onMove.accept(draggedSpell, destination);
                    }
                }
                else if (isRightClickPressed && draggedSpell != null)
                {
                    onToggle.accept(draggedSpell);
                }
                else if (draggedSpell != null && draggedSpell.equals(destination))
                {
                    onClick.accept(draggedSpell);
                }
                draggedSpell = null;
                dragStart = null;
                dragPosition = null;
                isRightClickPressed = false;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(event ->
        {
            if (positions != null && selectedSpell != null)
            {
                onResize.accept(selectedSpell, -event.getWheelRotation());
                event.consume();
            }
            else if (getParent() instanceof JViewport && getParent().getParent() != null)
            {
                java.awt.Component scrollPane = getParent().getParent();
                Point point = SwingUtilities.convertPoint(this, event.getPoint(), scrollPane);
                scrollPane.dispatchEvent(new MouseWheelEvent(scrollPane, event.getID(), event.getWhen(),
                    event.getModifiersEx(), point.x, point.y, event.getClickCount(), event.isPopupTrigger(),
                    event.getScrollType(), event.getScrollAmount(), event.getWheelRotation()));
            }
        });
    }

    void showSpells(List<Integer> spellIds, Map<Integer, String> spellNames,
        Set<Integer> hiddenSpells)
    {
        positions = null;
        this.spellIds = new ArrayList<>(spellIds);
        this.spellNames = new HashMap<>(spellNames);
        this.hiddenSpells = new HashSet<>(hiddenSpells);
        if (!spellIds.contains(selectedSpell))
        {
            selectedSpell = null;
        }
        revalidate();
        repaint();
    }

    void showPositionedSpells(List<Integer> spellIds, Map<Integer, String> spellNames,
        Map<Integer, Integer> sizes, Map<Integer, Integer> positions)
    {
        List<Integer> positionedSpells = new ArrayList<>();
        for (int spell : spellIds)
        {
            if (positions.containsKey(spell))
            {
                positionedSpells.add(spell);
            }
        }
        showSpells(positionedSpells, spellNames, java.util.Collections.emptySet());
        this.positions = new HashMap<>(positions);
        this.sizes = new HashMap<>(sizes);
        revalidate();
        repaint();
    }

    void setResizeHandler(BiConsumer<Integer, Integer> handler)
    {
        onResize = handler;
    }

    private int getCellSize(int width)
    {
        return Math.max(1, (width - 2 * PADDING) / SpellbookLayout.GRID_COLUMNS);
    }

    private Integer cellAt(Point point)
    {
        int cellSize = getCellSize(getWidth());
        int column = Math.floorDiv(point.x - PADDING, cellSize);
        int row = Math.floorDiv(point.y - PADDING, cellSize);
        if (column < 0 || column >= SpellbookLayout.GRID_COLUMNS || row < 0 || row >= SpellbookLayout.GRID_ROWS)
        {
            return null;
        }
        return row * SpellbookLayout.GRID_COLUMNS + column;
    }

    void setEmptyMessage(String message)
    {
        emptyMessage = message;
        repaint();
    }

    void setSpellIcon(int spellId, BufferedImage image)
    {
        if (image != null)
        {
            icons.put(spellId, image);
            revalidate();
            repaint();
        }
    }

    Integer getSelectedSpell()
    {
        return selectedSpell;
    }

    void selectSpell(int spellId)
    {
        selectedSpell = spellId;
        onSelectionChanged.run();
        repaint();
    }

    @Override
    public String getToolTipText(MouseEvent event)
    {
        Integer spell = spellAt(event.getPoint());
        if (spell == null)
        {
            return null;
        }
        String name = spellNames.getOrDefault(spell, "Spell " + spell);
        return name + (positions != null ? " · Drag to move/swap · Right-click to hide or drag · Scroll to resize" : " · Click to add");
    }

    private Integer spellAt(Point point)
    {
        List<Rectangle> bounds = getSpellBounds(getWidth());
        for (int index = 0; index < bounds.size(); index++)
        {
            if (bounds.get(index).contains(point))
            {
                return spellIds.get(index);
            }
        }
        return null;
    }

    private List<Rectangle> getSpellBounds(int width)
    {
        if (positions != null)
        {
            int cellSize = getCellSize(width);
            List<Rectangle> bounds = new ArrayList<>();
            for (int spell : spellIds)
            {
                int position = positions.get(spell);
                int span = sizes.getOrDefault(spell, 100) > 125 ? 2 : 1;
                bounds.add(new Rectangle(PADDING + position % SpellbookLayout.GRID_COLUMNS * cellSize,
                    PADDING + position / SpellbookLayout.GRID_COLUMNS * cellSize, span * cellSize, span * cellSize));
            }
            return bounds;
        }
        List<Dimension> dimensions = new ArrayList<>();
        for (int spell : spellIds)
        {
            int tileWidth = icons.containsKey(spell) ? TILE_SIZE : 100;
            dimensions.add(new Dimension(tileWidth, TILE_SIZE));
        }
        List<Point> positions = SpellGridLayout.arrange(dimensions, Math.max(100, width - 2 * PADDING),
            Integer.MAX_VALUE / 2, GAP);
        List<Rectangle> bounds = new ArrayList<>();
        for (int index = 0; index < positions.size(); index++)
        {
            Point position = positions.get(index);
            Dimension size = dimensions.get(index);
            bounds.add(new Rectangle(PADDING + position.x, PADDING + position.y, size.width, size.height));
        }
        return bounds;
    }

    @Override
    public Dimension getPreferredSize()
    {
        int width = getParent() instanceof JViewport ? getParent().getWidth() : 200;
        if (width <= 0)
        {
            width = 200;
        }
        if (positions != null)
        {
            return new Dimension(width, 2 * PADDING + getCellSize(width) * SpellbookLayout.GRID_ROWS);
        }
        int bottom = PADDING;
        for (Rectangle bounds : getSpellBounds(width))
        {
            bottom = Math.max(bottom, bounds.y + bounds.height);
        }
        return new Dimension(width, bottom + PADDING);
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setColor(BACKGROUND);
        canvas.fillRect(0, 0, getWidth(), getHeight());
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (positions != null)
        {
            int cellSize = getCellSize(getWidth());
            canvas.setColor(new Color(70, 61, 48));
            for (int row = 0; row < SpellbookLayout.GRID_ROWS; row++)
            {
                for (int column = 0; column < SpellbookLayout.GRID_COLUMNS; column++)
                {
                    canvas.drawRect(PADDING + column * cellSize, PADDING + row * cellSize, cellSize - 1, cellSize - 1);
                }
            }
            if (dragPosition != null)
            {
                Integer cell = cellAt(dragPosition);
                if (cell != null)
                {
                    canvas.setColor(SELECTED_BORDER);
                    canvas.drawRect(PADDING + cell % SpellbookLayout.GRID_COLUMNS * cellSize,
                        PADDING + cell / SpellbookLayout.GRID_COLUMNS * cellSize, cellSize - 1, cellSize - 1);
                }
            }
        }
        if (spellIds.isEmpty() && positions == null)
        {
            canvas.setColor(Color.LIGHT_GRAY);
            canvas.drawString(emptyMessage, PADDING + 4, 22);
        }
        List<Rectangle> bounds = getSpellBounds(getWidth());
        Integer dropTarget = dragPosition == null ? null : spellAt(dragPosition);
        for (int index = 0; index < bounds.size(); index++)
        {
            int spell = spellIds.get(index);
            Rectangle tile = bounds.get(index);
            canvas.setColor(TILE_BACKGROUND);
            canvas.fillRoundRect(tile.x, tile.y, tile.width, tile.height, 5, 5);
            BufferedImage icon = icons.get(spell);
            if (icon != null)
            {
                int inset = positions == null ? Math.max(2, tile.width / 9) : 1;
                int iconWidth = tile.width - 2 * inset;
                int iconHeight = tile.height - 2 * inset;
                if (positions != null)
                {
                    int targetSize = Math.round(getCellSize(getWidth()) * 0.78f * sizes.getOrDefault(spell, 100) / 100f);
                    iconWidth = Math.min(iconWidth, targetSize);
                    iconHeight = Math.min(iconHeight, targetSize);
                }
                double scale = Math.min((double) iconWidth / icon.getWidth(), (double) iconHeight / icon.getHeight());
                int width = Math.max(1, (int) Math.round(icon.getWidth() * scale));
                int height = Math.max(1, (int) Math.round(icon.getHeight() * scale));
                canvas.drawImage(icon, tile.x + (tile.width - width) / 2,
                    tile.y + (tile.height - height) / 2, width, height, null);
            }
            else
            {
                drawSpellName(canvas, tile, spellNames.getOrDefault(spell, "Spell " + spell));
            }
            if (hiddenSpells.contains(spell))
            {
                canvas.setColor(new Color(25, 25, 25, 175));
                canvas.fillRoundRect(tile.x, tile.y, tile.width, tile.height, 5, 5);
                canvas.setColor(Color.GRAY);
                canvas.drawLine(tile.x + 4, tile.y + tile.height - 4, tile.x + tile.width - 4, tile.y + 4);
            }
            if (Integer.valueOf(spell).equals(selectedSpell) || Integer.valueOf(spell).equals(dropTarget))
            {
                canvas.setColor(SELECTED_BORDER);
                canvas.drawRoundRect(tile.x, tile.y, tile.width - 1, tile.height - 1, 5, 5);
            }
        }
        canvas.dispose();
    }

    private void drawSpellName(Graphics2D canvas, Rectangle tile, String name)
    {
        canvas.setColor(Color.LIGHT_GRAY);
        canvas.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        FontMetrics metrics = canvas.getFontMetrics();
        int maximumWidth = tile.width - 8;
        String[] words = name.split(" ");
        String line = "";
        int y = tile.y + Math.max(metrics.getAscent() + 2, (tile.height - 2 * metrics.getHeight()) / 2 + metrics.getAscent());
        for (String word : words)
        {
            String nextLine = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && metrics.stringWidth(nextLine) > maximumWidth)
            {
                canvas.drawString(line, tile.x + 4, y);
                y += metrics.getHeight();
                line = word;
            }
            else
            {
                line = nextLine;
            }
        }
        if (y <= tile.y + tile.height)
        {
            canvas.drawString(line, tile.x + 4, y);
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize()
    {
        return new Dimension(200, 280);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction)
    {
        return TILE_SIZE + GAP;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction)
    {
        return Math.max(TILE_SIZE, visibleRect.height - TILE_SIZE);
    }

    @Override
    public boolean getScrollableTracksViewportWidth()
    {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight()
    {
        return false;
    }
}
