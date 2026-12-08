using System.Text.Json;

namespace Spattube.Core;

public class AppSettings
{
    public string DownloadDir { get; set; } = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Downloads", "Spattube");
    public int MaxParallel { get; set; } = 2;
    public bool UseAria2 { get; set; } = true;
    public bool AutoUpdate { get; set; } = true;
    public DateTime LastUpdate { get; set; } = DateTime.MinValue;
    public DateTime LastAppUpdateCheck { get; set; } = DateTime.MinValue;
    public string LastExtensionVersion { get; set; } = "";
    public string DismissedExtensionNoticeVersion { get; set; } = "";

    // Mini pencere hafızası
    public int BrowserIndex { get; set; }
    public string ButtonCorner { get; set; } = "top-right";
    public bool ShowPageButton { get; set; } = true;     // "Spattube ile indir" button next to the video
    public bool ReuseResolve { get; set; } = true;       // reuse one resolve for the download
    public string EngineVersion { get; set; } = "";      // cached output of yt-dlp --version
    public long EngineStamp { get; set; }                // yt-dlp.exe write time the cache belongs to
    public bool HasPreference { get; set; }
    public bool SkipPopup { get; set; }
    public bool LastAudio { get; set; }
    public int LastHeight { get; set; } = 1080;
    public string LastVideoExt { get; set; } = "mp4";
    public string LastAudioExt { get; set; } = "mp3";

    private static string FilePath => Path.Combine(Constants.DataDir, "settings.json");
    private static readonly object Gate = new();

    public static AppSettings Load()
    {
        try
        {
            var settingsPath = FilePath;
            if (!File.Exists(settingsPath))
                settingsPath = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                    "YtIndirici", "settings.json");
            if (File.Exists(settingsPath))
                return JsonSerializer.Deserialize<AppSettings>(File.ReadAllText(settingsPath)) ?? new();
        }
        catch { }
        return new();
    }

    public void Save()
    {
        lock (Gate)
        {
            Directory.CreateDirectory(Constants.DataDir);
            var temp = FilePath + ".tmp";
            try
            {
                File.WriteAllText(temp, JsonSerializer.Serialize(this, new JsonSerializerOptions { WriteIndented = true }));
                File.Move(temp, FilePath, true);
            }
            finally { try { if (File.Exists(temp)) File.Delete(temp); } catch (IOException) { } catch (UnauthorizedAccessException) { } }
        }
    }
}
