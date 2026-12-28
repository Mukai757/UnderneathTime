"""The two arms of a mantle use separate UV ranges for time and space."""
from iconlib import *
def glasses():
    # The underlying 8x8 leather helmet expands the player's head by a single unit.
    q=Cell(128,64)
    q.rect(16,25,16,2,g[4])
    for x in [16,25]:
        q.rect(x,25,7,4,n[0])
        q.rect(x+1,26,5,3,n[1])
        q.line(b[2],(x+1,28),(x+3,26))
        q.line(a[4],(x+3,28),(x+5,26))
        q.p(x+5,27,W)
        q.p(x,25,g[3])
    q.rect(6,25,10,1,g[3]);q.rect(32,25,10,1,g[3])
    q.rect(6,26,10,1,n[1]);q.rect(32,26,10,1,n[1])
    q.rect(5,26,2,3,n[1]);q.rect(41,26,2,3,n[1])
    q.im.save(RES/'models/armor/spectacles.png')
def mantle(k):
    q=Cell(128,128)
    for j in range(2):
        base=j*64
        p=[a,l,a if j==0 else l][k]
        q.rect(0,base,128,60,n[2])
        for i in range(5):
            # 3 x (12..20) x 1 primary crystal feather, actual UV atlas is doubled.
            x=i*18;h=12+i*2;y=base+2
            q.rect(x,base,16,h*2+2,p[1])
            for dx in (2,10):
                q.rect(x+dx,y,6,2*h,p[2])
                q.rect(x+dx+1,y,4,2*h,p[3])
                q.rect(x+dx+2,y+3,2,2*h-5,p[4])
                q.rect(x+dx,y,6,5,g[3]);q.rect(x+dx,y+1,6,1,g[5])
                for u in range(3):
                    v=8+4*u
                    q.line(p[2],(x+dx,y+v-1),(x+dx+2,y+v+1),(x+dx+5,y+v-2))
                q.jewel(x+dx+3,y+h+4,2,4,p)
                q.rect(x+dx,y+2*h-3,6,1,p[5])
            q.rect(x,base+44,16,8,g[4])
            q.rect(x,base+46,16,4,p[4])
        q.rect(90,base,36,20,g[2])
        q.rect(92,base+1,32,16,g[4])
        q.rect(90,base+20,36,18,n[2])
        q.rect(90,base+22,36,10,p[3])
        q.rect(90,base+24,36,5,p[5])
        q.rect(90,base+40,36,18,s[4])
        q.rect(92,base+43,32,11,p[4])
        q.rect(92,base+47,32,2,g[4])
    q.im.save(RES/'entity'/('mantle_'+str(k)+'.png'))
def build():
    glasses()
    for k in [0,1,2]:mantle(k)
if __name__=='__main__':build()
