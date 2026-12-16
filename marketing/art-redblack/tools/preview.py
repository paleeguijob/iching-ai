"""Clean storyboard without the Shopee guide box: python preview.py <d5 scripts dir> <out.jpg> t1 t2 ..."""
import sys
from pathlib import Path
sys.path.insert(0, sys.argv[1])
import d5core as c
from PIL import Image
root = Path(__file__).resolve().parents[1]; sys.path.insert(0, str(root / 'tools'))
c.load_style('iching'); c.xe.setup(root)
ts = [float(x) for x in sys.argv[3:]]; s = Image.new('RGB', (4 * 420 - 20, -(-len(ts) // 4) * 731 - 20), (235, 235, 235))
for i, t in enumerate(ts): s.paste(c.frame(t).resize((400, 711), Image.LANCZOS), (i % 4 * 420, i // 4 * 731))
s.save(sys.argv[2], quality=90)
