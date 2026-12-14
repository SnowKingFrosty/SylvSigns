# Logo Setup Guide

## Where to Place Your Logo

Place your logo image at:
```
plugins/SylvSigns/logos/logo.png
```

## Logo Requirements

- **Format**: PNG (Portable Network Graphics)
- **Background**: Transparent (recommended) or solid color
- **Aspect Ratio**: Square (1:1 ratio recommended)
- **Recommended Size**: 256×256 pixels or larger
- **File Name**: Must be named `logo.png` (lowercase)

## How the Logo Appears

- The logo appears in the **top-right corner** of your sign
- It's placed inside a **white circle** background
- The circle is sized at **32×32 pixels** on the in-game sign
- Your logo image will be automatically scaled to fit

## Creating a Logo

### Option 1: Use an Online Tool
- Canva: https://www.canva.com/
- Pixlr: https://pixlr.com/
- GIMP (free): https://www.gimp.org/

### Option 2: Use Your Company/Game Logo
- Keep the aspect ratio square
- Make sure it's recognizable when scaled down
- Use a transparent background for best results

## Testing Your Logo

1. Place your `logo.png` in `plugins/SylvSigns/logos/`
2. Restart your PaperMC server
3. Create a sign: `/sylvboard create test "Test Sign" snr`
4. Look at the top-right corner of the sign
5. Your logo should appear in the white circle!

## Troubleshooting

### Logo Not Showing
- Check the file is named exactly `logo.png` (case-sensitive)
- Verify it's in `plugins/SylvSigns/logos/` folder
- Ensure it's a valid PNG image file
- Check server logs for file loading errors

### Logo Looks Distorted
- Ensure your image is square (1:1 aspect ratio)
- Try a larger source image (256×256px or more)
- Avoid very small or pixelated images

### Logo Folder Missing
If the `logos` folder doesn't exist:
1. Run the plugin once: `/sylvboard create test "test" snr`
2. The plugin will create the folder automatically
3. Place your logo in `plugins/SylvSigns/logos/`

## Logo Configuration

Customize logo appearance in `plugins/SylvSigns/config.yml`:

```yaml
logo:
  image: "logo.png"           # Filename to load
  circle-color: "FFFFFF"      # White circle background (hex color)
  size: 32                    # Size in pixels on the sign
```

## Examples

### Store Logo
- Use your store's brand logo
- Best with transparent background
- Keep it simple and recognizable

### Game Logo
- Use your server's custom logo
- Ensure it scales well when small
- Good for SMP servers or game brands

### Minimal Design
- Use a simple icon
- Single color works well
- Geometric shapes are clearer when scaled

## Need Help?

If your logo isn't showing:
1. Check if the file exists in the right folder
2. Verify it's a valid PNG image
3. Check the server console for errors
4. Try with a different image to test
