using System.Text.Json;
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
    private bool _early;
    private string _label = "İndir";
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
        if (listUrl != null) { _label = "Bu videoyu indir"; BtnDl.Content = _label; }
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

    /// <summary>The thumbnail of a YouTube video needs no extraction, so it can appear immediately.</summary>
    private static string? YouTubeThumbnail(string url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var u)) return null;
        var host = u.IdnHost;
        string? id = null;
        if (host == "youtu.be") id = u.AbsolutePath.Trim('/');
        else if (host == "youtube.com" || host.EndsWith(".youtube.com", StringComparison.OrdinalIgnoreCase))
            id = u.AbsolutePath.StartsWith("/shorts/", StringComparison.Ordinal)
                ? u.AbsolutePath["/shorts/".Length..].Split('/')[0]
                : System.Web.HttpUtility.ParseQueryString(u.Query)["v"];
        return id is { Length: 11 } && id.All(c => char.IsAsciiLetterOrDigit(c) || c is '-' or '_')
            ? "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg" : null;
    }

    /// <summary>YouTube's public oEmbed answer arrives quickly. It fills the title and channel while the full resolve runs.</summary>
    private async Task LoadQuickTitleAsync()
    {
        if (YouTubeThumbnail(_url) == null) return;
        try
        {
            using var limit = CancellationTokenSource.CreateLinkedTokenSource(_closed.Token);
            limit.CancelAfter(TimeSpan.FromSeconds(4));
            var json = await Http.GetStringAsync("https://www.youtube.com/oembed?format=json&url=" + Uri.EscapeDataString(_url), limit.Token);
            if (_info != null) return;
            using var doc = JsonDocument.Parse(json);
            if (doc.RootElement.TryGetProperty("title", out var t) && t.GetString() is { Length: > 0 } title) TitleText.Text = title;
            if (doc.RootElement.TryGetProperty("author_name", out var a) && a.GetString() is { Length: > 0 } author) SubText.Text = author;
        }
        catch { }
    }

    /// <summary>Shows the last used choice while the real list loads, so the download can start at once.</summary>
    private void ShowLastChoice()
    {
        var s = App.Settings;
        if (!s.HasPreference || s.LastHeight <= 0) return;
        _early = true;
        RbAudio.IsChecked = s.LastAudio;
        RbVideo.IsChecked = !s.LastAudio;
        CbQuality.ItemsSource = new[] { $"{s.LastHeight}p" };
        CbQuality.SelectedIndex = 0;
        FillExt();
        BtnDl.Content = "Son seçimle indir";
        BtnDl.IsEnabled = true;
    }

    private async Task LoadAsync()
    {
        try
        {
            _ = LoadThumbAsync(YouTubeThumbnail(_url));
            _ = LoadQuickTitleAsync();
            ShowLastChoice();
            _info = await App.Yt.GetInfoAsync(_url, _closed.Token);
            _early = false;
            BtnDl.Content = _label;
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
            _early = false;
            BtnDl.IsEnabled = false;
            BtnDl.Content = _label;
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
        if (App.Exiting) return;
        if (_info == null)
        {
            // The list is still loading: download with the last choice and the saved height as the upper limit.
            if (!_early || CbExt.SelectedItem is not string earlyExt) return;
            var early = App.Settings;
            var earlyAudio = RbAudio.IsChecked == true;
            early.LastAudio = earlyAudio;
            if (earlyAudio) early.LastAudioExt = earlyExt; else early.LastVideoExt = earlyExt;
            if (ChkSkip.IsChecked == true) early.SkipPopup = true;
            try { early.Save(); } catch { }
            App.Manager.Enqueue(new DownloadRequest(_url, earlyAudio, early.LastHeight, earlyExt, AllowLower: true));
            Dismissed?.Invoke();
            return;
        }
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
        try { s.Save(); } catch { }

        var item = App.Manager.Enqueue(new DownloadRequest(_url, audio, h, ext));
        item.Title = _info.Title;
        Dismissed?.Invoke();
    }

    private void Close_Click(object? sender, RoutedEventArgs e) => Dismissed?.Invoke();

}
