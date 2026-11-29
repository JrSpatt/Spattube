using Avalonia;
using Spattube.Core;

namespace Spattube.UI;

internal static class Program
{
    public static string? InitialUrl;

    [STAThread]
    public static void Main(string[] args)
    {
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
