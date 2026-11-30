using System.Diagnostics;
using Microsoft.Win32;

namespace Spattube.Core;

public static class ExtensionInstaller
{
    private static readonly object Gate = new();
    public static string InstallDirectory => Path.Combine(Constants.DataDir, "extension");

    public static void Install()
    {
        lock (Gate)
        {
            var source = Path.Combine(AppContext.BaseDirectory, "extension");
            var host = Path.Combine(AppContext.BaseDirectory, "Spattube.NativeHost.exe");
            if (!File.Exists(host)) throw new FileNotFoundException("Spattube.NativeHost.exe bulunamadı.", host);
            if (!File.Exists(Path.Combine(source, "manifest.json")))
                throw new FileNotFoundException("Windows paketindeki extension klasörü bulunamadı.");
            Directory.CreateDirectory(Constants.DataDir);
            var files = Directory.GetFiles(source, "*", SearchOption.AllDirectories);
            var target = InstallDirectory;
            if (!Path.GetFullPath(source).Equals(target, StringComparison.OrdinalIgnoreCase) &&
                files.Any(f => !Same(f, Path.Combine(target, Path.GetRelativePath(source, f)))))
                ReplaceDirectory(source, files, target);
            NativeHostRegistrar.Register(host);
        }
    }

    private static bool Same(string bundled, string installed) =>
        File.Exists(installed) && File.ReadAllBytes(bundled).AsSpan().SequenceEqual(File.ReadAllBytes(installed));

    private static void ReplaceDirectory(string source, string[] files, string target)
    {
        // Aynı diskteki iki yeniden adlandırma ile tarayıcının kullandığı sabit yolu güncelle.
        var next = Path.Combine(Constants.DataDir, ".extension-" + Guid.NewGuid().ToString("N"));
        var backup = next + ".old";
        try
        {
            Directory.CreateDirectory(next);
            foreach (var input in files)
            {
                var output = Path.Combine(next, Path.GetRelativePath(source, input));
                Directory.CreateDirectory(Path.GetDirectoryName(output)!);
                File.Copy(input, output);
            }
            if (Directory.Exists(target)) Directory.Move(target, backup);
            try { Directory.Move(next, target); }
            catch
            {
                if (Directory.Exists(backup)) Directory.Move(backup, target);
                throw;
            }
            if (Directory.Exists(backup)) Directory.Delete(backup, true);
        }
        finally
        {
            if (Directory.Exists(next)) Directory.Delete(next, true);
        }
    }

    public static bool OpenBrowser(string browser)
    {
        var (exe, page, relative) = browser switch {
            "Edge" => ("msedge.exe", "edge://extensions/", @"Microsoft\Edge\Application"),
            "Firefox" => ("firefox.exe", "about:addons", @"Mozilla Firefox"),
            "Brave" => ("brave.exe", "brave://extensions/", @"BraveSoftware\Brave-Browser\Application"),
            _ => ("chrome.exe", "chrome://extensions/", @"Google\Chrome\Application")
        };
        var registryPath = @"Software\Microsoft\Windows\CurrentVersion\App Paths\" + exe;
        using var user = Registry.CurrentUser.OpenSubKey(registryPath);
        using var system = Registry.LocalMachine.OpenSubKey(registryPath);
        string?[] candidates = [
            (user?.GetValue("") as string)?.Trim('"'), (system?.GetValue("") as string)?.Trim('"'),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), relative, exe),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), relative, exe),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), relative, exe)
        ];
        var path = candidates.FirstOrDefault(File.Exists);
        if (path is null) return false;
        var start = new ProcessStartInfo(path) { UseShellExecute = false };
        start.ArgumentList.Add(page);
        Process.Start(start)?.Dispose();
        return true;
    }
}
