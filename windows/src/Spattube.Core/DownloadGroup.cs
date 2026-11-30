using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using System.Collections.ObjectModel;
using System.Windows.Input;

namespace Spattube.Core;

public class DownloadGroup(string? title) : ObservableObject
{
    public bool IsPlaylist => title != null;
    public ObservableCollection<DownloadItem> Items { get; } = new();
    public string Summary => $"{title} · {Items.Count(x => x.IsDone)}/{Items.Count} tamamlandı";
    public bool HasErrors => Items.Any(x => x.Failed);
    public ICommand RetryFailed => new RelayCommand(() =>
    {
        foreach (var item in Items.Where(x => x.Failed).ToArray()) item.RetryCommand.Execute(null);
    });
    public void Add(DownloadItem item)
    {
        Items.Add(item);
        item.PropertyChanged += (_, e) => { if (e.PropertyName == nameof(item.State)) Refresh(); };
        Refresh();
    }
    private void Refresh()
    {
        OnPropertyChanged(nameof(Summary));
        OnPropertyChanged(nameof(HasErrors));
    }
}
