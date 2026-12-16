"""Clean storyboard: python preview.py <d5 scripts dir> <out.jpg> [t1 t2 ...]   no times = print the scene starts"""
import sys
from pathlib import Path
sys.path.insert(0, sys.argv[1])
import d5core as c
from PIL import Image
import importlib.util
root = Path(__file__).resolve().parents[1]; sys.path[:0] = [str(root / 'tools'), str(root.parent / 'art-redblack/tools')]
c.load_style('pick'); c.xe.setup(root)
ts = [float(x) for x in sys.argv[3:]]
if not ts: ts = [x for s in c.G['SCENES'] for x in ((s['t0'] + s['t1']) / 2, s['t1'] - 0.1)]
print(c.G['TOTAL'], c.G.get('matched'), {k: round(v, 2) for k, v in c.G['START'].items()}, [round(t, 1) for t in ts])
s = Image.new('RGB', (5 * 400 - 10, -(-len(ts) // 5) * 703 - 10), (235, 235, 235))
for i, t in enumerate(ts): s.paste(c.frame(t).resize((390, 693), Image.LANCZOS), (i % 5 * 400, i // 5 * 703))
s.save(sys.argv[2], quality=88)
