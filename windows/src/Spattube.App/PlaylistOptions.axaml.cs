using Avalonia.Controls;
using Avalonia.Interactivity;
using CommunityToolkit.Mvvm.ComponentModel;
using Spattube.Core;

namespace Spattube.UI;

public sealed class PlaylistChoice(PlaylistEntry entry) : ObservableObject
{
    private bool selected = true;
    public PlaylistEntry Entry => entry;
    public string Label => $"{entry.Index}. {entry.Title}";
    public bool Selected { get => selected; set => SetProperty(ref selected, value); }
}

public partial class PlaylistOptions : UserControl
{
    private readonly CancellationTokenSource _closed = new();
    private PlaylistChoice[] _choices = [];
    private readonly List<(PlaylistEntry Entry, int Height, bool Lower)> _ready = new();
    private string _title = "Liste";
    private bool _review;
    private bool _batch;
    private bool Audio => Format.SelectedItem is "mp3" or "m4a" or "opus";
    public event Action? Dismissed;

    public PlaylistOptions() : this("") { }
    public PlaylistOptions(string url)
    {
        InitializeComponent();
        Format.ItemsSource = new[] { "mp4", "mkv", "webm", "mp3", "m4a", "opus" };
        Format.SelectedItem = App.Settings.LastAudio ? App.Settings.LastAudioExt : App.Settings.LastVideoExt;
        Quality.ItemsSource = new[] { 144, 240, 360, 480, 720, 1080, 1440, 2160, 4320, App.Settings.LastHeight }.Distinct().Order().ToArray();
        Quality.SelectedItem = App.Settings.LastHeight;
        Fallback.ItemsSource = new[] { "Eksik kaliteyi atla", "Mevcut düşük kaliteyi kullan" };
        Fallback.SelectedIndex = 0;
        Loaded += async (_, _) =>
        {
            try
            {
                var list = await App.Yt.GetPlaylistAsync(url, _closed.Token);
                _title = list.Title;
                _choices = list.Entries.Select(e => new PlaylistChoice(e)).ToArray();
                foreach (var c in _choices) c.PropertyChanged += (_, _) => { if (!_batch) CountSelected(); };
                Heading.Text = $"{_title} · {_choices.Length} video";
                FolderHint.Text = $"Videolar “{_title}” adlı klasöre kaydedilir.";
                Videos.ItemsSource = _choices;
                Editor.IsEnabled = true;
                CountSelected();
            }
            catch (OperationCanceledException) when (_closed.IsCancellationRequested) { }
            catch (Exception ex) { Status.Text = ex.Message; }
        };
        DetachedFromVisualTree += (_, _) => _closed.Cancel();
    }

    private void CountSelected()
    {
        var count = _choices.Count(x => x.Selected);
        Status.Text = $"{count} video seçildi";
        Now.Content = count == _choices.Length ? $"Hepsini indir ({count})" : $"Seçili {count} videoyu indir";
        Now.IsEnabled = count > 0;
        Now.IsVisible = true;
        Next.Content = "Önce kalitelerini kontrol et";
        Next.IsEnabled = count > 0;
    }

    private void Select(Func<int, bool> matches)
    {
        _batch = true;
        foreach (var c in _choices) c.Selected = matches(c.Entry.Index);
        _batch = false;
        CountSelected();
    }

    private void SelectAll(object? s, RoutedEventArgs e) => Select(_ => true);
    private void SelectNone(object? s, RoutedEventArgs e) => Select(_ => false);
    private void SelectRange(object? s, RoutedEventArgs e)
    {
        var ranges = new List<(int Start, int End)>();
        foreach (var part in (RangeBox.Text ?? "").Split(','))
        {
            var bounds = part.Split('-', StringSplitOptions.TrimEntries);
            if (bounds.Length > 2 || !int.TryParse(bounds[0], out var start) ||
                !int.TryParse(bounds[^1], out var end) || start < 1 || end < start)
            { Status.Text = "Geçerli bir aralık gir: 1-5, 8, 12"; return; }
            ranges.Add((start, end));
        }
        Select(i => ranges.Any(r => i >= r.Start && i <= r.End));
    }
    private void FormatChanged(object? s, SelectionChangedEventArgs e)
    { if (Quality != null) Quality.IsEnabled = !Audio; }
    private void CloseClick(object? s, RoutedEventArgs e) => Dismissed?.Invoke();
    private void EditAgain(object? s, RoutedEventArgs e)
    {
        _review = false;
        Back.IsVisible = Fallback.IsVisible = false;
        Editor.IsEnabled = true;
        CountSelected();
    }
    private void FallbackChanged(object? s, SelectionChangedEventArgs e)
    { if (_review) UpdateConfirmation(); }

