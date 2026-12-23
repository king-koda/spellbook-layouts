package com.spellbooklayouts;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import net.runelite.client.config.Keybind;

final class SpellbookLayout
{
    static final int GRID_COLUMNS = 7;
    static final int GRID_ROWS = 10;

    String name;
    List<Integer> spellIds = new ArrayList<>();
    Set<Integer> hiddenSpellIds = new HashSet<>();
    Map<Integer, Integer> spellPositions = new HashMap<>();
    Map<Integer, Integer> spellSizes = new HashMap<>();
    int hotkeyCode;
    int hotkeyModifiers;

    SpellbookLayout(String name, List<Integer> spellIds)
    {
        this.name = name;
        this.spellIds.addAll(spellIds);
    }

    SpellbookLayout copy(String name)
    {
        SpellbookLayout copy = new SpellbookLayout(name, spellIds);
        copy.hiddenSpellIds.addAll(hiddenSpellIds);
        copy.spellPositions.putAll(spellPositions);
        copy.spellSizes.putAll(spellSizes);
        return copy;
    }

    int getSpellSize(int spellId)
    {
        return spellSizes.getOrDefault(spellId, 100);
    }

    int getCellSpan(int spellId)
    {
        return getSpellSize(spellId) > 125 ? 2 : 1;
    }

    void updateSpellSize(int spellId, int size)
    {
        if (size == 100)
        {
            spellSizes.remove(spellId);
            return;
        }
        spellSizes.put(spellId, size);
    }

    boolean canResizeSpell(int spellId, int size, List<Integer> availableSpellIds)
    {
        Map<Integer, Integer> positions = getVisiblePositions(availableSpellIds);
        Integer position = positions.get(spellId);
        return position != null && canPlace(spellId, position, size > 125 ? 2 : 1, positions);
    }

    void hideSpell(int spellId)
    {
        hiddenSpellIds.add(spellId);
    }

    void addSpell(int spellId)
    {
        if (!hiddenSpellIds.remove(spellId))
        {
            return;
        }
        spellIds.remove(Integer.valueOf(spellId));
        spellIds.add(spellId);
    }

    void hideAllSpells(List<Integer> availableSpellIds)
    {
        hiddenSpellIds.addAll(availableSpellIds);
        spellPositions.clear();
    }

    Map<Integer, Integer> getVisiblePositions(List<Integer> availableSpellIds)
    {
        Map<Integer, Integer> positions = new HashMap<>();
        List<Integer> visibleSpells = orderVisibleSpells(availableSpellIds);
        // Keep saved positions whenever they still fit.
        for (int spellId : visibleSpells)
        {
            Integer position = spellPositions.get(spellId);
            if (position != null && canPlace(spellId, position, getCellSpan(spellId), positions))
            {
                positions.put(spellId, position);
            }
        }
        for (int spellId : visibleSpells)
        {
            if (positions.containsKey(spellId))
            {
                continue;
            }
            int position = findFreePosition(spellId, positions);
            if (position >= 0)
            {
                positions.put(spellId, position);
            }
        }
        return positions;
    }

    private int findFreePosition(int spellId, Map<Integer, Integer> positions)
    {
        for (int position = 0; position < GRID_COLUMNS * GRID_ROWS; position++)
        {
            if (canPlace(spellId, position, getCellSpan(spellId), positions))
            {
                return position;
            }
        }
        return -1;
    }

    private boolean canPlace(int spellId, int position, int span, Map<Integer, Integer> positions)
    {
        if (position < 0 || position % GRID_COLUMNS + span > GRID_COLUMNS
            || position / GRID_COLUMNS + span > GRID_ROWS)
        {
            return false;
        }
        int column = position % GRID_COLUMNS;
        int row = position / GRID_COLUMNS;
        for (Map.Entry<Integer, Integer> entry : positions.entrySet())
        {
            if (entry.getKey() == spellId)
            {
                continue;
            }
            int otherColumn = entry.getValue() % GRID_COLUMNS;
            int otherRow = entry.getValue() / GRID_COLUMNS;
            int otherSpan = getCellSpan(entry.getKey());
            if (column < otherColumn + otherSpan && column + span > otherColumn
                && row < otherRow + otherSpan && row + span > otherRow)
            {
                return false;
            }
        }
        return true;
    }

    boolean moveSpell(int spellId, int position, List<Integer> availableSpellIds)
    {
        Map<Integer, Integer> positions = getVisiblePositions(availableSpellIds);
        Integer originalPosition = positions.get(spellId);
        if (originalPosition == null)
        {
            return false;
        }
        Integer targetSpell = getSpellAtCell(position, positions);
        if (targetSpell != null && targetSpell == spellId)
        {
            return true;
        }
        if (targetSpell == null)
        {
            if (!canPlace(spellId, position, getCellSpan(spellId), positions))
            {
                return false;
            }
            spellPositions.putAll(positions);
            spellPositions.put(spellId, position);
            return true;
        }

        int targetPosition = positions.remove(targetSpell);
        positions.remove(spellId);
        if (!canPlace(spellId, targetPosition, getCellSpan(spellId), positions))
        {
            return false;
        }
        positions.put(spellId, targetPosition);
        if (!canPlace(targetSpell, originalPosition, getCellSpan(targetSpell), positions))
        {
            return false;
        }
        positions.put(targetSpell, originalPosition);
        spellPositions.putAll(positions);
        return true;
    }

    private Integer getSpellAtCell(int position, Map<Integer, Integer> positions)
    {
        if (position < 0 || position >= GRID_COLUMNS * GRID_ROWS)
        {
            return null;
        }
        int column = position % GRID_COLUMNS;
        int row = position / GRID_COLUMNS;
        for (Map.Entry<Integer, Integer> entry : positions.entrySet())
        {
            int spellPosition = entry.getValue();
            int spellColumn = spellPosition % GRID_COLUMNS;
            int spellRow = spellPosition / GRID_COLUMNS;
            int span = getCellSpan(entry.getKey());
            if (column >= spellColumn && column < spellColumn + span
                && row >= spellRow && row < spellRow + span)
            {
                return entry.getKey();
            }
        }
        return null;
    }

    Keybind getHotkey()
    {
        return hotkeyCode == 0 ? Keybind.NOT_SET : new Keybind(hotkeyCode, hotkeyModifiers);
    }

    void updateHotkey(Keybind hotkey)
    {
        hotkeyCode = hotkey == null ? 0 : hotkey.getKeyCode();
        hotkeyModifiers = hotkey == null ? 0 : hotkey.getModifiers();
    }

    List<Integer> orderVisibleSpells(List<Integer> availableSpellIds)
    {
        Set<Integer> availableSpells = new HashSet<>(availableSpellIds);
        Set<Integer> includedSpells = new HashSet<>();
        List<Integer> visibleSpells = new ArrayList<>();

        for (int spellId : spellIds)
        {
            if (availableSpells.contains(spellId) && !hiddenSpellIds.contains(spellId)
                && includedSpells.add(spellId))
            {
                visibleSpells.add(spellId);
            }
        }

        // New spells remain visible until the user explicitly hides them.
        for (int spellId : availableSpellIds)
        {
            if (!hiddenSpellIds.contains(spellId) && includedSpells.add(spellId))
            {
                visibleSpells.add(spellId);
            }
        }
        return visibleSpells;
    }

}
