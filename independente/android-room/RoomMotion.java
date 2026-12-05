package local.watcher.roomprobe;

// World coordinates are in tiles, with Y increasing down the room file.
final class RoomMotion {
    final int width, height;
    final int[] tiles;
    float x, feet, speedY;
    boolean grounded, atMouth;
    static final float HALF = .32f, BODY = 1.2f;

    RoomMotion(int width, int height, int[] tiles) {
        this.width = width;
        this.height = height;
        this.tiles = tiles;
        restart();
    }

    void restart() {
        atMouth = false;
        x = 23.5f;
        feet = 10f;
        speedY = 0;
        grounded = false;
    }

    int cameraFor(int current, int[] tops, int[] heights) {
        float center = (feet - BODY/2) * 20;
        while (current+1 < tops.length && center >= tops[current]+heights[current]-14) current++;
        while (current > 0 && center <= tops[current]+14) current--;
        return current;
    }

    boolean nearDoor(int col,int row) {
        return Math.abs(x-col-.5f)<=2.5f && Math.abs(feet-row-.5f)<=2.6f;
    }

    void arrive(int col,int row) {
        // Place the test body just outside the shortcut on its exposed side.
        atMouth = true;
        x = col+.5f;
        feet = row-.7f;
        if (tile(col-1,row)==0 || tile(col+1,row)==0) {
            x += tile(col-1,row)==0 ? -2 : 2;
            feet = row+.9f;
        }
        speedY = 0;
        grounded = false;
    }

    private int tile(int x, int y) {
        return x < 0 || x >= width || y < 0 || y >= height ? 1 : tiles[x*height+y];
    }

    private boolean solid(float px, float py) {
        int col = (int)Math.floor(px), row = (int)Math.floor(py);
        int kind = tile(col, row);
        if (kind != 2) return kind == 1;
        boolean left = tile(col-1, row) == 1;
        boolean floor = tile(col, row+1) == 1;
        float u = px-col, v = py-row;
        if (floor) return v >= (left ? u : 1-u);
        return v <= (left ? 1-u : u);
    }

    private boolean blocked(float cx, float bottom) {
        for (int i = 0; i <= 4; i++) {
            float y = bottom - BODY*i/4;
            if (solid(cx-HALF,y) || solid(cx+HALF,y) || solid(cx,y)) return true;
        }
        return false;
    }

    void step(int direction, boolean jump) {
        if (atMouth && direction == 0 && !jump) return;
        atMouth = false;
        if (jump && grounded) { speedY = -.34f; grounded = false; }
        float nx = x + direction*.105f;
        if (!blocked(nx,feet)) x = nx;
        else if (grounded && !blocked(nx,feet-.12f)) { x = nx; feet -= .12f; }
        speedY = Math.min(.5f, speedY+.015f);
        float dy = speedY;
        if (grounded && dy > 0) dy = Math.max(.14f,dy);
        grounded = false;
        for (int i = 0; i < 12; i++) {
            float next = feet + dy/12;
            boolean platform = dy > 0 && (int)Math.floor(feet) < (int)Math.floor(next)
                && tile((int)Math.floor(x),(int)Math.floor(next)) == 3;
            if (platform || blocked(x,next)) {
                grounded = dy > 0;
                speedY = 0;
                break;
            }
            feet = next;
        }
    }
}
