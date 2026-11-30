using System.Text.Json;
using Microsoft.Win32;

namespace Spattube.Core;

public static class NativeHostRegistrar
{
    public const string FirefoxId = "spattube@jrspatt.github.io";
    private static readonly string[] ChromiumKeys = [
        @"Software\Google\Chrome\NativeMessagingHosts\" + Constants.HostName,
        @"Software\Microsoft\Edge\NativeMessagingHosts\" + Constants.HostName,
        @"Software\BraveSoftware\Brave-Browser\NativeMessagingHosts\" + Constants.HostName
    ];
    private const string FirefoxKey = @"Software\Mozilla\NativeMessagingHosts\" + Constants.HostName;
    private static string ChromiumManifest => Path.Combine(Constants.DataDir, "native-host.json");
    private static string FirefoxManifest => Path.Combine(Constants.DataDir, "native-host-firefox.json");

    public static void Register(string hostExePath)
    {
        Directory.CreateDirectory(Constants.DataDir);
        WriteManifest(ChromiumManifest, hostExePath, "allowed_origins", [$"chrome-extension://{Constants.ExtensionId}/"]);
        WriteManifest(FirefoxManifest, hostExePath, "allowed_extensions", [FirefoxId]);
        foreach (var path in ChromiumKeys) RegisterKey(path, ChromiumManifest);
        RegisterKey(FirefoxKey, FirefoxManifest);
    }

    private static void WriteManifest(string path, string hostExePath, string allowList, string[] values)
    {
        var manifest = new Dictionary<string, object> {
            ["name"] = Constants.HostName, ["description"] = "Spattube",
            ["path"] = hostExePath, ["type"] = "stdio", [allowList] = values
        };
        var temp = path + "." + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            File.WriteAllText(temp, JsonSerializer.Serialize(manifest));
            File.Move(temp, path, true);
        }
        finally { File.Delete(temp); }
    }

    private static void RegisterKey(string path, string manifest)
    {
        using var key = Registry.CurrentUser.CreateSubKey(path);
        key.SetValue("", manifest);
    }

    public static void Unregister(string hostExePath)
    {
        RemoveRegistration(ChromiumManifest, ChromiumKeys, hostExePath);
        RemoveRegistration(FirefoxManifest, [FirefoxKey], hostExePath);
    }

    private static void RemoveRegistration(string path, string[] registryPaths, string hostExePath)
    {
        if (!File.Exists(path)) return;
        using var manifest = JsonDocument.Parse(File.ReadAllText(path));
        if (!string.Equals(manifest.RootElement.GetProperty("path").GetString(), hostExePath,
            StringComparison.OrdinalIgnoreCase)) return;
        foreach (var registryPath in registryPaths)
        {
            using var key = Registry.CurrentUser.OpenSubKey(registryPath);
            if (string.Equals(key?.GetValue("") as string, path, StringComparison.OrdinalIgnoreCase))
                Registry.CurrentUser.DeleteSubKey(registryPath, throwOnMissingSubKey: false);
        }
        File.Delete(path);
    }
}
