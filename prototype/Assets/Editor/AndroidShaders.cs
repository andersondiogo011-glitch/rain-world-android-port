using System;
using System.IO;
using System.Linq;
using UnityEditor;
using UnityEditor.Rendering;
using UnityEngine;
using UnityEngine.Rendering;

public static class AndroidShaders
{
    public static void Build()
    {
        if (EditorUserBuildSettings.activeBuildTarget != BuildTarget.Android)
            throw new InvalidOperationException("Launch Unity with -buildTarget Android.");
        PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
        PlayerSettings.SetGraphicsAPIs(BuildTarget.Android,
            new[] { GraphicsDeviceType.OpenGLES3, GraphicsDeviceType.Vulkan });
        const string folder = "Assets/RainWorld/shaders/";
        var assets = AssetDatabase.GetAllAssetPaths()
            .Where(p => p.StartsWith(folder, StringComparison.Ordinal) &&
                   (p.EndsWith(".shader") || p.EndsWith(".compute")))
            .OrderBy(p => p, StringComparer.Ordinal).ToArray();
        if (!assets.Contains(folder + "WatcherMorphBody.shader"))
            throw new InvalidDataException("Missing Watcher shaders.");
        const string output = "Build/Android/Shaders";
        Directory.CreateDirectory(output);
        var bundle = new AssetBundleBuild {
            assetBundleName = "rainworldshaders", assetNames = assets
        };
        var manifest = BuildPipeline.BuildAssetBundles(output, new[] { bundle },
            BuildAssetBundleOptions.StrictMode | BuildAssetBundleOptions.ChunkBasedCompression,
            BuildTarget.Android);
        if (manifest == null)
            throw new InvalidOperationException("Android shader bundle build failed.");
        foreach (var path in assets.Where(p => p.EndsWith(".shader")))
        {
            var shader = AssetDatabase.LoadAssetAtPath<Shader>(path);
            if (shader == null || ShaderUtil.GetShaderMessages(shader)
                .Any(m => m.severity == ShaderCompilerMessageSeverity.Error))
                throw new InvalidDataException("Shader import failed for " + path);
        }
    }
}
