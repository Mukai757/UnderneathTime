"""Crafting instruments with progress strips stored outside the visible page."""
from pen import (
    Art, INK, IVORY, GOLD, FROST, LILAC, ICE, NIGHT,
    border, constellation, jewel, moon, night, parchment, point, spark,
    spindle, trail
)
from pages import slots, one, result, bag, booklet_slot

COPPER='#efa05d'
AMBER='#ffde83'
ROSE='#ffb2cf'
FURNACES={
    'furnace':('#e46b3f',AMBER,'#64344c'),
    'blast_furnace':('#4dabef',ICE,'#263e77'),
    'smoker':('#ac7bf3','#ffcee9','#593968')
}


def flue(palette,lit):
    c=Art(14,13)
    edge,tip,shadow=palette if lit else ('#506384','#7286ad','#293b60')
    c.poly([(1,9.6),(1.5,5.4),(3.5,7),(4,3),(6.7,5.35),(8.1,.4),(10.9,4.2),
            (11,7.3),(12.6,5.8),(13,9.2),(11,12.2),(7,12.9),(3.5,12.4)],shadow,edge,.68)
    c.poly([(2.2,10.2),(2.5,8.3),(4,9.1),(4.75,5.8),(6.6,7),(8,2.8),
            (9.6,5.9),(9.2,9.1),(11.6,8.4),(11,11.2),(7.6,12.6),(4.8,12)],edge)
    c.poly([(4.75,10.4),(6.8,7.6),(7.4,9.4),(8.7,7.4),(9.6,10.2),(8.4,12.4),(5.6,12.3)],tip)
    if lit:c.poly([(6,11.7),(7.5,9.45),(8.4,11.8),(7.45,12.6)],IVORY)
    return c


def flow_gauge(palette,lit):
    c=Art(25,16)
    edge,tip,fill=palette if lit else ('#597491','#92a2b6','#324669')
    # The game blits one column even at zero progress. Keep u=176 blank.
    c.poly([(1.55,5.35),(15.8,5.35),(14.5,1),(24.6,8),(14.5,15),(15.8,10.65),(1.55,10.65),
            (3.2,8)],fill,edge,.7)
    c.line(3.4,8,21,8,tip,1 if lit else .7)
    c.poly([(16.5,4.25),(22,8),(16.5,11.75),(18,8)],edge,tip,.51)
    for i in range(4):
        u=3.7+3*i
        c.line(u,5.6,u+1.8,8,tip,.6)
        c.line(u+1.8,8,u,10.4,tip,.6)
    if lit:c.line(4,7.6,21,7.6,IVORY,.54)
    return c


def furnace(kind):
    c=Art()
    night(c,130+len(kind))
    hot,gem,shade=palette=FURNACES[kind]
    bag(c)
    parchment(c,5,3.72,166,11.72)
    c.glow(30,43,24,25,shade,.68)
    c.glow(124,43,32,27,shade,.64)
    c.ring(30,43,19.5,18.9,'#6c7899',.56)
    c.ring(30,43,21,7,'#877860',.55,-40)
    c.ring(30,43,22.3,20.8,'#846f5d',.63,start=203,stop=338)
    c.ring(30,43,22.3,20.8,'#846f5d',.63,start=28,stop=149)
    for i in range(24):
        a=i*15
        c.line(*point(30,43,19.3,a),*point(30,43,18.1 if i%2 else 16.9,a),
               GOLD if i%3==0 else '#667fa5',.55)
    for y in (23.3,62.8):
        jewel(c,30,y,2,3,hot,gem)
    for x in (10.4,49.5):
        spark(c,x,43,2.14,gem)
    booklet_slot(c,20,34)
    for y in (17,53):one(c,56,y)
    for x in (54.6,73.3):
        c.line(x,34.8,x,51.4,'#8e8064',.47)
        for y in (36,42,48):c.line(x-.55,y,x+.55,y,IVORY,.53)
    c.paste(flue(palette,False),56,36)
    constellation(c,[(76,26),(86,22),(89,25),(98,20),(108,26),(110,23)])
    constellation(c,[(77,55),(82,61),(94,58),(99,63),(110,59)])
    c.ring(124,43,18.6,18.6,'#bf9769',.58)
    c.ring(124,43,20,20,'#576990',.66)
    for i in range(24):
        a=i*15
        if abs(a-270)<21:continue
        c.line(*point(124,43,19.2,a),*point(124,43,17.2,a),GOLD if i%3==0 else '#7690b4',.52)
    for x,y in ((124,23),(124,63)):
        jewel(c,x,y,2.8,4,hot,gem)
    result(c,116,35,12)
    c.paste(flow_gauge(palette,False),79,34)
    # Each oven has its own permanent maker's mark. Only the smaller central
    # flame is the fuel meter. The emblem never shares its silhouette.
    c.glow(156,43,11,19,hot,.24)
    if kind=='furnace':
        c.orb(156,43,7.1,shade,GOLD,.68)
        c.ring(156,43,4.6,4.6,gem,.65)
        for i in range(12):
            a=30*i
            c.line(*point(156,43,8.2,a),*point(156,43,11 if i%3==0 else 9.4,a),gem,.7)
        spark(c,156,43,3.55,gem,IVORY,True)
    elif kind=='blast_furnace':
        for x,y,w in ((156,36,6.4),(151,43,5.9),(161,43,5.9)):
            c.poly([(x-w,y+1),(x-1.8,y-2.2),(x+w,y-.25),(x+1.5,y+3.2)],'#5392b3',gem,.4)
            c.poly([(x-w,y+1),(x+1.5,y+3.2),(x+1.5,y+6.5),(x-w,y+4.3)],shade,FROST,.45)
            c.poly([(x+w,y-.25),(x+1.5,y+3.2),(x+1.5,y+6.5),(x+w,y+3.2)],hot,ICE,.4)
        spark(c,152,35,2.3)
    else:
        for x,y,s in ((153,36,-1),(158,44,1)):
            c.poly([(x+7*s,y-3),(x+2*s,y-4),(x-4*s,y-1),(x-5*s,y+5),(x,y+4),
                    (x+4*s,y+1)],shade,gem,.6)
            c.line(x-5*s,y+5,x+5*s,y-2,GOLD,.71)
        c.stroke([(149,50),(156,52.4),(164,49)],GOLD,.72)
    for y in (24,62):
        spark(c,156,y,2.2,gem)
        c.line(149,y,163,y,'#a6a0a0',.42)
    border(c)
    return [(0,0,c),(176,0,flue(palette,True)),(176,14,flow_gauge(palette,True))]


