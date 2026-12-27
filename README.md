# Spell Bound

Create independent spell orders and visibility settings for each spellbook. Assign
an optional hotkey to each layout to activate it while using that spellbook.

## Using the plugin

1. Enable Spell Bound in RuneLite. Disable the built-in Spellbook plugin
   while using it, since both control the same spell grid.
2. Open the spellbook you want to configure, then open the Spell Bound
   sidebar.
3. Select **New** and name the layout. Drag icons to any empty grid cell in
   **Layout**. Dropping onto another spell swaps them when both fit. Empty cells
   remain empty. Right-click an icon to disable it.
4. Select **Clear all** to start with an empty layout. In **Library**, search
   for spells and click each icon to add it in order. **Add all** restores all
   available spells. Disabled spells remain available in the library.
5. Click a spell and scroll up or down to resize it in the active spellbook
   layout. You can also use **Spell size (%)**. Larger spells need empty space.
6. Select **Apply** to activate the layout. Edits to the active layout appear
   immediately.
7. Select **Set hotkey** and press the desired key combination. Hotkeys activate
   their assigned layout for the current spellbook.

Use **Manage** and **Duplicate** to make variations, such as a combat layout with teleports
hidden. **Default** restores the native layout for the current spellbook.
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
