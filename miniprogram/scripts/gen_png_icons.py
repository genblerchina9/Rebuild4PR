# -*- coding: utf-8 -*-
"""Generate monochrome linear PNG icons for WeChat miniprogram AppIcon."""
from PIL import Image, ImageDraw
import os

OUT = r'd:\Rebuild4PR\miniprogram\src\static\icons'
os.makedirs(OUT, exist_ok=True)

SIZE = 96
PAD = 18
SW = 6  # stroke width

COLORS = {
    'dark': (60, 60, 67, 255),
    'white': (255, 255, 255, 255),
    'blue': (37, 99, 235, 255),
}


def blank():
    return Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))


def save(img, name, variant):
    # 裁掉绘制阶段的透明留白，再统一放回 96px 画布。
    # 否则组件尺寸虽然增大，实际线条仍只占画布约 60%，视觉上会偏小。
    alpha = img.getchannel('A')
    bbox = alpha.getbbox()
    if bbox:
        glyph = img.crop(bbox)
        target = SIZE - 10
        scale = min(target / glyph.width, target / glyph.height)
        width = max(1, round(glyph.width * scale))
        height = max(1, round(glyph.height * scale))
        glyph = glyph.resize((width, height), Image.Resampling.LANCZOS)
        fitted = blank()
        x = (SIZE - glyph.width) // 2
        y = (SIZE - glyph.height) // 2
        fitted.alpha_composite(glyph, (x, y))
        img = fitted
    path = os.path.join(OUT, f'{name}-{variant}.png')
    img.save(path, 'PNG')


def line(d, c, pts):
    d.line(pts, fill=c, width=SW, joint='curve')


def circle(d, c, box):
    d.ellipse(box, outline=c, width=SW)


def round_rect(d, c, box, r=8):
    d.rounded_rectangle(box, radius=r, outline=c, width=SW)


def draw_all(name, draw_fn):
    for variant, color in COLORS.items():
        img = blank()
        d = ImageDraw.Draw(img)
        draw_fn(d, color)
        save(img, name, variant)


