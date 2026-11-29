using Avalonia.Controls;
using Avalonia;
using System.Runtime.InteropServices;
namespace Spattube.UI;

public partial class MiniWindow : Window
{
    [StructLayout(LayoutKind.Sequential)]
    private struct CursorPoint { public int X; public int Y; }
    [DllImport("user32.dll")]
    private static extern bool GetCursorPos(out CursorPoint point);

    public MiniWindow() : this("") { }
    public MiniWindow(string url)
    {
        InitializeComponent();
        var options = new DownloadOptions(url);
        options.Dismissed += Close;
        Content = options;
        Opened += (_, _) =>
        {
            if (!GetCursorPos(out var cursor)) return;
            var screen = Screens.ScreenFromPoint(new PixelPoint(cursor.X, cursor.Y));
            if (screen == null) return;
            var area = screen.WorkingArea;
            Position = new PixelPoint(area.X + (area.Width - (int)(Bounds.Width * screen.Scaling)) / 2,
                area.Y + (area.Height - (int)(Bounds.Height * screen.Scaling)) / 2);
        };
    }
}
