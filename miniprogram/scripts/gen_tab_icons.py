"""Generate monochrome linear tabBar PNG icons (iOS-like stroke style)."""
from PIL import Image, ImageDraw
import os

OUT = r'd:\Rebuild4PR\miniprogram\src\static\tab'
os.makedirs(OUT, exist_ok=True)

SIZE = 81
PAD = 16
STROKE = 3
GRAY = (142, 142, 160, 255)
BLUE = (37, 99, 235, 255)


def blank():
    return Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))


def save(img, name):
    path = os.path.join(OUT, name)
    img.save(path, 'PNG')
    print('wrote', path)


def draw_icon(draw_fn, color, name):
    img = blank()
    d = ImageDraw.Draw(img)
    draw_fn(d, color)
    save(img, name)


def home(d, c):
    d.line([(SIZE // 2, PAD), (SIZE - PAD, SIZE // 2 + 2)], fill=c, width=STROKE)
    d.line([(SIZE // 2, PAD), (PAD, SIZE // 2 + 2)], fill=c, width=STROKE)
    d.line(
        [(PAD + 6, SIZE // 2 + 2), (PAD + 6, SIZE - PAD), (SIZE - PAD - 6, SIZE - PAD), (SIZE - PAD - 6, SIZE // 2 + 2)],
        fill=c,
        width=STROKE,
    )
    d.rectangle([SIZE // 2 - 8, SIZE // 2 + 18, SIZE // 2 + 8, SIZE - PAD], outline=c, width=STROKE)


def order(d, c):
    d.rounded_rectangle([PAD + 4, PAD + 8, SIZE - PAD - 4, SIZE - PAD], radius=6, outline=c, width=STROKE)
    d.rounded_rectangle([SIZE // 2 - 12, PAD + 2, SIZE // 2 + 12, PAD + 14], radius=3, outline=c, width=STROKE)
    for y in [PAD + 26, PAD + 38, PAD + 50]:
        d.line([(PAD + 16, y), (SIZE - PAD - 16, y)], fill=c, width=STROKE)


def message(d, c):
    d.rounded_rectangle([PAD, PAD + 4, SIZE - PAD, SIZE - PAD - 10], radius=10, outline=c, width=STROKE)
    d.line(
        [(PAD + 14, SIZE - PAD - 10), (PAD + 14, SIZE - PAD), (PAD + 28, SIZE - PAD - 10)],
        fill=c,
        width=STROKE,
    )


def profile(d, c):
    cx, cy = SIZE // 2, PAD + 18
    d.ellipse([cx - 12, cy - 12, cx + 12, cy + 12], outline=c, width=STROKE)
    d.arc([PAD + 8, SIZE // 2, SIZE - PAD - 8, SIZE - PAD + 8], start=200, end=340, fill=c, width=STROKE)


icons = [
    ('home', home),
    ('order', order),
    ('message', message),
    ('profile', profile),
]

for key, fn in icons:
    draw_icon(fn, GRAY, f'{key}.png')
    draw_icon(fn, BLUE, f'{key}-active.png')

print('done')
