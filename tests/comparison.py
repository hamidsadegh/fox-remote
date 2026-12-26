"""Render both interface states from the layout test output."""
import runpy
import sys
import cairo
from pathlib import Path
base=Path(__file__).resolve().parents[1]
sheet=cairo.ImageSurface(cairo.FORMAT_ARGB32,800,768)
ctx=cairo.Context(sheet)
ctx.set_source_rgb(.025,.034,.06)
ctx.paint()
for mode in ('pointer','swipe'):
    sys.argv=['preview.py',mode]
    svg=runpy.run_path(str(base/'tests/preview.py'))['svg']
    svg.render_cairo(ctx)
    ctx.translate(410,0)
sheet.write_to_png(str(base/'docs/Modes.png'))
