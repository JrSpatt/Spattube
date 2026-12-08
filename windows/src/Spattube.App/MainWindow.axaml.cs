using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Platform.Storage;
using Avalonia.Interactivity;
using Avalonia.Threading;
using Spattube.Core;

namespace Spattube.UI;

public partial class MainWindow : Window
{
    private bool _loading;
    private AppRelease? _pendingRelease;
    public MainWindow()
    {
        InitializeComponent();
        DownloadList.ItemsSource = App.Manager.Groups;
        CompletedList.ItemsSource = App.Manager.CompletedSingles;
        UnsuccessfulList.ItemsSource = App.Manager.UnsuccessfulSingles;
        LoadSettings();

        ParBox.ValueChanged += (_, _) => SaveSettings();
        foreach (var box in new[] { AskChk, AriaChk, AutoChk, ReuseChk, ShowButtonChk })
            box.IsCheckedChanged += (_, _) => SaveSettings();
        foreach (var box in new[] { FormatBox, HeightBox, CornerBox, BrowserBox })
            box.SelectionChanged += (_, _) => SaveSettings();
        Tabs.SelectionChanged += (_, e) => { if (e.Source == Tabs && SettingsTab.IsSelected) LoadSettings(); };
        UrlBox.PastingFromClipboard += async (_, e) =>
        {
            if (Clipboard == null) return;
            e.Handled = true;
            try
            {
                if (await Clipboard.GetTextAsync() is not string pasted) return;
                UrlBox.SelectedText = pasted.Trim();
                if (Uri.TryCreate(UrlBox.Text, UriKind.Absolute, out var uri) && uri.Scheme is "http" or "https")
                    Go_Click(this, new RoutedEventArgs());
            }
            catch (Exception ex) { Footer.Text = ex.Message; }
        };
        App.Tools.Status += s => Dispatcher.UIThread.Post(() => Footer.Text = s);
        Opened += async (_, _) => { RefreshExtensionNotice(); await RefreshVersion(); };
        Activated += (_, _) => RefreshExtensionNotice();
        Closing += (_, e) =>
        {
            if (!App.Exiting) { e.Cancel = true; Dispatcher.UIThread.Post(App.ExitApp); }
        };
    }

    internal void ReportStatus(string message) => Footer.Text = message;

    internal void ShowAppUpdate(AppRelease release)
    {
        _pendingRelease = release;
        UpdateBannerText.Text = $"Yeni Spattube sürümü hazır ({release.Tag}).";
        UpdateBanner.IsVisible = true;
    }

    internal void RefreshExtensionNotice()
    {
        var bundled = ExtensionInstaller.BundledVersion();
        if (!ExtensionInstaller.IsInstalled || string.IsNullOrWhiteSpace(bundled))
        {
            ExtensionBanner.IsVisible = false;
            return;
        }
        var latest = AppSettings.Load();
        if (!string.IsNullOrWhiteSpace(latest.LastExtensionVersion))
            App.Settings.LastExtensionVersion = latest.LastExtensionVersion;
        var seen = App.Settings.LastExtensionVersion;
        var dismissed = App.Settings.DismissedExtensionNoticeVersion;
        var needsReload = (string.IsNullOrWhiteSpace(seen) || AppUpdater.CompareVersions(bundled, seen) > 0)
            && !string.Equals(dismissed, bundled, StringComparison.Ordinal);
        ExtensionBannerText.Text = $"Tarayıcı uzantısı v{bundled} sürümüne güncellendi. Tarayıcının Uzantılar sayfasında Yenile düğmesine bas.";
        ExtensionBanner.IsVisible = needsReload;
    }

    private void DismissExtensionNotice_Click(object? sender, RoutedEventArgs e)
    {
        ExtensionBanner.IsVisible = false;
        if (ExtensionInstaller.BundledVersion() is { Length: > 0 } v)
        {
            App.Settings.DismissedExtensionNoticeVersion = v;
            try { App.Settings.Save(); } catch { }
        }
    }

