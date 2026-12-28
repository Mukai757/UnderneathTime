"""Original vector engraving for the observation platform and engraved rings."""
import math


def star(x,y,s=1,color='#f3dfbc',angle=0):
    return (f'<path transform="translate({x:g} {y:g}) rotate({angle:g}) scale({s:g})" fill="{color}" '
            'd="M0 -10 1.5 -2.5 6 -6 2.6 -1.6 10 0 2.6 1.6 6 6 1.5 2.5 0 10 -1.5 2.5 -6 6 -2.6 1.6 -10 0 -2.6 -1.6 -6 -6 -1.5 -2.5Z"/>')

def ring():
    # Rotating and fixed groups use the same viewBox and pivot.
    out=['''<svg xmlns="http://www.w3.org/2000/svg" viewBox="-320 -320 640 640" class="ring" aria-hidden="true" fill="none">
<defs>
<linearGradient id="gild" x1=".25" y1="0" x2=".73" y2=".93"><stop stop-color="#b87c40"/><stop offset=".22" stop-color="#ffe3b2"/><stop offset=".54" stop-color="#ebcb8a"/><stop offset="1" stop-color="#bc7a4e"/></linearGradient>
<radialGradient id="halo"><stop stop-color="#55cbfa" stop-opacity=".3"/><stop offset=".68" stop-color="#1c4e93" stop-opacity=".14"/><stop offset=".92" stop-color="#223668" stop-opacity=".5"/><stop offset="1" stop-color="#09204a" stop-opacity=".1"/></radialGradient>
<g id="starmark"><path fill="#162957" stroke="#d3b580" stroke-width="1.5" d="M0 -16 10 0 0 16 -10 0Z"/><path fill="#b4efff" d="M0 -9 4 0 0 9 -4 0Z"/></g>
</defs>
<circle r="300" fill="url(#halo)"/>
<g opacity=".62" stroke="url(#gild)"><circle r="295" stroke-width="1.5"/><circle r="291"/><circle r="275"/><circle r="251" stroke-dasharray="2.5 9.3"/></g>
<g fill="none" stroke="#acd9ff" opacity=".23"><circle r="248"/><circle r="222" stroke-dasharray="3 6"/><ellipse rx="235" ry="142" transform="rotate(-32)"/><ellipse rx="235" ry="142" transform="rotate(32)"/></g>
<g class="inner-dial">''']
    for i in range(144):
        big=i%12==0; medium=i%3==0
        tick=18 if big else 11 if medium else 6
        opacity='.95' if big else '.8' if medium else '.51'
        stroke='#f6d195' if big or medium else '#9dcff3'
        out.append(f'<path transform="rotate({i*2.5:g})" opacity="{opacity}" stroke="{stroke}" stroke-width="{2 if big else 1.2}" d="M0 -290v{tick}"/>')
    out.append('</g>')
    for i in range(12):
        v=i*30
        out.append(f'<g transform="rotate({v})">')
        if i%3==0:
            out.append('<use href="#starmark" y="-295"/><path d="M-29 -296 -15 -300 0 -318 15 -300 29 -296" stroke="#eed5a2" stroke-width="1.35"/>')
        else:out.append(star(0,-295,.86))
        out.append('<path opacity=".66" stroke="#ffe1ac" d="M-45 -267Q-13 -274 0 -258Q13 -274 45 -267"/><circle cy="-263" r="2.6" fill="#ffdda0"/></g>')
    out.append('''<g class="ecliptic">
<path d="M-279 156A320 320 0 0 1 -72 -311 M214 -238 A320 320 0 0 1 307 -90" stroke="#96deff" stroke-width="1" opacity=".47"/>
<g transform="translate(-290 135)"><circle r="7" stroke="#b9e9ff" opacity=".65"/><circle r="3.6" fill="#a8edff"/></g>
<g transform="translate(300 -110)"><circle r="5" stroke="#ffdc9f" opacity=".75"/><circle r="2.5" fill="#ffe8b3"/></g></g></svg>''')
    return ''.join(out)


def ellipse(x,y,rx,ry,fill='none',stroke='none',sw=1):
    return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>'


def course(rx,ry,top,h,material,edge='#e3c185',sw=1):
    return (f'<path d="M{-rx} {top} a{rx} {ry} 0 0 0 {rx*2} 0 v{h} '
            f'a{rx} {ry} 0 0 1 {-rx*2} 0Z" fill="url(#{material})" stroke="{edge}" stroke-width="{sw}"/>')


