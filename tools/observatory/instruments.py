from iconlib import *
def hourglass(t,k):
    q=Cell()
    p=[g,a,l][k]
    m=[g,s,g][k]
    for x in [7,24]:
        q.rect(x,4,2,23,m[2])
        q.rect(x,6,1,19,m[4])
    for yy,side in [(6,1),(25,-1)]:
        q.tri(n[2],(9,yy),(22,yy),(21,yy+side*4),(16,yy+side*10),(15,yy+side*10),(10,yy+side*4))
        q.line(s[3],(9,yy),(10,yy+side*4),(15,yy+side*10))
        q.line(s[4],(22,yy),(21,yy+side*4),(16,yy+side*10))
        q.line(s[5],(12,yy),(13,yy+side*3))
    q.tri(p[3],(11,10),(20,10),(16,15),(15,15))
    q.tri(p[4],(12,11),(16,14),(16,10))
    q.tri(p[3],(10,24),(21,24),(16,20),(15,20))
    q.line(p[5],(11,23),(15,20),(20,23))
    for y in range(15,21,2):q.p(16,y+round(t*2)%2,p[5])
    for yy in [3,25]:
        q.rect(5,yy,22,4,m[1])
        q.rect(5,yy,21,2,m[3])
        q.rect(7,yy,18,1,m[5])
        q.rect(10,yy+1,5,1,W)
        if k>0:q.jewel(16,yy+1,3,2,p)
    if k==2:
        q.halo(16,16,14,4,-.4,a[3],-12,208)
        q.spark(6,21,2,p);q.spark(23,16,3,g)
    if k==1:
        for x in (7,24):q.jewel(x,15,2,4,p)
    return q
def timepiece(t,k):
    q=Cell()
    p=[a,g,e,r,l,r][k]
    m=[s,g,g,s,g,g][k]
    x,y=16,16 if k in (0,3) else 18
    radius=[10,11,11,13,11,10][k]
    if k==0:
        q.rect(11,2,10,28,g[1]);q.rect(12,2,8,28,n[1])
        for j in (2,5,24,27):
            q.rect(12,j,8,2,s[2]);q.rect(13,j,4,1,s[4])
        q.rect(26,14,2,5,g[3])
    elif k!=3:
        if k==5:
            for i in range(3):
                q.c(7+i*3,5+i*3,2,g[4],1)
                q.c(25-i*3,5+i*3,2,g[2],1)
        if k==1:
            for xx,yy in [(7,8),(5,6),(4,9),(5,12),(7,15)]:
                q.c(xx,yy,2,g[4],1)
        q.c(16,5,4,m[3],2);q.c(16,5,4,m[5],1,(160,297))
        q.rect(13,6,7,3,m[1]);q.line(m[4],(13,6),(19,6))
        if k==2:
            for dx in [-1,1]:
                q.tri(s[4],(x+9*dx,10),(x+14*dx,7),(x+11*dx,19),(x+7*dx,14))
                q.line(p[3],(x+10*dx,12),(x+13*dx,9))
    q.rim(x,y,radius,m,3,p if k==5 else n)
    z=radius-5
    if k!=5:
        for j in range(12):
            u=tau*j/12
            q.p(x+round(z*cos(u)),y+round(z*sin(u)),p[3] if j%3 else W)
    if k in (0,1):
        q.line(m[5],(x,y-z+1),(x,y),(x+3,y+1))
        if k==1:
            q.line(r[4],(x-3,y+4),(x+2,y-3))
            q.spark(9,11,2,g)
        q.jewel(x,y,1,1,p)
    elif k==2:
        q.line(e[4],(16,12),(12,16),(20,20),(16,24))
        q.line(g[4],(16,12),(20,16),(12,20),(16,24))
        q.spark(x,y,3+round(cos(tau*t)),s)
        q.spark(25,12,2,p)
    elif k==3:
        for xx,yy in [(16,4),(16,28),(4,16),(28,16)]:
            q.jewel(xx,yy,2,2,g)
        q.tri(r[3],(23,8),(13,14),(18,18));q.tri(r[1],(23,8),(16,16),(18,18))
        q.tri(s[4],(9,24),(13,14),(18,18));q.tri(s[2],(9,24),(18,18),(16,16))
        q.c(16,16,2,g[4]);q.p(16,16,W)
    elif k==4:
        q.halo(16,18,14,4,-.36,b[4],-13,180)
        q.halo(16,18,14,4,.36,l[3],-20,199)
        q.jewel(16,18,3,7,p)
        q.spark(16,18,4+round(cos(tau*t)),a)
    else:
        q.jewel(16,18,5,7,r)
        q.line(r[5],(13,16),(16,12),(18,15))
        q.star(16,18,4,g)
    return q
