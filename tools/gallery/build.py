"""Rebuild an offline visitor book. Python 3.10+, Pillow (WebP), NumPy."""
import argparse
from pathlib import Path
from PIL import Image
import re

from catalog import HERE,MOD,make,verify,compact,text,as_uri
from instruments import ring,podium

PAGE = HERE/'时空深渊星图画册.html'
SKY = MOD/'docs/observatory.png'


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--check',action='store_true',help='compare all art and code with the built HTML')
    args=p.parse_args()
    with Image.open(SKY)as photo:
        data=as_uri(photo,quality=91,method=6)
    css=':root{--night:url("'+data+'")}\n'+text(HERE/'folio.css')
    db=make()
    stats=verify(db)
    body=text(HERE/'gallery.html')
    for marker,value in {
        '/*SKY*/':css,'<!--DIAL-->':ring(),'<!--STAND-->':podium(),
        '/*ARCHIVE*/':compact(db).replace('<',r'\u003c'),
        '/*ENGINE*/':text(HERE/'lens.js'),'/*APP*/':text(HERE/'viewer.js')
    }.items():
        assert body.count(marker)==1
        body=body.replace(marker,value)
    assert 'file:///'not in body and 'C:\\'not in body and 'D:\\'not in body
    assert not re.search(r'\b(?:src|href)="https?://',body)
    if args.check:
        assert text(PAGE)==body,'Stale illustration or gallery page. Build again.'
    else:
        PAGE.write_text(body,encoding='utf8',newline='\n')
    print('Verified',stats)
    print(PAGE.name,len(body.encode())//1024,'KiB')


if __name__=='__main__':
    main()

