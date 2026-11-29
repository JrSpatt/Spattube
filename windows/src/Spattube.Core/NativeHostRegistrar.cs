using System.Text.Json;
using Microsoft.Win32;

namespace Spattube.Core;

/// <summary>Chrome / Edge / Brave için Native Messaging kaydını (kullanıcı bazlı, yönetici gerekmez) yapar.</summary>
public static class NativeHostRegistrar
{
    public static void Register(string hostExePath)
    {
        Directory.CreateDirectory(Constants.DataDir);
        var manifestPath = Path.Combine(Constants.DataDir, "native-host.json");
        var json = JsonSerializer.Serialize(new
        {
            name = Constants.HostName,
            description = "Spattube",
            path = hostExePath,
            type = "stdio",
            allowed_origins = new[] { $"chrome-extension://{Constants.ExtensionId}/" }
        }, new JsonSerializerOptions { WriteIndented = true });
        File.WriteAllText(manifestPath, json);

        foreach (var key in new[]
        {
            @"Software\Google\Chrome\NativeMessagingHosts\" + Constants.HostName,
            @"Software\Microsoft\Edge\NativeMessagingHosts\" + Constants.HostName,
            @"Software\BraveSoftware\Brave-Browser\NativeMessagingHosts\" + Constants.HostName,
        })
        {
            using var k = Registry.CurrentUser.CreateSubKey(key);
            k.SetValue("", manifestPath);
        }
    }
}
