"""24 original etched signs. Reuse the gilt/moonstone language in menus and auras."""
from sky import *
G='#f6d593'
A='#89e8ff'
W='#faffff'
S='#a4b4ef'
D='#172247'
K='#806044'
V='#d4bbff'
def emblem(i,pen):
    p=pen
    l=p.stroke
    f=p.fill
    c=p.circ
    s=p.star
    d=p.rh
    g=p.poly
    def flank(pts,col=G,z=1.4):
        for side in [1,-1]:
            l(col,z,*[(16+(x-16)*side,y) for x,y in pts])
    if i==0:
        flank([(16,26),(13,23),(4,20),(4,6),(12,8),(16,12),(16,26)],W,2)
        flank([(16,28),(10,25),(1,23),(1,10)],G,1.45)
        flank([(7,14),(12,16)],S);flank([(7,17),(12,19)],S)
        s(16,7,6,G)
    if i==1:
        flank([(6,4),(7,10),(14,16),(7,23),(6,28)],W,1.9)
        for y in (3,29):l(G,2.6,(4,y),(28,y))
        f(A,(10,8),(22,8),(16,15));f(G,(8,26),(16,20),(24,26))
        l(W,1.45,(16,13),(16,22));s(16,16,4,A)
    if i==2:
        c(16,16,11,G,1.5);c(16,16,14,S,.8,181,266);c(16,16,14,S,.8,0,90)
        f(A,(29,3),(11,11),(16,16));f(W,(29,3),(16,16),(21,21))
        g(G,1.6,(16,16),(11,11),(3,29),(21,21))
        c(16,16,2.6,G)
    if i==3:
        l(G,2,(16,5),(16,26));l(W,2,(5,11),(27,8))
        for x,y in [(7,11),(25,8)]:
            g(A,1.5,(x,y),(x-5,y+10),(x+5,y+10))
            f(W,(x-6,y+10),(x,y+13),(x+6,y+10))
        l(G,2,(9,28),(23,28));s(16,6,6,W)
    if i==4:
        c(16,16,9,A,2)
        for deg in [-.53,.83]:
            l(G if deg<0 else S,1.45,*[(16+cos(deg)*16*cos(t)-3.5*sin(t)*sin(deg),16+sin(deg)*16*cos(t)+3.5*sin(t)*cos(deg)) for t in np.linspace(0,tau,50)])
        s(22,8,5,W)
    if i==5:
        d(16,15,7,13,W,1.9)
        f(A,(16,28),(10,16),(16,3));l(G,1.4,(10,16),(22,16))
        flank([(2,12),(5,22),(11,27)],G,1.8);s(24,9,5,G)
    if i==6:
        c(16,16,13,G,1.9);c(16,16,8,S,1.2)
        for j in range(4):
            a=pi/2*j;d(16+cos(a)*12,16+sin(a)*12,2.9,2.9,W)
        s(16,16,10,A)
        l(W,1.3,(9,10),(18,14),(23,21))
    if i==7:
        pts=[(17+13*cos(t),15+13*sin(t)) for t in np.linspace(.35,4.44,50)]
        pts+=[(21+11*cos(t),11+11*sin(t)) for t in np.linspace(4.0,.89,36)]
        f(G,*pts);s(21,9,7,W);s(27.5,14,3,A)
    if i==8:
        s(16,16,15,W,4,.27,pi/4);s(16,16,16,A,4,.31)
        d(16,16,5,8,G);d(16,16,2.5,5,D)
    if i==9:
        g(G,2,(16,2),(28,6),(26,21),(16,30),(6,21),(4,6))
        f(A,(16,6),(9,9),(10,20),(16,26))
        s(17,14,8,W)
    if i==10:
        f(W,(28,3),(20,4),(7,19),(13,25),(27,11))
        f(A,(28,3),(10,22),(13,25),(27,11))
        l(G,3,(4,16),(17,29));l(G,3,(11,21),(4,28));d(5,27,4,4,W)
        s(8,8,5,G)
    if i==11:
        f(W,(29,2),(18,3),(8,12),(6,21),(12,25),(18,23),(23,17),(19,17),(26,12))
        f(S,(15,18),(9,22),(14,24),(19,21),(23,17))
        l(G,2,(3,29),(14,15),(25,6))
        s(7,9,4,A)
    if i==12:
        c(16,16,7,G,2);c(16,16,3,W)
        for j in range(12):
            a=tau*j/12
            rr=15 if j%3==0 else 13
            l(W if j%3==0 else G,1.9,(16+9*cos(a),16+9*sin(a)),(16+rr*cos(a),16+rr*sin(a)))
    if i==13:
        c(16,16,13,G,1.6,15,345)
        for t in range(3):
            k=15+t*4
            p.bezier(A if t!=1 else W,1.8,(3,k),(10,k-7),(22,k+6),(29,k-2))
        s(19,8,6,W)
    if i==14:
        c(16,16,13,V,1.8);s(16,15,12,W,4,.2)
        s(21,20,4,A);s(9,10,3,G);s(11,22,2.5,W)
    if i==15:
        for j in range(3):
            l([A,W,G][j],2,*[(16+1.8*t*cos(t+tau*j/3),16+1.8*t*sin(t+tau*j/3)) for t in np.linspace(.75,8,65)])
        s(16,16,5,W)
    if i==16:
        flank([(7,28),(11,12),(21,12)],W,1.8)
        g(A,2,(10,12),(10,8),(16,3),(22,8),(22,12))
        flank([(8,7),(1,3)],G,2);flank([(8,11),(1,13)],G,2)
        l(G,2,(5,28),(27,28));l(A,2,(15,17),(17,17))
    if i==17:
        flank([(16,20),(10,10),(2,7),(5,17),(10,19),(6,23),(8,27),(16,22)],A,2)
        flank([(16,15),(13,5)],G,1.5)
        d(16,19,3,9,W);s(16,8,5,W)
    if i==18:
        c(16,17,12,G,2)
        for i in range(12):
            a=tau*i/12
            c(16+cos(a)*9,17+sin(a)*9,1,A)
        l(W,2,(16,8),(16,17),(20,21));s(16,17,4,W);s(16,4,5,G)
    if i==19:
        c(16,7,4,G,2);g(W,2,(9,12),(23,12),(29,27),(3,27));s(16,19,6,A)
    if i==20:
        flank([(16,7),(10,8),(2,16),(10,24),(16,25)],G,2)
        c(16,16,6,A,2);s(16,16,5,W)
    if i==21:
        g(G,2,(4,9),(11,16),(16,5),(21,16),(28,9),(25,23),(7,23))
        for x in [4,28]:s(x,8,4,W)
        s(16,6,6,A);d(16,18,2.5,3.5,W)
        l(W,2,(7,27),(25,27))
    if i==22:
        f(G,(16,1),(24,13),(25,9),(28,20),(23,28),(13,30),(6,25),(4,16),(9,9),(10,17),(17,10))
        f(W,(19,13),(22,23),(16,29),(11,23));s(21,18,5,A)
    if i==23:
        for j in range(6):
            a=tau*j/6
            def xy(r,d=0):return (16+cos(a)*r-sin(a)*d,16+sin(a)*r+cos(a)*d)
            l(W,1.9,xy(0),xy(15));l(A,1.7,xy(12,-4),xy(8),xy(12,4))
        s(16,16,6,G,6)
