package com.spellbooklayouts;

import java.awt.Dimension;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

final class SpellGridLayout
{
    private SpellGridLayout()
    {
    }

    // Returns no positions when the complete grid cannot fit.
    static List<Point> arrange(List<Dimension> spellSizes, int availableWidth, int availableHeight, int gap)
    {
        List<Point> positions = new ArrayList<>();
        int x = 0;
        int y = 0;
        int rowHeight = 0;

        for (Dimension size : spellSizes)
        {
            if (size.width > availableWidth || size.height > availableHeight)
            {
                return new ArrayList<>();
            }
            if (x > 0 && x + size.width > availableWidth)
            {
                x = 0;
                y += rowHeight + gap;
                rowHeight = 0;
            }
            if (y + size.height > availableHeight)
            {
                return new ArrayList<>();
            }
            positions.add(new Point(x, y));
            x += size.width + gap;
            rowHeight = Math.max(rowHeight, size.height);
        }
        return positions;
    }

    static Dimension scaleSize(int width, int height, int percentage)
    {
        return new Dimension(Math.max(1, Math.round(width * percentage / 100f)),
            Math.max(1, Math.round(height * percentage / 100f)));
    }
}
