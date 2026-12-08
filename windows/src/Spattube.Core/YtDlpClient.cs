using System.Diagnostics;
using System.Collections.Concurrent;
using System.Globalization;
using System.Text;
using System.Text.Json;

namespace Spattube.Core;

public record DownloadRequest(string Url, bool Audio, int Height, string Ext, bool AllowLower = false, int? Index = null, string? Subdirectory = null);
public record PlaylistEntry(int Index, string Title, string Url);
public record VideoInfo(string Title, string? Thumbnail, string? Uploader, double? Duration, List<int> Heights, bool HasAudio);

internal sealed class DownloadWorkspace(string? existingId = null) : IDisposable
{
    private readonly string id = string.IsNullOrWhiteSpace(existingId) ? Guid.NewGuid().ToString("N") : existingId;
    private string? root;
    internal bool PreferNative { get; set; }
    internal bool PreserveOnDispose { get; set; }
    internal string Target(string target)
    {
        root ??= Path.Combine(target, ".spattube-" + id);
        return Path.GetDirectoryName(root)!;
    }
    internal string Folder(bool aria)
    {
        var path = Path.Combine(root!, aria ? "aria" : "native");
        Directory.CreateDirectory(path);
        return path;
    }
    public void Dispose()
    {
        if (PreserveOnDispose) return;
        try { if (root != null && Directory.Exists(root)) Directory.Delete(root, true); }
        catch (IOException) { } catch (UnauthorizedAccessException) { }
    }
}

public class YtDlpClient(ToolManager tools, AppSettings settings)
{
    private readonly SemaphoreSlim _update = new(1, 1);
    private readonly SemaphoreSlim _probes = new(3, 3);
    private readonly ConcurrentDictionary<string, Lazy<Task<VideoInfo>>> _inFlight = new(StringComparer.Ordinal);
    private readonly ConcurrentDictionary<string, (long At, VideoInfo Info)> _recent = new(StringComparer.Ordinal);
    // The raw -J result of a recent resolve. Kept in memory only, for a few minutes, so the download can reuse it.
    private readonly ConcurrentDictionary<string, (long At, string Json)> _raw = new(StringComparer.Ordinal);
    private const long ReuseWindowMs = 180_000;

    private Process Start(IEnumerable<string> args)
    {
        var psi = new ProcessStartInfo(tools.YtDlp)
        {
            RedirectStandardOutput = true, RedirectStandardError = true, UseShellExecute = false,
            CreateNoWindow = true, StandardOutputEncoding = Encoding.UTF8, StandardErrorEncoding = Encoding.UTF8
        };
        psi.Environment["PYTHONIOENCODING"] = "utf-8";
        psi.ArgumentList.Add("--ignore-config");
        foreach (var arg in args) psi.ArgumentList.Add(arg);
        return Process.Start(psi) ?? throw new IOException("yt-dlp başlatılamadı.");
    }

    private static void Stop(Process process)
    {
        try { process.Kill(entireProcessTree: true); }
        catch (InvalidOperationException) { }
        catch (System.ComponentModel.Win32Exception) when (process.HasExited) { }
    }

    private static string Last(string s) =>
        s.Split('\n', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries).LastOrDefault() ?? "";

    private static void CheckExit(int code, string err)
    {
        if (code == 0) return;
        var message = Last(err);
        throw new InvalidOperationException(message.Length > 0 ? message : $"yt-dlp hata kodu {code}.");
    }

    private async Task<string> RunAsync(IEnumerable<string> args, CancellationToken ct)
    {
        ct.ThrowIfCancellationRequested();
        using var process = Start(args);
        using var cancel = ct.Register(() => Stop(process));
        var output = process.StandardOutput.ReadToEndAsync();
        var error = process.StandardError.ReadToEndAsync();
        await process.WaitForExitAsync();
        ct.ThrowIfCancellationRequested();
        CheckExit(process.ExitCode, await error);
        return await output;
    }

