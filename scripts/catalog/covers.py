"""Draws the cover of each catalog story: catalog/covers/<id>.png, from stories/<id>.txt (any picture works too)."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
FONTS = ROOT / "composeApp/src/commonMain/composeResources/font"
TITLE_FONT = FONTS / "playfair_700.ttf"
LABEL_FONT = FONTS / "dmsans_700.ttf"
TOPICS = {  # topic: (top colour, bottom colour)
    "History": ("#d9622b", "#6b2410"),
    "Science": ("#1aa3e0", "#0b3a5c"),
    "Psychology": ("#a35be8", "#4a1877"),
    "Nature": ("#2fb865", "#12462b"),
    "Ideas": ("#e9a21c", "#7a3a0c"),
    "History of tech": ("#5f66f0", "#1b1a4d"),
    "Language": ("#e2508f", "#721740"),
    "Explorers": ("#18b3c9", "#123f52"),
    "Everyday inventions": ("#e5534b", "#6e1b1b"),
    "Ancient mysteries": ("#c99a62", "#4f331a"),
    "True crime": ("#56657a", "#0e1420"),
}
W, H = 360, 500
PAD = 30


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def wrap(draw, text, font, width):
    lines, line = [], ""
    for word in text.split():
        test = f"{line} {word}".strip()
        if draw.textlength(test, font=font) <= width:
            line = test
        else:
            lines.append(line)
            line = word
    lines.append(line)
    return lines


def cover(title, topic):
    a, b = (rgb(c) for c in TOPICS.get(topic, ("#6b7280", "#1f2937")))
    img = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / (H - 1)
        d.line([(0, y), (W, y)], fill=tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)))
    # A soft moon in the corner and a thin rule, so the covers look like a series.
    glow = tuple(min(255, c + 38) for c in a)
    d.ellipse((W * 0.52, -H * 0.12, W * 1.25, H * 0.40), fill=glow)
    label = ImageFont.truetype(str(LABEL_FONT), 17)
    d.text((PAD, PAD), topic.upper(), font=label, fill=(255, 255, 255))
    d.line([(PAD, PAD + 30), (PAD + 44, PAD + 30)], fill=(255, 255, 255), width=3)
    size = 44
    while True:
        font = ImageFont.truetype(str(TITLE_FONT), size)
        lines = wrap(d, title, font, W - 2 * PAD)
        line_h = round(size * 1.12)
        if len(lines) * line_h <= H * 0.5 or size <= 26:
            break
        size -= 2
    y = H - PAD - len(lines) * line_h
    for line in lines:
        d.text((PAD, y), line, font=font, fill=(255, 255, 255))
        y += line_h
    return img.quantize(colors=64, method=Image.Quantize.MEDIANCUT)


for f in sorted((ROOT / "stories").glob("*.txt")):
    head, text = f.read_text().split("\n\n", 1)
    meta = dict(line.split(":", 1) for line in head.splitlines())
    title = text.strip().splitlines()[0].strip()
    cover(title, meta["topic"].strip()).save(ROOT / "catalog/covers" / f"{f.stem}.png", optimize=True)
print("covers drawn")
