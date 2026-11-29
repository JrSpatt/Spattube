namespace Spattube.Core;

public static class Constants
{
    // extension/manifest.json içindeki "key" ile sabitlenmiş uzantı kimliği
    public const string ExtensionId = "oggngalfghgneejcannaiclbcmlcjach";
    public const string HostName = "com.spattube.host";
    public const string PipeName = "Spattube.Pipe";

    public static string DataDir => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Spattube");
    public static string ToolsDir => Path.Combine(DataDir, "tools");
}
