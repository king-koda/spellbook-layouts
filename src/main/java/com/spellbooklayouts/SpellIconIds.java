package com.spellbooklayouts;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.SpriteID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

final class SpellIconIds
{
    private static final Map<String, String> SPELL_NAMES = Map.ofEntries(
        Map.entry("TELEPORT_HOME_STANDARD", "LUMBRIDGE_HOME_TELEPORT"),
        Map.entry("TELEPORT_HOME_ZAROS", "LUMBRIDGE_HOME_TELEPORT"),
        Map.entry("TELEPORT_HOME_LUNAR", "LUMBRIDGE_HOME_TELEPORT"),
        Map.entry("TELEPORT_HOME_ARCEUUS", "LUMBRIDGE_HOME_TELEPORT"),
        Map.entry("XBOWS_ENCHANT", "ENCHANT_CROSSBOW_BOLT"),
        Map.entry("ENCHANT_JEWELLERY", "LVL_1_ENCHANT"),
        Map.entry("ENCHANT_1", "LVL_1_ENCHANT"),
        Map.entry("ENCHANT_2", "LVL_2_ENCHANT"),
        Map.entry("ENCHANT_3", "LVL_3_ENCHANT"),
        Map.entry("ENCHANT_4", "LVL_4_ENCHANT"),
        Map.entry("ENCHANT_5", "LVL_5_ENCHANT"),
        Map.entry("ENCHANT_6", "LVL_6_ENCHANT"),
        Map.entry("ENCHANT_7", "LVL_7_ENCHANT"),
        Map.entry("BONES_BANANAS", "BONES_TO_BANANAS"),
        Map.entry("BONES_PEACHES", "BONES_TO_PEACHES"),
        Map.entry("LOW_ALCHEMY", "LOW_LEVEL_ALCHEMY"),
        Map.entry("HIGH_ALCHEMY", "HIGH_LEVEL_ALCHEMY"),
        Map.entry("TELEGRAB", "TELEKINETIC_GRAB"),
        Map.entry("SUPERHEAT", "SUPERHEAT_ITEM"),
        Map.entry("TELEPORT_TO_YOUR_HOUSE", "TELEPORT_TO_HOUSE"),
        Map.entry("KOUREND_TELEPORT", "TELEPORT_TO_KOUREND"),
        Map.entry("FORTIS_TELEPORT", "CIVITAS_ILLA_FORTIS_TELEPORT"),
        Map.entry("APE_TELEPORT", "TELEPORT_TO_APE_ATOLL"),
        Map.entry("BOUNTY_TARGET", "TELEPORT_TO_BOUNTY_TARGET"),
        Map.entry("TELEPORT_BLOCK", "TELE_BLOCK"),
        Map.entry("SUPERGLASS", "SUPERGLASS_MAKE"),
        Map.entry("STRING_JEWEL", "STRING_JEWELLERY"),
        Map.entry("REST_POT_SHARE", "STAT_RESTORE_POT_SHARE"),
        Map.entry("STREN_POT_SHARE", "BOOST_POTION_SHARE"),
        Map.entry("ENERGY_TRANS", "ENERGY_TRANSFER"),
        Map.entry("REANIMATION_BASIC", "BASIC_REANIMATION"),
        Map.entry("REANIMATION_ADEPT", "ADEPT_REANIMATION"),
        Map.entry("REANIMATION_EXPERT", "EXPERT_REANIMATION"),
        Map.entry("REANIMATION_MASTER", "MASTER_REANIMATION"),
        Map.entry("MONSTER_INSPECT", "MONSTER_EXAMINE")
    );

    private static final Map<Integer, Integer> ICONS_BY_WIDGET = createIconIds();

    private SpellIconIds()
    {
    }

    static int getIconId(int widgetId)
    {
        return ICONS_BY_WIDGET.getOrDefault(widgetId, -1);
    }

    static int getWidgetSpriteId(Widget spellWidget)
    {
        if (spellWidget == null)
        {
            return -1;
        }

        int spriteId = spellWidget.getSpriteId();
        if (spriteId > 0)
        {
            return spriteId;
        }

        int staticSpriteId = findChildSpriteId(spellWidget.getStaticChildren());
        if (staticSpriteId > 0)
        {
            return staticSpriteId;
        }
        return findChildSpriteId(spellWidget.getDynamicChildren());
    }

    private static int findChildSpriteId(Widget[] childWidgets)
    {
        if (childWidgets == null)
        {
            return -1;
        }
        for (Widget childWidget : childWidgets)
        {
            int spriteId = getWidgetSpriteId(childWidget);
            if (spriteId > 0)
            {
                return spriteId;
            }
        }
        return -1;
    }

    private static Map<Integer, Integer> createIconIds()
    {
        Map<String, Integer> sprites = new HashMap<>();
        for (Field field : SpriteID.class.getFields())
        {
            if (field.getName().startsWith("SPELL_") && !field.getName().endsWith("_DISABLED"))
            {
                sprites.put(field.getName().substring("SPELL_".length()), readConstant(field));
            }
        }

        Map<Integer, Integer> icons = new HashMap<>();
        for (Field field : InterfaceID.MagicSpellbook.class.getFields())
        {
            String name = field.getName();
            String spriteName = SPELL_NAMES.getOrDefault(name, name);
            Integer sprite = sprites.get(spriteName);
            if (sprite == null && name.startsWith("TELEPORT_"))
            {
                sprite = sprites.get(name.substring("TELEPORT_".length()) + "_TELEPORT");
            }
            if (sprite == null && name.startsWith("TELE_"))
            {
                sprite = sprites.get(name.substring("TELE_".length()) + "_TELEPORT");
            }
            if (sprite != null)
            {
                icons.put(readConstant(field), sprite);
            }
        }
        return icons;
    }

    private static int readConstant(Field field)
    {
        try
        {
            return field.getInt(null);
        }
        catch (IllegalAccessException exception)
        {
            throw new IllegalStateException("Cannot read RuneLite constant " + field.getName(), exception);
        }
    }
}
