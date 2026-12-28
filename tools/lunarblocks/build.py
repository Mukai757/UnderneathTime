"""Build the original lunar block pack after any other base/resource generators.
Python 3.10+, Pillow. Run from any directory with python path/to/build.py.
"""
import argparse

from shape import Pack
from sanctum import sanctuary
from scenery import scenery
from works import machinery
from checks import readback, validate


def create():
    pack=Pack()
    sanctuary(pack)
    scenery(pack)
    machinery(pack)
    return pack


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check',action='store_true',help='regenerate in memory, compare with files on disk')
    parser.add_argument('--lint',action='store_true',help='test generated assets without reading or writing the working tree')
    opts=parser.parse_args()
    pack=create()
    validate(pack,show=True)
    if not opts.lint:
        if not opts.check:pack.dump()
        readback(pack)


if __name__=='__main__':main()