def flask(c,x,y):
    edge='#8299be'
    c.stroke([(x+5.3,y+2.1),(x+10.7,y+2.1),(x+10.7,y+3.9),(x+9.6,y+3.9),
              (x+9.6,y+6.4),(x+13,y+9.2),(x+13,y+12),(x+10.7,y+14),
              (x+5.3,y+14),(x+3,y+12),(x+3,y+9.2),(x+6.4,y+6.4),
              (x+6.4,y+3.9),(x+5.3,y+3.9),(x+5.3,y+2.1)],edge,.72)
    c.line(x+5.6,y+8.8,x+4.65,y+10.6,edge,.62)
    c.line(x+9.6,y+11.95,x+10.9,y+11.1,edge,.56)


def brew_timer(active):
    c=Art(9,28)
    col=ICE if active else '#6a81ab'
    fill='#48c8ed' if active else '#28395c'
    c.poly([(2.9,.55),(6.1,.55),(6.1,20),(8.5,19.65),(4.5,27.4),(.5,19.65),(2.9,20)],fill,col,.6)
    c.line(4.5,1,4.5,24,col,.68)
    for y in [5.5,11,16.5]:
        c.line(3.1,y,5.9,y,IVORY if active else '#879abc',.53)
    return c


def bubbles():
    c=Art(12,29)
    for x,y,r in [(6,26,2.25),(4,20.5,1.6),(8.7,15.2,2),(3.8,11.2,1.7),
                  (8,6.7,1.44),(3,2.74,.86)]:
        c.orb(x,y,r,'#3184c3',FROST,.51)
        c.orb(x-r*.29,y-r*.31,.31*r,IVORY)
    return c


def fuel_chips(active):
    c=Art(18,4)
    for i in range(6):
        c.rect(i*3+.2,.45,2.6,3.1,IVORY if active else '#5d7097')
        c.rect(i*3+.5,.9,2,2.3,COPPER if active else NIGHT)
        c.rect(i*3+.5,.9,2,.8,AMBER if active else '#3a5279')
    return c


