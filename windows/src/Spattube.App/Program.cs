using Avalonia;
using Spattube.Core;

namespace Spattube.UI;

internal static class Program
{
    public static string? InitialUrl;

    [STAThread]
    public static void Main(string[] args)
    {
        if (args is ["--unregister-host"])
        {
            NativeHostRegistrar.Unregister(Path.Combine(AppContext.BaseDirectory, "Spattube.NativeHost.exe"));
            return;
        }
        if (args.Length > 0 && args[0] == "--prepare-extension")
        {
            ExtensionInstaller.Install();
            if (args.Length > 1) ExtensionInstaller.OpenBrowser(args[1]);
            return;
        }

        var i = Array.IndexOf(args, "--url");
        InitialUrl = i >= 0 && i + 1 < args.Length ? args[i + 1] : null;

        using var mutex = new Mutex(true, "Spattube.SingleInstance", out var first);
        if (!first)
        {
            // Zaten çalışıyor: linki (veya "göster" komutunu) mevcut örneğe ilet
            if (!Ipc.SendAsync(InitialUrl ?? "show", timeoutMs: 10000).GetAwaiter().GetResult())
                Environment.ExitCode = 1;
            return;
        }

        BuildAvaloniaApp().StartWithClassicDesktopLifetime(args);
        GC.KeepAlive(mutex);
    }

    public static AppBuilder BuildAvaloniaApp() =>
        AppBuilder.Configure<App>().UsePlatformDetect().LogToTrace();
}
