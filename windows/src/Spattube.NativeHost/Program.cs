using System.Diagnostics;
using System.Text;
using System.Text.Json;
using Spattube.Core;

// Chrome/Edge Native Messaging köprüsü: [4 bayt uzunluk][JSON] okur, uygulamaya iletir, cevap yazar.
var stdin = Console.OpenStandardInput();
var stdout = Console.OpenStandardOutput();

while (true)
{
    var lenBuf = new byte[4];
    if (!ReadExact(stdin, lenBuf)) break;
    var len = BitConverter.ToInt32(lenBuf, 0);
    if (len <= 0 || len > 64 * 1024) break;
    var buf = new byte[len];
    if (!ReadExact(stdin, buf)) break;

    var ok = false;
    string? corner = null;
    var showButton = true;
    try
    {
        using var doc = JsonDocument.Parse(buf);
        if (doc.RootElement.TryGetProperty("extVersion", out var extVerEl) && extVerEl.GetString() is { Length: > 0 } extVer)
        {
            try
            {
                var current = AppSettings.Load();
                if (!string.Equals(current.LastExtensionVersion, extVer, StringComparison.Ordinal))
                {
                    current.LastExtensionVersion = extVer;
                    current.Save();
                }
            }
            catch { }
        }
        if (doc.RootElement.TryGetProperty("type", out var type) && type.GetString() == "settings")
        {
            var loaded = AppSettings.Load();
            corner = loaded.ButtonCorner;
            showButton = loaded.ShowPageButton;
            ok = true;
        }
        else if (doc.RootElement.TryGetProperty("url", out var value) && value.GetString() is string url &&
                 Ipc.IsMediaUrl(url))
        {
            ok = await Forward(url);
        }
    }
    catch { }

    var resp = Encoding.UTF8.GetBytes(JsonSerializer.Serialize(new { ok, corner, showButton }));
    stdout.Write(BitConverter.GetBytes(resp.Length));
    stdout.Write(resp);
    stdout.Flush();
}

static async Task<bool> Forward(string url)
{
    // Uygulama açıksa borudan ilet
    var delivery = await Ipc.DeliverAsync(url, 180);
    if (delivery != Ipc.Delivery.Unavailable) return delivery == Ipc.Delivery.Accepted;

    // Kapalıysa linkle birlikte başlat (uygulama kendi işler)
    var exe = Path.Combine(AppContext.BaseDirectory, "Spattube.exe");
    if (!File.Exists(exe)) return false;
    var psi = new ProcessStartInfo(exe) { UseShellExecute = false };
    psi.ArgumentList.Add("--url");
    psi.ArgumentList.Add(url);
    using var process = Process.Start(psi);
    return process != null;
}

static bool ReadExact(Stream s, byte[] buf)
{
    var off = 0;
    while (off < buf.Length)
    {
        var n = s.Read(buf, off, buf.Length - off);
        if (n <= 0) return false;
        off += n;
    }
    return true;
}
