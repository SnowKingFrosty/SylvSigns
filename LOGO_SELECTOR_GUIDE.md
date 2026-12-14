# Logo Selector Feature - Quick Reference

## What's New?
When creating Line (transit line logo) elements in the wayfinding map editor, players can now browse through a visual slider menu to select logos from PNG files.

## How to Use

### Step 1: Open the Editor
```
/sylvboard wayfind select <board_name>
```

### Step 2: Add an Item
- Right-click the "Add Item" button on the map (bottom-right)

### Step 3: Select Line Type
- Use: `/sylvboard cycle next` or `/sylvboard cycle prev`
- Scroll until you see "Line" highlighted in blue
- Use: `/sylvboard confirm`

### Step 4: Browse Logos
The logo selector automatically opens with available logos
- Use: `/sylvboard logo next` to scroll down
- Use: `/sylvboard logo prev` to scroll up
- Blue highlight shows current selection
- Scroll indicators (▲▼) show if there are more logos

### Step 5: Select a Logo
- Use: `/sylvboard logo confirm` to add the selected logo to your board
- Logo is now placed on the board (default position: 50, 50)

## Available Commands

```
/sylvboard cycle next          # Next element type
/sylvboard cycle prev          # Previous element type
/sylvboard confirm             # Confirm type selection (opens logo selector for Line)
/sylvboard logo next           # Scroll down in logo selector
/sylvboard logo prev           # Scroll up in logo selector
/sylvboard logo confirm        # Confirm logo selection and add to board
/wayfind position              # Edit element position, depth, and scale
```

## Adding Custom Logos

1. Create your logo as a **PNG image** (32x32 to 64x64 pixels recommended)
2. Place the PNG file in: `plugins/SylvSigns/logos/`
3. The logo will automatically appear in the selector next time you create a board
4. Names are sorted alphabetically

### Logo File Example Structure:
```
plugins/SylvSigns/logos/
├── Red.png          (included sample)
├── Blue.png         (included sample)
├── Green.png        (included sample)
├── Yellow.png       (included sample)
├── Purple.png       (included sample)
├── Orange.png       (included sample)
├── MyCustomLine.png (your custom logo)
└── AnotherLine.png  (your custom logo)
```

## Logo Selector Features

✓ **Scrollable menu** - Browse through logos 5 at a time
✓ **Easy navigation** - Next/prev commands to scroll
✓ **Clear selection** - Blue highlight shows current choice
✓ **Scroll indicators** - Arrows (▲▼) show when more logos exist
✓ **Auto-loading** - Finds all PNG files automatically
✓ **Name truncation** - Long names are shortened to fit

## Visual Appearance

The logo selector appears in the top-left of the map canvas:

```
┌──────────────────┐
│ Select Logo:  ▲  │
│ [Blue]            │  (highlighted in blue)
│  Green            │
│  Orange           │
│  Red              │
│  Yellow       ▼  │
└──────────────────┘
```

## Tips & Tricks

- **Reload logos** without restarting: Use `/wayfind reload`
- **Multiple logos** - Add several different line logos to create a comprehensive transit map
- **Logo ordering** - Alphabetical order means you can prefix names (like `A_RedLine.png`)
- **Scale control** - After adding a logo, use `/wayfind position` to adjust scale (0.5-2.0x)
- **Layering** - Use Z coordinates to stack elements

## Example Workflow

```
1. /sylvboard wayfind create MyMap 300 300
   → Receive editor map

2. Right-click map, then click "Add Item" button

3. /sylvboard cycle next
   /sylvboard cycle next
   /sylvboard cycle next  (until "Line" is highlighted)

4. /sylvboard confirm
   → Logo selector opens

5. /sylvboard logo next
   /sylvboard logo next   (browse through logos)

6. /sylvboard logo confirm
   → Red line logo added to board!

7. /wayfind position
   → Adjust coordinates and scale as needed
```

## Troubleshooting

**No logos appearing in selector?**
- Ensure PNG files are in `plugins/SylvSigns/logos/`
- Check that file extensions are lowercase `.png`
- Verify the folder exists (plugin creates it automatically)

**Logo selector won't open?**
- Make sure you selected "Line" type with `/sylvboard cycle`
- Use `/sylvboard confirm` to open the selector
- Logo selector only appears for Line element type

**Can't scroll through logos?**
- Use `/sylvboard logo next` and `/sylvboard logo prev`
- Selector shows 5 logos at a time (scroll up/down for more)
- Look for ▲▼ indicators to see if more logos exist

**Custom logo won't load?**
- File must be in `plugins/SylvSigns/logos/`
- Must be PNG format (not JPG, GIF, etc.)
- Restart server or use `/wayfind reload` to refresh
