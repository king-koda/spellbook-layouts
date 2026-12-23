package com.spellbooklayouts;

import net.runelite.api.SpriteID;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SpellIconIdsTest
{
    @Test
    public void resolvesSpellIconsWithoutAnOpenWidget()
    {
        assertEquals(SpriteID.SPELL_WIND_STRIKE, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.WIND_STRIKE));
        assertEquals(SpriteID.SPELL_ICE_BARRAGE, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.ICE_BARRAGE));
        assertEquals(SpriteID.SPELL_VENGEANCE, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.VENGEANCE));
        assertEquals(SpriteID.SPELL_DEATH_CHARGE, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.DEATH_CHARGE));
    }

    @Test
    public void resolvesSpellWidgetsWithDifferentSpriteNames()
    {
        assertEquals(SpriteID.SPELL_HIGH_LEVEL_ALCHEMY, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.HIGH_ALCHEMY));
        assertEquals(SpriteID.SPELL_TELEKINETIC_GRAB, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.TELEGRAB));
    }
}
