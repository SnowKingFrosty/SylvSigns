# SylvSigns - Complete Developer & Admin Guide

## Project Overview

SylvSigns is a Gradle-based PaperMC plugin that creates beautiful, multi-block styled signs with:
- **3 blocks wide × 1 block tall** physical sign placement
- **Bold white text** on customizable colored backgrounds
- **Bahnschrift font** rendering with fallback support
- **Custom logo support** with white circle background
- **Two preset styles**: SNR (Blue) and Metro (Black)

## Project Structure

```
SylvSigns/
├── build.gradle              # Gradle build configuration
├── settings.gradle           # Gradle settings
├── README.md                 # Main documentation
├── QUICKSTART.md            # Quick start guide
├── LOGO_SETUP.md            # Logo setup instructions
├── .gitignore               # Git ignore patterns
└── src/
    └── main/
        ├── java/com/sylvsigns/
        │   ├── SylvSigns.java              # Main plugin class
        │   ├── commands/
        │   │   └── SylvBoardCommand.java   # Command handler
        │   ├── signs/
        │   │   ├── SignStyle.java          # Enum for sign styles
        │   │   └── StyledSign.java         # Sign creation & rendering
        │   └── utils/
        │       └── ImageUtils.java         # Image utility functions
        └── resources/
            ├── plugin.yml                  # Plugin manifest
            └── config.yml                  # Default configuration
```

## Technical Architecture

### Main Components

#### 1. **SylvSigns.java** (Main Plugin)
- Initializes the plugin
- Creates required directories (data folder, logos folder)
- Registers commands
- Loads default configuration

#### 2. **SylvBoardCommand.java** (Command Handler)
- Processes `/sylvboard create` commands
- Validates player permissions
- Parses command arguments
- Delegates sign creation to StyledSign

#### 3. **StyledSign.java** (Core Sign Creator)
- Generates sign images using Java AWT Graphics2D
- Creates 3 sign blocks in the game world
- Renders:
  - Colored background (SNR: Blue, Metro: Black)
  - Bold white text (centered and word-wrapped)
  - Custom logo in top-right corner with white circle
  - Anti-aliased rendering for quality

#### 4. **SignStyle.java** (Style Enum)
- Defines available sign styles
- Stores background colors and style names
- SNR: RGB(0, 102, 255) - Blue
- METRO: RGB(0, 0, 0) - Black

#### 5. **ImageUtils.java** (Image Utilities)
- Loads PNG images from files
- Scales images with aspect ratio preservation
- Supports various scaling methods

### Rendering Pipeline

```
Player Command
    ↓
SylvBoardCommand validates input
    ↓
StyledSign created with style + text
    ↓
createSignTexture() generates BufferedImage
    ├─ Background color (style-based)
    ├─ Text rendering (Bahnschrift, white, bold, centered)
    └─ Logo rendering (if exists, white circle background)
    ↓
3 OAK_SIGN blocks placed in world
    ↓
MapView textures applied to each sign
    ↓
Player sees styled sign
```

## Building the Plugin

### Requirements
- Java Development Kit (JDK) 21 or higher
- Gradle 9.0 or higher

### Build Steps

```bash
# Clean and build
gradle clean build

# Build without tests
gradle build -x test

# Output location
# → build/libs/SylvSigns.jar
```

## Deployment

### Server Installation

1. **Obtain JAR**
   ```bash
   gradle build
   # or download pre-built SylvSigns.jar
   ```

2. **Place in server**
   ```bash
   cp build/libs/SylvSigns.jar /path/to/server/plugins/
   ```

3. **Restart server**
   ```bash
   # Server automatically creates plugins/SylvSigns/ directory
   ```

4. **Add logo** (optional)
   ```bash
   mkdir -p plugins/SylvSigns/logos/
   cp your_logo.png plugins/SylvSigns/logos/logo.png
   ```

### File Structure Created at Runtime

```
server/
└── plugins/
    ├── SylvSigns.jar
    └── SylvSigns/
        ├── config.yml          # Main configuration
        ├── logos/
        │   └── logo.png        # Custom logo (optional)
        └── spigot.yml          # Spigot config (auto-generated)
```

## Configuration Reference

### plugin.yml

```yaml
name: SylvSigns
version: '1.0.0'
main: com.sylvsigns.SylvSigns
api-version: '1.13'
description: Create stylish signs with custom fonts and logos
authors: [ SnowKingFrosty ]

commands:
  sylvboard:
    description: Create a styled sign
    usage: /sylvboard create <name> <text> <snr|metro>
    aliases: [ sb ]
```

### config.yml

