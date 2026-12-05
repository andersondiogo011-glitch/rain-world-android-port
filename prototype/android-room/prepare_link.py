"""Resolve the reciprocal WORA shortcut in the original world and room files."""
import json
import struct
import sys
from collections import deque
from pathlib import Path
from zipfile import ZipFile

rooms = ['wora_start', 'wora_desert11', 'wora_desert3x']
base = 'mods/watcher/world/'
with ZipFile(sys.argv[1]) as z:
    world = z.read(base+'wora/world_wora.txt').decode().lower().splitlines()
    for name in rooms:
        links, = [s.split(' : ')[1].split(', ') for s in world if s.startswith(name+' : ')]
        prefix = base+'wora-rooms/'+name
        lines = z.read(prefix+'.txt').decode().splitlines()
        w,h = map(int, lines[1].split('|')[0].split('*'))
        grid = [list(map(int,t.split(','))) for t in lines[11].strip('|').split('|')]
        assert len(grid)==w*h
        ends = [divmod(i,h) for i,t in enumerate(grid) if 4 in t[1:]]
        doors = []
        for slot, other in enumerate(links):
            if other not in rooms:
                continue
            root = sorted(ends)[slot]
            seen = {root}
            queue = deque([root])
            mouths = []
            while queue:
                x,y = queue.popleft()
                if grid[x*h+y][0]==4:
                    mouths.append((x,y))
                    continue
                for dx,dy in [(0,-1),(0,1),(-1,0),(1,0)]:
                    a,b = x+dx,y+dy
                    if 0<=a<w and 0<=b<h and (a,b) not in seen and 3 in grid[a*h+b][1:]:
                        queue.append((a,b))
                        seen.add((a,b))
            (x,y), = mouths
            doors.append(dict(x=x,y=y,target=other))
            print(name, root, '->', (x,y), '->',other)
        if name == 'wora_desert11':
            tunnels = {divmod(i,h) for i,t in enumerate(grid) if 3 in t[1:]}
            while tunnels:
                group = [tunnels.pop()]
                mouths = []
                for x,y in group:
                    if grid[x*h+y][0] == 4:
                        mouths.append((x,y))
                    adjacent = tunnels.intersection(((x-1,y),(x+1,y),(x,y-1),(x,y+1)))
                    tunnels.difference_update(adjacent)
                    group.extend(adjacent)
                if len(mouths)==2:
                    for (x,y),(tx,ty) in zip(mouths,reversed(mouths)):
                        doors.append(dict(x=x,y=y,target=name,toX=tx,toY=ty))
        cameras = []
        for i,pair in enumerate(lines[3].split('|'),1):
            cx,cy = map(int,pair.split(','))
            with z.open(prefix+'_'+str(i)+'.png') as png:
                cw,ch = struct.unpack('>II',png.read(24)[16:])
            cameras.append(dict(x=cx,y=cy,width=cw,height=ch))
        data = dict(name=name,width=w,height=h,tiles=[t[0] for t in grid],cameras=cameras,
                    doors=doors)
        Path(sys.argv[2],name+'.json').write_text(json.dumps(data,separators=(',',':')))
