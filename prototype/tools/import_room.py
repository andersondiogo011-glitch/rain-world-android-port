"""Import the Watcher start room into the Unity diagnostic scene."""
import argparse
import json
import struct
from pathlib import Path
from zipfile import ZipFile

PREFIX = 'mods/watcher/world/wora-rooms/wora_start'
OUTPUT = Path(__file__).resolve().parents[1] / 'Assets' / 'RoomProbe' / 'Resources' / 'WoraStart'


def import_room(path):
    with ZipFile(path) as archive:
        lines = archive.read(PREFIX + '.txt').decode('utf-8-sig').splitlines()
        width, height = map(int, lines[1].split('|')[0].split('*'))
        tiles = [int(cell.split(',')[0]) for cell in lines[11].rstrip('|').split('|')]
        if len(tiles) != width * height:
            raise ValueError('Terrain dimensions do not match cell count')
        cameras = []
        for index, pair in enumerate(lines[3].split('|'), start=1):
            x, y = map(int, pair.split(','))
            png = archive.read(f'{PREFIX}_{index}.png')
            if not png.startswith(b'\x89PNG\r\n\x1a\n') or png[12:16] != b'IHDR':
                raise ValueError(f'Invalid PNG for camera {index}')
            w, h = struct.unpack('>II', png[16:24])
            cameras.append(dict(x=x, y=y, width=w, height=h))
        room = dict(name=lines[0], width=width, height=height, tiles=tiles, cameras=cameras)
        OUTPUT.mkdir(parents=True, exist_ok=True)
        (OUTPUT / 'room.json').write_text(json.dumps(room, separators=(',', ':')) + '\n')
        return room


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('archive', type=Path)
    room = import_room(parser.parse_args().archive)
    print(room['name'], len(room['tiles']), 'tiles,', len(room['cameras']), 'cameras')