```yaml
# Sign styling
signs:
  font: "Bahnschrift"           # Font name
  text-color: "FFFFFF"          # Hex color (white)
  bold: true                    # Bold text
  snr:
    background-color: "0066FF"  # Hex: Blue
    style-name: "SNR"
  metro:
    background-color: "000000"  # Hex: Black
    style-name: "Metro"

# Logo configuration
logo:
  image: "logo.png"             # Filename to load
  circle-color: "FFFFFF"        # White circle background
  size: 32                      # Pixel size

# User messages
messages:
  sign-created: "&aSign created successfully!"
  invalid-style: "&cInvalid style! Use 'snr' or 'metro'."
  missing-logo: "&eWarning: logo.png not found in plugin folder."
  invalid-syntax: "&cUsage: /sylvboard create <name> <text> <snr|metro>"
```

## Command Usage

### Syntax
```
/sylvboard create <name> <text> <style>
```

### Parameters

| Parameter | Type | Description |
|-----------|------|-------------|
| `name` | String | Identifier for the sign (can include spaces in text) |
| `text` | String | Display text (use quotes if multi-word) |
| `style` | Enum | `snr` (blue) or `metro` (black) |

### Examples

```bash
# Simple sign
/sylvboard create shop Welcome snr

# Multi-word text (with quotes)
/sylvboard create cafe "Welcome to our cafe" metro

# Long text
/sylvboard create event "Grand Opening Sale - 50% Off!" snr

# Multiple word name and text
/sylvboard create shop_a "Shop A Grand Opening" metro
```

## Permissions

```yaml
sylvsigns.create:
  description: "Allows players to create styled signs"
  default: "op"               # Defaults to operator only
```

### Setting Permissions

#### LuckPerms
```
lp user <player> permission set sylvsigns.create true
```

#### PermissionsEx
```
pex user <player> add sylvsigns.create
```

#### Plain Op
```
/op <player>
```

## Sign Specifications

### Physical Properties
- **Width**: 3 Minecraft blocks
- **Height**: 1 Minecraft block
- **Material**: OAK_SIGN
- **Orientation**: Faces direction player is looking

### Visual Properties
- **Background**: Solid color (style-dependent)
- **Text**: Bold, white, centered
- **Font**: Bahnschrift (or fallback Sans Serif)
- **Logo**: 32×32px in top-right corner with white circle

### Rendering Details
- **Anti-aliasing**: Enabled for smooth edges
- **Text rendering**: Anti-aliased for clarity
- **Resolution**: Each sign block = 42×32 pixels
- **Total texture width**: 126×32 pixels

## Development

### Adding New Sign Styles

1. Add to `SignStyle.java`:
```java
NEW_STYLE("Style Name", new Color(r, g, b))
```

2. Update command parser in `SylvBoardCommand.java`:
```java
} else if (styleArg.equalsIgnoreCase("newstyle")) {
    style = SignStyle.NEW_STYLE;
```

3. Update config.yml with new style options

### Modifying Text Rendering

Edit `StyledSign.java` `drawText()` method:
- Font size (currently 12pt)
- Text alignment
- Wrapping behavior
- Color adjustments

### Changing Logo Position

Edit `StyledSign.java` `drawLogo()` method:
- Modify `circleX` and `circleY` coordinates
- Adjust `LOGO_SIZE` constant (line 20)
- Change circle fill color

## Troubleshooting

### Build Issues

**Error: Incompatible Java version**
```
Solution: Update Java to 21+ and ensure JAVA_HOME points to it
```

**Error: Paper API not found**
```
Solution: Run 'gradle clean' and ensure internet connectivity
```

### Runtime Issues

**Command not found**
```
Solution: Restart server after plugin installation
```

**Logo not loading**
```
Solution: Check plugins/SylvSigns/logos/logo.png exists and is valid PNG
```

**Permission denied**
```
Solution: Run /op @s or use permission plugin to grant sylvsigns.create
```

**Wrong font rendering**
```
Solution: Bahnschrift may not be installed; uses Sans Serif fallback automatically
```

## Performance Considerations

- Sign creation is **fast** (< 100ms per sign)
- Each sign uses **3 OAK_SIGN blocks** in the world
- **Map textures** are created on-demand
- **Logo loading** only occurs if file exists
- **Image scaling** is performed once per command

## Future Enhancements

Potential additions:
- Multi-line text support
- Custom font upload
- Animation support
- More color themes
- Dynamic text updates
- Sign management commands
- Database storage

## License

This plugin is provided as-is for use on PaperMC servers.

## Support & Contact

- **Author**: SnowKingFrosty
- **Repository**: GitHub
- **Issue Tracking**: GitHub Issues

---

**Version**: 1.0.0  
**Last Updated**: December 2024  
**Target Minecraft**: 1.20.4+  
**Target Java**: 21+
