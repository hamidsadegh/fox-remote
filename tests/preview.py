import gi,cairo,json,math,sys
swipe="swipe" in sys.argv
from pathlib import Path
import xml.etree.ElementTree as ET
gi.require_version("Rsvg","2.0")
from gi.repository import Rsvg
base=Path(__file__).resolve().parents[1]
boxes={l.split()[0]:json.loads(l.split(" ",1)[1]) for l in (base/'build/geometry.txt').read_text().splitlines()}
s=['<svg xmlns="http://www.w3.org/2000/svg" width="390" height="768"><defs>']
def gradient(name,colors,attrs='x2="0%" y2="100%"',tag='linearGradient'):
 s.append(f'<{tag} id="{name}" {attrs}>')
 for i,color in enumerate(colors.split()):
  s.append(f'<stop offset="{i/(len(colors.split())-1)}" stop-color="#{color}"/>')
 s.append(f'</{tag}>')
gradient('bg','111d2c 080b14 0f0d20','x2="100%" y2="100%"')
gradient('surf','131e32 080b14 121929','x2="100%" y2="100%"')
gradient('wave','125768 38f5ea 66baff a788ff ff94e0 44316a','x2="100%" y2="0%"')
gradient('btn','202b40 121929')
gradient('ok','affff0 61e8da 81caff','x2="100%" y2="100%"')
gradient('dial','070b17 090e1f 1a2539 161e32 101529','','radialGradient')
s.append('</defs>')
def rect(box,fill,r=16,stroke='none'):
 x,y,w,h=box
 s.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}"/>')
def text(x,y,t,size=14,color='#eff6ff',weight=500,anchor='middle'):
 s.append(f'<text x="{x}" y="{y+size*.35}" font-family="DejaVu Sans" font-size="{size}" text-anchor="{anchor}" font-weight="{weight}" fill="{color}">{t}</text>')
def icon(name,x,y,color='#eff6ff',k=1):
 a=ET.parse(base/f'app/src/main/res/drawable/{name}.xml').getroot()[0].attrib
 path=a['{http://schemas.android.com/apk/res/android}pathData']
 fill=color if name in ['fox','play','pause','media'] else 'none'
 stroke=0 if name in ('media','fox') else 1.9
 s.append(f'<path d="{path}" transform="translate({x-12*k} {y-12*k}) scale({k})" stroke-width="{stroke}" stroke-linecap="round" stroke-linejoin="round" fill="{fill}" fill-rule="evenodd" stroke="{color}"/>')
mint='#72f1e2'
rect((0,0,390,768),'url(#bg)',0)
rect(boxes['pad'],'url(#surf)',26,'#314058')
for id,b in boxes.items():
 x,y,w,h=b;cx=x+w/2;cy=y+h/2
 if id=='device':
  icon('fox',x+18,cy,mint,1.5)
  text(x+46,cy-9,'Living room  ⌄',20,weight=600,anchor='start')
  text(x+46,cy+13,'●  Samsung Tizen connected',12,mint,anchor='start')
 elif id=='settings':icon(id,cx,cy)
 elif id=='power':rect(b,'#ff5d67',24);icon(id,cx,cy,'#11131c')
 elif id=='input':rect(b,'#182034');icon('search',x+20,cy,'#adbed0',.75);text(x+36,cy,'Search or type',15,'#adbed0',anchor='start')
 elif id=='open':rect(b,'#202b40');text(cx,cy,'Open',14,mint)
 elif id=='send':rect(b,'url(#btn)',16,'#2b354b');text(cx,cy,'Send')
 elif id=='mode':
  rect(b,'#202a3e',28)
  rect((x+4+(w/2 if swipe else 0),y+4,w/2-8,h-8),'#c7b5ff' if swipe else mint,24)
  for i,name in enumerate(('pointer','swipe')):
   mid=x+w*(.25+.5*i)
   color='#080b14' if i==int(swipe) else '#adbed0'
   icon(name,mid-26,cy,color,.7)
   text(mid+12,cy,name.title(),13,color)
 elif id=='pad':
  s.append(f'<clipPath id="padBounds"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="26"/></clipPath><g clip-path="url(#padBounds)">')
  if swipe:
   s.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="26" fill="#c7b5ff" opacity=".067"/>')
   unit=min(w*.24,(h-78)*.38)
   for i in range(4):
    for j in range(3):
     a=(.36+j*.26)*unit
     b=unit*.16
     s.append(f'<path transform="translate({cx} {cy+14}) rotate({90*i})" d="M{a-b} {-b}l{b} {b}l{-b} {b}" fill="none" stroke="#c7b5ff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" opacity="{(210-j*67)/255}"/>')
   s.append(f'<circle cx="{cx}" cy="{cy+14}" r="3" fill="#c7b5ff"/>')
   text(cx,y+h-16,'Swipe to navigate   ·   Tap for OK',12,'#c7b5ff')
   s.append('</g>')
   continue
  for u in range(int(w/2%15),w,15):
   for v in range(10,h-12,15):s.append(f'<circle cx="{x+u}" cy="{y+v}" r=".72" fill="#263650"/>')
  mid=h*.5+14;A=min(124,(h-76)*.33)
  for i in range(42):
   t=i/41;a=mid-A*(.22+1.12*t);z=mid+A*(1.02-.61*t)
   p=f'M0 {mid+A*(.33-.53*t)} C{.2*w} {a} {.28*w} {z+A*.85} {.5*w} {mid+A*(.44-t*.76)} C{.7*w} {a-A*.34} {.78*w} {z+A*.35} {w} {mid-A*.12}'
   for width,alpha in [(.68 if 0<i<41 else 1.35,(76+155*abs(2*t-1)**3)/255)]+([(10,.051)] if i%4==0 else []):
    s.append(f'<path d="{p}" transform="translate({x} {y})" stroke="url(#wave)" stroke-width="{width}" opacity="{alpha}" fill="none"/>')
  text(cx,y+h-16,'Slide to move   ·   Tap to click',12,mint)
  s.append('</g>')
 elif id=='ok':
  rect(b,mint,60);text(cx,cy,'OK',20,'#080b14',600)
 elif id=='volume':
  rect(b,'url(#btn)',19,'#2b354b')
  for i in range(-6,7):
   side=(.24 if i%4==0 else .35)*w
   s.append(f'<path d="M{x+side} {cy+6*i}H{x+w-side}" stroke="#adbed0" opacity="{.85-.12*abs(i)}"/>')
  s.append(f'<path d="M{x+.11*w} {cy}H{x+.89*w}" stroke="{mint}" stroke-width="2"/>')
  s.append(f'<circle cx="{x+.11*w}" cy="{cy}" r="2.7" fill="{mint}"/>')
  text(cx,y+.14*h,'+',22);text(cx,y+.86*h,'−',22)
 else:
  rect(b,'url(#btn)',50,'#2b354b')
  icon(id,cx,cy)
s.append('</svg>')
svg=Rsvg.Handle.new_from_data(''.join(s).encode())
surface=cairo.ImageSurface(cairo.FORMAT_ARGB32,780,1536)
ctx=cairo.Context(surface);ctx.scale(2,2);svg.render_cairo(ctx);surface.write_to_png(str(base/'docs'/('Swipe.png' if swipe else 'Preview.png')))
