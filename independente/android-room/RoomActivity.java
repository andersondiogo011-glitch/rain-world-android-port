package local.watcher.roomprobe;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;
import android.widget.*;
import android.content.Context;
import java.io.*;
import org.json.*;

public final class RoomActivity extends Activity {
    private int selected;
    private JSONArray doors;
    private String roomName;
    private Button enter;
    private final java.util.Map<String,JSONObject> rooms = new java.util.HashMap<>();
    private int[] tops, heights;
    private boolean following;
    private FrameView frame;
    private TextView label;
    private JSONArray cameras;
    private boolean overlay, leftHeld, rightHeld, jumpQueued;
    private LinearLayout movement;
    private RoomMotion motion;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            for (String name : new String[]{"wora_start","wora_desert11","wora_desert3x"}) rooms.put(name,readRoom(name));
            roomName = state == null ? "wora_start" : state.getString("room","wora_start");
            JSONObject room = rooms.get(roomName);
            configureRoom(room);
            selected = state == null ? 0 : state.getInt("camera");
            following = state == null || state.getBoolean("following", true);
            overlay = state != null && state.getBoolean("overlay");
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setFitsSystemWindows(true);
            label = new TextView(this);
            label.setGravity(android.view.Gravity.CENTER);
            label.setTextSize(19);
            page.addView(label);
            CheckBox collision = new CheckBox(this);
            collision.setText("Sobrepor terreno");
            collision.setChecked(overlay);
            page.addView(collision);
            collision.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton button, boolean checked) {
                    overlay = checked;
                    frame.invalidate();
                }
            });
            frame = new FrameView(this, room);
            page.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));
            if (state != null) {
                motion.atMouth = state.getBoolean("atMouth");
                motion.speedY = state.getFloat("speedY");
                motion.grounded = state.getBoolean("grounded");
                motion.x = state.getFloat("playerX", motion.x);
                motion.feet = state.getFloat("playerFeet", motion.feet);
            }
            movement = new LinearLayout(this);
            page.addView(movement);
            movement.setMotionEventSplittingEnabled(true);
            addControl("◀", -1);
            addControl("▶", 1);
            addControl("Pular", 0);
            enter = new Button(this);
            enter.setText("Entrar");
            movement.addView(enter,new LinearLayout.LayoutParams(0,-2,1));
            enter.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { JSONObject door = nearestDoor(); if (door != null) changeRoom(door.optString("target"),door); }
            });
            LinearLayout nav = new LinearLayout(this);
            page.addView(nav);
            for (final int direction : new int[]{-1, 1}) {
                Button button = new Button(this);
                button.setText(direction < 0 ? "Anterior" : "Próxima");
                nav.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
                button.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    following = false;
                    leftHeld = rightHeld = jumpQueued = false;
                    selected = (selected + direction + cameras.length()) % cameras.length();
                    updateCamera();
                }});
            }
            Button restart = new Button(this);
            restart.setText("Reiniciar queda");
            nav.addView(restart, new LinearLayout.LayoutParams(0,-2,1));
            restart.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    changeRoom("wora_start",null);
                }
            });
            setContentView(page);
            updateCamera();
        } catch (IOException | JSONException e) {
            TextView error = new TextView(this);
            error.setText("Falha ao ler WORA_START: " + e.getMessage());
            setContentView(error);
        }
    }

    private JSONObject readRoom(String name) throws IOException, JSONException {
        try (BufferedReader input = new BufferedReader(new InputStreamReader(getAssets().open(name+".json"), "UTF-8"))) {
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = input.readLine()) != null) text.append(line);
            return new JSONObject(text.toString());
        }
    }

    private void configureRoom(JSONObject room) throws JSONException {
        doors = room.getJSONArray("doors");
            cameras = room.getJSONArray("cameras");
            tops = new int[cameras.length()];
            heights = new int[tops.length];
            for (int i=0; i<tops.length; i++) {
                JSONObject camera = cameras.getJSONObject(i);
                tops[i] = camera.getInt("y");
                heights[i] = camera.getInt("height");
            }
    }

    private JSONObject nearestDoor() {
        JSONObject closest = null;
        float best = Float.MAX_VALUE;
        for (int i=0;i<doors.length();i++) {
            JSONObject d = doors.optJSONObject(i);
            int x=d.optInt("x"), y=d.optInt("y");
            if (!motion.nearDoor(x,y)) continue;
            // On the lower platform the internal pipe and the room exit both fall within reach.
            if (!d.has("toX")) return d;
            float dx=motion.x-x-.5f, dy=motion.feet-y-.5f;
            float distance=dx*dx+dy*dy;
            if (distance<best) { closest=d; best=distance; }
        }
        return closest;
    }

    private int playerCamera() {
        if (!roomName.equals("wora_desert3x")) return motion.cameraFor(selected,tops,heights);
        float x=motion.x*20, y=(motion.feet-RoomMotion.BODY/2)*20;
        int best=selected;
        float score=Float.MAX_VALUE;
        for (int i=0;i<cameras.length();i++) {
            JSONObject c=cameras.optJSONObject(i);
            float dx=Math.abs(x-c.optInt("x")-c.optInt("width")/2f);
            float dy=Math.abs(y-c.optInt("y")-c.optInt("height")/2f);
            if (i==selected && dx<c.optInt("width")/2-16 && dy<c.optInt("height")/2-16) return i;
            float distance=Math.max(dx/(c.optInt("width")/2f),dy/(c.optInt("height")/2f));
            if (distance<score) { best=i; score=distance; }
        }
        return best;
    }

    private void changeRoom(String name, JSONObject door) {
        JSONObject room = rooms.get(name);
        try {
            String previous = roomName;
            configureRoom(room);
            roomName = name;
            frame.loadTerrain(room);
            if (door != null) {
                if (door.has("toX")) motion.arrive(door.getInt("toX"),door.getInt("toY"));
                else {
                    JSONObject back=null;
                    for (int i=0;i<doors.length();i++)
                        if (previous.equals(doors.getJSONObject(i).getString("target"))) back=doors.getJSONObject(i);
                    if (back==null) throw new JSONException("Conexão sem retorno");
                    motion.arrive(back.getInt("x"),back.getInt("y"));
                }
            }
            selected = 0;
            selected = playerCamera();
            following = true;
            leftHeld = rightHeld = jumpQueued = false;
            frame.accumulator = 0;
            frame.lastFrame = 0;
            updateCamera();
        } catch (JSONException error) {
            label.setText("Falha ao carregar " + name);
        }
    }

    private void addControl(String title, final int action) {
        Button button = new Button(this);
        button.setText(title);
        button.setContentDescription(action == -1 ? "Esquerda" : action == 1 ? "Direita" : "Pular");
        movement.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
        button.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent event) {
                int type = event.getActionMasked();
                if (type == MotionEvent.ACTION_DOWN || type == MotionEvent.ACTION_UP || type == MotionEvent.ACTION_CANCEL) {
                    boolean down = type == MotionEvent.ACTION_DOWN;
                    if (action < 0) leftHeld = down;
                    else if (action > 0) rightHeld = down;
                    else if (down) jumpQueued = true;
                    v.setPressed(down);
                    if (type == MotionEvent.ACTION_UP) v.performClick();
                }
                return true;
            }
        });
    }

    @Override protected void onPause() {
        super.onPause();
        leftHeld = rightHeld = jumpQueued = false;
        if (frame != null) frame.lastFrame = 0;
    }

    private void updateCamera() {
        movement.setVisibility(following ? View.VISIBLE : View.GONE);
        label.setText(roomName.toUpperCase(java.util.Locale.ROOT) + "  ·  câmera " + (selected + 1) + "/" + cameras.length());
        try (InputStream image = getAssets().open(roomName+"-camera" + (selected + 1) + ".png")) {
            frame.background = BitmapFactory.decodeStream(image);
        } catch (IOException e) {
            frame.background = null;
            label.setText("Imagem indisponível · câmera " + (selected + 1));
        }
        frame.invalidate();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("room",roomName);
        out.putInt("camera", selected);
        out.putBoolean("overlay", overlay);
        out.putBoolean("following", following);
        if (motion != null) {
            out.putBoolean("atMouth",motion.atMouth);
            out.putFloat("speedY", motion.speedY);
            out.putBoolean("grounded", motion.grounded);
            out.putFloat("playerX", motion.x);
            out.putFloat("playerFeet", motion.feet);
        }
    }

    private final class FrameView extends View {
        private Bitmap terrain;
        private Bitmap background;
        private long lastFrame;
        private double accumulator;
        private final Paint paint = new Paint();
        private final int[] colors = {0xff142130, 0xffa5b4b0, 0xffe5c16d, 0xff73d7c0, 0xffd17eb4};
        FrameView(Context context, JSONObject room) throws JSONException {
            super(context);
            loadTerrain(room);
        }

        void loadTerrain(JSONObject room) throws JSONException {
            int w = room.getInt("width"), h = room.getInt("height");
            JSONArray tiles = room.getJSONArray("tiles");
            int[] pixels = new int[w*h];
            int[] grid = new int[w*h];
            for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
                int t = tiles.getInt(x*h+y);
                grid[x*h+y] = t;
                pixels[y*w+x] = t == 0 ? 0 : t >= 0 && t < colors.length ? colors[t] : 0xffffffff;
            }
            motion = new RoomMotion(w,h,grid);
            terrain = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
        }

        @Override protected void onDraw(Canvas c) {
            if (following) {
                long now = System.nanoTime();
                if (lastFrame != 0) accumulator += Math.min(.08, (now-lastFrame)*1e-9);
                lastFrame = now;
                while (accumulator >= 1.0/60) {
                    motion.step((rightHeld ? 1 : 0) - (leftHeld ? 1 : 0), jumpQueued);
                    jumpQueued = false;
                    accumulator -= 1.0/60;
                }
                int nextCamera = playerCamera();
                if (nextCamera != selected) {
                    selected = nextCamera;
                    updateCamera();
                }
            }
            JSONObject camera = cameras.optJSONObject(selected);
            float width = camera.optInt("width"), height = camera.optInt("height");
            float scale = Math.min(getWidth()/width, getHeight()/height);
            float left = (getWidth()-width*scale)/2, top = (getHeight()-height*scale)/2;
            c.drawColor(0xff080c10);
            c.save();
            c.clipRect(left, top, left+width*scale, top+height*scale);
            if (background != null) {
                paint.setAlpha(255);
                c.drawBitmap(background, null, new RectF(left, top, left+width*scale, top+height*scale), paint);
            }

            paint.setAlpha(background == null ? 255 : 112);
            c.translate(left-camera.optInt("x")*scale, top-camera.optInt("y")*scale);
            c.scale(20*scale, 20*scale);
            paint.setFilterBitmap(false);
            if (overlay || background == null) c.drawBitmap(terrain, null, new RectF(0,0,terrain.getWidth(),terrain.getHeight()), paint);
            if (following) {
                boolean near = nearestDoor()!=null;
                if (enter.isEnabled()!=near) enter.setEnabled(near);
                paint.setColor(0xff67ffcc);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(.18f);
                for (int i=0;i<doors.length();i++) {
                    JSONObject d=doors.optJSONObject(i);
                    paint.setColor(d.has("toX") ? 0xff90beff : 0xff67ffcc);
                    c.drawCircle(d.optInt("x")+.5f,d.optInt("y")+.5f,.72f,paint);
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xffffdf80);
                c.drawRoundRect(motion.x-RoomMotion.HALF, motion.feet-RoomMotion.BODY,
                    motion.x+RoomMotion.HALF, motion.feet, .25f, .25f, paint);
                paint.setColor(0xff27252b);
                c.drawCircle(motion.x+.12f,motion.feet-.9f,.08f,paint);
                paint.setColor(0xffffffff);
                postInvalidateOnAnimation();
            }
            c.restore();
        }
    }
}
