#ifndef AppVersion
  #error AppVersion is required
#endif

[Setup]
AppId={{DA06F7A8-3FFC-4C11-9A3F-94857563CECC}
AppName=Spattube
AppVersion={#AppVersion}
DefaultDirName={localappdata}\Programs\Spattube
DefaultGroupName=Spattube
PrivilegesRequired=lowest
MinVersion=10.0
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\packages
OutputBaseFilename=Spattube-Setup-v{#AppVersion}
UninstallDisplayIcon={app}\Spattube.exe
CloseApplications=yes
RestartApplications=no
#ifdef SignInstaller
SignTool=spattube
SignedUninstaller=yes
#endif

[Files]
Source: "..\dist\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\Spattube"; Filename: "{app}\Spattube.exe"

[Tasks]
Name: chrome; Description: "Chrome’da kurulum rehberini aç"; Flags: unchecked; Check: HasChrome
Name: edge; Description: "Edge’de kurulum rehberini aç"; Flags: unchecked; Check: HasEdge
Name: brave; Description: "Brave’de kurulum rehberini aç"; Flags: unchecked; Check: HasBrave
Name: firefox; Description: "Firefox eklenti sayfasını aç"; Flags: unchecked; Check: HasFirefox

[Run]
Filename: "{app}\Spattube.exe"; Parameters: "--prepare-extension"; Flags: runhidden waituntilterminated
Filename: "{app}\Spattube.exe"; Parameters: "--prepare-extension Chrome"; Tasks: chrome; Flags: runhidden waituntilterminated skipifsilent
Filename: "{app}\Spattube.exe"; Parameters: "--prepare-extension Edge"; Tasks: edge; Flags: runhidden waituntilterminated skipifsilent
Filename: "{app}\Spattube.exe"; Parameters: "--prepare-extension Brave"; Tasks: brave; Flags: runhidden waituntilterminated skipifsilent
Filename: "{app}\Spattube.exe"; Parameters: "--prepare-extension Firefox"; Tasks: firefox; Flags: runhidden waituntilterminated skipifsilent

[UninstallRun]
Filename: "{app}\Spattube.exe"; Parameters: "--unregister-host"; Flags: runhidden waituntilterminated; RunOnceId: "RemoveSpattubeNativeHost"

[Code]
function RegisteredBrowser(Executable: String): Boolean;
var
  Location: String;
  Key: String;
begin
  Key := 'Software\Microsoft\Windows\CurrentVersion\App Paths\' + Executable;
  Result := (RegQueryStringValue(HKCU, Key, '', Location) and FileExists(RemoveQuotes(Location))) or
    (RegQueryStringValue(HKLM, Key, '', Location) and FileExists(RemoveQuotes(Location)));
end;

function BrowserPresent(Executable, RelativePath: String): Boolean;
begin
  Result := RegisteredBrowser(Executable) or
    FileExists(ExpandConstant('{pf32}\' + RelativePath + '\' + Executable)) or
    FileExists(ExpandConstant('{pf64}\' + RelativePath + '\' + Executable)) or
    FileExists(ExpandConstant('{localappdata}\' + RelativePath + '\' + Executable));
end;

function HasChrome: Boolean;
begin
  Result := BrowserPresent('chrome.exe', 'Google\Chrome\Application');
end;

function HasEdge: Boolean;
begin
  Result := BrowserPresent('msedge.exe', 'Microsoft\Edge\Application');
end;

function HasBrave: Boolean;
begin
  Result := BrowserPresent('brave.exe', 'BraveSoftware\Brave-Browser\Application');
end;

function HasFirefox: Boolean;
begin
  Result := BrowserPresent('firefox.exe', 'Mozilla Firefox');
end;
