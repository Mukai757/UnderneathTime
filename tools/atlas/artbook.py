"""Shared, read-only artwork embedding for the four illustrated offline handbooks."""
from pathlib import Path
from functools import lru_cache
from base64 import b64encode
from io import BytesIO
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
GALLERY = ROOT/'src/main/resources/assets/underneathtime'
ART = [ROOT/'docs/observatory.png', GALLERY/'textures/gui/miniatures.png']


def as_uri(img, codec='WEBP', **kwargs):
    out=BytesIO()
    img.save(out,format=codec,**kwargs)
    return 'data:image/'+codec.lower()+';base64,'+b64encode(out.getvalue()).decode('ascii')


@lru_cache(maxsize=1)
def paint():
    """Preserve the proportions and pixels of the shared illustrations at native resolution."""
    encoded=[]
    for p in ART:
        with Image.open(p)as img:
            encoded.append(as_uri(img,quality=86,method=5))
    return ':root{--nocturne:url("'+encoded[0]+'");--folio:url("'+encoded[1]+'")}\n'+(HERE/'motifs.css').read_text(encoding='utf8')


def include(template):
    marker='/*__LUNAR_BOOK__*/'
    assert template.count(marker)==1
    return template.replace(marker,paint())
