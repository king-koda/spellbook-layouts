package com.spellbooklayouts;

import java.util.ArrayList;
import java.util.List;

final class BookLayouts
{
    List<SpellbookLayout> layouts = new ArrayList<>();
    int activeLayoutIndex = -1;

    SpellbookLayout getActiveLayout()
    {
        if (activeLayoutIndex < 0 || activeLayoutIndex >= layouts.size())
        {
            return null;
        }
        return layouts.get(activeLayoutIndex);
    }
}
