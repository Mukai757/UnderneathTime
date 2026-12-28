"""Tailoring patterns for the Echo Warden, Conductor and the Keeper at Thirteen."""
from iconlib import *
TARGET=RES/'entity'
def keeper(k):
    cloth=[s,n,b][k];gem=[a,l,a][k];trim=[b,r,l][k]
    q=Cell(256,256);lit=Cell(256,256)
    rng=random.Random(7707+k)
    def panel(x,y,w,h,pal,lvl):
        q.rect(x,y,w,h,pal[lvl])
        for i in range(w*h//8):
            q.p(rng.randrange(x,x+w),rng.randrange(y,y+h),pal[lvl+rng.choice([-1,1])])
    # The face is an astronomical instrument. Its two hands are actual model parts.
    panel(0,0,64,32,cloth,3 if k==0 else 1)
    q.rect(0,15,64,2,g[4]);q.rect(0,30,64,2,g[2])
    for i in [0,32,48]:
        q.rect(i+1,18,14,11,cloth[2])
        q.rect(i+3,19,10,9,n[1])
        q.jewel(i+8,23,3,5,gem)
        for x in (i+1,i+14):q.rect(x,17,1,12,g[3])
    q.rect(16,16,16,16,g[3])
    q.rect(17,17,14,14,g[5])
    q.c(24,24,7,n[1]);q.c(24,24,6,n[0])
    q.c(24,24,5,gem[2],1)
    for j in range(12):
        u=tau*j/12
        x=24+round(6*cos(u));y=24+round(6*sin(u))
        q.p(x,y,g[5] if j%3==0 else gem[4])
        lit.p(x,y,g[5] if j%3==0 else gem[3])
    if k==2:q.star(24,24,5,l)
    else:q.jewel(24,24,3,4,gem)
    lit.spark(24,24,3,gem)
    # Sleeves, breastplate and gaiters
    for x,y,w,kind in [(0,32,32,'boot'),(32,32,48,'chest'),(80,32,32,'arm'),(32,96,32,'boot'),(64,96,32,'arm')]:
        panel(x,y,w,32,cloth,3 if k==0 else 1)
        q.rect(x,y+8,w,2,g[2])
        q.rect(x,y+10,w,1,g[5]);q.rect(x,y+27,w,1,g[3])
        for ix in range(x,x+w,8):
            q.rect(ix,y+12,1,13,cloth[4 if k==0 else 2])
            q.rect(ix+6,y+11,1,13,cloth[1 if k==0 else 0])
            if kind=='arm':
                q.jewel(ix+3,y+16,3,5,s if k==2 else gem)
                q.rect(ix,y+24,8,2,g[4])
                q.rect(ix,y+29,8,3,n[2])
            elif kind=='boot':
                q.rect(ix,y+18,8,13,n[1])
                q.rect(ix,y+17,8,2,trim[2])
                q.rect(ix,y+21,8,2,g[4])
                q.rect(ix,y+29,8,1,cloth[4])
                q.jewel(ix+3,y+22,2,3,gem)
            else:
                q.rect(ix,y+24,8,5,n[0])
                q.rect(ix,y+28,8,1,g[4])
        if kind=='chest':
            q.line(g[4],(40,40),(48,54),(55,40),w=2)
            q.rect(46,56,4,4,g[4]);q.jewel(48,58,2,2,gem)
            if k==1:
                q.line(r[2],(55,40),(40,56),w=4)
                q.line(g[3],(56,41),(41,56))
    # Double-sided wool cape, violet shadows and an armillary picked out in thread.
    panel(0,164,46,42,n if k!=1 else b,1)
    for x in [2,24]:
        q.rect(x,166,20,38,g[3])
        q.rect(x+1,167,18,35,n[2])
        q.rect(x+2,168,16,33,n[1])
        for i in range(17):q.p(x+rng.randrange(2,18),rng.randrange(169,199),gem[3])
        q.halo(x+10,184,8,4,.55,g[4]);q.halo(x+10,184,8,4,-.55,gem[4])
        q.line(g[3],(x+10,169),(x+10,199))
        q.jewel(x+10,184,4,10,gem)
        q.spark(x+10,184,5,s)
        lit.spark(x+10,184,5,gem)
        for i in [6,14]:q.jewel(x+i,198,2,3,g)
    # Chest locket and shoulder laminae
    panel(48,164,28,14,g,3);q.rect(50,166,12,12,n[1])
    q.c(56,172,5,g[3],1);q.star(56,172,5,gem)
    lit.spark(56,172,4,gem)
    panel(76,136,48,20,cloth,3 if k==0 else 1)
    q.rect(76,148,48,2,g[4]);q.rect(76,154,48,2,g[3])
    for xx in range(4):q.jewel(82+12*xx,151,3,4,gem)
    # Model-accessible stock regions. Their texOffs are defined alongside the mesh.
    for j,(pal,lv) in enumerate([(g,4),(s,4),(gem,3),(n,1),(trim,2),(gem,5),(cloth,3 if k==0 else 1),(b,3)]):
        y=j*32
        panel(128,y,128,32,pal,lv)
        for yy in [y+3,y+15,y+27]:q.rect(128,yy,128,1,pal[min(lv+1,6)])
        if j==5:lit.rect(128,y,128,32,gem[4])
        if j==2:
            for x in range(130,256,4):lit.rect(x,y,1,32,gem[2])
    # Heraldic shield and the conductor's lantern
    q.rect(0,210,112,44,g[3])
    q.rect(2,212,20,24,cloth[3]);q.rect(3,213,18,22,n[1])
    q.c(12,222,7,s[3],1);q.jewel(12,223,5,10,gem);q.star(12,223,7,g)
    lit.spark(12,223,4,gem)
    q.rect(54,212,12,14,l[3]);q.jewel(60,219,5,6,g);lit.jewel(60,219,4,6,l)
    q.im.save(TARGET/('keeper_%d.png'%k))
    lit.im.save(TARGET/('keeper_%d_glow.png'%k))
def build():
    for k in (0,1,2):keeper(k)
if __name__=='__main__':build()
