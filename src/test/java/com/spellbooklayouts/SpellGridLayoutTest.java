package com.spellbooklayouts;

import java.awt.Dimension;
import java.awt.Point;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SpellGridLayoutTest
{
    @Test
    public void scalesSpellDimensions()
    {
        assertEquals(new Dimension(36, 18), SpellGridLayout.scaleSize(24, 12, 150));
        assertEquals(new Dimension(18, 18), SpellGridLayout.scaleSize(24, 24, 75));
    }

    @Test
    public void wrapsAfterTheTallestSpellInTheRow()
    {
        assertEquals(Arrays.asList(new Point(0, 0), new Point(33, 0), new Point(0, 33)),
            SpellGridLayout.arrange(Arrays.asList(new Dimension(30, 30),
                new Dimension(20, 20), new Dimension(20, 20)), 55, 60, 3));
    }

    @Test
    public void returnsNoPositionsWhenTheCompleteGridCannotFit()
    {
        assertTrue(SpellGridLayout.arrange(Arrays.asList(new Dimension(30, 30),
            new Dimension(30, 30)), 40, 50, 3).isEmpty());
        assertTrue(SpellGridLayout.arrange(Collections.singletonList(new Dimension(50, 20)),
            40, 50, 3).isEmpty());
    }
}