# ---- icon drawers ----
def home(d, c):
    line(d, c, [(SIZE // 2, PAD), (SIZE - PAD, SIZE // 2 + 4)])
    line(d, c, [(SIZE // 2, PAD), (PAD, SIZE // 2 + 4)])
    line(d, c, [(PAD + 8, SIZE // 2 + 4), (PAD + 8, SIZE - PAD), (SIZE - PAD - 8, SIZE - PAD), (SIZE - PAD - 8, SIZE // 2 + 4)])
    round_rect(d, c, [SIZE // 2 - 10, SIZE // 2 + 20, SIZE // 2 + 10, SIZE - PAD], 2)


def arrow_left(d, c):
    line(d, c, [(SIZE * 0.62, PAD + 8), (PAD + 14, SIZE // 2), (SIZE * 0.62, SIZE - PAD - 8)])


def arrow_right(d, c):
    line(d, c, [(SIZE * 0.38, PAD + 8), (SIZE - PAD - 14, SIZE // 2), (SIZE * 0.38, SIZE - PAD - 8)])


def arrow_down(d, c):
    line(d, c, [(PAD + 8, SIZE * 0.38), (SIZE // 2, SIZE - PAD - 14), (SIZE - PAD - 8, SIZE * 0.38)])


def close(d, c):
    line(d, c, [(PAD + 10, PAD + 10), (SIZE - PAD - 10, SIZE - PAD - 10)])
    line(d, c, [(SIZE - PAD - 10, PAD + 10), (PAD + 10, SIZE - PAD - 10)])


def close_circle(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(PAD + 22, PAD + 22), (SIZE - PAD - 22, SIZE - PAD - 22)])
    line(d, c, [(SIZE - PAD - 22, PAD + 22), (PAD + 22, SIZE - PAD - 22)])


def plus(d, c):
    line(d, c, [(SIZE // 2, PAD + 8), (SIZE // 2, SIZE - PAD - 8)])
    line(d, c, [(PAD + 8, SIZE // 2), (SIZE - PAD - 8, SIZE // 2)])


def plus_circle(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(SIZE // 2, PAD + 22), (SIZE // 2, SIZE - PAD - 22)])
    line(d, c, [(PAD + 22, SIZE // 2), (SIZE - PAD - 22, SIZE // 2)])


def check(d, c):
    line(d, c, [(PAD + 8, SIZE // 2), (SIZE // 2 - 4, SIZE - PAD - 14), (SIZE - PAD - 6, PAD + 16)])


def check_circle(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(PAD + 18, SIZE // 2), (SIZE // 2 - 2, SIZE - PAD - 24), (SIZE - PAD - 18, PAD + 28)])


def search(d, c):
    circle(d, c, [PAD + 4, PAD + 4, SIZE // 2 + 18, SIZE // 2 + 18])
    line(d, c, [(SIZE // 2 + 12, SIZE // 2 + 12), (SIZE - PAD - 4, SIZE - PAD - 4)])


def setting(d, c):
    circle(d, c, [SIZE // 2 - 12, SIZE // 2 - 12, SIZE // 2 + 12, SIZE // 2 + 12])
    for ang in range(0, 360, 45):
        import math
        rad = math.radians(ang)
        x1 = SIZE // 2 + int(22 * math.cos(rad))
        y1 = SIZE // 2 + int(22 * math.sin(rad))
        x2 = SIZE // 2 + int(30 * math.cos(rad))
        y2 = SIZE // 2 + int(30 * math.sin(rad))
        line(d, c, [(x1, y1), (x2, y2)])


def info(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(SIZE // 2, PAD + 28), (SIZE // 2, SIZE - PAD - 18)])
    circle(d, c, [SIZE // 2 - 3, PAD + 16, SIZE // 2 + 3, PAD + 22])


def warning(d, c):
    line(d, c, [(SIZE // 2, PAD), (SIZE - PAD, SIZE - PAD), (PAD, SIZE - PAD), (SIZE // 2, PAD)])
    line(d, c, [(SIZE // 2, PAD + 28), (SIZE // 2, SIZE - PAD - 28)])
    circle(d, c, [SIZE // 2 - 3, SIZE - PAD - 18, SIZE // 2 + 3, SIZE - PAD - 12])


def clock(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(SIZE // 2, SIZE // 2 - 16), (SIZE // 2, SIZE // 2)])
    line(d, c, [(SIZE // 2, SIZE // 2), (SIZE // 2 + 16, SIZE // 2 + 10)])


def bell(d, c):
    line(d, c, [(SIZE // 2, PAD + 8), (SIZE // 2, PAD + 8)])
    # dome
    d.arc([PAD + 14, PAD + 14, SIZE - PAD - 14, SIZE // 2 + 20], 180, 0, fill=c, width=SW)
    line(d, c, [(PAD + 14, SIZE // 2 + 10), (PAD + 8, SIZE - PAD - 22), (SIZE - PAD - 8, SIZE - PAD - 22), (SIZE - PAD - 14, SIZE // 2 + 10)])
    d.arc([SIZE // 2 - 10, SIZE - PAD - 22, SIZE // 2 + 10, SIZE - PAD - 6], 0, 180, fill=c, width=SW)


def chat(d, c):
    round_rect(d, c, [PAD + 4, PAD + 8, SIZE - PAD - 4, SIZE - PAD - 18], 12)
    line(d, c, [(PAD + 18, SIZE - PAD - 18), (PAD + 18, SIZE - PAD - 4), (PAD + 36, SIZE - PAD - 18)])


def account(d, c):
    circle(d, c, [SIZE // 2 - 14, PAD + 6, SIZE // 2 + 14, PAD + 34])
    d.arc([PAD + 8, SIZE // 2 + 4, SIZE - PAD - 8, SIZE + 20], 200, 340, fill=c, width=SW)


def map_icon(d, c):
    # pin
    circle(d, c, [SIZE // 2 - 12, PAD + 10, SIZE // 2 + 12, PAD + 34])
    line(d, c, [(SIZE // 2, PAD + 34), (SIZE // 2, SIZE - PAD - 8)])
    d.ellipse([SIZE // 2 - 4, PAD + 18, SIZE // 2 + 4, PAD + 26], outline=c, width=SW)


def location(d, c):
    # teardrop pin
    circle(d, c, [SIZE // 2 - 18, PAD + 6, SIZE // 2 + 18, PAD + 42])
    line(d, c, [(SIZE // 2 - 16, PAD + 36), (SIZE // 2, SIZE - PAD - 6), (SIZE // 2 + 16, PAD + 36)])
    circle(d, c, [SIZE // 2 - 6, PAD + 18, SIZE // 2 + 6, PAD + 30])


def list_icon(d, c):
    for y in [PAD + 12, SIZE // 2, SIZE - PAD - 12]:
        circle(d, c, [PAD + 6, y - 4, PAD + 14, y + 4])
        line(d, c, [(PAD + 24, y), (SIZE - PAD - 6, y)])


def order(d, c):
    round_rect(d, c, [PAD + 8, PAD + 4, SIZE - PAD - 8, SIZE - PAD], 8)
    line(d, c, [(PAD + 22, PAD + 22), (SIZE - PAD - 22, PAD + 22)])
    line(d, c, [(PAD + 22, SIZE // 2), (SIZE - PAD - 22, SIZE // 2)])
    line(d, c, [(PAD + 22, SIZE - PAD - 22), (SIZE // 2 + 8, SIZE - PAD - 22)])


def file_icon(d, c):
    line(d, c, [(PAD + 14, PAD + 4), (SIZE // 2 + 8, PAD + 4), (SIZE - PAD - 10, PAD + 28), (SIZE - PAD - 10, SIZE - PAD), (PAD + 14, SIZE - PAD), (PAD + 14, PAD + 4)])
    line(d, c, [(SIZE // 2 + 8, PAD + 4), (SIZE // 2 + 8, PAD + 28), (SIZE - PAD - 10, PAD + 28)])


def finance(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(SIZE // 2, PAD + 18), (SIZE // 2, SIZE - PAD - 18)])
    # yuan-ish
    line(d, c, [(PAD + 28, PAD + 30), (SIZE - PAD - 28, PAD + 30)])
    line(d, c, [(PAD + 28, SIZE // 2 + 4), (SIZE - PAD - 28, SIZE // 2 + 4)])


def deposit(d, c):
    round_rect(d, c, [PAD + 4, PAD + 16, SIZE - PAD - 4, SIZE - PAD - 4], 8)
    line(d, c, [(PAD + 4, SIZE // 2), (SIZE - PAD - 4, SIZE // 2)])
    circle(d, c, [SIZE // 2 - 8, SIZE // 2 - 8, SIZE // 2 + 8, SIZE // 2 + 8])


def shop(d, c):
    line(d, c, [(PAD + 10, PAD + 28), (SIZE - PAD - 10, PAD + 28), (SIZE - PAD - 14, SIZE - PAD), (PAD + 14, SIZE - PAD), (PAD + 10, PAD + 28)])
    line(d, c, [(PAD + 24, PAD + 28), (PAD + 24, PAD + 14)])
    line(d, c, [(SIZE - PAD - 24, PAD + 28), (SIZE - PAD - 24, PAD + 14)])
    d.arc([PAD + 24, PAD + 4, SIZE - PAD - 24, PAD + 36], 180, 0, fill=c, width=SW)


def sales(d, c):
    line(d, c, [(PAD + 8, SIZE - PAD - 8), (SIZE - PAD - 8, SIZE - PAD - 8)])
    line(d, c, [(PAD + 20, SIZE - PAD - 8), (PAD + 20, SIZE // 2)])
    line(d, c, [(SIZE // 2, SIZE - PAD - 8), (SIZE // 2, PAD + 24)])
    line(d, c, [(SIZE - PAD - 20, SIZE - PAD - 8), (SIZE - PAD - 20, SIZE // 2 + 12)])
    line(d, c, [(SIZE // 2 + 4, PAD + 20), (SIZE - PAD - 12, PAD + 12), (SIZE - PAD - 12, PAD + 28)])


def grid(d, c):
    s = 28
    gap = 10
    x0, y0 = PAD + 4, PAD + 4
    for i in range(2):
        for j in range(2):
            x = x0 + i * (s + gap)
            y = y0 + j * (s + gap)
            round_rect(d, c, [x, y, x + s, y + s], 6)


def phone(d, c):
    round_rect(d, c, [PAD + 22, PAD + 4, SIZE - PAD - 22, SIZE - PAD - 4], 10)
    line(d, c, [(SIZE // 2 - 8, SIZE - PAD - 14), (SIZE // 2 + 8, SIZE - PAD - 14)])


def email(d, c):
    round_rect(d, c, [PAD + 4, PAD + 16, SIZE - PAD - 4, SIZE - PAD - 8], 8)
    line(d, c, [(PAD + 4, PAD + 20), (SIZE // 2, SIZE // 2 + 8), (SIZE - PAD - 4, PAD + 20)])


def eye(d, c):
    d.arc([PAD + 4, SIZE // 2 - 22, SIZE - PAD - 4, SIZE // 2 + 22], 200, 340, fill=c, width=SW)
    d.arc([PAD + 4, SIZE // 2 - 22, SIZE - PAD - 4, SIZE // 2 + 22], 20, 160, fill=c, width=SW)
    circle(d, c, [SIZE // 2 - 10, SIZE // 2 - 10, SIZE // 2 + 10, SIZE // 2 + 10])


def camera(d, c):
    round_rect(d, c, [PAD + 4, PAD + 22, SIZE - PAD - 4, SIZE - PAD - 6], 8)
    line(d, c, [(PAD + 20, PAD + 22), (PAD + 28, PAD + 10), (SIZE - PAD - 28, PAD + 10), (SIZE - PAD - 20, PAD + 22)])
    circle(d, c, [SIZE // 2 - 12, SIZE // 2 - 4, SIZE // 2 + 12, SIZE // 2 + 20])


def reload(d, c):
    d.arc([PAD + 8, PAD + 8, SIZE - PAD - 8, SIZE - PAD - 8], 40, 300, fill=c, width=SW)
    line(d, c, [(SIZE - PAD - 8, PAD + 16), (SIZE - PAD - 8, PAD + 36), (SIZE - PAD - 28, PAD + 36)])


def trash(d, c):
    line(d, c, [(PAD + 10, PAD + 22), (SIZE - PAD - 10, PAD + 22)])
    line(d, c, [(PAD + 28, PAD + 22), (PAD + 28, PAD + 12), (SIZE - PAD - 28, PAD + 12), (SIZE - PAD - 28, PAD + 22)])
    round_rect(d, c, [PAD + 16, PAD + 22, SIZE - PAD - 16, SIZE - PAD - 6], 4)


def edit(d, c):
    line(d, c, [(PAD + 10, SIZE - PAD - 10), (PAD + 10, SIZE - PAD - 28), (SIZE - PAD - 24, PAD + 12), (SIZE - PAD - 10, PAD + 26), (PAD + 24, SIZE - PAD - 10), (PAD + 10, SIZE - PAD - 10)])
    line(d, c, [(SIZE - PAD - 36, PAD + 20), (SIZE - PAD - 18, PAD + 34)])


def calendar(d, c):
    round_rect(d, c, [PAD + 6, PAD + 14, SIZE - PAD - 6, SIZE - PAD - 4], 8)
    line(d, c, [(PAD + 22, PAD + 8), (PAD + 22, PAD + 22)])
    line(d, c, [(SIZE - PAD - 22, PAD + 8), (SIZE - PAD - 22, PAD + 22)])
    line(d, c, [(PAD + 6, PAD + 36), (SIZE - PAD - 6, PAD + 36)])


def lock(d, c):
    round_rect(d, c, [PAD + 14, SIZE // 2 - 4, SIZE - PAD - 14, SIZE - PAD - 4], 8)
    d.arc([PAD + 24, PAD + 8, SIZE - PAD - 24, SIZE // 2 + 16], 180, 0, fill=c, width=SW)


def download(d, c):
    line(d, c, [(SIZE // 2, PAD + 8), (SIZE // 2, SIZE - PAD - 24)])
    line(d, c, [(PAD + 20, SIZE // 2), (SIZE // 2, SIZE - PAD - 24), (SIZE - PAD - 20, SIZE // 2)])
    line(d, c, [(PAD + 10, SIZE - PAD - 10), (SIZE - PAD - 10, SIZE - PAD - 10)])


def share(d, c):
    circle(d, c, [SIZE - PAD - 22, PAD + 8, SIZE - PAD - 6, PAD + 24])
    circle(d, c, [PAD + 6, SIZE // 2 - 8, PAD + 22, SIZE // 2 + 8])
    circle(d, c, [SIZE - PAD - 22, SIZE - PAD - 24, SIZE - PAD - 6, SIZE - PAD - 8])
    line(d, c, [(PAD + 20, SIZE // 2 - 2), (SIZE - PAD - 20, PAD + 18)])
    line(d, c, [(PAD + 20, SIZE // 2 + 2), (SIZE - PAD - 20, SIZE - PAD - 14)])


def empty(d, c):
    round_rect(d, c, [PAD + 6, PAD + 14, SIZE - PAD - 6, SIZE - PAD - 6], 8)
    line(d, c, [(PAD + 22, SIZE // 2), (SIZE - PAD - 22, SIZE // 2)])
    line(d, c, [(PAD + 22, SIZE // 2 + 16), (SIZE // 2 + 8, SIZE // 2 + 16)])


def folder(d, c):
    line(d, c, [(PAD + 6, PAD + 28), (PAD + 6, PAD + 18), (PAD + 28, PAD + 18), (PAD + 36, PAD + 28), (SIZE - PAD - 6, PAD + 28), (SIZE - PAD - 6, SIZE - PAD - 8), (PAD + 6, SIZE - PAD - 8), (PAD + 6, PAD + 28)])


def coupon(d, c):
    round_rect(d, c, [PAD + 6, PAD + 14, SIZE - PAD - 6, SIZE - PAD - 14], 8)
    line(d, c, [(SIZE // 2, PAD + 14), (SIZE // 2, SIZE - PAD - 14)])
    # notches approximated
    circle(d, c, [SIZE // 2 - 8, PAD + 8, SIZE // 2 + 8, PAD + 24])
    circle(d, c, [SIZE // 2 - 8, SIZE - PAD - 24, SIZE // 2 + 8, SIZE - PAD - 8])


def building(d, c):
    line(d, c, [(PAD + 10, SIZE - PAD), (PAD + 10, PAD + 24), (SIZE // 2, PAD + 6), (SIZE - PAD - 10, PAD + 24), (SIZE - PAD - 10, SIZE - PAD)])
    round_rect(d, c, [SIZE // 2 - 12, SIZE // 2 + 8, SIZE // 2 + 12, SIZE - PAD], 2)
    for x in [PAD + 22, SIZE - PAD - 28]:
        for y in [PAD + 36, SIZE // 2]:
            circle(d, c, [x, y, x + 6, y + 6])


def intention(d, c):
    # two people
    circle(d, c, [PAD + 14, PAD + 10, PAD + 38, PAD + 34])
    circle(d, c, [SIZE - PAD - 36, PAD + 16, SIZE - PAD - 16, PAD + 36])
    d.arc([PAD + 4, SIZE // 2 + 8, SIZE // 2 + 8, SIZE + 16], 200, 340, fill=c, width=SW)
    d.arc([SIZE // 2 - 4, SIZE // 2 + 14, SIZE - PAD - 4, SIZE + 20], 200, 340, fill=c, width=SW)


def link(d, c):
    # chain links simplified
    d.arc([PAD + 8, PAD + 20, SIZE // 2 + 8, SIZE - PAD - 20], 40, 220, fill=c, width=SW)
    d.arc([SIZE // 2 - 8, PAD + 20, SIZE - PAD - 8, SIZE - PAD - 20], 220, 40, fill=c, width=SW)


def book(d, c):
    round_rect(d, c, [PAD + 10, PAD + 6, SIZE - PAD - 10, SIZE - PAD - 6], 6)
    line(d, c, [(PAD + 22, PAD + 6), (PAD + 22, SIZE - PAD - 6)])


def weixin(d, c):
    # simplified chat bubbles
    round_rect(d, c, [PAD + 6, PAD + 14, SIZE // 2 + 10, SIZE // 2 + 8], 10)
    round_rect(d, c, [SIZE // 2 - 6, SIZE // 2 - 8, SIZE - PAD - 6, SIZE - PAD - 12], 10)


def hourglass(d, c):
    line(d, c, [(PAD + 16, PAD + 8), (SIZE - PAD - 16, PAD + 8)])
    line(d, c, [(PAD + 16, SIZE - PAD - 8), (SIZE - PAD - 16, SIZE - PAD - 8)])
    line(d, c, [(PAD + 20, PAD + 8), (SIZE // 2, SIZE // 2), (PAD + 20, SIZE - PAD - 8)])
    line(d, c, [(SIZE - PAD - 20, PAD + 8), (SIZE // 2, SIZE // 2), (SIZE - PAD - 20, SIZE - PAD - 8)])


def play(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(SIZE // 2 - 8, PAD + 24), (SIZE // 2 + 16, SIZE // 2), (SIZE // 2 - 8, SIZE - PAD - 24), (SIZE // 2 - 8, PAD + 24)])


def pause(d, c):
    circle(d, c, [PAD, PAD, SIZE - PAD, SIZE - PAD])
    line(d, c, [(SIZE // 2 - 10, PAD + 24), (SIZE // 2 - 10, SIZE - PAD - 24)])
    line(d, c, [(SIZE // 2 + 10, PAD + 24), (SIZE // 2 + 10, SIZE - PAD - 24)])


def minus(d, c):
    line(d, c, [(PAD + 8, SIZE // 2), (SIZE - PAD - 8, SIZE // 2)])


def more(d, c):
    for x in [PAD + 16, SIZE // 2, SIZE - PAD - 16]:
        d.ellipse([x - 5, SIZE // 2 - 5, x + 5, SIZE // 2 + 5], fill=c)


def photo(d, c):
    round_rect(d, c, [PAD + 4, PAD + 14, SIZE - PAD - 4, SIZE - PAD - 6], 8)
    circle(d, c, [PAD + 20, PAD + 28, PAD + 36, PAD + 44])
    line(d, c, [(PAD + 8, SIZE - PAD - 16), (PAD + 28, SIZE // 2 + 8), (SIZE // 2 + 8, SIZE - PAD - 20), (SIZE // 2 + 24, SIZE // 2 + 4), (SIZE - PAD - 8, SIZE - PAD - 14)])


def attach(d, c):
    # paperclip-ish
    d.arc([PAD + 20, PAD + 8, SIZE - PAD - 20, SIZE - PAD - 8], 0, 360, fill=c, width=SW)
    d.arc([PAD + 30, PAD + 24, SIZE - PAD - 30, SIZE - PAD - 24], 0, 360, fill=c, width=SW)


def server(d, c):
    round_rect(d, c, [PAD + 6, PAD + 10, SIZE - PAD - 6, SIZE // 2 - 4], 6)
    round_rect(d, c, [PAD + 6, SIZE // 2 + 4, SIZE - PAD - 6, SIZE - PAD - 10], 6)
    circle(d, c, [PAD + 18, PAD + 22, PAD + 26, PAD + 30])
    circle(d, c, [PAD + 18, SIZE // 2 + 16, PAD + 26, SIZE // 2 + 24])


def bookmark(d, c):
    line(d, c, [(PAD + 18, PAD + 6), (SIZE - PAD - 18, PAD + 6), (SIZE - PAD - 18, SIZE - PAD - 4), (SIZE // 2, SIZE - PAD - 22), (PAD + 18, SIZE - PAD - 4), (PAD + 18, PAD + 6)])


def tags(d, c):
    line(d, c, [(PAD + 8, SIZE // 2), (SIZE // 2, PAD + 8), (SIZE - PAD - 8, PAD + 8), (SIZE - PAD - 8, SIZE // 2), (SIZE // 2, SIZE - PAD - 8), (PAD + 8, SIZE // 2)])
    circle(d, c, [SIZE - PAD - 28, PAD + 16, SIZE - PAD - 16, PAD + 28])


def bag(d, c):
    shop(d, c)


ICONS = {
    'home': home,
    'arrowLeft': arrow_left,
    'arrowRight': arrow_right,
    'arrowDown': arrow_down,
    'arrowUp': lambda d, c: line(d, c, [(PAD + 8, SIZE * 0.62), (SIZE // 2, PAD + 14), (SIZE - PAD - 8, SIZE * 0.62)]),
    'close': close,
    'closeCircle': close_circle,
    'plus': plus,
    'add': plus,
    'plusCircle': plus_circle,
    'minus': minus,
    'check': check,
    'checkCircle': check_circle,
    'search': search,
    'more': more,
    'reload': reload,
    'setting': setting,
    'info': info,
    'warning': warning,
    'error': warning,
    'empty': empty,
    'emptyNews': order,
    'emptySearch': search,
    'emptyOrder': order,
    'emptyData': sales,
    'clock': clock,
    'hourglass': hourglass,
    'calendar': calendar,
    'lock': lock,
    'play': play,
    'pause': pause,
    'download': download,
    'share': share,
    'edit': edit,
    'trash': trash,
    'attach': attach,
    'eye': eye,
    'eyeOff': eye,
    'camera': camera,
    'photo': photo,
    'phone': phone,
    'chat': chat,
    'bell': bell,
    'email': email,
    'account': account,
    'man': account,
    'map': map_icon,
    'location': location,
    'workorder': order,
    'workorderRepair': setting,
    'workorderInspect': search,
    'workorderOther': bag,
    'approval': check_circle,
    'finance': finance,
    'payment': finance,
    'deposit': deposit,
    'contract': file_icon,
    'intention': intention,
    'renovation': building,
    'termination': close_circle,
    'sales': sales,
    'invoice': coupon,
    'message': chat,
    'notification': bell,
    'profile': account,
    'pool': grid,
    'list': list_icon,
    'order': order,
    'file': file_icon,
    'folder': folder,
    'shop': shop,
    'building': building,
    'money': finance,
    'rmb': finance,
    'grid': grid,
    'bookmark': bookmark,
    'tags': tags,
    'server': server,
    'weixin': weixin,
    'link': link,
    'book': book,
    'bag': bag,
    'integral': sales,
    'coupon': coupon,
}

for name, fn in ICONS.items():
    draw_all(name, fn)

print(f'done: {len(ICONS)} icons x {len(COLORS)} variants -> {OUT}')
