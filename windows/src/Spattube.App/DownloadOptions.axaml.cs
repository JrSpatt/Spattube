using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Interactivity;
using Avalonia.Media.Imaging;
using Spattube.Core;

namespace Spattube.UI;

/// <summary>IDM tarzı küçük indirme penceresi: kalite / uzantı seç → İndir.</summary>
public partial class DownloadOptions : UserControl
{
    private static readonly HttpClient Http = new();
    private readonly string _url;
    private VideoInfo? _info;
    private readonly CancellationTokenSource _closed = new();

    private static readonly string[] VideoExts = { "mp4", "mkv", "webm" };
    private static readonly string[] AudioExts = { "mp3", "m4a", "opus" };

    public event Action? Dismissed;
    public DownloadOptions() : this("") { }
    public DownloadOptions(string url)
    {
        _url = url;
        InitializeComponent();
        var listUrl = YtDlpClient.PlaylistUrl(url);
        OpenList.IsVisible = listUrl != null;
        if (listUrl != null) BtnDl.Content = "Bu videoyu indir";
        if (listUrl != null && new Uri(url).AbsolutePath.TrimEnd('/') == "/playlist")
            ShowPlaylist(this, new RoutedEventArgs());
        else Loaded += async (_, _) => await LoadAsync();
        DetachedFromVisualTree += (_, _) => _closed.Cancel();
    }

    private void ShowPlaylist(object? sender, RoutedEventArgs e)
    {
        var url = YtDlpClient.PlaylistUrl(_url);
        if (url == null) return;
        _closed.Cancel();
        var panel = new PlaylistOptions(url);
        panel.Dismissed += () => Dismissed?.Invoke();
        Content = panel;
    }

    private async Task LoadAsync()
    {
        try
        {
            _info = await App.Yt.GetInfoAsync(_url, _closed.Token);
            TitleText.Text = _info.Title;
            SubText.Text = string.Join(" · ", new[] { _info.Uploader, Fmt(_info.Duration) }.Where(x => !string.IsNullOrEmpty(x)));

            var s = App.Settings;
            RbAudio.IsEnabled = _info.HasAudio;
            RbVideo.IsEnabled = _info.Heights.Count > 0;
            var audio = _info.HasAudio && (s.LastAudio || !RbVideo.IsEnabled);
            RbAudio.IsChecked = audio;
            RbVideo.IsChecked = !audio;
            CbQuality.ItemsSource = _info.Heights.Select(h => $"{h}p").ToList();
            var idx = _info.Heights.FindIndex(h => h <= s.LastHeight);
            CbQuality.SelectedIndex = idx < 0 ? _info.Heights.Count - 1 : idx;
            FillExt();

            Busy.IsVisible = false;
            BtnDl.IsEnabled = true;
            _ = LoadThumbAsync(_info.Thumbnail);
        }
        catch (OperationCanceledException) when (_closed.IsCancellationRequested) { return; }
        catch (Exception e)
        {
            Busy.IsVisible = false;
            TitleText.Text = "Bilgi alınamadı";
            ErrText.Text = e.Message;
            ErrText.IsVisible = true;
        }

    }

    private async Task LoadThumbAsync(string? url)
    {
        if (string.IsNullOrEmpty(url)) return;
        try
        {
            var bytes = await Http.GetByteArrayAsync(url, _closed.Token);
            Thumb.Source = new Bitmap(new MemoryStream(bytes));
        }
        catch { }
    }

    private static string Fmt(double? sec)
    {
        if (sec == null) return "";
        var t = TimeSpan.FromSeconds(sec.Value);
        return t.TotalHours >= 1 ? t.ToString(@"h\:mm\:ss") : t.ToString(@"m\:ss");
    }

    private void FillExt()
    {
        var audio = RbAudio.IsChecked == true;
        var exts = audio ? AudioExts : VideoExts;
        CbExt.ItemsSource = exts;
        var last = audio ? App.Settings.LastAudioExt : App.Settings.LastVideoExt;
        var i = Array.IndexOf(exts, last);
        CbExt.SelectedIndex = i < 0 ? 0 : i;
        CbQuality.IsEnabled = !audio;
    }

    private void Mode_Changed(object? sender, RoutedEventArgs e)
    {
        if (CbExt != null && RbAudio != null) FillExt();
    }

    private void Download_Click(object? sender, RoutedEventArgs e)
    {
        if (App.Exiting || _info == null) return;
        var audio = RbAudio.IsChecked == true;
        var ext = (string)CbExt.SelectedItem!;
        var h = _info.Heights.ElementAtOrDefault(CbQuality.SelectedIndex);
        if (!audio && h <= 0) return;

        var s = App.Settings;
        s.HasPreference = true;
        s.LastAudio = audio;
        if (!audio) s.LastHeight = h;
        if (audio) s.LastAudioExt = ext; else s.LastVideoExt = ext;
        if (ChkSkip.IsChecked == true) s.SkipPopup = true;
        s.Save();

        var item = App.Manager.Enqueue(new DownloadRequest(_url, audio, h, ext));
        item.Title = _info.Title;
        Dismissed?.Invoke();
    }

    private void Close_Click(object? sender, RoutedEventArgs e) => Dismissed?.Invoke();

}
