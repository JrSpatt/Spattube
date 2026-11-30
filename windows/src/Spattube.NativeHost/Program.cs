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
    if (len <= 0 || len > 1024 * 1024) break;
    var buf = new byte[len];
    if (!ReadExact(stdin, buf)) break;

    var ok = false;
    string? corner = null;
    try
    {
        using var doc = JsonDocument.Parse(buf);
        if (doc.RootElement.TryGetProperty("type", out var type) && type.GetString() == "settings")
        {
            corner = AppSettings.Load().ButtonCorner;
            ok = true;
        }
        else if (doc.RootElement.TryGetProperty("url", out var value) && value.GetString() is string url &&
                 Uri.TryCreate(url, UriKind.Absolute, out var u) && (u.Scheme == "http" || u.Scheme == "https") && u.UserInfo.Length == 0 && !url.Any(char.IsControl))
        {
            ok = await Forward(url);
        }
    }
    catch { }

    var resp = Encoding.UTF8.GetBytes(JsonSerializer.Serialize(new { ok, corner }));
    stdout.Write(BitConverter.GetBytes(resp.Length));
    stdout.Write(resp);
    stdout.Flush();
}

static async Task<bool> Forward(string url)
{
    // Uygulama açıksa borudan ilet
    if (await Ipc.SendAsync(url, 600)) return true;

    // Kapalıysa linkle birlikte başlat (uygulama kendi işler)
    var exe = Path.Combine(AppContext.BaseDirectory, "Spattube.exe");
    if (!File.Exists(exe)) return false;
    var psi = new ProcessStartInfo(exe) { UseShellExecute = false };
    psi.ArgumentList.Add("--url");
    psi.ArgumentList.Add(url);
    Process.Start(psi);
    return true;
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
