using System.Diagnostics;
using System.IO.Compression;
using System.Security.Cryptography;

namespace Spattube.Core;

public class ToolManager
{
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromMinutes(20) };
    // Used only to read which version GitHub calls "latest" from the redirect, without the API rate limit.
    private static readonly HttpClient NoRedirect = new(new HttpClientHandler { AllowAutoRedirect = false }) { Timeout = TimeSpan.FromSeconds(20) };
    private readonly SemaphoreSlim _gate = new(1, 1);
    private bool _ready;

    public event Action<string>? Status;
    public string ToolsDir => Constants.ToolsDir;
    private string EngineRoot => Path.Combine(ToolsDir, "ytdlp");
    private string PointerFile => Path.Combine(EngineRoot, "current.txt");

    /// <summary>The unpacked yt-dlp build starts in about a third of the time of the single-file build.
    /// The single-file build is only a fallback.</summary>
    public string YtDlp => CurrentEngineDir() is { } dir ? Path.Combine(dir, "yt-dlp.exe") : Path.Combine(ToolsDir, "yt-dlp.exe");
    public bool EngineIsUnpacked => CurrentEngineDir() != null;

    private static bool SafeName(string name) =>
        name.Length is > 0 and <= 40 && name.All(c => char.IsAsciiLetterOrDigit(c) || c is '.' or '-' or '_');

    private string? CurrentEngineDir()
    {
        try
        {
            if (!File.Exists(PointerFile)) return null;
            var name = File.ReadAllText(PointerFile).Trim();
            if (!SafeName(name)) return null;
            var dir = Path.Combine(EngineRoot, name);
            return File.Exists(Path.Combine(dir, "yt-dlp.exe")) ? dir : null;
        }
        catch (IOException) { return null; }
        catch (UnauthorizedAccessException) { return null; }
    }
    public string Aria2 => Path.Combine(ToolsDir, "aria2c.exe");
    public string Deno => Path.Combine(ToolsDir, "deno.exe");

    public async Task EnsureAsync(CancellationToken ct = default)
    {
        await _gate.WaitAsync(ct);
        try
        {
            if (_ready) return;
            Directory.CreateDirectory(ToolsDir);
            if (!EngineIsUnpacked)
            {
                Status?.Invoke("yt-dlp indiriliyor…");
                try { await InstallEngineAsync(null, ct); }
                catch (Exception e) when (e is HttpRequestException or IOException or InvalidDataException or InvalidOperationException
                    or TimeoutException or UnauthorizedAccessException || e is OperationCanceledException && !ct.IsCancellationRequested)
                {
                    // Fall back to the single-file build. It starts slower but updates itself.
                    var legacy = Path.Combine(ToolsDir, "yt-dlp.exe");
                    if (!File.Exists(legacy))
                        await DownloadAsync("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe", legacy, ct);
                }
            }
            CleanOldEngines();
            if (!File.Exists(Path.Combine(ToolsDir, "ffmpeg.exe")) || !File.Exists(Path.Combine(ToolsDir, "ffprobe.exe")))
            {
                Status?.Invoke("FFmpeg ve ffprobe indiriliyor…");
                await InstallZipAsync("https://github.com/FFmpeg-Builds/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-win64-gpl.zip",
                    ["ffmpeg.exe", "ffprobe.exe"], ct);
            }
            if (!File.Exists(Deno))
            {
                Status?.Invoke("JavaScript motoru indiriliyor…");
                await InstallZipAsync("https://github.com/denoland/deno/releases/latest/download/deno-x86_64-pc-windows-msvc.zip",
                    ["deno.exe"], ct);
            }
            if (!File.Exists(Aria2))
            {
                try
                {
                    Status?.Invoke("aria2c indiriliyor…");
                    await InstallZipAsync("https://github.com/aria2/aria2/releases/download/release-1.37.0/aria2-1.37.0-win-64bit-build1.zip",
                        ["aria2c.exe"], ct);
                }
                catch (Exception e) when (e is HttpRequestException or IOException or InvalidDataException or TimeoutException
                    || e is OperationCanceledException && !ct.IsCancellationRequested) { /* Yerleşik indirici kullanılabilir. */ }
            }
            _ready = true;
            Status?.Invoke("Hazır");
        }
        finally { _gate.Release(); }
    }

    private static async Task<string> LatestTagAsync(CancellationToken ct)
    {
        using var response = await NoRedirect.GetAsync("https://github.com/yt-dlp/yt-dlp/releases/latest",
            HttpCompletionOption.ResponseHeadersRead, ct);
        var location = response.Headers.Location?.ToString() ?? throw new InvalidDataException("Son yt-dlp sürümü bulunamadı.");
        var tag = location.TrimEnd('/').Split('/').Last();
        if (!SafeName(tag)) throw new InvalidDataException("Geçersiz yt-dlp sürümü.");
        return tag;
    }

    private void SetCurrent(string tag)
    {
        Directory.CreateDirectory(EngineRoot);
        var temp = PointerFile + ".tmp";
        File.WriteAllText(temp, tag);
        File.Move(temp, PointerFile, true);
    }

    /// <summary>Old versions are removed on the next start. A folder that is still in use is left alone.</summary>
    private void CleanOldEngines()
    {
        try
        {
            if (!Directory.Exists(EngineRoot)) return;
            var current = CurrentEngineDir();
            foreach (var dir in Directory.EnumerateDirectories(EngineRoot))
            {
                if (current != null && string.Equals(Path.GetFullPath(dir), Path.GetFullPath(current), StringComparison.OrdinalIgnoreCase)) continue;
                try { Directory.Delete(dir, true); } catch (IOException) { } catch (UnauthorizedAccessException) { }
            }
            var legacy = Path.Combine(ToolsDir, "yt-dlp.exe");
            if (current != null && File.Exists(legacy))
                try { File.Delete(legacy); } catch (IOException) { } catch (UnauthorizedAccessException) { }
        }
        catch (IOException) { }
        catch (UnauthorizedAccessException) { }
    }

    private static async Task<bool> WorksAsync(string exe, CancellationToken ct)
    {
        try
        {
            using var process = Process.Start(new ProcessStartInfo(exe, "--version")
            {
                RedirectStandardOutput = true, RedirectStandardError = true, UseShellExecute = false, CreateNoWindow = true
            });
            if (process == null) return false;
            using var limit = CancellationTokenSource.CreateLinkedTokenSource(ct);
            limit.CancelAfter(TimeSpan.FromSeconds(30));
            try
            {
                var output = process.StandardOutput.ReadToEndAsync(limit.Token);
                await process.WaitForExitAsync(limit.Token);
                return process.ExitCode == 0 && (await output).Trim().Length > 0;
            }
            finally { try { if (!process.HasExited) process.Kill(entireProcessTree: true); } catch (InvalidOperationException) { } }
        }
        catch (OperationCanceledException) when (!ct.IsCancellationRequested) { return false; }
        catch (System.ComponentModel.Win32Exception) { return false; }
        catch (IOException) { return false; }
    }

    /// <summary>Downloads the unpacked yt-dlp build, checks its SHA-256 against the release's checksum file,
    /// tries it, and only then switches to it. Returns the installed version.</summary>
    public async Task<string> InstallEngineAsync(string? tag, CancellationToken ct)
    {
        tag ??= await LatestTagAsync(ct);
        if (!SafeName(tag)) throw new InvalidDataException("Geçersiz yt-dlp sürümü.");
        Directory.CreateDirectory(EngineRoot);
        var target = Path.Combine(EngineRoot, tag);
        if (File.Exists(Path.Combine(target, "yt-dlp.exe"))) { SetCurrent(tag); return tag; }

        var archive = Path.Combine(EngineRoot, Guid.NewGuid().ToString("N") + ".zip");
        var staging = Path.Combine(EngineRoot, ".new-" + Guid.NewGuid().ToString("N"));
        try
        {
            var baseUrl = $"https://github.com/yt-dlp/yt-dlp/releases/download/{tag}/";
            await DownloadAsync(baseUrl + "yt-dlp_win.zip", archive, ct);
            var sums = await Http.GetStringAsync(baseUrl + "SHA2-256SUMS", ct);
            var expected = sums.Split('\n')
                .Select(line => line.Trim().Split(' ', StringSplitOptions.RemoveEmptyEntries))
                .FirstOrDefault(parts => parts.Length == 2 && parts[1].TrimStart('*') == "yt-dlp_win.zip")?[0]
                ?? throw new InvalidDataException("yt-dlp için sağlama toplamı bulunamadı.");
            string actual;
            await using (var file = File.OpenRead(archive)) actual = Convert.ToHexString(await SHA256.HashDataAsync(file, ct));
            if (!actual.Equals(expected, StringComparison.OrdinalIgnoreCase))
                throw new InvalidDataException("yt-dlp paketinin sağlama toplamı eşleşmiyor.");

            ZipFile.ExtractToDirectory(archive, staging);
            var exe = Directory.EnumerateFiles(staging, "yt-dlp.exe", SearchOption.AllDirectories).FirstOrDefault()
                ?? throw new InvalidDataException("Paket içinde yt-dlp.exe bulunamadı.");
            if (!await WorksAsync(exe, ct)) throw new InvalidOperationException("Yeni yt-dlp çalışmadı.");
            if (Directory.Exists(target)) Directory.Delete(target, true);
            Directory.Move(Path.GetDirectoryName(exe)!, target);
            SetCurrent(tag);
            return tag;
        }
        finally
        {
            try { File.Delete(archive); } catch (IOException) { }
            try { if (Directory.Exists(staging)) Directory.Delete(staging, true); } catch (IOException) { }
        }
    }

    /// <summary>The unpacked build cannot update itself, so Spattube installs the new version next to the old one.</summary>
    public async Task<string> UpdateEngineAsync(string currentVersion, CancellationToken ct)
    {
        var latest = await LatestTagAsync(ct);
        if (latest == currentVersion.Trim()) return $"yt-dlp güncel ({latest})";
        var installed = await InstallEngineAsync(latest, ct);
        return $"yt-dlp {installed} sürümüne güncellendi";
    }

    private static async Task DownloadAsync(string url, string target, CancellationToken ct)
    {
        var temp = target + "." + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            await using (var input = await Http.GetStreamAsync(url, ct))
            await using (var output = File.Create(temp))
                await input.CopyToAsync(output, ct);
            if (new FileInfo(temp).Length == 0) throw new InvalidDataException("İndirilen araç dosyası boş.");
            File.Move(temp, target, true);
        }
        finally { File.Delete(temp); }
    }

    private async Task InstallZipAsync(string url, string[] names, CancellationToken ct)
    {
        var archive = Path.Combine(ToolsDir, Guid.NewGuid().ToString("N") + ".zip");
        try
        {
            await DownloadAsync(url, archive, ct);
            using var zip = ZipFile.OpenRead(archive);
            foreach (var name in names)
            {
                var entry = zip.Entries.FirstOrDefault(e => e.Name.Equals(name, StringComparison.OrdinalIgnoreCase))
                    ?? throw new InvalidDataException($"Paket içinde {name} bulunamadı.");
                var target = Path.Combine(ToolsDir, name);
                var temp = target + ".tmp";
                try
                {
                    await using (var input = entry.Open())
                    await using (var output = File.Create(temp))
                        await input.CopyToAsync(output, ct);
                    File.Move(temp, target, true);
                }
                finally { File.Delete(temp); }
            }
        }
        finally { File.Delete(archive); }
    }
}
