"""Cut stones, alloys, artisan components and flowers of the three skies."""
from iconlib import *
def shard(t,k=0):
    q=Cell()
    f,li=q.tri,q.line
    p=[a,l,e,a][k]
    if k==2:
        f(p[1],(2,28),(8,14),(24,4),(29,2),(23,15),(14,25))
        f(p[3],(3,27),(16,11),(28,3),(16,21))
        f(p[4],(3,27),(8,14),(28,3),(16,13))
        f(s[5],(7,21),(9,14),(21,8),(13,15))
        li(p[5],(3,28),(18,13),(28,3))
        f(p[2],(14,25),(19,16),(23,15))
        q.spark(23,22,2,g);q.spark(6,8,2,s)
        return q
    if k==3:
        f(a[2],(3,13),(9,6),(22,6),(28,13),(16,27))
        f(l[2],(3,13),(10,13),(16,27))
        f(b[1],(22,13),(28,13),(16,27))
        f(b[4],(3,12),(9,6),(11,12))
        f(a[4],(9,6),(16,6),(10,12))
        f(b[3],(16,6),(22,6),(19,12))
        f(a[3],(16,7),(11,12),(20,12))
        f(a[4],(22,7),(19,12),(27,12))
        f(a[3],(10,13),(16,26),(19,13))
        li(s[5],(3,12),(28,12));li(a[5],(10,13),(16,24))
        li(g[3],(15,26),(20,14),(26,10))
        q.spark(10,9,4,a);q.spark(24,21,2,g)
        return q
    if k==1:
        f(b[1],(3,10),(6,22),(15,29),(10,13))
        f(l[3],(3,10),(10,13),(6,16))
        f(b[1],(18,26),(26,26),(29,9),(21,16))
        f(l[4],(23,15),(29,9),(27,18))
        f(l[1],(6,16),(15,24),(18,28),(5,22))
    f(p[0],(7,11),(16,2),(24,12),(22,21),(16,29),(9,23))
    f(p[2],(8,12),(16,2),(23,12),(21,21),(16,28),(10,22))
    f(p[4],(8,12),(16,2),(13,14))
    f(p[3],(13,14),(16,2),(20,12))
    f(p[1],(21,12),(23,12),(21,21),(16,28))
    f(p[3],(8,12),(13,14),(16,28),(10,22))
    f(p[1],(14,14),(21,13),(16,27))
    f(p[2],(15,14),(20,14),(16,22))
    li(p[5],(9,12),(13,14),(21,12),(16,3),(13,14),(16,27))
    li(p[4],(9,14),(11,21),(16,27))
    if k==0:
        q.halo(16,16,15,4,-.49,g[2],185,334)
        q.halo(16,16,15,4,-.49,g[4],331,473)
        q.halo(16,16,15,4,-.49,g[5],82,189)
    q.spark(14,14,3+round(1.5*cos(t*tau)),p)
    q.spark(25,5,2,g);q.p(7,7,W)
    return q
def powder(t,k=0):
    q=Cell()
    p=[g,b,r,l][k]
    seed=random.Random(40228+k)
    for j in range(62):
        x=seed.randrange(3,28)
        y=seed.randrange(21,26)-int((1-abs(x-15.)/14)*seed.random()*12)
        q.c(x,y,seed.randrange(1,3),p[seed.randrange(0,3)])
    for j in range(125):
        x=seed.randrange(4,27)
        y=seed.randrange(22,25)-int((1-abs(x-15)/17)*seed.random()*12)
        v=max(1,min(5,int(4-(y-17)/3.8+(15-x)/8+seed.uniform(-.9,1.3))))
        if j<35:q.c(x,y,seed.choice([1,2]),p[v-1])
        else:q.p(x,y,p[v])
    if k==0:
        q.spark(14,16,4,a);q.spark(6,9,2,g);q.jewel(22,9,1,3,g);q.p(17,5,s[4])
    elif k==1:
        q.jewel(17,14,3,5,b);q.halo(16,11,12,4,-.39,a[3],-23,245)
        q.spark(6,9,2,s);q.spark(24,6,2,b)
    elif k==2:
        for x,y,p in [(7,15,l),(12,10,a),(16,14,g),(21,12,r),(24,19,b)]:
            q.jewel(x,y,2,4,p)
        q.spark(18,6,3,g);q.spark(8,21,2,a)
    else:
        q.c(16,11,6,l[3]);q.c(17,10,5,n[0])
        q.halo(15,13,12,3,-.44,b[4],-62,221)
        q.spark(22,8,3,r);q.spark(9,18,2,l)
    return q
