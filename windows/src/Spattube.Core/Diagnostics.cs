namespace Spattube.Core;

/// <summary>Short in-memory timing log, shown in Settings. Nothing is written to disk.</summary>
public static class Diagnostics
{
    private static readonly object Gate = new();
    private static readonly List<string> Lines = new();

    public static void Record(string step, long milliseconds, string? detail = null)
    {
        var text = $"{DateTime.Now:HH:mm:ss}  {step,-13} {milliseconds,6} ms  {Shorten(detail)}".TrimEnd();
        lock (Gate)
        {
            Lines.Add(text);
            if (Lines.Count > 60) Lines.RemoveRange(0, Lines.Count - 60);
        }
    }

    public static string Snapshot()
    {
        lock (Gate) return Lines.Count == 0 ? "" : string.Join(Environment.NewLine, Lines.TakeLast(24));
    }

    private static string Shorten(string? value) =>
        string.IsNullOrEmpty(value) ? "" : value.Length <= 60 ? value : value[..57] + "...";
}