def astrolabe(t):
    q=Cell()
    q.rim(16,16,12,s,2,n)
    q.c(16,16,7,b[3],1);q.c(16,16,5,b[3],1)
    for i in range(12):
        u=tau*i/12
        q.p(16+round(9*sin(u)),16+round(9*cos(u)),g[4])
    q.halo(16,16,15,5,.4,g[4]);q.halo(16,16,15,5,-.4,a[4])
    q.halo(16,16,15,5,pi/2,s[4])
    q.jewel(16,16,3,9,a)
    q.spark(16,16,4+round(cos(t*tau)),s)
    q.spark(26,11,2,g)
    return q
def key(t):
    q=Cell()
    q.line(g[1],(4,27),(18,13),w=5)
    q.line(g[3],(3,26),(18,11),w=3)
    q.line(g[5],(3,25),(17,11))
    for x in [5,9,13]:
        q.line(g[4],(x,31-x),(x+3,34-x),w=2)
    q.jewel(21,10,10,9,g)
    q.c(21,10,6,n[1])
    q.star(21,10,6,l)
    q.spark(21,10,3,s)
    for x,y in [(12,9),(21,2),(29,10),(21,18)]:q.jewel(x,y,2,2,s)
    return q
def anchor(t):
    q=Cell()
    q.c(16,7,5,g[3],2);q.c(16,7,4,g[5],1)
    q.line(s[1],(16,10),(16,26),w=5)
    q.line(s[4],(15,11),(15,26),w=2)
    for side in [-1,1]:
        def pt(x,y):return (16+x*side,y)
        q.line(s[2],pt(0,27),pt(8,24),pt(12,17),w=3)
        q.line(s[5],pt(1,25),pt(7,22),pt(11,17))
        q.tri(a[3],pt(8,18),pt(13,12),pt(13,21));q.line(a[5],pt(8,18),pt(13,12))
        q.line(g[3],pt(0,14),pt(8,12),w=2)
    q.jewel(16,15,4,6,g)
    q.spark(16,15,3,s)
    q.jewel(16,27,3,3,a)
    return q
def remote(t):
    q=Cell()
    q.rect(7,4,18,24,g[2]);q.rect(8,4,16,23,g[4])
    q.rect(9,5,14,21,n[1]);q.rect(11,7,10,10,n[3])
    q.line(g[5],(9,18),(22,18))
    q.star(16,12,5,a)
    q.jewel(16,4,4,3,s)
    for x in [11,14,17,20]:
        for y in [20,23]:
            q.rect(x,y,2,2,s[3] if x!=20 else g[4])
    return q
def wand(t,k):
    q=Cell()
    p=[a,l][k];m=[s,g][k]
    q.line(n[0],(3,28),(20,11),w=5)
    q.line(m[1],(3,28),(20,11),w=3)
    q.line(m[3],(2,27),(20,9),w=2)
    q.line(m[5],(2,26),(18,10))
    for x in [4,10,12]:
        q.line(g[2],(x-1,29-x),(x+2,32-x))
        q.p(x,30-x,g[5])
    if k==1:
        q.c(21,10,9,m[3],2,(35,271))
        q.c(21,10,7,m[5],1,(51,252))
        q.line(p[4],(13,6),(16,3),(19,2));q.jewel(27,16,3,4,l)
        q.halo(22,9,9,3,.52,b[4])
        q.jewel(22,9,4,7,p)
    else:
        q.tri(s[3],(15,14),(14,6),(20,2),(17,8),(19,15),(22,15),(29,11),(25,17),(20,19))
        q.line(W,(16,13),(15,6),(20,2));q.line(g[4],(20,17),(24,17),(29,11))
        q.tri(p[3],(19,9),(22,5),(29,2),(26,9),(20,14))
        q.line(p[5],(20,10),(28,3))
        q.line(g[4],(16,9),(23,15))
    q.jewel(16,16,4,4,g)
    q.jewel(16,16,2,3,p)
    q.spark(23,8,3+round(cos(tau*t)),p)
    q.spark(9,9,2,p);q.spark(23,22,2,g)
    return q
