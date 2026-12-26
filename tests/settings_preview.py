"""Static preview of the three palettes with example devices, no network requests."""
import gi,cairo
gi.require_version("Rsvg","2.0")
from gi.repository import Rsvg
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
colors={}
for line in (root/'app/src/main/java/local/fox/qremote/Palette.java').read_text().splitlines():
    if '(" ' not in line and '0xff' in line:
        colors[line.split('"')[1]]=re.findall('0xff(......)',line)
s=['<svg xmlns="http://www.w3.org/2000/svg" width="1190" height="760">']
def rect(x,y,w,h,col,r=17,edge='none'):
    s.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{col}" stroke="{edge}" />')
def label(x,y,value,size,col,center=False,bold=False):
    anchor='middle' if center else 'start'
    weight=600 if bold else 400
    s.append(f'<text x="{x}" y="{y}" font-family="DejaVu Sans" font-size="{size}" fill="{col}" text-anchor="{anchor}" font-weight="{weight}">{value}</text>')
rect(0,0,1190,760,'#070911',0)
for i,n in enumerate(['Old','Classic','Modern']):
    bg,top,accent,alt,tile,base,line,ink=['#'+v for v in colors[n]]
    muted='#d0bfae' if i==1 else '#adbed0'
    s.append(f'<g transform="translate({400*i} 0)"><defs><linearGradient id="bg{i}" x2="100%" y2="100%"><stop stop-color="{top}"/><stop offset=".5" stop-color="{bg}"/><stop offset="1" stop-color="{base}"/></linearGradient><linearGradient id="t{i}" x2="0%" y2="100%"><stop stop-color="{tile}"/><stop offset="1" stop-color="{base}"/></linearGradient></defs>')
    rect(0,0,390,760,f'url(#bg{i})',0)
    def card(x,y,w,h):rect(x,y,w,h,f'url(#t{i})',17,line)
    label(18,50,"Settings",23,ink,bold=True);card(290,17,82,48);label(331,46,"Done",15,ink,True)
    label(22,105,"APPEARANCE",13,accent,bold=True)
    for j,key in enumerate(colors):
        c=colors[key];x=20+118*j
        rect(x,124,114,55,'#'+c[4],17,'#'+c[2 if i==j else 6])
        label(x+57,157,('✓  ' if i==j else '')+key,15,'#'+c[2],True)
    label(22,218,"YOUR TVS",13,accent,bold=True)
    for j,(tv,info) in enumerate([('●  Living room','Samsung Tizen  ·  192.0.2.10'),('Bedroom','LG webOS  ·  Home Assistant')]):
        y=236+67*j;card(18,y,282,59);card(306,y+4,66,52)
        label(30,y+26,tv,16,ink if j else accent);label(30,y+46,info,12,muted);label(339,y+35,"Edit",15,ink,True)
    label(22,405,"ADD A TV",13,accent,bold=True)
    for j,(title,desc) in enumerate([("Home Assistant","Import TVs and remotes from your server"),("Add by IP address","Samsung Tizen or Sony BRAVIA"),("Sony  ·  192.0.2.20","Review and add")]):
        y=[422,497,612][j];card(18,y,354,67);label(34,y+29,title,16,ink);label(34,y+51,desc,13,muted)
    label(22,596,"NEARBY",13,accent,bold=True);label(22,707,"Search complete",14,muted)
    s.append('</g>')
s.append('</svg>')
svg=Rsvg.Handle.new_from_data(''.join(s).encode())
out=cairo.ImageSurface(cairo.FORMAT_ARGB32,1190,760)
ctx=cairo.Context(out);svg.render_cairo(ctx);out.write_to_png(str(root/'docs/Settings.png'))