    private void UpdateConfirmation()
    {
        var count = _ready.Count(x => !x.Lower || Fallback.SelectedIndex == 1);
        Next.Content = $"Seçili {count} videoyu indir";
        Next.IsEnabled = count > 0;
    }

    /// <summary>One click: queue every selected video without checking each one first. yt-dlp picks the best quality up to the chosen limit.</summary>
    private void DownloadNow(object? s, RoutedEventArgs e)
    {
        if (App.Exiting || Format.SelectedItem is not string ext || Quality.SelectedItem is not int wanted) return;
        var chosen = _choices.Where(c => c.Selected).ToArray();
        if (chosen.Length == 0) return;
        var group = new DownloadGroup(_title);
        // Enqueue registers the group when its first item is accepted.
        foreach (var choice in chosen)
        {
            var request = new DownloadRequest(choice.Entry.Url, Audio, wanted, ext, AllowLower: true,
                Index: choice.Entry.Index, Subdirectory: _title);
            App.Manager.Enqueue(request, group).Title = choice.Entry.Title;
        }
        Dismissed?.Invoke();
    }

    private async void Proceed(object? s, RoutedEventArgs e)
    {
        if (App.Exiting || Format.SelectedItem is not string ext || Quality.SelectedItem is not int wanted) return;
        if (_review)
        {
            var group = new DownloadGroup(_title);
            // Enqueue registers the group when its first item is accepted.
            foreach (var (entry, height, lower) in _ready)
            {
                if (lower && Fallback.SelectedIndex != 1) continue;
                var request = new DownloadRequest(entry.Url, Audio, height, ext, Index: entry.Index,
                    Subdirectory: _title);
                App.Manager.Enqueue(request, group).Title = entry.Title;
            }
            Dismissed?.Invoke();
            return;
        }
        Editor.IsEnabled = Next.IsEnabled = false;
        Now.IsVisible = false;
        _ready.Clear();
        var selected = _choices.Where(c => c.Selected).ToArray();
        var audio = Audio;
        var inspected = 0;
        var candidates = new (PlaylistEntry Entry, int Height, bool Lower)?[selected.Length];
        IProgress<int> progress = new Progress<int>(count =>
        {
            if (!_review && !_closed.IsCancellationRequested)
                Status.Text = $"Kaliteler kontrol ediliyor · {count}/{selected.Length}";
        });
        try
        {
            var options = new ParallelOptions { MaxDegreeOfParallelism = 3, CancellationToken = _closed.Token };
            await Parallel.ForEachAsync(Enumerable.Range(0, selected.Length), options, async (index, token) =>
            {
                var entry = selected[index].Entry;
                try
                {
                    var info = await App.Yt.GetInfoAsync(entry.Url, token);
                    var height = info.Heights.FirstOrDefault(h => h <= wanted);
                    if (audio ? info.HasAudio : height > 0)
                        candidates[index] = (entry, height, !audio && height < wanted);
                }
                catch (Exception) when (!token.IsCancellationRequested) { }
                progress.Report(Interlocked.Increment(ref inspected));
            });
        }
        catch (OperationCanceledException) when (_closed.IsCancellationRequested) { return; }
        foreach (var candidate in candidates)
            if (candidate is { } item) _ready.Add(item);
        var unavailable = selected.Length - _ready.Count;
        _review = true;
        var lowerCount = _ready.Count(x => x.Lower);
        Status.Text = $"Seçilen kalite mevcut: {_ready.Count - lowerCount} · Daha düşük kalite: {lowerCount} · Erişilemeyen veya uygun biçimi olmayan: {unavailable}";
        Back.IsVisible = true;
        Fallback.IsVisible = lowerCount > 0;
        UpdateConfirmation();
    }
}
