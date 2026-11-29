using System.IO.Compression;

namespace Spattube.Core;

public class ToolManager
{
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromMinutes(20) };
    private readonly SemaphoreSlim _gate = new(1, 1);
    private bool _ready;

    public event Action<string>? Status;
    public string ToolsDir => Constants.ToolsDir;
    public string YtDlp => Path.Combine(ToolsDir, "yt-dlp.exe");
    public string Aria2 => Path.Combine(ToolsDir, "aria2c.exe");
    public string Deno => Path.Combine(ToolsDir, "deno.exe");

    public async Task EnsureAsync(CancellationToken ct = default)
    {
        await _gate.WaitAsync(ct);
        try
        {
            if (_ready) return;
            Directory.CreateDirectory(ToolsDir);
            if (!File.Exists(YtDlp))
            {
                Status?.Invoke("yt-dlp indiriliyor…");
                await DownloadAsync("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe", YtDlp, ct);
            }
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