    private void DismissAppUpdate_Click(object? sender, RoutedEventArgs e) => UpdateBanner.IsVisible = false;

    private async void InstallAppUpdate_Click(object? sender, RoutedEventArgs e)
    {
        if (_pendingRelease is not { } release) return;
        BtnInstallAppUpdate.IsEnabled = false;
        try
        {
            await AppUpdater.DownloadAndLaunchAsync(release, msg => Avalonia.Threading.Dispatcher.UIThread.Post(() => Footer.Text = msg));
            UpdateBanner.IsVisible = false;
        }
        catch (Exception ex) { Footer.Text = "Güncelleme indirilemedi: " + ex.Message; }
        finally { BtnInstallAppUpdate.IsEnabled = true; }
    }

    private async void CheckAppUpdate_Click(object? sender, RoutedEventArgs e)
    {
        BtnAppUpdate.IsEnabled = false;
        StatusText.Text = "Uygulama güncellemeleri denetleniyor…";
        try
        {
            var release = await AppUpdater.CheckAsync();
            App.Settings.LastAppUpdateCheck = DateTime.Now;
            try { App.Settings.Save(); } catch { }
            if (release != null)
            {
                ShowAppUpdate(release);
                StatusText.Text = $"Yeni sürüm hazır: {release.Tag} (İndirmeler sekmesinden kurabilirsin).";
            }
            else StatusText.Text = $"Spattube güncel (v{AppUpdater.CurrentVersion}).";
        }
        catch (Exception ex) { StatusText.Text = "Güncelleme denetlenemedi: " + ex.Message; }
        finally { BtnAppUpdate.IsEnabled = true; }
    }

    private void LoadSettings()
    {
        var s = App.Settings;
        _loading = true;
        BrowserBox.SelectedIndex = Math.Clamp(s.BrowserIndex, 0, 3);
        FormatBox.ItemsSource = new[] { "mp4", "mkv", "webm", "mp3", "m4a", "opus" };
        FormatBox.SelectedItem = s.LastAudio ? s.LastAudioExt : s.LastVideoExt;
        HeightBox.ItemsSource = new[] { 144, 240, 360, 480, 720, 1080, 1440, 2160, 4320, s.LastHeight }.Distinct().OrderBy(x => x).ToArray();
        HeightBox.SelectedItem = s.LastHeight;
        CornerBox.ItemsSource = new[] { "Sağ üst", "Sol üst", "Sağ alt", "Sol alt" };
        CornerBox.SelectedIndex = Math.Max(0, Array.IndexOf(Corners, s.ButtonCorner));
        DirBox.Text = s.DownloadDir;
        ParBox.Value = s.MaxParallel;
        AriaChk.IsChecked = s.UseAria2;
        AutoChk.IsChecked = s.AutoUpdate;
        ReuseChk.IsChecked = s.ReuseResolve;
        ShowButtonChk.IsChecked = s.ShowPageButton;
        AskChk.IsChecked = !s.SkipPopup;
        DiagText.Text = Diagnostics.Snapshot();
        _loading = false;
        UpdateSummary();
    }

