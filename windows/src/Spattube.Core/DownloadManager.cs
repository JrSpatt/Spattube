using System.Collections.ObjectModel;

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

    public DownloadManager(YtDlpClient yt, AppSettings s)
    {
        _yt = yt;
        _sem = new SemaphoreSlim(Math.Max(1, s.MaxParallel));
    }

    private void Ui(Action a) { if (_ui != null) _ui.Post(_ => a(), null); else a(); }

    public DownloadItem Enqueue(DownloadRequest r, DownloadGroup? group = null)
    {
        group ??= new DownloadGroup(null);
        var it = new DownloadItem(r, item => { if (!group.Paused) Retry(item); });
        if (!Groups.Contains(group)) Groups.Insert(0, group);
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
                return;
            }
            if (it.IsRunning)
            {
                UnsuccessfulSingles.Remove(it);
                if (!Groups.Contains(group)) Groups.Insert(0, group);
            }
            else
            {
                Groups.Remove(group);
                (it.IsDone ? CompletedSingles : UnsuccessfulSingles).Insert(0, it);
            }
        };
        Items.Insert(0, it);
        it.Completion = RunAsync(it);
        return it;
    }

    private void Retry(DownloadItem item)
    {
        if (!item.Failed || item.Cts.IsCancellationRequested) return;
        item.State = "Sırada";
        item.Progress = 0;
        item.Error = item.Speed = item.Eta = "";
        item.Completion = RunAsync(item);
    }

    public async Task StopAsync()
    {
        var active = Items.Where(item => !item.Completion.IsCompleted).ToArray();
        foreach (var item in active) item.Cts.Cancel();
        await Task.WhenAll(active.Select(item => item.Completion));
    }

    private async Task RunAsync(DownloadItem it)
    {
        using var work = new DownloadWorkspace();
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
        catch (OperationCanceledException) { it.State = "İptal"; }
        catch (Exception e) { it.Error = e.Message; it.State = "Hata"; }
        finally { it.Resume(); }
    }
}