def podium():
    out=['''<svg xmlns="http://www.w3.org/2000/svg" class="podium" viewBox="-370 -74 740 216" fill="none" aria-hidden="true">
<defs>
<linearGradient id="stone"><stop stop-color="#455880"/><stop offset=".1" stop-color="#8299c9"/><stop offset=".28" stop-color="#dee7ff"/><stop offset=".52" stop-color="#aec2e5"/><stop offset=".76" stop-color="#7a8fbd"/><stop offset=".92" stop-color="#48597d"/><stop offset="1" stop-color="#26375f"/></linearGradient>
<linearGradient id="gold"><stop stop-color="#785330"/><stop offset=".19" stop-color="#e0ad6e"/><stop offset=".43" stop-color="#ffedb9"/><stop offset=".73" stop-color="#b98a58"/><stop offset=".94" stop-color="#f5d498"/><stop offset="1" stop-color="#805f47"/></linearGradient>
<linearGradient id="rim"><stop stop-color="#0c1634"/><stop offset=".32" stop-color="#284479"/><stop offset=".66" stop-color="#1f325a"/><stop offset="1" stop-color="#091326"/></linearGradient>
<linearGradient id="silver"><stop stop-color="#6980b3"/><stop offset=".22" stop-color="#c2d3ef"/><stop offset=".47" stop-color="#e7eeff"/><stop offset=".79" stop-color="#a5b9da"/><stop offset="1" stop-color="#546d99"/></linearGradient>
<radialGradient id="glasscore"><stop stop-color="#86eeff"/><stop offset=".16" stop-color="#479fda"/><stop offset=".44" stop-color="#215790"/><stop offset=".78" stop-color="#12265c"/><stop offset="1" stop-color="#0b1434"/></radialGradient>
</defs>''']
    out += [ellipse(0,54,357,70,'#060d20b2'),course(352,66,44,10,'rim','#384e7e'),
            course(352,66,40,6,'gold','#ad8051'),ellipse(0,40,352,66,'url(#silver)','#fbe8ca',1.8),
            course(334,64,32,9,'stone','#2a3c64'),course(331,62,24,9,'gold','#fff1c7'),
            course(326,61,3,24,'rim','#987042')]
    for a in range(-85,86,5):
        x=math.sin(math.radians(a));z=math.cos(math.radians(a))
        tx=x*326;ty=z*61+15
        if not a%15:
            w=max(1,8*z)
            out.append(f'<path d="M{tx:.2f} {ty-11:.2f}l{w:.2f} 11 -{w:.2f} 11 -{w:.2f} -11Z" fill="#1b315d" stroke="#eec88f"/>')
            out.append(ellipse(round(tx,1),round(ty,1),round(w*.52,1),5,'#98ebff'))
        else:
            h=4 if a%10 else 8
            out.append(f'<path d="M{tx:.1f} {ty-h/2:.1f}v{h}" stroke="#97b6db" stroke-width="{max(1,2*z):.1f}"/>')
    out+=[course(337,63,1,6,'gold','#ffe5ae'),
          course(340,64,-8,10,'stone','#c4deff'),ellipse(0,-7,340,64,'url(#silver)','#ffe4bc',2),
          ellipse(0,-7,325,60,'url(#gold)','#80673d'),ellipse(0,-7,319,58,'url(#rim)','#ffe1ad'),
          ellipse(0,-7,286,53,'url(#glasscore)','#e7b978',2),ellipse(0,-7,268,49,'none','#87c8fd',1.8),
          ellipse(0,-7,232,39,'none','#538dd0',2),ellipse(0,-7,156,26,'none','#7eccffca'),
          ellipse(0,-7,124,20,'none','#b3edff99')]
    for i in range(96):
        a=i*math.pi/48;x=math.sin(a);z=math.cos(a);l=15 if i%4==0 else 6
        out.append(f'<path d="M{x*312:.1f} {-7+z*56:.1f}l{-x*l:.1f} {-z*l*.18:.2f}" stroke="{("#ffe4b3"if i%4==0 else "#8094ba")}" stroke-width="2"/>')
    out.append('<g transform="translate(0 -7) scale(1 .185)" opacity=".8">')
    for i in range(8):
        out.append(f'<path transform="rotate({45*i})" d="M0 -252 26 -46 0 -100 -26 -46Z" fill="#9bdbff" opacity=".49"/>')
    out.append('</g>')
    for k in range(-7,8):
        a=k*math.pi/16;x=math.sin(a);z=math.cos(a)
        out.append(f'<path d="M{x*339:.1f} {-6+z*64:.1f}l{-x*17:.1f} {-z*4:.1f}" stroke="#627da4" stroke-width="1.1"/>')
    out.append('</svg>')
    return ''.join(out)