def ingot(t,k):
    q=Cell()
    p=[a,g,l][k]
    f,li=q.tri,q.line
    f(p[1],(2,16),(18,8),(28,11),(30,18),(13,26),(2,22))
    f(p[2],(13,20),(28,13),(30,18),(13,25))
    f(p[3],(2,16),(13,20),(13,25),(2,21))
    f(p[4],(4,13),(19,6),(28,10),(12,18))
    f(p[3],(4,13),(12,18),(13,22),(2,19))
    f(p[1],(12,18),(28,10),(29,14),(13,22))
    li(p[4],(15,19),(28,12));li(p[5],(3,15),(12,19),(28,11))
    f(p[5],(5,13),(16,8),(21,9),(10,15))
    li(p[6],(5,13),(18,6),(24,8))
    li(p[2],(8,13),(20,7))
    li(p[1],(6,18),(6,22));li(p[1],(10,19),(10,23))
    if k==2:
        f(a[3],(12,17),(16,13),(23,11),(22,14))
        li(s[5],(6,18),(11,21),(18,19))
        q.spark(26,6,3,l)
    if k==1:
        li(g[0],(16,11),(20,12),(16,14),(12,13),(16,11));q.spark(15,12,3,a)
    else:q.spark(13,17,3,g)
    return q
def plate(t,k):
    q=Cell()
    p=[g,b,l][k]
    for y in [20,16,12]:
        q.tri(p[1],(2,y),(16,y-7),(29,y),(29,y+2),(16,y+9),(2,y+2))
        q.tri(p[2],(2,y+1),(16,y+7),(16,y+8),(2,y+2))
        q.tri(p[4],(2,y),(16,y-7),(29,y),(16,y+7))
        q.line(p[5],(2,y),(16,y+7),(29,y))
    q.tri(p[3],(6,12),(16,7),(25,12),(16,16))
    q.line(p[6],(4,11),(16,5),(27,11))
    if k==0:q.star(16,12,4,g)
    if k==1:
        q.oval(16,12,10,4,D)
        q.c(16,12,3,a[3]);q.line(g[4],(6,12),(26,12));q.spark(16,12,3,s)
    if k==2:
        q.line(l[1],(3,14),(10,16),(16,12),(20,12),(23,9),(26,10))
        q.jewel(15,12,2,3,g);q.spark(22,8,3,s);q.spark(8,13,2,a)
    return q
def coil(t,k):
    q=Cell()
    p=[a,r,e][k]
    metal=[s,g,s][k]
    if k==1:
        for cx,cy,z in [(11,12,8),(19,18,8)]:
            q.c(cx,cy,z,p[1],4)
            q.c(cx,cy,z,p[4],1,(150,335))
            q.c(cx,cy,z-1,p[3],2,(310,440))
            q.c(cx,cy,z-3,g[5],1,(180,336))
        q.line(g[4],(4,8),(3,15),(5,20),(11,24),(16,25),(27,23),(29,25))
        q.spark(23,12,3,p);q.spark(13,19,3,a)
        return q
    q.rect(7,5,18,22,n[1])
    for y in [24,5]:
        q.oval(16,y+1,11,4,metal[1])
        q.oval(16,y,11,4,metal[4])
        q.oval(16,y,9,3,metal[3])
        q.oval(16,y,7,2,n[1])
        q.line(metal[6],(6,y),(9,y-2),(16,y-3))
    for i in range(6):
        y=10+i*3
        q.line(p[1],(7,y-1),(11,y+2),(21,y+2),(25,y-1),w=3)
        q.line(p[3],(7,y-1),(11,y+1),(20,y+1),(24,y-1))
        q.line(p[5],(10,y),(13,y+1),(14,y+1))
    if k==0:
        for x in [6,24]:
            q.rect(x,7,2,19,metal[1]);q.rect(x,7,1,19,metal[5])
        q.jewel(16,16,3,6,g)
    else:
        q.halo(15,16,14,4,-.5,a[4],291,535)
        q.spark(16,16,5,g);q.spark(27,9,2,s)
    return q
