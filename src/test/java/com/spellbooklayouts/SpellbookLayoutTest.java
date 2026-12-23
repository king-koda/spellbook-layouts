package com.spellbooklayouts;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class SpellbookLayoutTest
{
    @Test
    public void ordersVisibleSpellsAndAppendsNewSpells()
    {
        SpellbookLayout layout = new SpellbookLayout("Combat", Arrays.asList(3, 1, 2));
        layout.hiddenSpellIds.add(1);

        assertEquals(Arrays.asList(3, 2, 4),
            layout.orderVisibleSpells(Arrays.asList(1, 2, 3, 4)));
    }

    @Test
    public void ignoresUnavailableAndDuplicateSpells()
    {
        SpellbookLayout layout = new SpellbookLayout("Utility", Arrays.asList(9, 2, 2));

        assertEquals(Arrays.asList(2, 1), layout.orderVisibleSpells(Arrays.asList(1, 2)));
        assertEquals(Collections.emptyList(), layout.orderVisibleSpells(Collections.emptyList()));
    }

    @Test
    public void copiedLayoutCanBeEditedIndependently()
    {
        SpellbookLayout original = new SpellbookLayout("Original", Arrays.asList(1, 2));
        original.hiddenSpellIds.add(2);
        SpellbookLayout copy = original.copy("Copy");

        copy.spellIds.remove(Integer.valueOf(1));
        copy.hiddenSpellIds.clear();

        assertNotSame(original.spellIds, copy.spellIds);
        assertEquals(Arrays.asList(1, 2), original.spellIds);
        assertTrue(original.hiddenSpellIds.contains(2));
        assertFalse(copy.hiddenSpellIds.contains(2));
    }

    @Test
    public void clearingAndAddingSpellsBuildsTheLayoutInClickOrder()
    {
        SpellbookLayout layout = new SpellbookLayout("Custom", Arrays.asList(1, 2, 3));
        layout.hideAllSpells(Arrays.asList(1, 2, 3));
        assertTrue(layout.orderVisibleSpells(Arrays.asList(1, 2, 3)).isEmpty());

        layout.addSpell(3);
        layout.addSpell(1);
        layout.addSpell(3);

        assertEquals(Arrays.asList(3, 1), layout.orderVisibleSpells(Arrays.asList(1, 2, 3)));
        assertTrue(layout.hiddenSpellIds.contains(2));
    }

    @Test
    public void deletingActiveSelectionCanReturnToDefault()
    {
        BookLayouts book = new BookLayouts();
        book.layouts.add(new SpellbookLayout("First", Collections.emptyList()));

        assertEquals(null, book.getActiveLayout());
        book.activeLayoutIndex = 0;
        assertEquals("First", book.getActiveLayout().name);
    }
}
