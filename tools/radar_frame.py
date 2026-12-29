# Draws the frame of the radar screen (textures/gui/sprites/radar): python tools/radar_frame.py. The colours are the ones of the radar item.
import json, os
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/factoriomon/textures/gui/sprites/radar')
C = {'o': '24212f', 'd': '805035', 'm': 'c08a48', 'l': 'ffdf83', 'w': 'fff6ca', 'n': '0d353d', 't': '19706b', 'g': '64ffd1', 'k': '09171e', 'b': '9c6a38'}
rgb = lambda c: tuple(bytes.fromhex(C[c])) + (255,)
def ring(im, i, tl, br):  # one ring of the bevel, i pixels from the edge: lit from the top left
    w, h = im.size
    for x in range(i, w - i): im.putpixel((x, i), rgb(tl)); im.putpixel((x, h - 1 - i), rgb(br))
    for y in range(i, h - i): im.putpixel((i, y), rgb(tl)); im.putpixel((w - 1 - i, y), rgb(br))
def save(im, name, border):
    im.save(f'{OUT}/{name}.png')
    json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': im.width, 'height': im.height, 'border': border}}}, open(f'{OUT}/{name}.png.mcmeta', 'w'), indent=2)
def rivet(im, x, y):
    for dy, row in enumerate(('.oo.', 'olmo', 'omdo', '.oo.')):
        for dx, c in enumerate(row):
            if c != '.': im.putpixel((x + dx, y + dy), rgb(c))
def corners(im, r):  # rounded by cutting pixels
    w, h = im.size
    for y in range(r):
        for x in range(r - y):
            for p in ((x, y), (w - 1 - x, y), (x, h - 1 - y), (w - 1 - x, h - 1 - y)): im.putpixel(p, (0, 0, 0, 0))
# the frame: brass all round, a band on top for the name and the charge and one at the bottom for the hints; the middle is the map
T, B, SIDE = 24, 34, 9
W, H = 512, 256  # the game repeats the middle, one draw call per copy: large sprites keep the screen fast
f = Image.new('RGBA', (W, H), rgb('m'))
ring(f, 0, 'o', 'o'); ring(f, 1, 'l', 'd'); ring(f, 2, 'm', 'b')
for x in range(3, W - 3): f.putpixel((x, T - 4), rgb('b')); f.putpixel((x, H - B + 3), rgb('b'))
x0, y0, x1, y1 = SIDE, T, W - SIDE, H - B
for i, (tl, br) in enumerate((('d', 'l'), ('o', 'o'), ('t', 't'))):  # sunken edge, then the glass
    k = 3 - i
    for x in range(x0 - k, x1 + k): f.putpixel((x, y0 - k), rgb(tl)); f.putpixel((x, y1 + k - 1), rgb(br))
    for y in range(y0 - k, y1 + k): f.putpixel((x0 - k, y), rgb(tl)); f.putpixel((x1 + k - 1, y), rgb(br))
for y in range(y0, y1):
    for x in range(x0, x1): f.putpixel((x, y), (0, 0, 0, 0))
for x in (4, W - 8):
    for y in (4, H - 8): rivet(f, x, y)
save(f, 'frame', {'left': 12, 'top': T + 1, 'right': 12, 'bottom': B + 1})
# a dark plate let into the brass
p = Image.new('RGBA', (256, 32), rgb('k')); ring(p, 0, 'd', 'l'); ring(p, 1, 'o', 'o'); ring(p, 2, 'n', 'n'); corners(p, 1); save(p, 'plate', 3)
# the card of a Pokémon
c = Image.new('RGBA', (128, 64), rgb('k')); ring(c, 0, 'o', 'o'); ring(c, 1, 'l', 'd'); ring(c, 2, 'o', 'o'); corners(c, 1); save(c, 'card', 3)
