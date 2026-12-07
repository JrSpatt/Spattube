using System.Collections.ObjectModel;
using System.Text.Json;

namespace Spattube.Core;

/// <summary>İndirme kuyruğu. UI thread'inde oluşturulmalı (güncellemeleri o thread'e taşır).</summary>
public class DownloadManager
{
    public ObservableCollection<DownloadItem> Items { get; } = new();

    public ObservableCollection<DownloadGroup> Groups { get; } = new();

    public ObservableCollection<DownloadItem> CompletedSingles { get; } = new();
    public ObservableCollection<DownloadItem> UnsuccessfulSingles { get; } = new();

    private readonly YtDlpClient _yt;
    private readonly SemaphoreSlim _sem;
    private readonly SynchronizationContext? _ui = SynchronizationContext.Current;
    private readonly object _persistLock = new();
    private bool _shuttingDown;
    private bool _restoring;

    private static string QueuePath => Path.Combine(Constants.DataDir, "queue.json");

    private sealed record SavedQueue(List<SavedGroup> Groups);
    private sealed record SavedGroup(string? Title, bool Paused, List<SavedItem> Items);
    private sealed record SavedItem(string Id, DownloadRequest Request, string Title, string State, string Error);

    public DownloadManager(YtDlpClient yt, AppSettings s)
    {
        _yt = yt;
        _sem = new SemaphoreSlim(Math.Max(1, s.MaxParallel));
    }

    private void Ui(Action a) { if (_ui != null) _ui.Post(_ => a(), null); else a(); }

    public DownloadItem Enqueue(DownloadRequest r, DownloadGroup? group = null) =>
        EnqueueInternal(r, group, id: null, initialTitle: null, initialState: null, initialError: null, startPaused: false);

    private DownloadItem EnqueueInternal(
        DownloadRequest r,
        DownloadGroup? group,
        string? id,
        string? initialTitle,
        string? initialState,
        string? initialError,
        bool startPaused)
    {
        group ??= new DownloadGroup(null);
        var isNewGroup = !Groups.Contains(group);
        var it = new DownloadItem(r, item => { if (!group.Paused) Retry(item); }, id);
        if (!string.IsNullOrWhiteSpace(initialTitle)) it.Title = initialTitle;

        if (isNewGroup)
        {
            if (group.IsPlaylist) group.Changed += SaveQueue;
            Groups.Insert(0, group);
        }
        group.Add(it);

        it.PropertyChanged += (_, e) =>
        {
            if (e.PropertyName != nameof(DownloadItem.State)) return;
            if (group.IsPlaylist)
            {
                if (!it.IsRunning && group.Items.All(x => !x.IsRunning))
                {
                    var pos = Groups.IndexOf(group);
                    if (pos > 0) Groups.Move(pos, 0);
                }
                SaveQueue();
                return;
            }
            if (it.IsRunning)
            {
                UnsuccessfulSingles.Remove(it);
                if (!Groups.Contains(group)) Groups.Insert(0, group);
            }
            else if (!_shuttingDown)
            {
                Groups.Remove(group);
                (it.IsDone ? CompletedSingles : UnsuccessfulSingles).Insert(0, it);
            }
            SaveQueue();
        };

        Items.Insert(0, it);

        if (initialState == "Hata")
        {
            it.Error = initialError ?? "";
            it.State = "Hata";
            return it;
        }

        if (startPaused) it.Pause();
        it.Completion = RunAsync(it);
        SaveQueue();
        return it;
    }

    public void Restore()
    {
        if (!File.Exists(QueuePath)) return;
        SavedQueue? saved;
        try
        {
            saved = JsonSerializer.Deserialize<SavedQueue>(File.ReadAllText(QueuePath));
        }
        catch { return; }

        if (saved?.Groups is not { Count: > 0 }) return;
        _restoring = true;
        try
        {
            // Insert in reverse order so the top group before exit stays at index 0.
            for (int i = saved.Groups.Count - 1; i >= 0; i--)
            {
                var sg = saved.Groups[i];
                if (sg.Items is not { Count: > 0 }) continue;
                var group = sg.Title != null ? new DownloadGroup(sg.Title) : null;
                if (group != null && sg.Paused) group.SetPausedForRestore();
                foreach (var si in sg.Items)
                {
                    if (si.Request is null || string.IsNullOrWhiteSpace(si.Request.Url)) continue;
                    var paused = sg.Paused || si.State == "Duraklatıldı";
                    EnqueueInternal(si.Request, group, si.Id, si.Title, si.State, si.Error, paused);
                }
            }
        }
        finally
        {
            _restoring = false;
            SaveQueue();
        }
    }

