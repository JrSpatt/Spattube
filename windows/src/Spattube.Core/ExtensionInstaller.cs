using System.Diagnostics;
using System.Net;
using Microsoft.Win32;

namespace Spattube.Core;

public static class ExtensionInstaller
{
    private static readonly object Gate = new();
    public static string InstallDirectory => Path.Combine(Constants.DataDir, "extension");
    public static bool IsInstalled => File.Exists(Path.Combine(InstallDirectory, "manifest.json"));
    public static string? BundledVersion()
    {
        try
        {
            var path = Path.Combine(AppContext.BaseDirectory, "extension", "manifest.json");
            if (!File.Exists(path)) return null;
            using var doc = System.Text.Json.JsonDocument.Parse(File.ReadAllText(path));
            return doc.RootElement.TryGetProperty("version", out var v) ? v.GetString() : null;
        }
        catch { return null; }
    }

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
        // Chromium filters internal pages passed as startup arguments.
        start.ArgumentList.Add(browser == "Firefox" ? page : WriteSetupGuide(exe, page));
        using var process = Process.Start(start);
        return process is not null;
    }

    private static string WriteSetupGuide(string executable, string page)
    {
        Directory.CreateDirectory(Constants.DataDir);
        var path = Path.Combine(Constants.DataDir, $"{Path.GetFileNameWithoutExtension(executable)}-extension-setup.html");
        var address = WebUtility.HtmlEncode(page);
        var folder = WebUtility.HtmlEncode(InstallDirectory);
        File.WriteAllText(path, $$"""
            <!doctype html>
            <html lang="tr">
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Spattube uzantı kurulumu</title>
            <style>
              :root { color-scheme: light dark; font: 16px/1.5 system-ui, sans-serif; }
              body { max-width: 44rem; margin: 3rem auto; padding: 0 1rem; }
              h1 { font-size: 1.5rem; }
              li { margin-bottom: 1rem; }
              input { width: min(100%, 31rem); box-sizing: border-box; }
              input, button { font: inherit; padding: .35rem .5rem; margin-top: .35rem; }
            </style>
            <h1>Spattube uzantısını kur</h1>
            <ol>
              <li>
                Uzantılar adresini kopyala. <kbd>Ctrl</kbd>+<kbd>T</kbd> ile yeni sekme aç, adresi yapıştır ve <kbd>Enter</kbd> tuşuna bas.
                <br><input readonly aria-label="Uzantılar adresi" value="{{address}}">
                <button type="button">Adresi kopyala</button>
              </li>
              <li>Uzantılar sayfasında <strong>Geliştirici modu</strong>nu aç.</li>
              <li>
                Bu rehber sekmesine dön ve klasör yolunu kopyala. Uzantılar sekmesinde <strong>Paketlenmemiş öğe yükle</strong> düğmesine bas ve yolu yapıştır.
                <br><input readonly aria-label="Uzantı klasörü" value="{{folder}}">
                <button type="button">Klasör yolunu kopyala</button>
              </li>
            </ol>
            <p id="status" role="status"></p>
            <script>
              const status = document.getElementById("status");
              for (const button of document.querySelectorAll("button")) {
                button.addEventListener("click", async () => {
                  const input = button.previousElementSibling;
                  try {
                    await navigator.clipboard.writeText(input.value);
                    status.textContent = "Panoya kopyalandı.";
                  } catch {
                    input.focus();
                    input.select();
                    status.textContent = "Seçili metni Ctrl+C ile kopyala.";
                  }
                });
              }
            </script>
            </html>
            """);
        return new Uri(path).AbsoluteUri;
    }
}
