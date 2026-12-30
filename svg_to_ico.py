import cairosvg
from PIL import Image
import os

svg_file = r"d:\OneAuth\icon.svg"
png_file = r"d:\OneAuth\icon.png"
ico_file = r"d:\OneAuth\OneAuth win app\OneAuth\OneAuth.ico"

# Convert SVG to PNG first
cairosvg.svg2png(url=svg_file, write_to=png_file, output_width=256, output_height=256)

# Convert PNG to ICO
img = Image.open(png_file)
img.save(ico_file, format='ICO', sizes=[(256, 256), (128, 128), (64, 64), (32, 32), (16, 16)])

print("Successfully converted SVG to ICO.")
