# Anvil GUI Feature for Exit and Platform Text Input

## Overview
When players add EXIT or PLATFORM elements to a wayfinding board, they now use Minecraft anvil GUIs instead of chat commands to enter the text information.

## Implementation Details

### Files Modified
- `src/main/java/com/sylvsigns/listeners/WayfindingMapEditorListener.java`

### New Features

#### 1. Anvil GUI System
Added a new `openAnvilGUI()` method that creates a Minecraft anvil interface for text input:
- Uses standard Bukkit inventory system (`Bukkit.createInventory()`)
- Creates a 9-slot inventory with an editable paper item
- Player edits the item display name in the anvil UI
- Instructions are sent to the player: "Edit the item name and press Q to close the inventory when done."

#### 2. Inventory Close Event Handler
Added `onInventoryClose()` event handler that:
- Tracks which anvil GUI the player was interacting with using a `anvilInputType` map
- Retrieves the modified text from the item's display name
- Processes the input based on the input type (EXIT_NUMBER, EXIT_STREET, or PLATFORM_NAME)
- Handles multi-step input for exits:
  - First anvil: Enter exit number (e.g., "14")
  - Validation: Ensures exit number is numeric
  - Second anvil: Enter street name (e.g., "5th Ave")
  - Final: Creates exit element with format: "14 - 5th Ave"

#### 3. Exit and Platform Creation Workflow

**For EXIT elements:**
1. Player selects ADD ITEM from map editor
2. Types selector appears (W/S to cycle types)
3. Player selects EXIT type and presses SPACE
4. First anvil opens with title "§eExit #"
5. Player enters exit number (e.g., "14")
6. Player closes anvil (Q key)
7. Validation checks if input is numeric
8. Second anvil opens with title "§eStreet Name"
9. Player enters street name (e.g., "5th Ave")
10. Player closes anvil
11. Exit element created with text: "14 - 5th Ave"
12. Board saved automatically

**For PLATFORM elements:**
1. Player selects ADD ITEM from map editor
2. Types selector appears (W/S to cycle types)
3. Player selects PLATFORM type and presses SPACE
4. Anvil opens with title "§ePlatform Name"
5. Player enters platform name (e.g., "Platform A")
6. Player closes anvil
7. Platform element created with text: "Platform A"
8. Board saved automatically

### Error Handling
- If exit number input is not numeric, shows error: "§cThat's not a valid number! Try again."
- Automatically re-opens the anvil GUI for retry
- No element is created until all inputs are valid

### State Management
- Uses `anvilInputType` map to track which anvil input is in progress (keyed by player UUID)
- Uses `session.pendingInput` to store multi-step state (e.g., "EXIT_STREET_14" stores the exit number)
- Clears all state after element creation

### Element Creation
- Both EXIT and PLATFORM elements are created with default position (50, 50)
- Exit elements use format: "[Number] - [Street Name]"
- Platform elements use just the entered name
- Elements are added to the board and saved to disk
- Map editor cache is invalidated to show new elements

## User Experience Benefits

1. **Familiar Interface**: Anvils are a standard Minecraft UI that players know
2. **No Chat Spam**: Doesn't clutter the chat with command instructions
3. **Clear Labeling**: Window titles show what information is needed
4. **Multi-Step Support**: Handles multi-part data entry cleanly (exit + street)
5. **Error Recovery**: Invalid inputs are caught and can be retried
6. **Instant Feedback**: Success messages show the created element's text

## Technical Details

### Key Methods
- `openAnvilGUI(Player, String itemName, String inputType)`: Creates and opens an anvil GUI
- `onInventoryClose(InventoryCloseEvent)`: Handles inventory close events and processes input
- `confirmAddItem(Player)`: Routes to either anvil GUI or other input methods based on element type

### Integration Points
- Called from `confirmAddItem()` when EXIT or PLATFORM type is selected
- Integrates with existing `WayfindingElement` creation system
- Uses existing `WayfindingManager.saveBoard()` for persistence
- Uses existing `WayfindingMapEditor.invalidateCache()` for rendering updates

### Backward Compatibility
- Chat-based input is still available as a fallback through the existing switch statement
- Existing code paths are preserved
- No breaking changes to existing APIs

## Testing Checklist
- [ ] Exit element creation flow works with anvil GUI
- [ ] Exit number validation works (rejects non-numeric input)
- [ ] Street name input works for exits
- [ ] Platform element creation works with anvil GUI
- [ ] Elements appear correctly on map editor after creation
- [ ] Board saves correctly with new elements
- [ ] Error messages display properly for invalid input
- [ ] Player can retry after invalid input
- [ ] Multiple elements can be created sequentially
