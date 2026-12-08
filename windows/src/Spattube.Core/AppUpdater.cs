using System.Diagnostics;
using System.Reflection;
using System.Text.Json;

namespace Spattube.Core;

public sealed record AppRelease(string Tag, string Notes, string? SetupUrl, string HtmlUrl);

public static class AppUpdater
{
    private const string LatestReleaseApi = "https://api.github.com/repos/JrSpatt/Spattube/releases/latest";
    private static readonly HttpClient Http = CreateClient();

    private static HttpClient CreateClient()
    {
        var client = new HttpClient { Timeout = TimeSpan.FromMinutes(10) };
        client.DefaultRequestHeaders.UserAgent.ParseAdd("Spattube");
        client.DefaultRequestHeaders.Accept.ParseAdd("application/vnd.github+json");
        return client;
    }

    public static string CurrentVersion =>
        ExtensionInstaller.BundledVersion()
        ?? Assembly.GetEntryAssembly()?.GetName().Version?.ToString(3)
        ?? "0.0.0";

    public static int CompareVersions(string left, string right)
    {
        static int[] Parse(string raw) => raw.Trim().TrimStart('v', 'V').Split('-')[0]
            .Split('.', StringSplitOptions.RemoveEmptyEntries)
            .Select(part => int.TryParse(part, out var n) ? n : 0).ToArray();
        var a = Parse(left);
        var b = Parse(right);
        var len = Math.Max(a.Length, b.Length);
        for (int i = 0; i < len; i++)
        {
            var cmp = (i < a.Length ? a[i] : 0).CompareTo(i < b.Length ? b[i] : 0);
            if (cmp != 0) return cmp;
        }
        return 0;
    }

    public static async Task<AppRelease?> CheckAsync(CancellationToken ct = default)
    {
        using var resp = await Http.GetAsync(LatestReleaseApi, ct);
        if (!resp.IsSuccessStatusCode) return null;
        await using var stream = await resp.Content.ReadAsStreamAsync(ct);
        using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct);
        var root = doc.RootElement;
        var tag = root.TryGetProperty("tag_name", out var t) ? t.GetString() ?? "" : "";
        if (string.IsNullOrWhiteSpace(tag) || CompareVersions(tag, CurrentVersion) <= 0) return null;

        var notes = root.TryGetProperty("body", out var b) ? b.GetString() ?? "" : "";
        var htmlUrl = root.TryGetProperty("html_url", out var h) ? h.GetString() ?? "https://github.com/JrSpatt/Spattube/releases/latest" : "https://github.com/JrSpatt/Spattube/releases/latest";
        string? setupUrl = null;
        if (root.TryGetProperty("assets", out var assets) && assets.ValueKind == JsonValueKind.Array)
        {
            foreach (var asset in assets.EnumerateArray())
            {
                var name = asset.TryGetProperty("name", out var n) ? n.GetString() ?? "" : "";
                var url = asset.TryGetProperty("browser_download_url", out var u) ? u.GetString() : null;
                if (!string.IsNullOrWhiteSpace(url) && name.StartsWith("Spattube-Setup-", StringComparison.OrdinalIgnoreCase) &&
                    name.EndsWith(".exe", StringComparison.OrdinalIgnoreCase))
                {
                    setupUrl = url;
                    break;
                }
            }
        }
        return new AppRelease(tag, notes, setupUrl, htmlUrl);
    }

    public static async Task DownloadAndLaunchAsync(AppRelease release, Action<string> report, CancellationToken ct = default)
    {
        if (string.IsNullOrWhiteSpace(release.SetupUrl))
        {
            Process.Start(new ProcessStartInfo(release.HtmlUrl) { UseShellExecute = true });
            return;
        }
        var safeTag = string.Concat(release.Tag.Where(c => char.IsAsciiLetterOrDigit(c) || c is '.' or '-' or '_'));
        if (string.IsNullOrWhiteSpace(safeTag)) safeTag = "latest";
        var target = Path.Combine(Path.GetTempPath(), $"Spattube-Setup-{safeTag}.exe");
        var temp = target + "." + Guid.NewGuid().ToString("N") + ".tmp";
        report($"Spattube {release.Tag} indiriliyor…");
        try
        {
            await using (var input = await Http.GetStreamAsync(release.SetupUrl, ct))
            await using (var output = File.Create(temp))
                await input.CopyToAsync(output, ct);
            if (new FileInfo(temp).Length == 0) throw new InvalidDataException("İndirilen kurulum dosyası boş.");
            File.Move(temp, target, true);
        }
        finally
        {
            try { if (File.Exists(temp)) File.Delete(temp); } catch (IOException) { } catch (UnauthorizedAccessException) { }
        }
        report($"Kurulum başlatılıyor ({release.Tag})…");
        Process.Start(new ProcessStartInfo(target) { UseShellExecute = true });
    }
}
