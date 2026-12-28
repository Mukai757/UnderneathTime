"""Pages, constellation seals and the four impossible hours."""
from iconlib import *
def liber(t):
    q=Cell()
    tri,line=q.tri,q.line
    tri(n[2],(3,7),(22,2),(28,4),(28,24),(8,29),(3,27))
    tri(n[4],(3,7),(8,10),(8,29),(3,27))
    tri(g[3],(4,25),(23,20),(27,21),(27,24),(8,28),(4,26))
    tri(g[5],(4,24),(22,20),(26,21),(26,24),(8,28),(5,26))
    line(g[3],(6,26),(26,22));line(s[3],(10,27),(24,24))
    tri(g[1],(3,6),(22,2),(28,4),(28,22),(8,26),(3,24))
    tri(n[1],(8,8),(27,4),(27,21),(8,25))
    tri(b[1],(9,9),(25,6),(10,22))
    tri(n[3],(4,7),(8,8),(8,25),(4,23))
    line(s[3],(5,7),(5,23));line(g[4],(4,6),(9,7),(26,4),(22,3),(6,6))
    line(g[3],(9,23),(9,9),(26,5),(26,20),(10,24))
    for y in (7,11,19,23):line(g[4],(3,y),(8,y+1))
    for x,y,d,h in [(9,9,1,1),(26,5,-1,1),(26,20,-1,-1),(9,23,1,-1)]:
        tri(g[4],(x,y),(x+3*d,y-d),(x,y+h*3))
        q.p(x,y,W)
    q.c(18,14,6,g[2],1)
    q.halo(18,14,8,3,-.6,g[5],50,250)
    q.star(18,14,7,a)
    q.jewel(18,14,2,3,g)
    q.spark(18,14,2+round(cos(t*tau)),a)
    tri(b[2],(15,25),(19,24),(19,29),(17,28),(15,30))
    q.p(17,26,g[4]);q.spark(26,7,2,g)
    return q
def scroll(t,k):
    q=Cell()
    p=[g,l,e,a][k]
    if k==3:
        q.tri(n[1],(1,12),(24,3),(30,19),(7,28))
        q.tri(g[4],(2,12),(24,4),(29,19),(7,27))
        q.tri(n[2],(3,13),(23,5),(28,18),(7,26))
        q.tri(g[5],(18,7),(24,5),(29,18),(23,20))
        q.line(g[3],(7,17),(13,15),(17,17),(19,13))
        for x,y in [(7,17),(13,15),(17,17),(19,13)]:q.spark(x,y,1,p)
        q.spark(12,15,4,a);q.spark(22,12,3,r)
        q.line(g[4],(9,23),(19,19))
        q.c(3,18,1,D);q.c(27,12,1,D)
        return q
    q.tri(g[3],(5,7),(25,3),(25,23),(9,28))
    q.tri(g[5],(7,7),(24,4),(24,22),(10,27))
    q.tri(s[5],(8,7),(22,5),(11,20))
    for yy in (7,26):
        q.line(g[1],(4,yy),(26,yy-4),w=5)
        q.line(g[3],(4,yy-1),(26,yy-5),w=3)
        q.line(g[5],(5,yy-2),(25,yy-5))
        q.c(5,yy,2,g[4]);q.c(5,yy,1,g[1])
    for j in [0,3,6,9]:
        q.line(g[2],(10,10+j),(15+j%4,9+j))
    q.tri(p[1],(18,18),(21,18),(23,29),(20,26),(18,30))
    q.c(20,16,6,g[2]);q.c(20,16,5,p[4]);q.c(20,16,4,p[1])
    if k==1:
        q.c(20,16,3,g[5]);q.c(21,15,2,p[1]);q.p(22,15,W)
    else:q.star(20,16,4,p)
    q.spark(25,11,2,a)
    return q
def dial(t,k):
    q=Cell()
    p=[g,b,l][k]
    q.rim(16,16,12,[g,s,s][k],3,p)
    for i in range(4):
        x=round(16+11*sin(i*pi/2));y=round(16+11*cos(i*pi/2))
        q.jewel(x,y,2 if i%2 else 3,3 if i%2 else 2,s if k==0 else g)
    if k==0:
        q.c(16,16,8,g[3]);q.c(16,16,7,r[1])
        q.star(16,16,9,g)
        q.c(16,16,4,g[4]);q.c(16,16,3,g[5]);q.spark(16,16,4,s)
    if k==1:
        for i in range(3):
            y=16+3*i
            q.line([b[3],a[4],b[4]][i],(9,y),(13,y-2),(17,y),(22,y-1))
        q.spark(18,12,4,g);q.spark(12,20,2,a)
    if k==2:
        q.c(16,16,7,l[4]);q.c(18,14,6,n[1])
        q.spark(18,14,5,s);q.spark(21,17,1,g)
    q.spark(7,8,2,g);q.p(21,7,W)
    return q