    public async Task<string> VersionAsync()
    {
        await tools.EnsureAsync();
        // Starting yt-dlp takes a moment, so remember the answer until yt-dlp.exe changes.
        var stamp = File.GetLastWriteTimeUtc(tools.YtDlp).Ticks;
        if (settings.EngineVersion.Length > 0 && settings.EngineStamp == stamp) return settings.EngineVersion;
        var version = Last(await RunAsync(["--version"], default));
        settings.EngineVersion = version;
        settings.EngineStamp = stamp;
        try { settings.Save(); } catch { }
        return version;
    }

    public async Task<string> UpdateAsync(CancellationToken ct = default)
    {
        await tools.EnsureAsync(ct);
        await _update.WaitAsync(ct);
        try
        {
            // The unpacked build has no self-update. Spattube installs the new version itself.
            var result = await tools.UpdateEngineAsync(Last(await RunAsync(["--version"], ct)), ct);
            settings.LastUpdate = DateTime.Now;
            settings.EngineVersion = "";
            settings.Save();
            return result;
        }
        finally { _update.Release(); }
    }

    public static string? PlaylistUrl(string url)
    {
        if (!Ipc.IsMediaUrl(url) || !Uri.TryCreate(url, UriKind.Absolute, out var uri)) return null;
        var host = uri.IdnHost;
        if (!(host == "youtube.com" || host.EndsWith(".youtube.com", StringComparison.OrdinalIgnoreCase) || host == "youtu.be")) return null;
        var list = System.Web.HttpUtility.ParseQueryString(uri.Query)["list"];
        if (string.IsNullOrWhiteSpace(list)) return null;
        if (list.StartsWith("RD", StringComparison.OrdinalIgnoreCase)) return url;
        return "https://www.youtube.com/playlist?list=" + Uri.EscapeDataString(list);
    }

    public async Task<(string Title, List<PlaylistEntry> Entries)> GetPlaylistAsync(string url, CancellationToken ct)
    {
        await tools.EnsureAsync(ct);
        var json = await RunAsync(["--flat-playlist", "--yes-playlist", "-J", "--no-warnings", "--", url], ct);
        using var doc = JsonDocument.Parse(json);
        var root = doc.RootElement;
        var entries = new List<PlaylistEntry>();
        int ordinal = 0;
        foreach (var e in root.GetProperty("entries").EnumerateArray())
        {
            ordinal++;
            if (e.ValueKind != JsonValueKind.Object || !e.TryGetProperty("id", out var id) || id.GetString() is not string video) continue;
            var index = e.TryGetProperty("playlist_index", out var n) && n.ValueKind == JsonValueKind.Number && n.TryGetInt32(out var number) ? number : ordinal;
            var title = e.TryGetProperty("title", out var t) ? t.GetString() : null;
            entries.Add(new(index, title ?? video, "https://www.youtube.com/watch?v=" + Uri.EscapeDataString(video)));
        }
        return (root.TryGetProperty("title", out var name) ? name.GetString() ?? "Liste" : "Liste", entries);
    }

    public async Task<VideoInfo> GetInfoAsync(string url, CancellationToken ct = default)
    {
        var now = Environment.TickCount64;
        if (_recent.TryGetValue(url, out var cached) && now - cached.At < 60_000)
            return cached.Info with { Heights = [.. cached.Info.Heights] };

        var task = _inFlight.GetOrAdd(url, key => new Lazy<Task<VideoInfo>>(() => ProbeAsync(key))).Value;
        var info = await task.WaitAsync(ct);
        return info with { Heights = [.. info.Heights] };
    }