def pearl(t,k):
    q=Cell()
    p=[l,a,e][k]
    if k==2:
        q.rect(8,4,16,24,s[2])
        q.rect(10,5,12,22,n[2]);q.rect(11,6,10,20,a[1])
        for y in (3,25):
            q.rect(6,y,20,4,g[1]);q.rect(7,y,18,2,g[4])
            q.line(g[6],(9,y),(12,y))
        q.rect(9,7,1,17,s[5])
        q.rect(21,7,2,17,s[2])
        q.jewel(16,15,5,7,p);q.spark(16,15,3,s)
        return q
    q.orb(16,16,10,p)
    if k==0:
        q.c(17,15,6,n[1]);q.c(16,15,7,p[3],1,(70,275))
        q.spark(15,12,3,l)
        q.halo(16,16,15,4,-.35,g[4],315,537)
        q.halo(16,16,15,4,-.35,l[5],37,142)
        q.spark(26,14,2,g);q.spark(8,5,2,s)
    else:
        q.c(16,16,12,s[3],1,(214,331))
        q.c(16,16,12,g[3],1,(22,178))
        for i in [8,12,16,20,24]:q.p(i,16,p[6])
        q.star(16,16,8,s)
        for x in [3,28]:q.jewel(x,16,2,3,g)
    return q
def frame(t):
    q=Cell()
    for i,x in enumerate([4,25]):
        q.rect(x,4,3,24,b[1]);q.rect(4,x,24,3,b[2])
        q.line(b[4],(x+1,4),(x+1,27))
        q.line(a[3],(4,x+1),(27,x+1))
    for x in (5,26):
        for y in (5,26):q.jewel(x,y,4,4,g)
    q.halo(16,16,10,5,-.55,l[2])
    q.star(16,16,5,l)
    return q
def petals(t):
    q=Cell()
    for x,y,idx in [(16,20,1),(11,18,0),(21,16,1),(17,11,0),(11,9,1)]:
        p=l if idx else b
        q.tri(p[1],(x,y+7),(x-4,y-1),(x-2,y-5),(x+2,y-5),(x+4,y))
        q.tri(p[4],(x,y+5),(x-4,y-1),(x-2,y-5),(x+1,y-5))
        q.line(p[5],(x-3,y-3),(x-2,y-5),(x+2,y-5),(x+4,y))
        q.line(p[3],(x+1,y-1),(x,y+6))
    q.star(15,17,6,g)
    q.spark(24,8,2,s);q.spark(8,24,2,a)
    return q
def assemble(add):
    for names,fun in [
       ('time_sand space_dust prismatic_dust paradox_dust',powder),
       ('time_crystal void_crystal time_fragment time_diamond',shard),
       ('space_alloy chrono_ingot spacetime_alloy',ingot),
       ('brass_plate horizon_plate memory_foil',plate),
       ('space_coil resonant_wire light_spool',coil),
       ('void_pearl stasis_pearl time_capsule',pearl)
    ]:
        for i,key in enumerate(names.split()):add(key,lambda t:fun(t,i),frames=12 if fun==shard and i<2 else 0)
    add('void_frame',frame)
    add('chronostice_petals',petals)