def seal(t,k):
    q=Cell()
    p=[a,l,r][k]
    for side in [-1,1]:
        q.tri(p[2],(16+side*2,17),(16+side*7,17),(16+side*11,29),(16+side*8,27),(16+side*5,30))
        q.line(p[4],(16+side*6,22),(16+side*9,27))
    q.rim(16,13,11,s if k==0 else g,3)
    q.c(16,13,8,p[3],1)
    if k==0:
        q.oval(16,13,6,3,a[3],1)
        q.jewel(16,13,3,7,a)
        q.spark(16,13,3,s)
    if k==1:
        q.tri(l[3],(11,18),(9,11),(14,13),(16,7),(18,13),(23,11),(21,18))
        q.line(g[4],(12,18),(20,18))
        q.jewel(16,15,2,3,s)
    if k==2:
        for i in range(3):
            q.line(p[3],*[(16+round(j*.3*cos(.18*j+tau*i/3)),13+round(j*.3*sin(.18*j+tau*i/3))) for j in range(23)],w=2)
        q.star(16,13,5,g)
    for x in (5,27):q.jewel(x,13,2,3,p)
    q.spark(16,3,2,p)
    return q
def moon(t):
    q=Cell()
    q.line(g[1],(4,28),(14,16),w=5);q.line(g[4],(4,27),(12,19),w=3)
    q.jewel(4,27,2,2,s)
    q.rim(18,13,11,s,2,b);q.c(18,13,8,n[3]);q.c(18,13,7,n[2])
    q.c(17,13,6,g[5]);q.c(20,11,6,n[3])
    q.c(19,12,5,n[2]);q.spark(20,11,3,a)
    q.spark(11,7,3,s);q.spark(24,20,2,g)
    return q
def orbit(t):
    q=Cell()
    for i in range(8):
        u=tau*i/8
        def point(d,h):return (16+cos(u)*d+sin(u)*h,16-sin(u)*d+cos(u)*h)
        q.tri(g[2],point(10,-2),point(14,-2),point(14,2),point(10,2))
        q.line(g[5],point(10,-1),point(14,-1),point(14,2))
    q.rim(16,16,12,g,3,n)
    q.halo(16,16,10,4,-.62,b[4])
    q.halo(16,16,10,4,.62,a[4])
    q.jewel(16,16,3,6,s)
    q.spark(16,16,3,a)
    return q
def starcore(t,k):
    q=Cell()
    p=[a,l][k]
    q.halo(16,16,13,6,.6,g[3])
    q.halo(16,16,13,6,-.6,s[4])
    if k==0:
        q.c(16,16,10,s[2],1);q.star(16,16,14,a)
        q.jewel(16,16,4,7,g)
        q.spark(16,16,4+round(cos(t*tau)),s)
    else:
        q.tri(l[2],(16,2),(3,24),(29,24))
        q.tri(l[4],(16,2),(3,24),(16,17))
        q.tri(b[1],(16,17),(4,24),(28,24))
        q.line(g[4],(16,2),(16,17),(3,24),(29,24),(16,17))
        q.halo(16,16,15,5,-.38,a[4],350,544)
        q.spark(16,16,4+round(cos(t*tau)),a)
        q.spark(16,4,3,g)
    for i in range(2):
        x=round(16+12*cos(t*tau+i*pi))
        y=round(16+11*sin(t*tau+i*pi))
        q.spark(x,y,2,g)
    return q
def eon(t,k):
    q=Cell()
    p=[g,a,l,b][k]
    if k<3:
        if k==0:
            q.halo(15,15,14,6,-.7,s[3])
            q.halo(15,15,14,6,.7,g[3])
        elif k==1:
            q.line(g[5],(4,22),(12,4),(28,11),(20,28),(4,22))
            q.line(a[3],(10,27),(4,10),(22,4),(28,22),(10,27))
        else:
            q.c(16,16,13,b[4],1)
            q.c(16,16,11,l[3],1)
        q.rim(16,16,11,[g,s,b][k],2,n)
        for i in range(12):
            q.p(16+round(7*sin(i*tau/12)),16-round(7*cos(i*tau/12)),p[4])
        if k==2:
            q.c(16,16,6,l[4]);q.c(18,14,6,n[1])
            q.spark(18,14,3+round(cos(t*tau)),a)
        else:
            h=(1 if k==1 else -1)
            q.line(p[6],(16,9),(16,16),(16+h*5,16-h*3),w=2)
            q.line(p[3],(16-h*2,18-h*3),(16+h*4,16-h*6),(16+h*6,14+h*2))
            q.spark(16,16,2,p)
        q.spark(9,8,2+round(cos(t*tau)),p)
        q.p(24,23,W)
    else:
        q.c(16,16,12,b[2],1)
        q.c(16,16,10,g[3],1)
        q.star(16,16,14,l)
        q.halo(16,16,14,4,.2,a[4])
        q.halo(16,16,14,4,-.2,g[4])
        q.jewel(16,16,4,10,a)
        q.spark(16,16,4+round(cos(t*tau)),s)
        q.spark(26,10,3,g);q.spark(5,21,2,l)
    return q
def assemble(add):
    add("liber",liber,frames=16)
    add("moon_lens",moon)
    add("orbital_gear",orbit)
    for names,fn,frames in [
        ('star_core zenith_prism',starcore,16),('yesterday tomorrow midnight eternity',eon,16),
        ('dawn_dial dusk_dial quiet_dial',dial,0),('echo_seal umbra_seal abyss_seal',seal,0),
        ('dawn_scroll vigil_scroll return_scroll dispatch',scroll,0)
    ]:
        for k,key in enumerate(names.split()):add(key,lambda t:fn(t,k),frames=frames)
