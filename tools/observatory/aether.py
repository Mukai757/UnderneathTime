"""Original sky and world billboards. No skybox replacement, just transparent light."""
from sky import *
from emblems import G,A,S,W
def starmap():
    # Periodic longitude: overlap two portions of the same procedural field, including
    # their stars, with a cubic crossfade. Column 0 follows the last column continuously.
    field=np.asarray(sky(2560,768,329677)).astype('f')
    art=field[:,:2048].copy()
    t=np.linspace(0,1,512,dtype='f')[None,:,None]
    f=t*t*(3.-2.*t)
    art[:,:512]=field[:,2048:]*(1.-f)+field[:,:512]*f
    y,x=np.mgrid[0:768,0:2048].astype('f')
    x/=2048
    y/=768
    # Keep zenith and horizon open.
    fade=unit((.951-y)*4.8)*unit((y-.05)*6)
    intensity=(art[:,:,2]*.6+art[:,:,1]*.4)/255.
    opacity=fade*unit(.16+intensity*.84)
    color=art*np.array([.91,.95,1.03])
    rgba(np.dstack([color,opacity*255])).save(OUT/'astral_belt.png')
def atlas():
    out=Image.new('RGBA',(1024,1024))
    p=Pen(256,256,4)
    def dot(rad,k,n=120):
        return (128+rad*cos(k*tau/n),128+rad*sin(k*tau/n))
    for rad,w,ink in [(125,.7,G),(118,1.6,W),(115,.65,A),(104,1,G),(93,.7,S),(67,.8,A),(63,2,W),(59,.7,A),(26,.7,S),(14,1,A)]:
        p.circ(128,128,rad,ink,w)
    for i in range(120):
        p.stroke(G if i%5==0 else S,1.2 if i%5==0 else .64,dot(114,i),dot(105 if i%5==0 else 110,i))
        if i%10==0:
            p.poly(G,.9,dot(122,i-2),dot(101,i),dot(122,i+2),dot(127,i))
            p.circ(*dot(118,i),2,A)
            p.poly(A,1,dot(101,i),dot(59,i-7),dot(59,i+7))
            p.circ(*dot(89,i),2,G)
        if i%5==0:
            p.star(*dot(63,i),5,W)
            p.stroke(A,.7,dot(21,i),dot(62,i+5))
            p.rh(*dot(100,i),2,2,W)
    for i in range(8):
        p.poly(G,.8,dot(109,i,8),dot(54,i-.65,8),dot(24,i,8),dot(54,i+.65,8))
        p.poly(A,1,dot(88,i,8),dot(44,i-.65,8),dot(13,i,8),dot(44,i+.65,8))
        p.circ(*dot(30,i,8),2,W)
    p.star(128,128,36,G,8,.35);p.star(128,128,31,A,4,.3);p.star(128,128,19,W)
    out.alpha_composite(p.done(),(0,0))
    u=Pen(256,256,4)
    for r,z in [(121,1),(118,.48),(112,1.02),(105,.4),(93,1.5)]:
        u.circ(128,128,r,W,z)
    for i in range(128):
        def ray(rad,off=0):return dot(rad,i+off,128)
        u.stroke(W,1.65 if i%4==0 else .62,ray(117),ray(94 if i%8==0 else 102 if i%4==0 else 111))
        if i%16==0:
            u.poly(W,1.3,ray(127),ray(110,-2),ray(94),ray(110,2))
            u.star(*ray(110),7,W)
            u.stroke(W,.8,ray(93),ray(43,8),ray(93,16))
            u.stroke(W,.52,ray(93),ray(27,8),ray(93,16))
            u.circ(*ray(43,8),3,W,1.6)
        elif i%8==0:u.circ(*ray(99),3,W)
    out.alpha_composite(u.done(),(512,0))
    y,x=np.mgrid[0:256,0:256].astype('f')
    x=(x+.5)/128-1;y=(y+.5)/128-1
    r=x*x+y*y
    f=np.exp(-r*7)*.24+np.exp(-r*18)*.48+np.exp(-r*59)*.37
    for i,op in enumerate([f,f*.64+np.exp(-r*230)*1.4+np.exp(-abs(x)*69-abs(y)*3.25)*1.78+np.exp(-abs(y)*78-abs(x)*4.7)*1.64+np.exp(-abs(abs(y)-abs(x))*62-(abs(x)+abs(y))*7.5),
                           np.exp(-abs(x)*5.5)*unit(1-abs(y)**3),np.ones_like(r)]):
        out.alpha_composite(rgba(np.dstack([np.full((256,256,3),255,'f'),unit(op)*255])),(256*i,512))
    for j in range(4):
        v=Pen(128,128,4)
        if j==0:
            v.star(64,64,62,W);v.star(64,64,44,W,4,.22,pi/4)
        if j==1:
            v.poly(W,2,(64,4),(116,64),(64,124),(12,64))
            v.rh(64,64,21,41,W)
        if j==2:
            for i in range(3):
                v.stroke(W,3,*[(64+7*t*cos(t+tau*i/3),64+7*t*sin(t+tau*i/3)) for t in np.linspace(.4,8.6,83)])
        if j==3:
            v.circ(64,64,60,W,3)
            for start in [0,120,240]:
                v.circ(64,64,54,W,5,start+2,start+76)
        out.alpha_composite(v.done(),(256*j,768))
    out.save(OUT/'effigy.png')
if __name__=='__main__':starmap();atlas()
