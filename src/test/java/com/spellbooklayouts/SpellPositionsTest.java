package com.spellbooklayouts;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpellPositionsTest
{
    private final List<Integer> spells = Arrays.asList(1, 2, 3);

    @Test
    public void movingToAnEmptyCellPreservesTheGap()
    {
        SpellbookLayout layout = new SpellbookLayout("Custom", spells);

        assertTrue(layout.moveSpell(2, 30, spells));
        Map<Integer, Integer> positions = layout.getVisiblePositions(spells);

        assertEquals(Integer.valueOf(0), positions.get(1));
        assertEquals(Integer.valueOf(30), positions.get(2));
        assertEquals(Integer.valueOf(2), positions.get(3));
    }

    @Test
    public void hidingASpellKeepsOtherSpellsInPlace()
    {
        SpellbookLayout layout = new SpellbookLayout("Custom", spells);
        assertTrue(layout.moveSpell(3, 30, spells));
        layout.hideSpell(1);

        Map<Integer, Integer> positions = layout.getVisiblePositions(spells);
        assertFalse(positions.containsKey(1));
        assertEquals(Integer.valueOf(1), positions.get(2));
        assertEquals(Integer.valueOf(30), positions.get(3));
    }

    @Test
    public void droppingOnAnotherSpellSwapsTheirPositions()
    {
        SpellbookLayout layout = new SpellbookLayout("Custom", spells);

        assertTrue(layout.moveSpell(1, 2, spells));
        Map<Integer, Integer> positions = layout.getVisiblePositions(spells);
        assertEquals(Integer.valueOf(2), positions.get(1));
        assertEquals(Integer.valueOf(0), positions.get(3));
        assertEquals(Integer.valueOf(1), positions.get(2));
    }

    @Test
    public void rejectsPositionsOutsideTheGrid()
    {
        SpellbookLayout layout = new SpellbookLayout("Custom", spells);

        assertFalse(layout.moveSpell(1, -1, spells));
        assertFalse(layout.moveSpell(1, SpellbookLayout.GRID_COLUMNS * SpellbookLayout.GRID_ROWS, spells));
        assertEquals(Integer.valueOf(0), layout.getVisiblePositions(spells).get(1));
    }

    @Test
    public void largerPreviewsReserveSpaceForSwapsAndMoves()
    {
        SpellbookLayout layout = new SpellbookLayout("Custom", spells);
        assertFalse(layout.canResizeSpell(1, 150, spells));
        assertTrue(layout.moveSpell(1, 21, spells));
        assertTrue(layout.canResizeSpell(1, 150, spells));
        layout.updateSpellSize(1, 150);

        assertFalse(layout.moveSpell(1, 1, spells));
        assertEquals(Integer.valueOf(21), layout.getVisiblePositions(spells).get(1));
        assertTrue(layout.moveSpell(1, 35, spells));
    }

    @Test
    public void copiesHaveIndependentPositions()
    {
        SpellbookLayout original = new SpellbookLayout("Original", spells);
        assertTrue(original.moveSpell(1, 21, spells));
        SpellbookLayout copy = original.copy("Copy");
        assertTrue(copy.moveSpell(1, 35, spells));

        assertEquals(Integer.valueOf(21), original.getVisiblePositions(spells).get(1));
        assertEquals(Integer.valueOf(35), copy.getVisiblePositions(spells).get(1));
    }
}
