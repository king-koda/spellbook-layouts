package com.spellbooklayouts;

import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpellbookMenuWidgetTest
{
    @Test
    public void recognizesSpellWidgetsAndMagicTabWidgets()
    {
        assertTrue(SpellbookLayoutsPlugin.isSpellbookMenuWidgetId(InterfaceID.MagicSpellbook.WIND_STRIKE));
        assertTrue(SpellbookLayoutsPlugin.isSpellbookMenuWidgetId(InterfaceID.Toplevel.STONE6));
        assertTrue(SpellbookLayoutsPlugin.isSpellbookMenuWidgetId(InterfaceID.ToplevelOsrsStretch.STONE6));
        assertTrue(SpellbookLayoutsPlugin.isSpellbookMenuWidgetId(InterfaceID.ToplevelPreEoc.ICON6));
    }

    @Test
    public void ignoresOtherGameWidgets()
    {
        assertFalse(SpellbookLayoutsPlugin.isSpellbookMenuWidgetId(InterfaceID.Toplevel.STONE5));
        assertFalse(SpellbookLayoutsPlugin.isSpellbookMenuWidgetId(InterfaceID.Bankmain.ITEMS));
    }
}
