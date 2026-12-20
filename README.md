# SylvSigns - PaperMC Plugin

A PaperMC plugin that creates beautiful multi-block styled signs with custom fonts, logos, and color themes. Features interactive map-based wayfinding boards with visual editing capabilities, and scrolling ad boards that cycle through your own images.

## Features

- **Multi-block Signs**: Station signs render at 384x128 pixels across **3 maps wide and 1 map tall**
- **Two Style Themes**:
  - **SNR Style**: Blue background (#0066FF)
  - **Metro Style**: Black background (#000000)
- **Typography**: 
  - Bold Bahnschrift font (with fallback to Sans Serif)
  - White text color
- **Logo Support**: Custom logo in the top-right corner with white circle background
- **Map Items**: Receive map items from created signs that can be placed on blocks
- **Invisible Item Frames**: Right-click a block with a map to place it in an invisible frame
- **Wayfinding Boards**: Create interactive wayfinding maps with arrows, line logos, and exit information
- **Map-based Editor**: Visual editing of wayfinding boards directly on a map canvas with WASD controls
- **Anvil GUI Input**: Intuitive anvil interface for entering exit numbers, street names, and platform information
- **Property Editor**: Inline position (X/Y), depth (Z), and scale controls directly on the map editor
- **Dynamic Grid System**: Interactive grid overlay for precise element placement
- **Ad Boards**: Multi-map image boards (256 maps by default, configurable) that scroll through images from an `ads/` folder
- **Ad Board Editor**: BKCommonLib-powered held-map editor driven by W/S/A/D, Space and Shift to add images, set per-slide timing, reorder slides and toggle glow
- **Configuration**: Fully customizable via `config.yml`

## Requirements

- PaperMC 1.20.4 or higher
- Java 21+
- Gradle 8.10+ (for building)
- [BKCommonLib](https://www.spigotmc.org/resources/bkcommonlib.39590/) compatible with your server (required for the ad board editor; optional for other features)
- [PacketEvents](https://github.com/retrooper/packetevents/releases) 2.15.1 or later (optional; sends ad board updates directly as map packets)

## Building

```bash
gradle build
```

The compiled plugin will be output to `build/libs/SylvSigns.jar`.

## Installation

1. Download or build the plugin JAR
2. Place it in your PaperMC server's `plugins/` directory, along with BKCommonLib if you want to use the ad board editor and PacketEvents for direct map updates
3. Create the logo folder structure:
   ```
   plugins/SylvSigns/logos/logo.png
   ```
4. Place your custom logo image at `plugins/SylvSigns/logos/logo.png`
5. Restart your server
6. (Optional) Drop images for ad boards into `plugins/SylvSigns/ads/` (created on first start)

## Usage

### Create a Sign

```
/sylvboard create <name> <text> <snr|metro>
```

**Parameters**:
- `<name>`: Name of your sign
- `<text>`: The text to display on the sign
- `<snr|metro>`: Style choice
  - `snr` = Blue background (SNR style)
  - `metro` = Black background (Metro style)

**Examples**:
```
/sylvboard create shop "Welcome to the Shop" snr
/sylvboard create station "Central Station" metro
/sylvboard create cafe "Coffee Corner" snr
```

After creating a sign, you'll receive a **map item** in your inventory.

Creating a station sign does not place or replace any blocks at your position. Its single placement
map represents all three tiles. Right-click the **leftmost supporting block face** to place the full
sign extending right across three invisible item frames. All three tiles need solid backing and
clear space in front; failed placement keeps the map item. Text is scaled to fit beside the logo
without clipping, and each tile fills its 128x128 map. The logo has a rounded-square white border.

Station signs are saved immediately in `plugins/SylvSigns/station-signs/`, including their name,
text, style, three map IDs and a PNG snapshot of the artwork. Startup restores the renderers on
those same map IDs, so placed frames and inventory maps keep their appearance through restarts,
even if `logos/logo.png` changes or is removed. Keep this folder and your world's map/entity data
when backing up the server. Signs created before station-sign persistence was added need to be
recreated once because older versions did not save their definitions.

### Get a Map

```
/sylvboard get <name>
```

**Parameters**:
- `<name>`: Name of a previously created sign

**Examples**:
```
/sylvboard get shop
/sylvboard get station
```

This command gives you the map item for a previously created sign, allowing you to place it elsewhere.

Station sign names are matched case-insensitively. `/sylvboard get` returns the complete three-tile
placement map using saved map IDs, including after a restart. It does not create new maps.
Creating a sign with an existing name is rejected; use `get` to obtain another placement item.

### Place a Map

Once you have a map item:

1. Hold the map item in your hand
2. **Right-click** on any block to place the map
3. The map will be placed in an **invisible item frame** on that block's surface
4. The map item will be removed from your inventory

**How it works**:
- The item frame is completely invisible
- Only the map content is visible
- The map can be placed on any block face (top, bottom, north, south, east, west)
- Multiple maps can be placed next to each other for a gallery effect

### Create a Wayfinding Board

```
/sylvboard wayfind create <name> <width> <height>
```

**Parameters**:
- `<name>`: Name of the wayfinding board
- `<width>`: Width of the board in blocks (10-500)
- `<height>`: Height of the board in blocks (10-500)

**Examples**:
```
/sylvboard wayfind create station_map 200 200
/sylvboard wayfind create mall_directory 300 250
```

This creates a new wayfinding board and gives you a map item to place on a block.
The board dimensions are measured in Minecraft blocks, with each grid square on the map editor representing one block unit.

### Edit a Wayfinding Board

```
/sylvboard wayfind select <name>
```

**Parameters**:
- `<name>`: Name of the wayfinding board to edit

This opens the visual map editor and gives you the editor map.

**Editor Interface**:
- **Blank white canvas** with grid overlay for precise element placement
- **"Add Item" button** in the bottom-right corner to create new elements
- **Type selector** menu with arrow/slider for browsing element types
- **Logo selector** menu for choosing from available line logos

**Editor Controls**:
- **Hold the map** and **right-click it** to see help
- **Shift + right-click** the map to see board information

**Adding Elements**:
1. Right-click the **"Add Item"** button on the map (or press SPACE in editor)
2. The **type selector** menu appears
3. Use **W/S keys** to browse element types:
   - **Arrow** - Directional indicators
   - **Line** - Transit line logos
   - **Exit** - Exit information
   - **Platform** - Platform names
4. Press **SPACE** to confirm the selected type
5. Follow the type-specific input workflow (see below)

**Arrow Direction Selection** (for Arrow elements):
1. After selecting "Arrow" type, a **direction selector** appears with 8 directions
2. Use **W/S keys** to browse:
   - **Up** - Points upward
   - **Up-Right** - Points diagonally up and right
   - **Right** - Points rightward
   - **Down-Right** - Points diagonally down and right
   - **Down** - Points downward
   - **Down-Left** - Points diagonally down and left
   - **Left** - Points leftward
   - **Up-Left** - Points diagonally up and left
3. Press **SPACE** to confirm and add the arrow
4. Arrows render as solid black triangles pointing in the selected direction

**Logo Selection** (for Line elements):
1. After selecting "Line" type, a **logo selector** appears
2. Use **W/S keys** to browse available logos
3. The selector displays available `.png` files from `plugins/SylvSigns/logos/`
4. Press **SPACE** to confirm and add the selected logo to the board

**Exit Information** (for Exit elements):
1. After selecting "Exit" type, an **anvil GUI** opens for entering the exit number
2. Edit the item name to enter the **exit number** (must be numeric, e.g., "14")
3. Press **Q** to close the inventory
4. If the number is invalid, an error message appears and you can retry
5. After valid number entry, another **anvil GUI** opens for the **street name**
6. Edit the item name to enter the **street name** (e.g., "5th Avenue")
7. Press **Q** to close the inventory
8. The exit element is created with format: "14 - 5th Avenue"

**Platform Information** (for Platform elements):
1. After selecting "Platform" type, an **anvil GUI** opens for entering the platform name
2. Edit the item name to enter the **platform name** (e.g., "Platform A")
3. Press **Q** to close the inventory
4. The platform element is created with the entered name

**Element Positioning**:
- After adding an element, **select it** by clicking on it on the map
- The **property controls** display on the bottom-left of the editor showing:
  - **X Position** (0.01 increments)
  - **Y Position** (0.01 increments)
  - **Z Depth** (1 unit increments)
  - **Scale** (0.01 increments)
- Use **W/S keys** to adjust the selected property value
- Use **A/D keys** to cycle through properties (X → Y → Z → Scale → X)
- Press **SPACE** to confirm the property change and save
- Press **SHIFT** to cancel without saving

**Editor Controls**:
- **SPACE** - Toggle "Add Item" menu or confirm selections
- **W/S** - Adjust property values or cycle through options
- **A/D** - Cycle between properties (position, depth, scale)
- **SHIFT** - Close menus or cancel edits
- **Q** (in anvil GUI) - Close inventory and confirm input

**Visual Styling**:
- **Arrows**: Solid black triangles, scalable (0.5x - 2.0x)
- **Line Logos**: PNG-based design from logos folder, scalable
- **Exits**: Dark blue background with white "E", scalable
- **Platforms**: Light blue background with platform name, scalable
- **Selected element**: Yellow outline highlight

**Zoom and Navigation**:
- Use `/wayfind zoom <level>` to set zoom (1-4x)
- Higher zoom shows more detail for precise positioning
- Coordinates display current map view

**Map Editor Features**:
- Grid overlay for precise placement
- Visual representation of board boundaries
- Color-coded elements with display names
- Selected element highlighting in yellow
- Dynamic zoom levels for detailed editing
- Real-time coordinate display
- Element positioning with X, Y, Z, and scale controls

### Anvil GUI System

The anvil GUI system provides an intuitive Minecraft-based interface for entering text information for Exit and Platform elements.

**Exit Elements with Anvil GUI**:
1. Select "Exit" type from the element menu (W/S to browse, SPACE to confirm)
2. First anvil GUI opens titled **"Exit #"** for entering the exit number
   - Edit the paper item's display name to enter your number (e.g., "14")
   - Number must be numeric (0-9 only)
   - Close the inventory with **Q** key after entering
3. After valid number, second anvil GUI opens titled **"Street Name"** for the street
   - Edit the paper item's display name to enter the street name (e.g., "5th Avenue")
   - Any text is allowed (letters, numbers, spaces, symbols)
   - Close the inventory with **Q** key after entering
4. Element is created with format: **"[Number] - [Street]"** (e.g., "14 - 5th Avenue")
5. Element automatically appears on the board at default position (50, 50)
6. Use property editor to adjust position, depth, and scale

**Platform Elements with Anvil GUI**:
1. Select "Platform" type from the element menu (W/S to browse, SPACE to confirm)
2. Anvil GUI opens titled **"Platform Name"** for entering the platform name
   - Edit the paper item's display name to enter your platform name (e.g., "Platform A")
   - Any text is allowed
   - Close the inventory with **Q** key after entering
3. Element is created with the entered name
4. Element automatically appears on the board at default position (50, 50)
5. Use property editor to adjust position, depth, and scale

**Error Handling**:
- If exit number is not numeric, an error message appears: "§cThat's not a valid number! Try again."
- Anvil GUI automatically re-opens for retry
- No element is created until valid input is provided
- Success messages confirm element creation

**Advantages Over Chat Input**:
- ✓ Uses familiar Minecraft anvil interface
- ✓ No chat spam or clutter
- ✓ Clear window titles indicating what to enter
- ✓ Instant feedback with success messages
- ✓ Easy error recovery with retry capability

### List Wayfinding Boards

```
/sylvboard wayfind list
```

Shows all created wayfinding boards with their dimensions and element counts.

### Create an Ad Board

```
/sylvboard adboard create <id> <width> <height>
```

**Parameters**:
- `<id>`: Board identifier (letters, numbers, `_` and `-`, max 32 characters)
- `<width>`: Width of the board in blocks/maps
- `<height>`: Height of the board in blocks/maps (width × height may not exceed `adboards.max-tiles`, 256 by default)

**Examples**:
```
/sylvboard adboard create lobby 3 2
/sylvboard adboard create billboard 8 4
```

You receive one placement map. On a wall, right-click the block at the **bottom-left** of the desired board, looking at its face. The whole grid is placed extending right and up in invisible item frames. On floor and ceiling faces, the clicked block is also the bottom-left tile, with a fixed world-aligned orientation. A freshly placed board is **blank** until you add images with the editor.

### Edit an Ad Board

```
/sylvboard adboard editor [id]
```

Requires [BKCommonLib](https://www.spigotmc.org/resources/bkcommonlib.39590/) installed and enabled on the server. Gives you an editor map for the board (`id` may be omitted when only one board exists). BKCommonLib captures input while you hold the map, so you stay in place and your movement keys drive the menu:

| Key | Action |
|---|---|
| **W / S** | Move the cursor up / down |
| **Space** (jump) | Select the highlighted row |
| **Shift** (sneak) | Back to the main menu, or close the editor from the main menu |
| **A / D** | −1s / +1s on the highlighted slide's display time (pages through the image list on the pick screen) |

Switch to another hotbar slot to walk around again; right-click (select) and left-click (move down) also work as a fallback.

**Main menu**:
- One row per slide: `1. image.png (5s)` — select it to open the slide menu
- **+ Add image** — pick any image from `plugins/SylvSigns/ads/` (`.png`, `.jpg`, `.jpeg`, `.gif`, `.bmp`); it is added with a 5 second display time
- **Glow: ON/OFF** — swaps every placed tile between normal and glow item frames
- **Close editor** — removes the editor map from your hand

**Slide menu**: Time +1s / −1s / +10s / −10s (1–300 s), Move up, Move down, Remove, Back.

**Playback**:
- 0 images → blank board
- 1 image → shown statically
- 2+ images → each image is shown for its own display time, then scrolls upward while the next scrolls in from below (1.5 s transition, up to 20 fps at 20 server ticks per second)
- Every change is saved immediately and applied live to placed boards

### Other Ad Board Commands

```
/sylvboard adboard get <id>     # obtain another board placement map
/sylvboard adboard list         # list boards with size, slide count and glow state
```

### Permissions

- `sylvsigns.create` - Required to use the `/sylvboard` command (default: op only)

## Configuration

Edit `plugins/SylvSigns/config.yml` to customize:

```yaml
adboards:
  max-tiles: 256
  max-fps: 20                  # Maximum playback FPS (1-20)
  viewing-distance: 64         # Range in blocks (1-256); vanilla frame tracking also applies
  max-cache-mb: 256            # Global cache/preparation budget in MiB (1-1024)
  boards-per-tick: 4           # Round-robin board update limit (1-64)

signs:
  font: "Bahnschrift"
  text-color: "FFFFFF"
  bold: true
  snr:
    background-color: "0066FF"
    style-name: "SNR"
  metro:
    background-color: "000000"
    style-name: "Metro"

logo:
  image: "logo.png"
  circle-color: "FFFFFF"
  size: 32

wayfinding:
  default-width: 200
  default-height: 200
  grid-size: 10
  
messages:
  sign-created: "&aSign created successfully!"
  invalid-style: "&cInvalid style! Use 'snr' or 'metro'."
  missing-logo: "&eWarning: logo.png not found in plugin folder."
  invalid-syntax: "&cUsage: /sylvboard create <name> <text> <snr|metro>"
  map-placed: "&aMap placed successfully!"
  board-created: "&aWayfinding board created!"
  editor-entered: "&aEntered wayfinding editor"
```

`adboards.max-tiles` must be a whole number from 1 to 131071. Each dimension remains limited to 500 blocks. Larger boards require substantially more memory; restart the server after changing the setting. Existing boards are unaffected if the limit is lowered. Older installations can add the `adboards` section manually.

Restart after changing the playback settings above. `max-fps` is an upper target, not a guaranteed rate: server tick performance and `boards-per-tick` can reduce it. Boards are updated round-robin to spread work across ticks. Viewer discovery is refreshed every 10 ticks (or on the board's next scheduled turn); only online players within `viewing-distance` who are tracking a board's item frames receive updates.

All boards share `max-cache-mb`, which conservatively includes preparation buffers and frame metadata as well as cached pixel and patch arrays. If preparation exceeds the remaining budget, it fails with an explicit server error and a message to current viewers; it does not silently drop animation frames. Reduce board size, slide count or FPS, or increase the budget. A changed board releases its previous cache before rebuilding, so it temporarily has no prepared playback. Failed preparations are retried on the next board edit/save or server restart, not continuously.

## Directory Structure

```
plugins/SylvSigns/
├── config.yml          # Main configuration file
├── logos/
│   ├── Red.png         # Line logo examples
│   ├── Blue.png
│   ├── Green.png
│   ├── Yellow.png
│   ├── Purple.png
│   ├── Orange.png
│   └── [custom-logos].png   # Add your own PNG files here
├── ads/
│   └── [image].png/.jpg/.gif/.bmp   # Images available to ad boards
├── adboards/
│   └── [board-id].yml      # Saved ad boards (tiles, slides, timing, frames, glow)
├── station-signs/
│   └── [first-map-id].yml  # Station sign definitions, map IDs and artwork snapshots
└── wayfinding/
    └── [board-name].dat    # Saved wayfinding boards
```

## Logo Requirements

- **Format**: PNG with any background (transparency works best)
- **Size**: 32x32 to 64x64 pixels recommended (will scale on board)
- **Location**: `plugins/SylvSigns/logos/` folder
- **Custom Logos**: Simply add your PNG files to the logos folder
- **Logo Selection**: Use the logo selector in the editor to browse and choose logos
- **Multiple Logos**: The editor supports browsing through all logos in the folder

## Sign Appearance

### SNR Style
- Background: Blue (#0066FF)
- Text: White, Bold
- Logo: Top-right corner with white circle

### Metro Style
- Background: Black (#000000)
- Text: White, Bold
- Logo: Top-right corner with white circle

## Wayfinding Board Features

### Element Types

1. **Arrows** - Directional indicators with 8 directions (UP, UP-RIGHT, RIGHT, DOWN-RIGHT, DOWN, DOWN-LEFT, LEFT, UP-LEFT)
   - Rendered as solid black triangles
   - Selection method: Direction selector with W/S navigation
   
2. **Line Logos** - Transit line logos loaded from PNG files in the logos folder
   - Customizable sizing with scale controls
   - Selection method: Logo browser with W/S navigation
   
3. **Exits** - Exit numbers and street names with dark blue backgrounds
   - Input method: Anvil GUI (intuitive Minecraft interface)
   - Format: "[Number] - [Street Name]" (e.g., "14 - 5th Avenue")
   - Exit number must be numeric; street name can be any text
   - Two-step input process with validation
   
4. **Platforms** - Platform names and identifiers with light blue backgrounds
   - Input method: Anvil GUI (intuitive Minecraft interface)
   - Format: Entered platform name (e.g., "Platform A")
   - Any text allowed for platform name
   - Single-step input process

### Element Properties

Each element on a wayfinding board has:
- **Position**: X and Y coordinates on the board (0.01 increment precision)
- **Depth (Z)**: Layer ordering for overlapping elements (lower Z renders first, 1 unit increments)
- **Scale**: Size multiplier (0.5x to 2.0x) for relative sizing (0.01 increment precision)

### Visual Styling

- **Arrows**: Black solid triangles, can be scaled for emphasis
- **Line Logos**: PNG images from `plugins/SylvSigns/logos/` folder with customizable sizing
- **Exits**: Dark blue (#193296) background with white "E" indicator
- **Platforms**: Light blue (#6496FF) background with platform name text
- **Canvas**: White background with light gray grid for precise placement

### Visual Editor

- **Grid overlay**: Precision placement on a 10-unit grid
- **Zoom levels**: 1x to 4x zoom for detailed editing
- **Selection**: Yellow outline indicates selected element
- **Real-time rendering**: Changes visible immediately on the map
- **Coordinate display**: See exact positions of elements, zoom level, and board dimensions

## Technical Details

- Signs are created as **3 Minecraft blocks wide** and **1 block tall**
- The sign orientation follows the player's facing direction
- Each sign generates a **single map view** that players can receive and place
- Maps are placed in **invisible item frames** for a clean appearance
- Text is automatically centered and wrapped
- Wayfinding boards are saved to disk automatically
- Wayfinding maps support variable dimensions (10x10 to 500x500)
- Editor uses map rendering with dynamic overlays
- Ad boards are one map per block (default maximum 256, configurable); each image is scaled to fit the whole board, centred on black, and cached in map-palette form
- Ad board images are decoded, resized, converted to the Minecraft palette, split into tiles and expanded into every vertical-transition frame asynchronously when boards load or their slides change. Full tile pixels and consecutive-frame rectangle differences are cached: playback performs no image processing or pixel comparisons. One preparation job runs at a time, and pending edits for each board are coalesced. Board YAML writes also run on that worker during normal operation; shutdown flushes the latest state before returning.
- With PacketEvents installed, unchanged tiles are skipped and changed rectangles reuse cached byte arrays. New viewers and players returning after a world change or respawn receive complete tiles. If staggered playback skips frames, a full tile is sent where necessary instead of applying a delta against the wrong frame. Boards without viewers pause their clocks and send nothing; static slides do not continually transmit updates. Bukkit viewer/world access and packet sends remain on the server thread. Without PacketEvents, the plugin logs a warning and uses Bukkit map rendering. Full-motion tiles can still require full updates.
- Ad board editor input and map updates use BKCommonLib's map display API; BKCommonLib is optional for other plugin features

## Workflow Examples

### Sign Workflow
1. Create a sign: `/sylvboard create banner "Welcome!" snr`
2. Receive a map item automatically
3. Right-click a block to place the map
4. The map appears in an invisible frame on that block
5. Get the map again later: `/sylvboard get banner`
6. Place it elsewhere on a different block

### Wayfinding Board Workflow
1. Create board: `/sylvboard wayfind create station_map 200 200`
2. Receive editor map
3. Hold the map and right-click to see help and available controls
4. Add elements using the visual editor:
   - Click the **"Add Item"** button on the map (or press SPACE)
   - Use **W/S keys** to browse element types
   - Press **SPACE** to confirm type selection
   - Follow type-specific input:
     - **Arrow**: Use W/S to select direction, press SPACE to add
     - **Line Logo**: Use W/S to browse logos, press SPACE to add
     - **Exit**: Anvil GUI opens - enter exit number, then street name (see Anvil GUI section)
     - **Platform**: Anvil GUI opens - enter platform name (see Anvil GUI section)
5. Position and configure each element:
   - Click on an element to select it
   - Property controls appear on bottom-left showing X, Y, Z, Scale
   - Use W/S to adjust property value, A/D to cycle properties
   - Press SPACE to confirm, SHIFT to cancel
   - Elements render in real-time on the map
6. Use `/sylvboard wayfind list` to see all boards
7. Place the board on blocks by right-clicking the map
8. Edit anytime with `/sylvboard wayfind select station_map`

### Ad Board Workflow
1. Copy some images into `plugins/SylvSigns/ads/`
2. Create board: `/sylvboard adboard create lobby 3 2` (you get one placement map)
3. Right-click the wall at the board's bottom-left corner to place all 6 tiles — the board is blank
4. Use `/sylvboard adboard editor lobby` and hold the editor map; you are held in place
5. Press **S** to highlight **+ Add image**, **Space** to open the list, **W/S** to pick an image, **Space** to add it
6. Repeat for more images; with two or more the board starts scrolling
7. Highlight a slide and tap **A/D** to tweak its time, or **Space** to open the slide menu for ±10s, reordering or removal
8. Toggle **Glow** if the board should be visible at night
9. **Shift** to close the editor; get it back later with `/sylvboard adboard editor lobby`

## Troubleshooting

### Anvil GUI not opening for Exit/Platform
- Ensure you've selected the Exit or Platform element type
- Confirm selection by pressing SPACE
- Check that your inventory isn't full
- Try again with a fresh element

### Exit number validation error
- Exit numbers must be numeric (0-9 only)
- Example valid numbers: 1, 14, 101, 999
- Try again with a numeric value only

### Logo not appearing
- Ensure `logo.png` is in `plugins/SylvSigns/logos/`
- Check the server logs for file loading errors
- Verify the image file is a valid PNG

### Sign not creating
- Check permissions: `/op @s` to give yourself op
- Verify you have `sylvsigns.create` permission
- Ensure PaperMC server is running (not Vanilla Minecraft)

### Map not placing
- Ensure you're holding a valid map item from `/sylvboard`
- Try right-clicking a solid block face
- Check that the frame can spawn at that location

### Ad board stays blank
- Add at least one image via the editor; a new board has no slides
- Make sure the image is in `plugins/SylvSigns/ads/` with a supported extension — "Missing: file" means it was deleted or renamed
- Check `plugins/SylvSigns/adboards/<id>.yml` was written (watch the console for save errors)

### Ad board editor doesn't react to keys
- Install and enable a BKCommonLib version compatible with your server
- Hold the editor map and ensure BKCommonLib can capture your movement input
- As a fallback: right-click selects, left-click moves the cursor down, sneak + left-click moves up

### Font issues
- Bahnschrift may not be available on all systems
- The plugin will automatically fall back to Sans Serif
- Text rendering should work consistently

## Support

For issues, questions, or feature requests, please create an issue on the GitHub repository.

## License

This plugin is provided as-is for use on PaperMC servers.

## Author

Created by SnowKingFrosty
