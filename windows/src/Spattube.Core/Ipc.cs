using System.IO.Pipes;

namespace Spattube.Core;

/// <summary>NativeHost / ikinci örnek → çalışan uygulamaya link göndermek için adlandırılmış boru.</summary>
public static class Ipc
{
    public static async Task<bool> SendAsync(string message, int timeoutMs = 1500)
    {
        try
        {
            using var c = new NamedPipeClientStream(".", Constants.PipeName, PipeDirection.Out);
            await c.ConnectAsync(timeoutMs);
            using var w = new StreamWriter(c) { AutoFlush = true };
            await w.WriteLineAsync(message);
            return true;
        }
        catch { return false; }
    }

    public static async Task ListenAsync(Action<string> onMessage, CancellationToken ct)
    {
        while (!ct.IsCancellationRequested)
        {
            try
            {
                using var s = new NamedPipeServerStream(Constants.PipeName, PipeDirection.In, 1,
                    PipeTransmissionMode.Byte, PipeOptions.Asynchronous | PipeOptions.CurrentUserOnly);
                await s.WaitForConnectionAsync(ct);
                using var r = new StreamReader(s);
                var line = await r.ReadLineAsync(ct);
                if (!string.IsNullOrWhiteSpace(line)) onMessage(line);
            }
            catch (OperationCanceledException) { break; }
            catch { await Task.Delay(500, CancellationToken.None); }
        }
    }
}
