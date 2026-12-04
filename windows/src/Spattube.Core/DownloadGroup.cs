using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using System.Collections.ObjectModel;
using System.Windows.Input;

namespace Spattube.Core;

public class DownloadGroup(string? title) : ObservableObject
{
    private static readonly HashSet<string> Watched =
        new() { nameof(DownloadItem.State), nameof(DownloadItem.Progress), nameof(DownloadItem.Speed),
                nameof(DownloadItem.Eta), nameof(DownloadItem.Title), nameof(DownloadItem.Quality) };

    public bool IsPlaylist => title != null;
    public ObservableCollection<DownloadItem> Items { get; } = new();
    public string Summary => $"{title} · {Items.Count(x => x.IsDone)}/{Items.Count} tamamlandı";
    public bool HasErrors => Items.Any(x => x.Failed);

    /// <summary>Whole list progress, 0-100.</summary>
    public double Progress => Items.Count == 0 ? 0 : Items.Sum(x => x.IsDone ? 100 : x.Progress) / Items.Count;

    /// <summary>For example "3/10 · Title · 1080p · MP4 · 2.4MiB/s · kalan 00:12".</summary>
    public string StatusLine
    {
        get
        {
            var active = Items.FirstOrDefault(x => x.State == "İndiriliyor") ?? Items.FirstOrDefault(x => x.State == "Sırada");
            if (active == null)
            {
                var failed = Items.Count(x => x.Failed);
                return failed > 0 ? $"{failed} video indirilemedi" : "";
            }
            var extra = string.Join(" · ", new[] { active.Speed, string.IsNullOrEmpty(active.Eta) ? "" : "kalan " + active.Eta }
                .Where(x => !string.IsNullOrEmpty(x)));
            return $"{Items.IndexOf(active) + 1}/{Items.Count} · {active.Title} · {active.Quality}" + (extra.Length > 0 ? " · " + extra : "");
        }
    }

    public ICommand RetryFailed => new RelayCommand(() =>
    {
        foreach (var item in Items.Where(x => x.Failed).ToArray()) item.RetryCommand.Execute(null);
    });

    public void Add(DownloadItem item)
    {
        Items.Add(item);
        item.PropertyChanged += (_, e) => { if (e.PropertyName != null && Watched.Contains(e.PropertyName)) Refresh(); };
        Refresh();
    }

    private void Refresh()
    {
        OnPropertyChanged(nameof(Summary));
        OnPropertyChanged(nameof(HasErrors));
        OnPropertyChanged(nameof(Progress));
        OnPropertyChanged(nameof(StatusLine));
    }
}
