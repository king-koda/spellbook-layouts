package com.spellbooklayouts;

import java.lang.reflect.Proxy;
import net.runelite.api.SpriteID;
import net.runelite.api.widgets.Widget;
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
    public void findsSpriteNestedInsideSpellWidgetChildren()
    {
        Widget spriteWidget = createWidget(SpriteID.SPELL_WIND_STRIKE, null, null);
        Widget nestedWidget = createWidget(-1, new Widget[] {spriteWidget}, null);
        Widget spellWidget = createWidget(-1, new Widget[] {nestedWidget}, null);

        assertEquals(SpriteID.SPELL_WIND_STRIKE, SpellIconIds.getWidgetSpriteId(spellWidget));
    }

    private Widget createWidget(int spriteId, Widget[] staticChildren, Widget[] dynamicChildren)
    {
        return (Widget) Proxy.newProxyInstance(Widget.class.getClassLoader(), new Class<?>[] {Widget.class},
            (proxy, method, arguments) ->
            {
                switch (method.getName())
                {
                    case "getSpriteId":
                        return spriteId;
                    case "getStaticChildren":
                        return staticChildren;
                    case "getDynamicChildren":
                        return dynamicChildren;
                    default:
                        return null;
                }
            });
    }

    @Test
    public void resolvesSpellWidgetsWithDifferentSpriteNames()
    {
        assertEquals(SpriteID.SPELL_HIGH_LEVEL_ALCHEMY, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.HIGH_ALCHEMY));
        assertEquals(SpriteID.SPELL_TELEKINETIC_GRAB, SpellIconIds.getIconId(InterfaceID.MagicSpellbook.TELEGRAB));
    }
}
