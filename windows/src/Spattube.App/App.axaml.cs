using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.ApplicationLifetimes;
using Avalonia.Markup.Xaml;
using Avalonia.Threading;
using Spattube.Core;

namespace Spattube.UI;

public partial class App : Application
{
    public static AppSettings Settings = null!;
    public static ToolManager Tools = null!;
    public static YtDlpClient Yt = null!;
    public static DownloadManager Manager = null!;
    public static MainWindow Main = null!;
    public static bool Exiting;
    private static readonly CancellationTokenSource Lifetime = new();
    private static Task _maintenance = Task.CompletedTask;
    private static IClassicDesktopStyleApplicationLifetime? _life;

    public override void Initialize() => AvaloniaXamlLoader.Load(this);

    public override void OnFrameworkInitializationCompleted()
    {
        if (ApplicationLifetime is IClassicDesktopStyleApplicationLifetime d)
        {
            _life = d;
            d.ShutdownMode = ShutdownMode.OnExplicitShutdown; // pencere kapanınca tepside kalsın

            Settings = AppSettings.Load();
            Tools = new ToolManager();
            Yt = new YtDlpClient(Tools, Settings);
            Manager = new DownloadManager(Yt, Settings);
            Manager.Restore();

            Main = new MainWindow();
            if (Program.InitialUrl == null) d.MainWindow = Main; // uzantıdan açıldıysa ana pencere gizli kalsın

            _ = Ipc.ListenAsync(u => Dispatcher.UIThread.Post(() => HandleUrl(u)), Lifetime.Token);

            _maintenance = Task.Run(() => MaintainToolsAsync(Lifetime.Token));

            if (Program.InitialUrl != null)
                Dispatcher.UIThread.Post(() => HandleUrl(Program.InitialUrl));
        }
        base.OnFrameworkInitializationCompleted();
    }

    private static async Task MaintainToolsAsync(CancellationToken ct)
    {
        if (Directory.Exists(ExtensionInstaller.InstallDirectory))
        {
            try
            {
                ExtensionInstaller.Install();
                Dispatcher.UIThread.Post(() => Main.RefreshExtensionNotice());
            }
            catch (Exception ex) { Dispatcher.UIThread.Post(() => Main.ReportStatus("Uzantı güncellenemedi. " + ex.Message)); }
        }
        using var timer = new PeriodicTimer(TimeSpan.FromHours(1));
        try
        {
            do
            {
                try
                {
                    await Tools.EnsureAsync(ct);
                    if (Settings.AutoUpdate && DateTime.Now - Settings.LastUpdate >= TimeSpan.FromDays(1))
                        await Yt.UpdateAsync(ct);
                    if (DateTime.Now - Settings.LastAppUpdateCheck >= TimeSpan.FromDays(1))
                    {
                        var appRelease = await AppUpdater.CheckAsync(ct);
                        Settings.LastAppUpdateCheck = DateTime.Now;
                        try { Settings.Save(); } catch { }
                        if (appRelease != null)
                            Dispatcher.UIThread.Post(() => Main.ShowAppUpdate(appRelease));
                    }
                }
                catch (Exception ex) when (!ct.IsCancellationRequested)
                {
                    Dispatcher.UIThread.Post(() => Main.ReportStatus("Motor hazırlanamadı. " + ex.Message));
                }
            } while (await timer.WaitForNextTickAsync(ct));
        }
        catch (OperationCanceledException) when (ct.IsCancellationRequested) { }
    }

    public static void ShowMain()
    {
        Main.Show();
        Main.WindowState = WindowState.Normal;
        Main.Activate();
    }

    /// <summary>Uzantıdan ya da URL kutusundan gelen linki işler.</summary>
    public static async void HandleUrl(string? url)
    {
        if (Exiting || string.IsNullOrWhiteSpace(url)) return;
        url = url.Trim();
        if (url == "show") { ShowMain(); return; }
        if (!Ipc.IsMediaUrl(url)) return;

        if (YtDlpClient.PlaylistUrl(url) == null && Settings.SkipPopup && Settings.HasPreference)
        {
            try
            {
                var info = await Yt.GetInfoAsync(url, Lifetime.Token);
                if (Exiting) return;
                if (Settings.LastAudio ? info.HasAudio : info.Heights.Contains(Settings.LastHeight))
                {
                    var item = Manager.Enqueue(new DownloadRequest(url, Settings.LastAudio, Settings.LastHeight,
                        Settings.LastAudio ? Settings.LastAudioExt : Settings.LastVideoExt));
                    item.Title = info.Title;
                    return;
                }
            }
            catch (OperationCanceledException) when (Exiting) { return; }
            catch (Exception e) { Main.ReportStatus(e.Message); }
        }
        new MiniWindow(url).Show();
    }

    private void Tray_Clicked(object? s, EventArgs e) => ShowMain();
    private void Open_Click(object? s, EventArgs e) => ShowMain();
    private void Exit_Click(object? s, EventArgs e) => ExitApp();
    internal static async void ExitApp()
    {
        if (Exiting) return;
        Exiting = true;
        Lifetime.Cancel();
        try { await Task.WhenAny(Task.WhenAll(Manager.StopAsync(), _maintenance), Task.Delay(TimeSpan.FromSeconds(5))); }
        finally { _life?.Shutdown(); }
    }
}