def alchemy():
    c=Art()
    night(c,72)
    parchment(c,5,3.75,166,11.95)
    bag(c,label='alchemy')
    c.glow(145,44,24,24,'#58308d',.59)
    c.ring(145,44,18.3,18.3,'#5c75b5',.6)
    c.ring(145,44,19.8,19.8,'#927958',.43)
    c.ring(145,44,23.5,6.5,'#c1af9a',.48,-27)
    c.line(130,56,161,56,'#ab9264',.9)
    c.line(133,58,158,58,'#f2d495',.55)
    c.stroke([(133,53),(140,43),(140,31),(150,31),(150,43),(157,53)],ICE,1)
    c.poly([(133,53),(137,48),(146,46),(152,47),(157,53),(155,55),(135,55)],
           '#5e61c0',LILAC,.6)
    for i,(x,y) in enumerate([(140,50),(149,49),(145,45),(143,39),(146,35),(145,26),(140,21)]):
        c.orb(x,y,1.05 if i%2==0 else .7,ICE)
    c.oct(138.8,29.3,12.4,3.2,.8,'#75445a',GOLD,.66)
    c.line(139,30.5,151,30.5,'#fff2c9',.39)
    spark(c,158,31,2.8)
    spark(c,132,45,2.2,IVORY)
    c.ring(33,48,20,9,'#826e57',.56,26)
    c.ring(33,48,16,16,'#4b6390',.58)
    c.stroke([(25,33),(25,37),(35,46),(59,46)],GOLD,.8)
    c.stroke([(27.5,33),(27.5,36),(36,44),(59,44)],'#826a51',.54)
    jewel(c,35,46,3,4)
    for s in [5,12,19]:spark(c,35+s,46,1,IVORY)
    moon(c,20,57,4,-.1)
    constellation(c,[(40,22),(46,27),(51,23),(58,30)])
    one(c,17,17)
    for x,y in ((25,22.5),(21.4,27.8),(27.7,28.3)):
        c.poly([(x,y-2.4),(x+2.35,y+1),(x-.3,y+2.4),(x-2.4,y+1.55)],None,'#b1957f',.62)
    one(c,79,17)
    c.line(87,34,87,55,'#a58d6e',1.8)
    c.line(87,34,87,55,'#fff0bb',.5)
    for x in [64,110]:
        c.stroke([(87,50),(x,50)],GOLD,.78)
        c.stroke([(87,53),(x,48),(x,51)],'#5988b9',.63)
    jewel(c,87,48,2.25,3.1)
    for x,y in [(56,51),(79,58),(102,51)]:
        one(c,x,y)
        flask(c,x,y)
    c.paste(fuel_chips(False),60,44)
    c.paste(brew_timer(False),97,16)
    for x in [63.5,74.5]:
        c.line(x,19,x,42,'#839fc5',.47)
    c.ring(69,42,5.5,1.15,'#c69a74',.46)
    border(c)
    return [(0,0,c),(176,0,brew_timer(True)),(185,0,bubbles()),(176,29,fuel_chips(True))]


def fault():
    c=Art(28,21)
    c.orb(14,10.5,9.62,'#29192f','#ffbf8c',.86)
    c.orb(14,10.5,8.24,None,'#b4515a',.73)
    for s in (-1,1):
        c.line(14-5*s,5.4,14+5*s,15.6,'#e04d4a',3.2)
        c.line(14-5*s,5.4,14+5*s,15.6,'#ffe2c7',1.04)
    return c


def inscription(on):
    # AnvilScreen draws the actual EditBox text in white at (62,24).
    c=Art(110,16)
    a,b=(FROST,GOLD) if on else ('#536687','#6c7794')
    c.oct(.5,.5,109,15,1.75,'#091129' if on else '#202f4e',a,.72)
    for i in (1,108):
        c.line(i,5,i,11,b,.67)
    c.line(4,14.8,106,14.8,b,.5)
    return c


def anvil():
    c=Art()
    night(c,98)
    bag(c,label='anvil')
    parchment(c,56,3.7,115,12.3)
    c.glow(31,26,25,18,'#774e73',.57)
    c.ring(32,24,19.7,19.7,'#677aac',.51)
    c.ring(32,24,17.7,17.7,'#a58464',.5)
    c.ring(32,25,25,9,'#6271a7',.5,-26)
    # Moonsteel anvil in silhouette, star hammer forging its horn.
    c.poly([(13,22),(42,22),(43,25),(39,29),(37,33),(43,37),(42,39),(20,39),(19,37),
            (25,33),(24,29),(18,27)],'#365380',IVORY,.67)
    c.poly([(14,23),(43,23),(39,28),(25,28),(18,26)],'#7aa0cb')
    c.line(14,22.5,42,22.5,ICE,1)
    c.line(20,37.6,42,37.6,GOLD,1.3)
    c.line(35,17,23,7,'#bb8e61',2)
    c.poly([(29,19),(36,10),(41,13),(35,22)],'#6e80a6',ICE,.85)
    c.line(33,20,39,12,GOLD,1)
    jewel(c,31,32,2.3,3.33)
    spark(c,31,21,4,AMBER,IVORY,True)
    for x,y in [(24,16),(24,21),(33,8),(43,19),(48,26)]:spark(c,x,y,1.19,ICE)
    one(c,27,47)
    one(c,76,47)
    c.line(52,55,66,55,GOLD,1.69)
    c.line(59,48,59,62,GOLD,1.69)
    jewel(c,59,55,2.33,2.33)
    trail(c,99,55,27)
    result(c,134,47,11.3)
    constellation(c,[(158,56),(166,51),(164,47),(169,42)])
    constellation(c,[(7,49),(14,52),(13,60),(22,64)])
    c.line(69,80,169,80,'#394869',.5)
    border(c)
    return [(0,0,c),(176,0,fault()),(0,166,inscription(True)),(0,182,inscription(False))]