def wings(t,k):
    q=Cell()
    for side in [-1,1]:
        p=[a,l,(a if side==-1 else l)][k]
        def point(x,y):return ((15 if side==-1 else 16)+x*side,y)
        q.tri(n[1],point(2,14),point(14,4),point(13,17),point(4,27),point(1,19))
        for j in range(3,-1,-1):
            x,y=14-j*3,4+j*4
            q.tri(p[2],point(1,14+j),point(x,y),point(x,12+4*j),point(x-3,15+4*j),point(1,18+j))
            q.tri(p[4],point(1,14+j),point(x,y),point(x-3,10+4*j),point(1,17+j))
            q.line(p[5],point(x,y),point(2,14+j))
            q.line(p[1],point(x,12+4*j),point(x-3,16+4*j))
            q.p(*point(x-1,y+2),p[6])
        q.line(g[3],point(0,15),point(4,10),point(11,6),point(14,3))
        q.line(g[5],point(2,14),point(4,11),point(12,6))
        for j in range(3):
            x,y=14-j*3,10+j*4
            q.line(p[1],point(x,y+2),point(x-2,y+4),point(4,15+j))
            q.line(p[4],point(x,y+1),point(x-2,y+3),point(5,15+j))
            q.p(*point(x-2,y+4),s[5])
        q.line(p[5],point(12,6),point(9,9),point(4,11))
        q.jewel(*point(4,12),2,3,g)
        if k==2:q.spark(*point(10,10),2+round(cos(t*tau)),s)
    q.jewel(16,16,3,8,g)
    q.jewel(16,16,2,5,[a,l,s][k])
    return q
def bucket(t):
    q=Cell()
    q.tri(s[2],(3,9),(28,9),(24,25),(20,27),(11,27),(7,25))
    q.tri(s[3],(4,10),(20,13),(17,26),(8,24))
    q.tri(s[4],(8,12),(14,12),(13,26),(10,25))
    q.oval(16,10,13,5,s[1])
    q.oval(16,9,13,5,s[5])
    q.oval(16,9,11,4,b[1]);q.oval(16,9,10,3,b[3])
    q.line(l[4],(7,9),(12,8),(17,10),(24,8))
    q.line(a[5],(10,10),(16,11),(23,9))
    q.jewel(16,20,4,6,n);q.jewel(16,20,3,4,a)
    q.spark(15,8,3,s);q.spark(22,4,2,a)
    return q
def shades(t):
    q=Cell()
    q.line(g[3],(2,13),(10,9),(11,9));q.line(g[3],(22,13),(29,9))
    q.line(g[5],(2,14),(29,14),w=2)
    for x in [3,18]:
        q.tri(s[1],(x,14),(x+10,14),(x+9,21),(x+2,21))
        q.tri(n[0],(x+1,15),(x+9,15),(x+8,20),(x+2,20))
        q.line(a[2],(x+3,18),(x+6,15));q.line(s[3],(x+5,18),(x+8,15))
    q.spark(26,14,3,s)
    return q
def assemble(add):
    for names,fn in [('hourglass_1 hourglass_2 hourglass_3',hourglass),('wristwatch grand_watch fate_pocket_watch backtrack_compass eternal_watch memory_locket',timepiece),('time_wand phase_wand',wand),('time_wings space_wings spacetime_wings',wings)]:
        for j,keyname in enumerate(names.split()):
            frames=16 if fn in (hourglass,wand) or keyname in ('fate_pocket_watch','eternal_watch','spacetime_wings') else 0
            add(keyname,lambda t:fn(t,j),hand=(fn==wand),frames=frames)
    for name,fn in [('astrolabe',astrolabe),('rift_key',key),('anchor',anchor),('remote',remote),('chronoplasm_bucket',bucket),('spectacles',shades)]:add(name,fn,frames=16 if name=='astrolabe' else 0)