    private async Task<VideoInfo> ProbeAsync(string url)
    {
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(65));
        try
        {
            await _probes.WaitAsync(timeout.Token);
            try
            {
                var info = await Task.Run(() => ReadVideoInfoAsync(url, timeout.Token), timeout.Token);
                foreach (var old in _recent.Where(entry => Environment.TickCount64 - entry.Value.At >= 60_000))
                    _recent.TryRemove(old.Key, out _);
                if (_recent.Count < 48) _recent[url] = (Environment.TickCount64, info);
                return info;
            }
            finally { _probes.Release(); }
        }
        finally { _inFlight.TryRemove(url, out _); }
    }

    private async Task<VideoInfo> ReadVideoInfoAsync(string url, CancellationToken ct)
    {
        await tools.EnsureAsync(ct);
        string[] args = ["-J", "--no-playlist", "--playlist-end", "1", "--no-warnings", "--js-runtimes", "deno:" + tools.Deno, "--", url];
        var watch = Stopwatch.StartNew();
        var json = await RunAsync(args, ct);
        Diagnostics.Record("resolve", watch.ElapsedMilliseconds, url);
        using var doc = JsonDocument.Parse(json);
        var root = doc.RootElement;
        static string? Str(JsonElement item, string name) =>
            item.TryGetProperty(name, out var value) && value.ValueKind == JsonValueKind.String ? value.GetString() : null;
        if (Str(root, "_type") is "playlist" or "multi_video")
            throw new InvalidDataException("Tek bir videonun bağlantısını seç.");
        var heights = new SortedSet<int>();
        bool hasAudio = false;
        void ReadFormat(JsonElement format)
        {
            if (format.TryGetProperty("has_drm", out var drm) && drm.ValueKind == JsonValueKind.True) return;
            if (Str(format, "acodec") is { Length: > 0 } audio && audio != "none") hasAudio = true;
            if (Str(format, "vcodec") is { Length: > 0 } video && video != "none" &&
                format.TryGetProperty("height", out var h) && h.ValueKind == JsonValueKind.Number &&
                h.TryGetInt32(out var height) && height > 0) heights.Add(height);
        }
        if (root.TryGetProperty("formats", out var formats) && formats.ValueKind == JsonValueKind.Array)
            foreach (var format in formats.EnumerateArray()) ReadFormat(format);
        else ReadFormat(root);
        if (heights.Count == 0 && !hasAudio) throw new InvalidDataException("İndirilebilir video veya ses biçimi bulunamadı.");
        double? duration = root.TryGetProperty("duration", out var d) && d.ValueKind == JsonValueKind.Number ? d.GetDouble() : null;
        RememberResolve(url, json);
        return new VideoInfo(Str(root, "title") ?? url, Str(root, "thumbnail"), Str(root, "uploader"),
            duration, heights.Reverse().ToList(), hasAudio);
    }

    private void RememberResolve(string url, string json)
    {
        if (!settings.ReuseResolve) return;
        var now = Environment.TickCount64;
        foreach (var old in _raw.Where(x => now - x.Value.At > ReuseWindowMs).ToArray()) _raw.TryRemove(old.Key, out _);
        while (_raw.Count >= 8 && _raw.OrderBy(x => x.Value.At).FirstOrDefault() is { Key: not null } oldest)
            if (!_raw.TryRemove(oldest.Key, out _)) break;
        _raw[url] = (now, json);
    }

    /// <summary>Writes a recent resolve to a temporary file for --load-info-json. Null when there is none.</summary>
    private string? TakeResolve(string url)
    {
        if (!settings.ReuseResolve || !_raw.TryGetValue(url, out var saved) || Environment.TickCount64 - saved.At > ReuseWindowMs)
            return null;
        try
        {
            var path = Path.Combine(Path.GetTempPath(), "spattube-resolve-" + Guid.NewGuid().ToString("N") + ".json");
            File.WriteAllText(path, saved.Json, new UTF8Encoding(false));
            return path;
        }
        catch { return null; }
    }

    internal async Task DownloadAsync(DownloadRequest request, Action<double, string, string> progress,
        Action<string> title, Action<string> file, CancellationToken ct, Action<string>? quality, DownloadWorkspace work, Action finishing)
    {
        await tools.EnsureAsync(ct);
        var target = Path.GetFullPath(settings.DownloadDir);
        if (request.Subdirectory is { } sub)
        {
            var safe = string.Concat(sub.Select(c => Path.GetInvalidFileNameChars().Contains(c) ? '_' : c));
            safe = safe[..Math.Min(80, safe.Length)].Trim().TrimEnd('.');
            if (safe.Length == 0) safe = "Liste";
            if (System.Text.RegularExpressions.Regex.IsMatch(safe, @"^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])([.]|$)", System.Text.RegularExpressions.RegexOptions.IgnoreCase)) safe = "_" + safe;
            target = Path.Combine(target, safe);
        }
        target = work.Target(target);
        Directory.CreateDirectory(target);
        var useAria = !work.PreferNative && settings.UseAria2 && File.Exists(tools.Aria2);
        var infoFile = TakeResolve(request.Url);
        async Task<string> Attempt(bool fast, string? info)
        {
            var dir = work.Folder(fast);
            var completed = await DownloadFileAsync(request, dir, fast, info, progress, title, quality, ct, finishing);
            finishing();
            ct.ThrowIfCancellationRequested();
            return Publish(completed, target);
        }
        string path;
        try
        {
            try { path = await Attempt(useAria, infoFile); }
            catch (InvalidOperationException ex) when (!ct.IsCancellationRequested &&
                ((useAria && ex.Message.Contains("aria2", StringComparison.OrdinalIgnoreCase)) ||
                 (infoFile != null && (ex.Message.Contains("403", StringComparison.Ordinal) ||
                    ex.Message.Contains("410", StringComparison.Ordinal) || ex.Message.Contains("expired", StringComparison.OrdinalIgnoreCase)))))
            {
                // One fresh attempt only for an external downloader failure or an expired resolved URL.
                Diagnostics.Record("download-retry", 0);
                work.PreferNative = true;
                path = await Attempt(false, null);
            }
        }
        finally { if (infoFile != null) try { File.Delete(infoFile); } catch { } }
        file(path);
    }

    private static string Publish(string source, string target)
    {
        var name = Path.GetFileNameWithoutExtension(source);
        var ext = Path.GetExtension(source);
        for (int i = 0; ; i++)
        {
            var dest = Path.Combine(target, (i == 0 ? name : $"{name} ({i})") + ext);
            try { File.Move(source, dest); return dest; }
            catch (IOException) when (File.Exists(dest)) { }
        }
    }

    private async Task<string> DownloadFileAsync(DownloadRequest r, string dir, bool aria, string? info,
        Action<double, string, string> progress, Action<string> title, Action<string>? quality, CancellationToken ct, Action finishing)
    {
        var args = new List<string> {
            "--continue", "--part", "--no-simulate", "--newline", "--progress", "--color", "never", "--no-playlist",
            "--playlist-end", "1", "--match-filter", "!playlist_index", "--no-mtime", "--windows-filenames", "--embed-metadata", "-N", "8",
            "--ffmpeg-location", tools.ToolsDir, "--js-runtimes", "deno:" + tools.Deno,
            "-P", dir, "-o", (r.Index is int index ? $"{index:D2} - " : "") + "%(title).140B [%(id)s].%(ext)s",
            "--progress-template", "download:PRG|%(progress._percent_str)s|%(progress._speed_str)s|%(progress._eta_str)s",
            "--progress-template", "postprocess:POST|%(progress.postprocessor)s",
            "--print", "before_dl:TTL|%(title)j", "--print", "before_dl:FMT|%(height|)s", "--print", "after_move:FIL|%(filepath)j"
        };
        if (r.Audio)
        {
            if (r.Ext is not ("mp3" or "m4a" or "opus")) throw new ArgumentException("Geçersiz ses biçimi.");
            // Prefer a source that already uses the target codec, so extraction only copies the stream.
            var source = r.Ext switch { "m4a" => "ba[ext=m4a]/ba/b", "opus" => "ba[acodec=opus]/ba/b", _ => "ba/b" };
            args.AddRange(["-f", source, "-x", "--audio-format", r.Ext]);
        }
        else
        {
            if (r.Height <= 0 || r.Ext is not ("mp4" or "mkv" or "webm")) throw new ArgumentException("Geçersiz video seçimi.");
            var height = $"[height{(r.AllowLower ? "<=" : "=")}{r.Height}]";
            args.AddRange(["-f", $"bv{height}+ba/b{height}/bv{height}"]);
            if (r.Ext == "mp4") args.AddRange(["-S", "res,vcodec:h264,acodec:aac"]);
            if (r.Ext == "webm") args.AddRange(["-S", "res,vcodec:vp9,acodec:opus"]);
            args.AddRange(["--merge-output-format", r.Ext == "mkv" ? "mkv" : r.Ext + "/mkv",
                           r.Ext == "mkv" ? "--remux-video" : "--recode-video", r.Ext]);
        }
        if (aria)
            args.AddRange(["--downloader", "http,https,ftp,ftps:" + tools.Aria2, "--downloader-args", "aria2c:-x 16 -s 16 -k 1M --continue=true --always-resume=false --auto-save-interval=1"]);
        if (info != null) args.AddRange(["--load-info-json", info]);
        else { args.Add("--"); args.Add(r.Url); }
        ct.ThrowIfCancellationRequested();
        var watch = Stopwatch.StartNew();
        var gotFirstBytes = false;
        using var p = Start(args);
        using var cancel = ct.Register(() => Stop(p));
        string? output = null;
        var errors = new List<string>();
        async Task Read(StreamReader stream, bool isError)
        {
            while (await stream.ReadLineAsync() is { } line)
            {
                if (line.StartsWith("PRG|", StringComparison.Ordinal))
                {
                    var parts = line.Split('|');
                    if (parts.Length == 4 && double.TryParse(parts[1].Trim().TrimEnd('%'), NumberStyles.Float,
                        CultureInfo.InvariantCulture, out var pct))
                    {
                        if (!gotFirstBytes) { gotFirstBytes = true; Diagnostics.Record("first-byte", watch.ElapsedMilliseconds, r.Url); }
                        progress(Math.Clamp(pct, 0, 100), parts[2].Trim(), parts[3].Trim());
                    }
                }
                else if (line.StartsWith("POST|", StringComparison.Ordinal))
                {
                    // Exclude before-download callbacks. Let file-transforming FFmpeg steps finish.
                    if (line[5..] is "Merger" or "ExtractAudio" or "VideoRemuxer" or "VideoConvertor" or "Metadata"
                        or "FFmpegMerger" or "FFmpegExtractAudio" or "FFmpegVideoRemuxer" or "FFmpegVideoConvertor" or "FFmpegMetadata") finishing();
                }
                else if (!isError && line.StartsWith("TTL|", StringComparison.Ordinal))
                {
                    Diagnostics.Record("extract", watch.ElapsedMilliseconds, info != null ? "reused resolve" : "fresh resolve");
                    title(JsonSerializer.Deserialize<string>(line[4..]) ?? r.Url);
                }
                else if (!isError && line.StartsWith("FMT|", StringComparison.Ordinal)) quality?.Invoke(line[4..].Trim());
                else if (!isError && line.StartsWith("FIL|", StringComparison.Ordinal)) output = JsonSerializer.Deserialize<string>(line[4..]);
                else if (isError && !string.IsNullOrWhiteSpace(line))
                {
                    if (errors.Count >= 12) errors.RemoveAt(0);
                    errors.Add(line.Trim());
                }
            }
        }
        await Task.WhenAll(Read(p.StandardOutput, false), Read(p.StandardError, true), p.WaitForExitAsync());
        Diagnostics.Record("download-total", watch.ElapsedMilliseconds, r.Url);
        ct.ThrowIfCancellationRequested();
        var errorText = errors.LastOrDefault(l => l.Contains("aria2", StringComparison.OrdinalIgnoreCase)
            || l.Contains("403", StringComparison.Ordinal) || l.Contains("410", StringComparison.Ordinal)
            || l.Contains("expired", StringComparison.OrdinalIgnoreCase))
            ?? errors.LastOrDefault(l => l.StartsWith("ERROR:", StringComparison.OrdinalIgnoreCase))
            ?? errors.LastOrDefault() ?? "";
        CheckExit(p.ExitCode, errorText);
        if (output is null || !string.Equals(Path.GetDirectoryName(Path.GetFullPath(output)), dir, StringComparison.OrdinalIgnoreCase)
            || !Path.GetExtension(output).Equals("." + r.Ext, StringComparison.OrdinalIgnoreCase)
            || !File.Exists(output) || new FileInfo(output).Length == 0)
            throw new InvalidDataException("Seçilen biçimde tamamlanmış dosya bulunamadı.");
        return output;
    }
}
