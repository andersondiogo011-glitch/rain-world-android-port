using System;
using UnityEditor;
using UnityEngine;

public class WatcherRoomProbe : EditorWindow
{
    [Serializable] private class CameraFrame { public int x, y, width, height; }
    [Serializable] private class Room { public string name; public int width, height; public int[] tiles; public CameraFrame[] cameras; }
    private Room room;
    private Texture2D terrain;
    private int selected;

    [MenuItem("Rain World/WORA_START")]
    public static void Open() { GetWindow<WatcherRoomProbe>("WORA_START"); }

    private void OnEnable()
    {
        var data = Resources.Load<TextAsset>("WoraStart/room");
        if (data == null) return;
        room = JsonUtility.FromJson<Room>(data.text);
        terrain = new Texture2D(room.width, room.height, TextureFormat.RGBA32, false);
        terrain.filterMode = FilterMode.Point;
        terrain.hideFlags = HideFlags.HideAndDontSave;
        var colors = new[] {Color.black, Color.gray, Color.yellow, Color.cyan, Color.magenta};
        for (int x = 0; x < room.width; x++)
        for (int y = 0; y < room.height; y++)
        {
            int tile = room.tiles[x * room.height + y];
            terrain.SetPixel(x, room.height - 1 - y, tile >= 0 && tile < colors.Length ? colors[tile] : Color.white);
        }
        terrain.Apply();
    }

    private void OnDisable() { if (terrain != null) DestroyImmediate(terrain); }

    private void OnGUI()
    {
        if (terrain == null) { GUILayout.Label("Import WORA_START using tools/import_room.py."); return; }
        selected = EditorGUILayout.IntSlider("Camera", selected + 1, 1, room.cameras.Length) - 1;
        var frame = room.cameras[selected];
        GUILayout.Label($"{room.width} × {room.height} tiles     Camera ({frame.x}, {frame.y})");
        Rect area = GUILayoutUtility.GetRect(1, 1, GUILayout.ExpandWidth(true), GUILayout.ExpandHeight(true));
        float scale = Mathf.Min(area.width / room.width, area.height / room.height);
        var map = new Rect(area.center.x - room.width * scale / 2, area.y, room.width * scale, room.height * scale);
        GUI.DrawTexture(map, terrain);
        float pixels = scale / 20f;
        var box = new Rect(map.x + frame.x * pixels, map.y + frame.y * pixels, frame.width * pixels, frame.height * pixels);
        Handles.BeginGUI();
        Handles.DrawSolidRectangleWithOutline(box, new Color(0, 1, 0, 0.08f), Color.green);
        Handles.EndGUI();
    }
}
