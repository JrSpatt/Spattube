using System.Diagnostics;
using System.Windows.Input;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;

namespace Spattube.Core;

public class DownloadItem : ObservableObject
{
    public string Id { get; }
    public DownloadRequest Request { get; }
    public CancellationTokenSource Cts { get; } = new();
    internal bool PauseRequested { get; private set; }
    private TaskCompletionSource? resume;
    private CancellationTokenSource? transfer;
    private readonly object phaseLock = new();
    private bool finishing;
    internal Task ResumeGate => resume?.Task ?? Task.CompletedTask;

    // Pause/resume and the queue run on the UI context. Only the engine phase callback runs off-thread.
    internal void Pause()
    {
        if (!IsRunning || PauseRequested || Cts.IsCancellationRequested) return;
        PauseRequested = true;
        resume = new(TaskCreationOptions.RunContinuationsAsynchronously);
        lock (phaseLock)
        {
            if (finishing) return;
            transfer?.Cancel();
        }
        State = "Duraklatıldı";
    }
    internal void Resume()
    {
        if (!PauseRequested) return;
        PauseRequested = false;
        if (State == "Duraklatıldı") State = "Sırada";
        resume?.TrySetResult();
        resume = null;
    }
    internal CancellationTokenSource BeginTransfer()
    {
        lock (phaseLock)
        {
            finishing = false;
            return transfer = CancellationTokenSource.CreateLinkedTokenSource(Cts.Token);
        }
    }
    internal void Finishing() { lock (phaseLock) finishing = true; }
    internal void EndTransfer()
    {
        lock (phaseLock) { transfer?.Dispose(); transfer = null; finishing = false; }
    }

    internal Task Completion { get; set; } = Task.CompletedTask;

    private string _title = "";
    private string _state = "Sırada";
    private double _progress;
    private string _speed = "";
    private string _eta = "";
    private string _error = "";
    private string _filePath = "";

    public DownloadItem(DownloadRequest r, Action<DownloadItem>? retry = null, string? id = null)
    {
        Id = string.IsNullOrWhiteSpace(id) ? Guid.NewGuid().ToString("N") : id;
        Request = r;
        _title = r.Url;
        CancelCommand = new RelayCommand(() => Cts.Cancel());
        OpenFolderCommand = new RelayCommand(OpenFolder);
        RetryCommand = new RelayCommand(() => retry?.Invoke(this));
        OpenFileCommand = new RelayCommand(() =>
        {
            try { if (File.Exists(FilePath)) Process.Start(new ProcessStartInfo(FilePath) { UseShellExecute = true }); }
            catch (Exception ex) { Error = ex.Message; }
        });
    }

    public bool Failed => State == "Hata";
    private int _actualHeight;
    /// <summary>Height yt-dlp really chose. Zero until it reports it.</summary>
    public int ActualHeight { get => _actualHeight; set { if (SetProperty(ref _actualHeight, value)) { OnPropertyChanged(nameof(Quality)); OnPropertyChanged(nameof(DetailLine)); } } }
    public string Quality => Request.Audio ? Request.Ext.ToUpperInvariant()
        : $"{(ActualHeight > 0 ? ActualHeight : Request.Height)}p · {Request.Ext.ToUpperInvariant()}";
    public ICommand OpenFileCommand { get; }
    public ICommand RetryCommand { get; }
    public ICommand CancelCommand { get; }
    public ICommand OpenFolderCommand { get; }

    internal int ListPosition { get; set; }
    public string RowTitle => ListPosition > 0 ? $"{ListPosition}. {Title}" : Title;
    public string Title { get => _title; set { if (SetProperty(ref _title, value)) OnPropertyChanged(nameof(RowTitle)); } }
    public double Progress { get => _progress; set { if (SetProperty(ref _progress, value)) { OnPropertyChanged(nameof(StatusText)); OnPropertyChanged(nameof(DetailLine)); } } }
    public string FilePath { get => _filePath; set => SetProperty(ref _filePath, value); }
    public string State { get => _state; set { if (SetProperty(ref _state, value)) Refresh(); } }
    public string Speed { get => _speed; set { if (SetProperty(ref _speed, value)) Refresh(); } }
    public string Eta { get => _eta; set { if (SetProperty(ref _eta, value)) Refresh(); } }
    public string Error { get => _error; set { if (SetProperty(ref _error, value)) Refresh(); } }

    public bool IsRunning => State is "Sırada" or "İndiriliyor" or "Duraklatıldı";
    public bool IsDone => State == "Tamamlandı";
    public bool IsTransferring => State == "İndiriliyor";
    public string DetailLine => $"{Quality}  ·  {StatusText}";
    public string StatusText => State switch
    {
        "İndiriliyor" => $"{Progress:0.#}%  {Speed}  {(string.IsNullOrEmpty(Eta) ? "" : "kalan " + Eta)}".Trim(),
        "Hata" => "Hata: " + Error,
        "Tamamlandı" when !string.IsNullOrEmpty(Error) => "Açılamadı: " + Error,
        _ => State
    };

    private void Refresh()
    {
        OnPropertyChanged(nameof(IsTransferring));
        OnPropertyChanged(nameof(DetailLine));
        OnPropertyChanged(nameof(Failed));
        OnPropertyChanged(nameof(IsRunning));
        OnPropertyChanged(nameof(IsDone));
        OnPropertyChanged(nameof(StatusText));
    }

    private void OpenFolder()
    {
        try
        {
            if (File.Exists(FilePath)) Process.Start("explorer.exe", $"/select,\"{FilePath}\"");
            else if (Directory.Exists(Path.GetDirectoryName(FilePath) ?? "")) Process.Start("explorer.exe", Path.GetDirectoryName(FilePath)!);
        }
        catch { }
    }
}
