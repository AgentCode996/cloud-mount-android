#!/usr/bin/env python3
"""Measure source palette text/background contrast using WCAG sRGB luminance."""
from pathlib import Path
import re, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
src=(root/'src/com/simpleai/cloudmount/android/MainActivity.java').read_text()
palette={name:(dark,light) for name,dark,light in re.findall(r'(\w+)=Color\.parseColor\(dark\?"(#[0-9A-F]{6})":"(#[0-9A-F]{6})"\)',src)}
palette['primaryInk']=('#FFFFFF','#FFFFFF')
def lum(h):
 c=[int(h[i:i+2],16)/255 for i in (1,3,5)]
 v=[x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in c]
 return sum(a*b for a,b in zip(v,[.2126,.7152,.0722]))
def contrast(a,b):
 l=sorted([lum(a),lum(b)]);return (l[1]+.05)/(l[0]+.05)
pairs=[('fg','bg','标题/正文'),('sub','bg','副标题/系统栏辅助文字'),('fg','card','卡片正文'),('sub','card','卡片说明'),('primaryInk','primary','主按钮文字'),('accent','soft','次按钮/读写标签'),('sub','soft','输入提示'),('fg','soft','输入文字'),('danger','card','移除账号文字'),('accent','card','对话框按钮')]
scores=[]
for i,label in enumerate(['深色','浅色']):
 for a,b,name in pairs:
  val=contrast(palette[a][i],palette[b][i]);scores.append(val)
  print(f'{label} {name}: {val:.2f}:1')
  assert val>=4.5, (label,name,val)
print(f'PASS {len(scores)} 常规文字色对比（最低 {min(scores):.2f}:1 >= 4.5:1）')
