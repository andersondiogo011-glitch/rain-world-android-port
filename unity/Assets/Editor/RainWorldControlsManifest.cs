#if UNITY_ANDROID
using System.IO;
using System.Linq;
using System.Xml.Linq;
using UnityEditor.Android;
using UnityEditor.Build;

public sealed class RainWorldControlsManifest : IPostGenerateGradleAndroidProject
{
    public int callbackOrder => 100;

    public void OnPostGenerateGradleAndroidProject(string path)
    {
        var file = Path.Combine(path, "src/main/AndroidManifest.xml");
        var document = XDocument.Load(file);
        XNamespace android = "http://schemas.android.com/apk/res/android";
        var activityNames = document.Descendants("activity")
            .Attributes(android + "name").ToList();
        const string controlsActivity = "org.rainworld.port.RainWorldActivity";
        if (activityNames.Any(name => name.Value == controlsActivity))
            return;
        var unity = activityNames.SingleOrDefault(name =>
            name.Value == "com.unity3d.player.UnityPlayerActivity");
        if (unity == null)
            throw new BuildFailedException("UnityPlayerActivity missing from " + file);
        unity.Value = controlsActivity;
        foreach (var target in document.Descendants("activity-alias").Attributes(android + "targetActivity"))
            if (target.Value == "com.unity3d.player.UnityPlayerActivity")
                target.Value = controlsActivity;
        document.Save(file);
    }
}
#endif
