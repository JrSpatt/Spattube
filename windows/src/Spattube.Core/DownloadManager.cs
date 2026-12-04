using System.Collections.ObjectModel;

namespace Spattube.Core;

/// <summary>İndirme kuyruğu. UI thread'inde oluşturulmalı (güncellemeleri o thread'e taşır).</summary>
public class DownloadManager
{
    public ObservableCollection<DownloadItem> Items { get; } = new();

    public ObservableCollection<DownloadGroup> Groups { get; } = new();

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
        var it = new DownloadItem(r, Retry);
        if (group == null) { group = new DownloadGroup(null); Groups.Insert(0, group); }
        group.Add(it);
        Items.Insert(0, it);
        it.Completion = Task.Run(() => RunAsync(it));
        return it;
    }

    private void Retry(DownloadItem item)
    {
        if (!item.Failed || item.Cts.IsCancellationRequested) return;
        item.State = "Sırada";
        item.Progress = 0;
        item.Error = item.Speed = item.Eta = "";
        item.Completion = Task.Run(() => RunAsync(item));
    }

    public async Task StopAsync()
    {
        var active = Items.Where(item => !item.Completion.IsCompleted).ToArray();
        foreach (var item in active) item.Cts.Cancel();
        await Task.WhenAll(active.Select(item => item.Completion));
    }

    private async Task RunAsync(DownloadItem it)
    {
        try
        {
            await _sem.WaitAsync(it.Cts.Token);
            try
            {
                Ui(() => it.State = "İndiriliyor");
                long lastUpdate = 0;
                await _yt.DownloadAsync(it.Request,
                    (pct, spd, eta) =>
                    {
                        var now = Environment.TickCount64;
                        var previous = Interlocked.Read(ref lastUpdate);
                        if (now - previous < 250 || Interlocked.CompareExchange(ref lastUpdate, now, previous) != previous) return;
                        Ui(() => { it.Progress = pct; it.Speed = spd; it.Eta = eta; });
                    },
                    t => Ui(() => it.Title = t),
                    f => Ui(() => it.FilePath = f),
                    it.Cts.Token,
                    h => { if (int.TryParse(h, out var height) && height > 0) Ui(() => it.ActualHeight = height); });
                Ui(() => { it.Progress = 100; it.Speed = ""; it.Eta = ""; it.State = "Tamamlandı"; });
            }
            finally { _sem.Release(); }
        }
        catch (OperationCanceledException) { Ui(() => it.State = "İptal"); }
        catch (Exception e) { Ui(() => { it.Error = e.Message; it.State = "Hata"; }); }
    }
}
