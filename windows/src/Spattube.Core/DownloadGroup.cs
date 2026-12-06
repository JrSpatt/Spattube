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
            var lines = new List<string>();
            for (int i = 0; i < Items.Count; ++i)
            {
                var item = Items[i];
                if (item.State != "İndiriliyor") continue;
                string extra = string.Join(" · ", new[] { item.Speed, string.IsNullOrEmpty(item.Eta) ? "" : "kalan " + item.Eta }
                    .Where(x => !string.IsNullOrEmpty(x)));
                lines.Add($"{i + 1}/{Items.Count} · {item.Title} · {item.Quality}" + (extra.Length > 0 ? " · " + extra : ""));
            }
            int failed = Items.Count(x => x.Failed);
            if (failed > 0) lines.Add($"{failed} video indirilemedi");
            if (lines.Count == 0 && Items.Any(x => x.State == "Sırada")) lines.Add("Sırada");
            return string.Join(Environment.NewLine, lines);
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
