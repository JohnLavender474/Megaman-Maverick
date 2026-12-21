"""Render a gameplay GIF from a scenario file. See README.md.

Usage: python3 gameplay_gif.py <scenario.py> <out_dir> [--png-every N] [--scale S]
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gifkit.scene import run_scenario  # noqa: E402


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    ap.add_argument('scenario')
    ap.add_argument('out_dir')
    ap.add_argument('--png-every', type=int, default=0, help='also save every Nth GIF frame as PNG')
    ap.add_argument('--scale', type=float, default=1.0, help='1 = game px (512x448); 0.5 = NES px (256x224)')
    a = ap.parse_args(argv)
    gif, md = run_scenario(os.path.abspath(a.scenario), a.out_dir, a.png_every, a.scale)
    print(gif)
    print(md)


if __name__ == '__main__':
    main()