def grindstone():
    c=Art()
    night(c,43)
    bag(c)
    parchment(c,5,3.8,128,11.94)
    constellation(c,[(132,19),(137,8),(150,11),(158,6),(163,15)])
    c.glow(27,43,19,22,'#4471af',.46)
    c.ring(27,43,19.1,19.1,'#ad8b5d',.57)
    c.orb(27,43,16,'#495c89',ICE,.66)
    c.orb(27,43,13,'#283e68','#91add0',.8)
    c.orb(27,43,9.5,'#435780',GOLD,.65)
    for i in range(12):
        a=i*30
        c.line(*point(27,43,9.7,a),*point(27,43,15.6,a+16),'#a2b1ce',.88)
    c.poly([(15,65),(24,42),(29,42),(39,65)],'#2e4366',IVORY,.94)
    c.line(13,65,41,65,GOLD,1.2)
    jewel(c,27,43,4,6)
    for i in (-1,1):
        c.stroke([(67,42-11*i),(72,42-11*i),(78,42),(92,42)],'#ab9c81',.58)
    for x,y in [(49,19),(49,40)]:one(c,x,y)
    c.ring(83,42,7,10,GOLD,.5)
    c.ring(83,42,10,4,ICE,.42,40)
    spark(c,83,42,5.5,FROST,IVORY,True)
    trail(c,94,42,25)
    c.ring(137,42,18.4,18.4,'#937761',.69)
    c.ring(137,42,20,20,'#596e98',.67)
    c.ring(137,42,25,9,'#496693',.6,-37)
    for a in (0,90,180):spark(c,*point(137,42,18.5,a),2.4,IVORY)
    result(c,129,34)
    border(c)
    return [(0,0,c),(176,0,fault())]


def shulker():
    c=Art(176,167)
    night(c,230)
    parchment(c,5,3.7,166,12,mark=False)
    x,y=160,9.6
    c.poly([(x-6.8,y),(x-3,y-3.6),(x+2.9,y-3.6),(x+6.8,y),(x+2.9,y+3.6),(x-3,y+3.6)],'#493672',INK,.6)
    c.orb(x,y,3,LILAC,IVORY,.46)
    c.orb(x,y,1.75,INK)
    c.orb(x+.3,y-.5,.76,ICE)
    slots(c,8,18,9,3,'chest')
    for x in (4.48,171.36):
        for y in (26,44,62):jewel(c,x,y,1.18,2.4,'#704fb9','#ccb0f2')
    bag(c)
    border(c)
    return [(0,0,c)]


def hopper():
    c=Art(176,133)
    night(c,406)
    bag(c,y=51)
    parchment(c,5,3.6,166,12.1)
    slots(c,44,20,5,1,'chest')
    for x in (24,152):
        c.glow(x,26,16,11,'#4783bb',.34)
        c.poly([(x-10,19),(x+10,19),(x+10,22),(x+3,29),(x+3,33),(x-3,35),(x-3,29),(x-10,22)],
               '#375680',ICE,.57)
        c.line(x-9,22,x+9,22,GOLD,1)
        c.poly([(x-8,23),(x+7,23),(x+2.2,27),(x-2.8,27)],'#637dab')
        c.stroke([(x-3.9,24.6),(x,29),(x+3.9,24.6)],ICE,.76)
        c.line(x,29,x,31,FROST,1)
        for sign in (1,-1):spark(c,x+sign*13,26,1.39,GOLD)
    border(c)
    return [(0,0,c)]


def dispenser():
    c=Art()
    night(c,58)
    bag(c)
    parchment(c,5,3.65,166,11.64)
    slots(c,62,17,3,3,'chest')
    for x,s in ((32,-1),(144,1)):
        c.glow(x,43,24,24,'#6b548f',.44)
        for d,col in ((20,'#796a60'),(18,'#99afcd'),(12,'#465c83'),(7,'#bd9781')):
            c.ring(x,43,d,d,col,.61)
        for i in range(4):
            a=i*90
            c.line(*point(x,43,15,a),*point(x,43,22,a),GOLD,.69)
            spark(c,*point(x,43,20,a),1.95,ICE)
        c.line(x-15*s,52,x+12*s,32,GOLD,1.33)
        c.poly([(x+13*s,31),(x+4*s,33),(x+10*s,39)],FROST,ICE,.67)
        for i in range(3):
            u,v=x-s*(7+i*3),46+i*2
            c.stroke([(u-3*s,v-4),(u,v+1),(u+s,v+5)],IVORY,.74)
    border(c)
    return [(0,0,c)]