    private void SaveQueue()
    {
        if (_shuttingDown || _restoring) return;
        SaveQueueCore();
    }

    private void SaveQueueCore()
    {
        var savedGroups = new List<SavedGroup>();
        foreach (var g in Groups)
        {
            var items = g.Items
                .Where(x => x.IsRunning || x.Failed)
                .Select(x => new SavedItem(x.Id, x.Request, x.Title, x.State, x.Error))
                .ToList();
            if (items.Count > 0) savedGroups.Add(new SavedGroup(g.Title, g.Paused, items));
        }
        foreach (var failed in UnsuccessfulSingles.Where(x => x.Failed))
        {
            savedGroups.Add(new SavedGroup(null, false, [new SavedItem(failed.Id, failed.Request, failed.Title, failed.State, failed.Error)]));
        }

        lock (_persistLock)
        {
            try
            {
                if (savedGroups.Count == 0)
                {
                    if (File.Exists(QueuePath)) File.Delete(QueuePath);
                    return;
                }
                Directory.CreateDirectory(Constants.DataDir);
                var temp = QueuePath + ".tmp";
                try
                {
                    File.WriteAllText(temp, JsonSerializer.Serialize(new SavedQueue(savedGroups), new JsonSerializerOptions { WriteIndented = true }));
                    File.Move(temp, QueuePath, true);
                }
                finally
                {
                    try { if (File.Exists(temp)) File.Delete(temp); }
                    catch (IOException) { }
                    catch (UnauthorizedAccessException) { }
                }
            }
            catch (IOException) { }
            catch (UnauthorizedAccessException) { }
        }
    }

    private void Retry(DownloadItem item)
    {
        if (!item.Failed || item.Cts.IsCancellationRequested) return;
        item.State = "Sırada";
        item.Progress = 0;
        item.Error = item.Speed = item.Eta = "";
        item.Completion = RunAsync(item);
        SaveQueue();
    }

    public async Task StopAsync()
    {
        _shuttingDown = true;
        SaveQueueCore();
        var active = Items.Where(item => !item.Completion.IsCompleted).ToArray();
        foreach (var item in active) item.Cts.Cancel();
        await Task.WhenAll(active.Select(item => item.Completion));
    }

    private async Task RunAsync(DownloadItem it)
    {
        using var work = new DownloadWorkspace(it.Id);
        try
        {
            while (true)
            {
                await it.ResumeGate.WaitAsync(it.Cts.Token);
                it.Cts.Token.ThrowIfCancellationRequested();
                if (it.PauseRequested) continue;
                var token = it.BeginTransfer().Token;
                try
                {
                    await _sem.WaitAsync(token);
                    try
                    {
                        token.ThrowIfCancellationRequested();
                        it.State = "İndiriliyor";
                        long lastUpdate = 0;
                        await Task.Run(() => _yt.DownloadAsync(it.Request,
                            (pct, spd, eta) =>
                            {
                                var now = Environment.TickCount64;
                                if (now - Interlocked.Read(ref lastUpdate) < 250) return;
                                Interlocked.Exchange(ref lastUpdate, now);
                                Ui(() => { if (!token.IsCancellationRequested && !it.IsDone) { it.Progress = pct; it.Speed = spd; it.Eta = eta; } });
                            }, t => Ui(() => it.Title = t), f => Ui(() => it.FilePath = f), token,
                            h => { if (int.TryParse(h, out var height) && height > 0) Ui(() => it.ActualHeight = height); },
                            work, it.Finishing));
                        it.Progress = 100; it.Speed = it.Eta = ""; it.State = "Tamamlandı";
                        return;
                    }
                    finally { _sem.Release(); }
                }
                catch (Exception) when (token.IsCancellationRequested)
                {
                    // Killing the downloader can also close its output pipes with an I/O error.
                    it.Cts.Token.ThrowIfCancellationRequested();
                }
                finally { it.EndTransfer(); }
            }
        }
        catch (OperationCanceledException)
        {
            if (_shuttingDown) work.PreserveOnDispose = true;
            else it.State = "İptal";
        }
        catch (Exception e) { it.Error = e.Message; it.State = "Hata"; }
        finally { it.Resume(); }
    }
}
