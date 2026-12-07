using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using System.Collections.ObjectModel;
using System.Windows.Input;

namespace Spattube.Core;

public class DownloadGroup(string? title) : ObservableObject
{
    public string? Title => title;
    public bool IsPlaylist => title != null;
    internal event Action? Changed;
    public ObservableCollection<DownloadItem> Items { get; } = new();
    public string Summary => $"{title} · {Items.Count(x => x.IsDone)}/{Items.Count} tamamlandı";
    public bool HasErrors => Items.Any(x => x.Failed);

    public bool Paused { get; private set; }
    public string PauseLabel => Paused ? "Devam et" : "Tümünü duraklat";
    public bool HasPending => Items.Any(x => x.IsRunning);
    public ICommand TogglePause => new RelayCommand(() =>
    {
        Paused = !Paused;
        foreach (var item in Items) { if (Paused) item.Pause(); else item.Resume(); }
        Refresh();
        Changed?.Invoke();
    });
    public ICommand CancelAll => new RelayCommand(() =>
    {
        foreach (var item in Items.Where(x => x.IsRunning)) item.Cts.Cancel();
        Paused = false;
        Refresh();
        Changed?.Invoke();
    });
    internal void SetPausedForRestore()
    {
        Paused = true;
        Refresh();
    }

    public ICommand RetryFailed => new RelayCommand(() =>
    {
        if (Paused) return;
        foreach (var item in Items.Where(x => x.Failed).ToArray()) item.RetryCommand.Execute(null);
    });

    public void Add(DownloadItem item)
    {
        if (IsPlaylist) item.ListPosition = Items.Count + 1;
        Items.Add(item);
        if (!IsPlaylist) return;
        item.PropertyChanged += (_, e) =>
        {
            if (e.PropertyName == nameof(DownloadItem.State)) Refresh();
        };
        Refresh();
    }

    private void Refresh()
    {
        if (!HasPending) Paused = false;
        OnPropertyChanged(nameof(PauseLabel));
        OnPropertyChanged(nameof(HasPending));
        OnPropertyChanged(nameof(Summary));
        OnPropertyChanged(nameof(HasErrors));
    }
}
