using System.IO.Pipes;
using System.Text;

namespace Spattube.Core;

public static class Ipc
{
    private const int MaximumLength = 8192;

    public static bool IsMediaUrl(string url) =>
        url.Length <= MaximumLength && !url.Any(char.IsControl) &&
        Uri.TryCreate(url, UriKind.Absolute, out var uri) &&
        (uri.Scheme is "http" or "https") && uri.UserInfo.Length == 0;

    public enum Delivery { Unavailable, Accepted, Unconfirmed }

    public static async Task<bool> SendAsync(string message, int timeoutMs = 1500) =>
        await DeliverAsync(message, timeoutMs) == Delivery.Accepted;

    public static async Task<Delivery> DeliverAsync(string message, int timeoutMs)
    {
        if (message != "show" && !IsMediaUrl(message)) return Delivery.Unconfirmed;
        using var timeout = new CancellationTokenSource(timeoutMs);
        var connected = false;
        try
        {
            using var pipe = new NamedPipeClientStream(".", Constants.PipeName, PipeDirection.InOut, PipeOptions.Asynchronous);
            await pipe.ConnectAsync(timeout.Token);
            connected = true;
            timeout.CancelAfter(1000);
            using var writer = new StreamWriter(pipe, new UTF8Encoding(false), leaveOpen: true);
            await writer.WriteLineAsync(message.AsMemory(), timeout.Token);
            await writer.FlushAsync(timeout.Token);
            var ack = new byte[1];
            return await pipe.ReadAsync(ack, timeout.Token) == 1 && ack[0] == 1 ? Delivery.Accepted : Delivery.Unconfirmed;
        }
        catch (Exception e) when (e is IOException or OperationCanceledException or UnauthorizedAccessException) { return connected ? Delivery.Unconfirmed : Delivery.Unavailable; }
    }

    public static async Task ListenAsync(Action<string> onMessage, CancellationToken ct)
    {
        using var pipe = new NamedPipeServerStream(Constants.PipeName, PipeDirection.InOut, 1,
            PipeTransmissionMode.Byte, PipeOptions.Asynchronous | PipeOptions.CurrentUserOnly);
        while (!ct.IsCancellationRequested)
        {
            try
            {
                await pipe.WaitForConnectionAsync(ct);
                using var timeout = CancellationTokenSource.CreateLinkedTokenSource(ct);
                timeout.CancelAfter(TimeSpan.FromSeconds(1));
                using var reader = new StreamReader(pipe, leaveOpen: true);
                var chars = new char[MaximumLength + 1];
                var length = 0;
                while (length < chars.Length && await reader.ReadAsync(chars.AsMemory(length, 1), timeout.Token) == 1)
                {
                    if (chars[length] is '\r' or '\n')
                    {
                        var line = new string(chars, 0, length);
                        bool accepted = line == "show" || IsMediaUrl(line);
                        if (accepted) onMessage(line);
                        await pipe.WriteAsync(new byte[] { accepted ? (byte)1 : (byte)0 }, timeout.Token);
                        break;
                    }
                    length++;
                }
            }
            catch (OperationCanceledException) when (!ct.IsCancellationRequested) { }
            catch (IOException) when (!ct.IsCancellationRequested) { }
            catch (OperationCanceledException) when (ct.IsCancellationRequested) { break; }
            finally { if (pipe.IsConnected) pipe.Disconnect(); }
        }
    }
}
