using System.Diagnostics;
using System.Windows.Input;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;

namespace Spattube.Core;

public class DownloadItem : ObservableObject
{
    public DownloadRequest Request { get; }
    public CancellationTokenSource Cts { get; } = new();
    internal Task Completion { get; set; } = Task.CompletedTask;

    private string _title = "";
    private string _state = "Sırada";
    private double _progress;
    private string _speed = "";
    private string _eta = "";
    private string _error = "";
    private string _filePath = "";

    public DownloadItem(DownloadRequest r)
    {
        Request = r;
        _title = r.Url;
        CancelCommand = new RelayCommand(() => Cts.Cancel());
        OpenFolderCommand = new RelayCommand(OpenFolder);
    }

    public ICommand CancelCommand { get; }
    public ICommand OpenFolderCommand { get; }

    public string Title { get => _title; set => SetProperty(ref _title, value); }
    public double Progress { get => _progress; set { if (SetProperty(ref _progress, value)) OnPropertyChanged(nameof(StatusText)); } }
    public string FilePath { get => _filePath; set => SetProperty(ref _filePath, value); }
    public string State { get => _state; set { if (SetProperty(ref _state, value)) Refresh(); } }
    public string Speed { get => _speed; set { if (SetProperty(ref _speed, value)) Refresh(); } }
    public string Eta { get => _eta; set { if (SetProperty(ref _eta, value)) Refresh(); } }
    public string Error { get => _error; set { if (SetProperty(ref _error, value)) Refresh(); } }

    public bool IsRunning => State is "Sırada" or "İndiriliyor";
    public bool IsDone => State == "Tamamlandı";
    public string StatusText => State switch
    {
        "İndiriliyor" => $"{Progress:0.#}%  {Speed}  {(string.IsNullOrEmpty(Eta) ? "" : "kalan " + Eta)}".Trim(),
        "Hata" => "Hata: " + Error,
        _ => State
    };

    private void Refresh()
    {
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
