using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Platform.Storage;
using Avalonia.Interactivity;
using Avalonia.Threading;
using Spattube.Core;

namespace Spattube.UI;

public partial class MainWindow : Window
{
    public MainWindow()
    {
        InitializeComponent();
        DownloadList.ItemsSource = App.Manager.Items;
        LoadSettings();

        App.Tools.Status += s => Dispatcher.UIThread.Post(() => Footer.Text = s);
        Opened += async (_, _) => await RefreshVersion();
        Closing += (_, e) =>
        {
            if (!App.Exiting) { e.Cancel = true; if (App.Settings.MinimizeOnClose) WindowState = WindowState.Minimized; else Dispatcher.UIThread.Post(App.ExitApp); } // kapatınca tepside çalışmaya devam
        };
    }

    internal void ReportStatus(string message) => Footer.Text = message;

    private void LoadSettings()
    {
        var s = App.Settings;
        FormatBox.ItemsSource = new[] { "mp4", "mkv", "webm", "mp3", "m4a", "opus" };
        FormatBox.SelectedItem = s.LastAudio ? s.LastAudioExt : s.LastVideoExt;
        HeightBox.ItemsSource = new[] { 144, 240, 360, 480, 720, 1080, 1440, 2160, 4320, s.LastHeight }.Distinct().OrderBy(x => x).ToArray();
        HeightBox.SelectedItem = s.LastHeight;
        MinimizeChk.IsChecked = s.MinimizeOnClose;
        CornerBox.ItemsSource = new[] { "Sağ üst", "Sol üst", "Sağ alt", "Sol alt" };
        CornerBox.SelectedIndex = Math.Max(0, Array.IndexOf(Corners, s.ButtonCorner));
        DirBox.Text = s.DownloadDir;
        ParBox.Value = s.MaxParallel;
        AriaChk.IsChecked = s.UseAria2;
        AutoChk.IsChecked = s.AutoUpdate;
        AskChk.IsChecked = !s.SkipPopup;
    }

    private static readonly string[] Corners = { "top-right", "top-left", "bottom-right", "bottom-left" };
    private async void ChooseFolder(object? sender, RoutedEventArgs e)
    {
        var folders = await StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { Title = "İndirme klasörünü seç" });
        if (folders.FirstOrDefault()?.TryGetLocalPath() is string path) DirBox.Text = path;
    }

    private async Task RefreshVersion()
    {
        try { VerText.Text = "Motor (yt-dlp) sürümü: " + await App.Yt.VersionAsync(); }
        catch (Exception e) { VerText.Text = "Motor sürümü alınamadı: " + e.Message; }
    }

    private void Go_Click(object? sender, RoutedEventArgs e) {
        if (!Uri.TryCreate(UrlBox.Text?.Trim(), UriKind.Absolute, out var url) || url.Scheme is not ("http" or "https"))
        { Footer.Text = "Geçerli bir video bağlantısı gir."; return; }
        var options = new DownloadOptions(url.AbsoluteUri);
        options.Dismissed += () => { Overlay.IsVisible = false; OptionsHost.Content = null; LoadSettings(); };
        OptionsHost.Content = options;
        Overlay.IsVisible = true;
        UrlBox.Text = "";
    }

    private void UrlBox_KeyDown(object? sender, KeyEventArgs e)
    {
        if (e.Key == Key.Enter) Go_Click(sender, e);
    }

    private void Save_Click(object? sender, RoutedEventArgs e)
    {
        var s = App.Settings;
        if (!string.IsNullOrWhiteSpace(DirBox.Text)) s.DownloadDir = DirBox.Text.Trim();
        s.MaxParallel = (int)(ParBox.Value ?? 2);
        s.UseAria2 = AriaChk.IsChecked == true;
        s.AutoUpdate = AutoChk.IsChecked == true;
        s.SkipPopup = AskChk.IsChecked != true;
        s.MinimizeOnClose = MinimizeChk.IsChecked == true;
        s.ButtonCorner = Corners[CornerBox.SelectedIndex];
        if (FormatBox.SelectedItem is string format && HeightBox.SelectedItem is int height)
        {
            s.HasPreference = true;
            s.LastAudio = format is "mp3" or "m4a" or "opus";
            if (s.LastAudio) s.LastAudioExt = format; else s.LastVideoExt = format;
            s.LastHeight = height;
        }
        s.Save();
        StatusText.Text = "Kaydedildi. (Aynı anda indirme sayısı uygulama yeniden başlayınca geçerli olur.)";
    }

    private async void Update_Click(object? sender, RoutedEventArgs e)
    {
        BtnUpdate.IsEnabled = false;
        StatusText.Text = "Motor güncelleniyor…";
        try { StatusText.Text = "Güncelleme: " + await App.Yt.UpdateAsync(); }
        catch (Exception ex) { StatusText.Text = "Güncelleme hatası: " + ex.Message; }
        await RefreshVersion();
        BtnUpdate.IsEnabled = true;
    }

    private async void Bind_Click(object? sender, RoutedEventArgs e)
    {
        BtnBind.IsEnabled = false;
        try
        {
            await Task.Run(ExtensionInstaller.Install);
            var folder = ExtensionInstaller.InstallDirectory;
            bool copied = false;
            try { if (Clipboard is { } clipboard) { await clipboard.SetTextAsync(folder); copied = true; } }
            catch (Exception) { /* Yol ayrıca ekranda gösterilir. */ }
            var browser = (BrowserBox.SelectedItem as ComboBoxItem)?.Content?.ToString() ?? "Chrome";
            bool opened;
            try { opened = ExtensionInstaller.OpenBrowser(browser); } catch (Exception) { opened = false; }
            var hint = opened ? "" : $"{browser} uzantılar sayfasını aç. ";
            StatusText.Text = hint + "Geliştirici modunu aç. “Paketlenmemiş öğe yükle” ile aşağıdaki klasörü seç. " +
                (copied ? "Yol panoya kopyalandı." : "") + "\n" + folder + "\nÖnceden kurduysan uzantıyı yenile.";
        }
        catch (Exception ex) { StatusText.Text = "Hata: " + ex.Message; }
        finally { BtnBind.IsEnabled = true; }
    }
}
