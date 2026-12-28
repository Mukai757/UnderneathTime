from sky import *
from emblems import G,A,W,D,S
def binding():
    # Buttons are ribbons woven into the top edge of the book.
    atlas=Image.new('RGBA',(576,192))
    for i,base in enumerate([(64,106,169),(173,116,68),(50,130,159),(90,130,109),(88,91,159),(119,82,148),(50,104,173),(125,89,122),(74,96,133)]):
        for j in [0,1]:
            p=Pen(32,48,8)
            k=1 if j else .55
            for x in range(4*4,28*4):
                u=(x-16*4)/48
                col=tuple(int(min(255,d*k*(1.37-.46*u*u)+e*(.92-k*.7)+4*math.sin(u*68))) for d,e in zip(base,(8,19,50)))
                p.stroke(col,.34,(x*.25,2),(x*.25,45-6*abs(u)))
            gold=G if j else '#ae986f'
            thread='#e3eeff' if j else '#899ab9'
            p.poly(gold,1.15,(4,2),(28,2),(28,39),(16,45),(4,39))
            p.poly(thread,.41,(6,4),(26,4),(26,38),(16,42.5),(6,38))
            p.stroke(gold,1.35,(2,4),(30,4))
            p.stroke(thread,.75,(3,5),(29,5))
            for x in (3,29):p.rh(x,4,2,3,gold)
            if j:
                p.star(16,44,4,W)
                p.stroke(G,.6,(8,26),(24,26))
            else:p.rh(16,43,1.2,2,gold)
            atlas.alpha_composite(p.done(4),(i*64,j*96))
    atlas.save(OUT/'tabs.png')
    p=Pen(18,224,4)
    for x in range(18*4):
        d=x/4
        v=.42+.34*math.sin(d*pi/18)+.31*math.sin(d*pi/9)
        p.stroke(tuple(int(k*v) for k in [62,91,140]),.4,(d,1),(d,223))
    for x in [1,4,14,17]:
        p.stroke('#796047' if x in (1,17) else G,.7,(x,1),(x,223))
    for y in range(6,224,8):
        p.rh(9,y,3,3,G,.5)
        p.circ(9,y,.72,W)
    for y in [10,41,183,214]:
        for w,col in [(8,'#1c1c38'),(6,'#8a623f'),(4,'#f5d194'),(1,W)]:
            p.stroke(col,w,(.5,y),(17.5,y))
    p.star(9,112,10,G,4,.3,0,.66)
    p.star(9,112,7,'#415898',4,.3,0,.66)
    p.star(9,112,5,W,4,.3,0,.66)
    p.output('binding')
    p=Pen(150,150,4)
    for i in range(4):
        def loc(x,y):
            return (x if i%2==0 else 150-x,y if i<2 else 150-y)
        for b,col in [(0,'#2b3252'),(2,G),(4,'#857056')]:
            p.stroke(col,1.4,loc(75,b+.8),loc(b+.8,b+.8),loc(b+.8,75))
        for j in [0,1]:
            def corner(*points):return [loc(y,x) if j else loc(x,y) for x,y in points]
            p.fill(D,*corner((1,1),(40,1),(28,4),(16,9),(6,11),(4,9)))
            p.stroke(G,1,*corner((1.5,1.5),(38,1.5),(28,4),(16,9),(5,11)))
            p.bezier(G,.84,*corner((48,3),(15,3),(20,12),(10,12)))
            p.rh(*corner((21,4))[0],3,1.5,G)
        p.rh(*loc(6,6),5,5,G)
        p.rh(*loc(6,6),3.4,3.4,D)
        p.star(*loc(7,7),6,W)
    p.output('frame')
    for name in ('miniatures','firmament','vellum','seals','dial','rite','tabs','frame','binding','edges','bloom','lumen','divider'):
        (OUT/(name+'.png.mcmeta')).write_text('{"texture":{"blur":true,"clamp":true}}\n',encoding='utf8')
if __name__=='__main__':binding()
