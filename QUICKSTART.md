# SylvSigns - Quick Start Guide

## Installation Quick Steps

1. **Build the plugin** (if from source):
   ```bash
   gradle build
   ```
   The JAR will be at `build/libs/SylvSigns.jar`

2. **Add to server**:
   - Copy `SylvSigns.jar` to your PaperMC server's `plugins/` folder
   - Restart the server

3. **Add your logo** (optional):
   - Create folder: `plugins/SylvSigns/logos/`
   - Place your logo image: `plugins/SylvSigns/logos/logo.png`
   - Restart server for changes to take effect

4. **Grant permissions** (in your permission plugin):
   - Give players `sylvsigns.create` permission to use the command
   - Or use `/op @s` to give yourself operator status

## First Sign

1. Stand where you want the sign
2. Run: `/sylvboard create mysign "Hello World" snr`
3. The sign will be created 3 blocks wide, 1 block tall in front of you!

## Command Syntax

```
/sylvboard create <name> <text> <style>
```

**Styles**:
- `snr` = Blue background
- `metro` = Black background

**Examples**:
```
/sylvboard create shop "Welcome!" snr
/sylvboard create station "Platform A" metro
/sylvboard create cafe "Open Now" snr
```

## Configuration

Edit `plugins/SylvSigns/config.yml` to customize:
- Font color (default: white)
- Background colors
- Logo size and appearance
- Custom messages

## Troubleshooting

| Issue | Solution |
|-------|----------|
| "You don't have permission" | Give yourself op: `/op @s` |
| Logo not showing | Place PNG at `plugins/SylvSigns/logos/logo.png` |
| Wrong font | Font will auto-fallback to Sans Serif (normal) |
| Sign not creating | Ensure you're using PaperMC, not Vanilla Minecraft |

## Sign Details

- **Size**: 3 blocks wide × 1 block tall
- **Text**: Bold white on colored background
- **Logo**: Optional custom image in top-right with white circle
- **Orientation**: Faces the direction you're looking when created

Enjoy your beautiful signs! 🎨
