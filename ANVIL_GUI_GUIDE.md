# Anvil GUI Input Guide

## Quick Start

### Creating an Exit Element
1. Open map editor with the placed wayfinding board
2. Press SPACE to toggle the "Add Item" menu
3. Use W/S to cycle to the **EXIT** type
4. Press SPACE to confirm
5. An anvil GUI opens asking for the exit number
6. Type the number (e.g., `14`) and press Q to close
7. Another anvil GUI opens asking for the street name
8. Type the street name (e.g., `5th Avenue`) and press Q
9. The exit element appears on the board with text: "14 - 5th Avenue"

### Creating a Platform Element
1. Open map editor with the placed wayfinding board
2. Press SPACE to toggle the "Add Item" menu
3. Use W/S to cycle to the **PLATFORM** type
4. Press SPACE to confirm
5. An anvil GUI opens asking for the platform name
6. Type the platform name (e.g., `Platform A`) and press Q to close
7. The platform element appears on the board with the entered name

## Important Notes

- **Exit Numbers**: Must be numeric. If you enter non-numeric text, an error message will appear and you can try again.
- **Street Names**: Can contain any text (letters, numbers, spaces, etc.)
- **Platform Names**: Can contain any text
- **Close with Q**: Always press Q to close the inventory when done editing the text
- **Edit Carefully**: Double-check your text before closing as it will be created immediately

## Troubleshooting

| Issue | Solution |
|-------|----------|
| Anvil won't open | Make sure you're in the map editor and have selected the correct element type |
| Number validation error | The exit number must be numeric. Use only numbers like 14, 5, 101, etc. |
| Text not saved | Make sure you close the inventory (Q key) after editing |
| Wrong text entered | Select the element and use the property editor to modify the data, or delete and recreate |

## Related Commands

- `/sylvboard wayfind select` - Select a wayfinding board to edit
- `/sylvboard wayfind create <name> <width> <height>` - Create a new wayfinding board
- SPACE - Toggle Add Item menu or confirm selections
- W/S - Cycle through element types or navigate properties
- Q - Close anvil GUI inventory
