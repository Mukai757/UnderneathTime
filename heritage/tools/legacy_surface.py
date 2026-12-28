"""Read only the selected 1.9.4 VoxelMap terrain tiles. No save/NBT is assumed."""
from pathlib import Path
import numpy as np
from collections import Counter

HERE=Path(__file__).resolve().parent.parent
SUBJECTS={
    'west':(-201,157,-77,315),
    'round':(451,190,633,352),
    'cross':(652,125,871,294),
    'balloon':(811,317,918,468),
}
class Site:
    def __init__(self,name):
        self.x1,self.z1,self.x2,self.z2=SUBJECTS[name]
        with np.load(HERE/'surface.npz',allow_pickle=False) as src: self.data=src[name]
    def grid(self,bbox=None):
        if not bbox:return self.data
        x,z,r,b=bbox
        assert self.x1<=x<=r<=self.x2 and self.z1<=z<=b<=self.z2
        return self.data[z-self.z1:b-self.z1+1,x-self.x1:r-self.x1+1]
    def summary(self,bbox=None,n=20,off=0):
        g=self.grid(bbox).reshape(-1,17)
        print(Counter(tuple(map(int,(v[off],v[off+2],v[off+1]>>4))) for v in g if v[off]).most_common(n))
    def line(self,x,z,k=1,delta=(1,0),off=0):
        d={}
        for i in range(k):
            xx,zz=x+i*delta[0],z+i*delta[1]
            v=self.data[zz-self.z1,xx-self.x1]
            here=tuple(int(n) for n in (v[off],v[off+2],v[off+1]>>4))
            if d.get('id')!=here:
                if d: print(d['start'],end=':'+d['value']+' ')
                d={'id':here,'start':xx if delta[0] else zz,'value':'%d/%d/%d'%here}
        print(d['start'],end=':'+d['value']+'\n')
    def cells(self,bbox=None,off=0):
        x,z,r,b=bbox or (self.x1,self.z1,self.x2,self.z2)
        g=self.grid(bbox)
        for j in range(b-z+1):
            for i in range(r-x+1):
                a=g[j,i]
                yield x+i,z+j,int(a[off]),int(a[off+2]),int(a[off+1]>>4)
