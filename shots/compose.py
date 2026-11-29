# Строка состояния 18 px, @2x и обзорный лист. Запуск из shots/: OUT=out python3 compose.py
from PIL import Image, ImageDraw, ImageFont
import glob, os
D = os.environ.get('OUT', 'out') + '/'; os.makedirs(D, exist_ok=True)
f = ImageFont.truetype('/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf', 11)
def sbar(t):
    b = Image.new('RGB', (240, 18), (0, 0, 0)); d = ImageDraw.Draw(b)
    for i in range(4): d.rectangle([5 + i * 4, 13 - i * 3, 7 + i * 4, 15], fill=(220, 220, 220))
    d.rectangle([190, 5, 200, 13], outline=(220, 220, 220)); d.rectangle([200, 7, 201, 11], fill=(220, 220, 220)); d.rectangle([192, 7, 198, 11], fill=(220, 220, 220))
    d.text((207, 3), t, font=f, fill=(230, 230, 230)); return b
outs = []
for n in sorted(glob.glob('raw/*.png')):
    im = Image.open(n).convert('RGB'); b = os.path.basename(n)
    full = Image.new('RGB', (240, 320)); full.paste(sbar('22:47'), (0, 0)); full.paste(im, (0, 18))
    full.save(D + b); full.resize((480, 640), Image.NEAREST).save(D + b.replace('.png', '@2x.png')); outs.append(full)
cols = 5; rows = (len(outs) + cols - 1) // cols
W = Image.new('RGB', (cols * 256 + 16, rows * 336 + 16), (40, 40, 40))
for i, im in enumerate(outs): W.paste(im, (16 + (i % cols) * 256, 16 + (i // cols) * 336))
W.resize((W.width * 2, W.height * 2), Image.NEAREST).save(D + '_обзор-CT07-Weather.png')