    private static readonly string[] Corners = { "top-right", "top-left", "bottom-right", "bottom-left" };
    private async void ChooseFolder(object? sender, RoutedEventArgs e)
    {
        var folders = await StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { Title = "İndirme klasörünü seç" });
        if (folders.FirstOrDefault()?.TryGetLocalPath() is string path) { DirBox.Text = path; SaveSettings(); }
    }

    private void RefreshDiagnostics(object? sender, RoutedEventArgs e) => DiagText.Text = Diagnostics.Snapshot();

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

    private void UpdateSummary()
    {
        var s = App.Settings;
        HeightBox.IsEnabled = !s.LastAudio;
        Preference.IsVisible = s.SkipPopup;
        Preference.Text = s.LastAudio ? $"Ses · {s.LastAudioExt.ToUpperInvariant()}" :
            $"Video · {s.LastVideoExt.ToUpperInvariant()} · {s.LastHeight}p";
    }

    private void SaveSettings()
    {
        if (_loading || CornerBox.SelectedIndex < 0) return;
        var s = App.Settings;
        if (!string.IsNullOrWhiteSpace(DirBox.Text)) s.DownloadDir = DirBox.Text.Trim();
        s.MaxParallel = (int)(ParBox.Value ?? 2);
        s.UseAria2 = AriaChk.IsChecked == true;
        s.AutoUpdate = AutoChk.IsChecked == true;
        s.ReuseResolve = ReuseChk.IsChecked == true;
        s.ShowPageButton = ShowButtonChk.IsChecked == true;
        s.SkipPopup = AskChk.IsChecked != true;
        s.ButtonCorner = Corners[CornerBox.SelectedIndex];
        if (FormatBox.SelectedItem is string format && HeightBox.SelectedItem is int height)
        {
            s.HasPreference = true;
            s.LastAudio = format is "mp3" or "m4a" or "opus";
            if (s.LastAudio) s.LastAudioExt = format; else s.LastVideoExt = format;
            s.LastHeight = height;
        }
        s.BrowserIndex = BrowserBox.SelectedIndex;
        UpdateSummary();
        try { s.Save(); }
        catch (Exception ex) { StatusText.Text = "Ayar kaydedilemedi. " + ex.Message; }
    }

    private void ShowHelp(object? sender, RoutedEventArgs e)
    {
        var close = new Button { Content = "Kapat" };
        close.Click += (_, _) => { Overlay.IsVisible = false; OptionsHost.Content = null; };
        var panel = new StackPanel { Spacing = 12 };
        panel.Children.Add(new TextBlock { Text = "Uzantı nasıl kurulur?", FontSize = 19 });
        foreach (var line in new[] {
            "1. Tarayıcını seç ve Uzantıyı kur düğmesine bas. Uzantı klasörünün yolu panoya kopyalanır.",
            "2. Tarayıcıda açılan kurulum rehberinden uzantılar adresini kopyala. Adres çubuğuna yapıştır ve Geliştirici modu seçeneğini aç.",
            "3. Paketlenmemiş öğe yükle düğmesine bas. Kopyalanan yolu yapıştır ve klasörü seç.",
            "Önceden kurduysan güncellemeden sonra uzantının Yenile düğmesine bas." })
            panel.Children.Add(new TextBlock { Text = line, TextWrapping = Avalonia.Media.TextWrapping.Wrap });
        panel.Children.Add(close);
        var cardBg = this.TryFindResource("SystemControlBackgroundAltHighBrush", ActualThemeVariant, out var res) && res is Avalonia.Media.IBrush brush
            ? brush : Avalonia.Media.Brush.Parse("#23252B");
        OptionsHost.Content = new Border { Background = cardBg, Padding = new Avalonia.Thickness(18),
            CornerRadius = new Avalonia.CornerRadius(14), Child = panel };
        Overlay.IsVisible = true;
        close.Focus();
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
            if (browser == "Firefox")
            {
                StatusText.Text = "Firefox eklentiler sayfasından Mozilla imzalı Spattube XPI dosyasını seç.";
                return;
            }
            var hint = opened ? "Tarayıcıda açılan kurulum rehberinden uzantılar adresini kopyala. " : $"{browser} uzantılar sayfasını aç. ";
            StatusText.Text = hint + "Geliştirici modunu aç. “Paketlenmemiş öğe yükle” ile aşağıdaki klasörü seç. " +
                (copied ? "Yol panoya kopyalandı." : "") + "\n" + folder + "\nÖnceden kurduysan uzantıyı yenile.";
        }
        catch (Exception ex) { StatusText.Text = "Hata: " + ex.Message; }
        finally { BtnBind.IsEnabled = true; }
    }
}
