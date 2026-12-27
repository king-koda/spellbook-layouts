package com.spellbooklayouts;

import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SpellGridEditorTest
{
    @Test
    public void rightClickTogglesTheSpellUnderThePointer() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            List<Integer> toggled = new ArrayList<>();
            SpellGridEditor editor = createEditor((source, target) -> {}, toggled::add, spell -> {});
            press(editor, 12, 12, MouseEvent.BUTTON3);
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_RELEASED, 0,
                0, 12, 12, 1, false, MouseEvent.BUTTON3));

            assertEquals(Collections.singletonList(1), toggled);
        });
    }

    @Test
    public void draggingMovesBetweenSpellTiles() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            List<String> moves = new ArrayList<>();
            SpellGridEditor editor = createEditor((source, target) -> moves.add(source + " to " + target),
                spell -> {}, spell -> {});
            press(editor, 12, 12, MouseEvent.BUTTON1);
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_DRAGGED, 0,
                MouseEvent.BUTTON1_DOWN_MASK, 50, 12, 0, false, MouseEvent.NOBUTTON));
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_RELEASED, 0,
                0, 50, 12, 1, false, MouseEvent.BUTTON1));

            assertEquals(Collections.singletonList("1 to 2"), moves);
        });
    }

    @Test
    public void rightClickDraggingMovesBetweenSpellTiles() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            List<String> moves = new ArrayList<>();
            SpellGridEditor editor = createEditor((source, target) -> moves.add(source + " to " + target),
                spell -> {}, spell -> {});
            press(editor, 12, 12, MouseEvent.BUTTON3);
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_DRAGGED, 0,
                MouseEvent.BUTTON3_DOWN_MASK, 50, 12, 0, false, MouseEvent.NOBUTTON));
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_RELEASED, 0,
                0, 50, 12, 1, false, MouseEvent.BUTTON3));

            assertEquals(Collections.singletonList("1 to 2"), moves);
        });
    }

    @Test
    public void clickingASpellAddsItFromTheLibrary() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            List<Integer> added = new ArrayList<>();
            SpellGridEditor editor = createEditor((source, target) -> {}, spell -> {}, added::add);
            press(editor, 50, 12, MouseEvent.BUTTON1);
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_RELEASED, 0,
                0, 50, 12, 1, false, MouseEvent.BUTTON1));

            assertEquals(Collections.singletonList(2), added);
        });
    }

    @Test
    public void draggingCanDropIntoAnEmptyCell() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            List<String> moves = new ArrayList<>();
            SpellGridEditor editor = createEditor((spell, cell) -> moves.add(spell + " to " + cell),
                spell -> {}, spell -> {});
            editor.setSize(200, 300);
            editor.showPositionedSpells(Arrays.asList(1, 2), Collections.emptyMap(), Collections.emptyMap(),
                java.util.Map.of(1, 0, 2, 1));
            press(editor, 12, 12, MouseEvent.BUTTON1);
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_DRAGGED, 0,
                MouseEvent.BUTTON1_DOWN_MASK, 65, 118, 0, false, MouseEvent.NOBUTTON));
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_RELEASED, 0,
                0, 65, 118, 1, false, MouseEvent.BUTTON1));

            assertEquals(Collections.singletonList("1 to 30"), moves);
        });
    }

    @Test
    public void scrollingChangesTheSelectedSpellPreview() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            List<Integer> changes = new ArrayList<>();
            SpellGridEditor editor = createEditor((source, target) -> {}, spell -> {}, spell -> {});
            editor.showPositionedSpells(Arrays.asList(1, 2), Collections.emptyMap(), Collections.emptyMap(),
                java.util.Map.of(1, 0, 2, 1));
            editor.setResizeHandler((spell, direction) -> changes.add(spell * direction));
            press(editor, 12, 12, MouseEvent.BUTTON1);
            editor.dispatchEvent(new java.awt.event.MouseWheelEvent(editor, MouseEvent.MOUSE_WHEEL, 0,
                0, 12, 12, 0, false, java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -1));

            assertEquals(Collections.singletonList(1), changes);
        });
    }

    private SpellGridEditor createEditor(java.util.function.BiConsumer<Integer, Integer> onMove,
        java.util.function.IntConsumer onToggle, java.util.function.IntConsumer onClick)
    {
        SpellGridEditor editor = new SpellGridEditor(onMove, onToggle, onClick, () -> {});
        editor.setSize(200, 100);
        java.awt.image.BufferedImage icon = new java.awt.image.BufferedImage(24, 24,
            java.awt.image.BufferedImage.TYPE_INT_ARGB);
        editor.setSpellIcon(1, icon);
        editor.setSpellIcon(2, icon);
        editor.showSpells(Arrays.asList(1, 2), Collections.emptyMap(), Collections.emptySet());
        return editor;
    }

    private void press(SpellGridEditor editor, int x, int y, int button)
    {
        editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_PRESSED, 0,
            0, x, y, 1, false, button));
    }
}
