# Spellbook Layouts

Create independent spell orders and visibility settings for each spellbook. Assign
an optional hotkey to each layout to activate it while using that spellbook.
Shrink teleports, enlarge frequently used utility spells like Telekinetic Grab
and High Level Alchemy, and group related spells together. Arrange the spellbook
to match your habits and make the spells you want easier to click, helping reduce
misclicks.

## Using the plugin

1. Enable Spellbook Layouts in RuneLite. Disable the built-in Spellbook plugin
   while using it, since both control the same spell grid.
2. Open the spellbook you want to configure, then open the Spellbook Layouts
   sidebar.
3. Select **New** and name the layout. Use **Current** to choose a layout,
   **Apply** to activate it, or **Manage** to rename, duplicate, or delete
   layouts.
4. In **Spellbook**, use **Layout** to edit the visible grid. Right-click and
   drag spells to move or swap them; right-click without dragging to hide one.
   Select **Clear all** below the grid to empty the layout, then open the
   **Library** tab to add spells one at a time. **Add all** restores every
   available spell.
5. In **Layout**, click a spell and scroll up or down to resize it in the active
   spellbook layout. The **Spell size (%)** control is at the top of this view,
   just below the Layout and Library tabs. Larger spells need empty space.
6. Select the **Hotkey** button and press the desired key combination. Press
   **Escape** while capturing to clear it. Hotkeys activate their assigned
   layout for the current spellbook.
7. To switch layouts or return to the native spell order from the game
   interface, right-click the Magic tab or a spell and choose **Spellbook
   layouts**, then select a layout or **Default**.

Edits to the active layout appear immediately. Use **Manage** to make
variations, such as a combat layout with teleports hidden.
Layouts and hotkeys are saved in the RuneLite configuration profile.

Live spell resizing is included for review despite Jagex guidance prohibiting
spellbook resizing. It may be rejected and can put accounts at risk.

Layouts use a seven-column, ten-row grid. Dragging and hiding spells preserves
other spell positions. Spell sizes over 125% reserve a two-by-two area in the layout. The editor rejects moves and size changes that collide or leave the grid.

The game uses RuneLite's spellbook sorting callback and widget positioning.
If the grid cannot fit the current game interface, the plugin shows a warning
and falls back to the native arrangement. Newly added spells use the first
available space.

## Development

Run the unit tests from the repository root with
`./gradlew :test`. Launch the development client with
`./gradlew :run`.

In the client, verify creating and switching layouts, changing visibility,
switching spellbooks, and restoring the default. Also verify switching RuneLite
configuration profiles and disabling the plugin while a layout is active.
Check that dragging swaps spells, empty cells stay empty, and native spell
sizes remain unchanged.