def medallions():
    atlas=Image.new('RGBA',(384,256))
    for i in range(24):
        p=Pen(32,32,8)
        emblem(i,p)
        atlas.alpha_composite(p.done(4),((i%6)*64,(i//6)*64))
    atlas.save(OUT/'seals.png')
def dial():
    # concentric orbits at radii 25, 40 and 55 match the discrete puzzle positions exactly
    p=Pen(128,128,8)
    c=p.circ
    l=p.stroke
    def loc(r,i,off=0):
        a=tau*i/120
        return (64+sin(a)*r+cos(a)*off,64-cos(a)*r+sin(a)*off)
    c(64,64,62,color('060e2d',178))
    for r,col,z in [(62,'af9169',.5),(60,'eed097',1),(58,'897768',.4),(54,'608bb7',.85),(51,'8596c7',.45),(47,'32456f',.6),(40,'accdf8',.65),(38,'41527d',.45),(25,'accdf8',.65),(23,'455c84',.5),(17,'c3a267',.5),(13,'efd8a1',.75)]:
        c(64,64,r,color(col,218),z)
    for i in range(120):
        long=i%5==0
        l(color('ffe8b6',200 if long else 137),.62 if long else .34,loc(59,i),loc(56.5 if long else 57.5,i))
        if i%2==0:
            l(color('a9c6ef',190 if long else 129),.4,loc(49.4,i),loc(47 if long else 48.5,i))
        if i%10==0:
            l(color('92c6ff',120),.44,loc(13,i),loc(54,i))
            for r in [25,40,55]:
                p.rh(*loc(r,i),1.35,1.35,color('f6d69d',240))
            p.fill(color('ffe4b4',195),loc(62,i),loc(59,i,-1.4),loc(59,i,1.4))
        if i%5==0:
            for r in [32,34]:p.circ(*loc(r,i),.65,color('a9d8f1',122))
    for i in [0,10,20]:
        p.poly(color('aad3ff',127),.42,*[loc(47,i+j*30) for j in range(4)])
    for i in [0,30,60,90]:
        p.star(*loc(60,i),4,W)
    p.output('dial')
    p=Pen(128,128,8)
    for r in (33,37,41,45,49,54,61):
        p.circ(64,64,r,color('b2e5ff' if r%3 else 'ffe7b3',150),.92 if r==45 else .45)
    for i in range(0,120,10):
        p.poly(color('cca671',205),.67,loc(37,i-5),loc(54,i),loc(37,i+5),loc(41,i))
        p.circ(*loc(54,i),1.4,W,.6)
        if i%30==0:p.star(*loc(61,i),4,G)
    for i in range(0,120,2):p.stroke(color('fce9b6',186),.6,loc(58,i),loc(56 if i%10 else 54,i))
    p.poly(color('8aeaff',184),.67,*[loc(42,i) for i in [0,45,90,15,60,105,30,75]])
    p.output('rite')
def edging():
    p=Pen(64,64,8)
    for j in range(4):
        def pts(*items):
            return [(x if j%2==0 else 64-x,y if j<2 else 64-y) for x,y in items]
        for reflect in range(2):
            def orient(*points):return pts(*[(y,x) if reflect else (x,y) for x,y in points])
            p.fill('#765b41',*orient((.2,.2),(30,.2),(21,2.5),(13,2.5),(9,6),(4,6),(4,4)))
            p.fill('#fee2a7',*orient((1,.5),(30,.5),(21,1.6),(13,1.6),(9,5),(4,5),(4,4)))
            p.stroke('#b49063',.75,*orient((6,8),(12,3),(30,3)))
            p.fill('#a0b9d5',*orient((4,5),(5,2),(13,2),(9,5)))
            p.fill('#effbff',*orient((6,3),(13,2),(9,4)))
            p.rh(*orient((22,3))[0],1.6,1.6,'#ffe3a6')
        p.star(*pts((5,5))[0],6,'#223865',4,.62,pi/4)
        p.rh(*pts((5,5))[0],4.75,4.75,'#fff1c6')
        p.rh(*pts((5,5))[0],3.67,3.67,'#4c6599')
        p.rh(*pts((5,5))[0],2.7,2.7,'#73dcff')
        p.star(*pts((5,5))[0],3.9,W)
    p.output('edges',4)
    p=Pen(128,32,4)
    for side in [1,-1]:
        p.fill('#665947',*( (64+x*side,16+y) for x,y in [(0,0),(44,-.5),(54,-2),(61,-.6),(64,0),(60,.5),(49,1)] ))
        p.stroke(G,1,(64,16),(64+side*60,16))
        p.rh(64+side*50,16,4.5,1.9,G)
        p.rh(64+side*43,16,2,1.6,G)
        p.stroke(G,.65,(64+side*3,15),(64+side*9,12),(64+side*30,15))
    p.star(64,16,8,G);p.star(64,16,4,W)
    p.output("divider")
if __name__=='__main__':
    medallions();dial();edging()
