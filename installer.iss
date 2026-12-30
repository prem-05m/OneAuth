[Setup]
AppName=OneAuth
AppVersion=1.0
DefaultDirName={autopf}\OneAuth
DefaultGroupName=OneAuth
OutputDir=d:\OneAuth
OutputBaseFilename=OneAuth_Installer
SetupIconFile=d:\OneAuth\OneAuth win app\OneAuth\OneAuth.ico
Compression=lzma2
SolidCompression=yes
ArchitecturesInstallIn64BitMode=x64
ArchitecturesAllowed=x64
DisableWelcomePage=no

[Files]
Source: "d:\OneAuth\OneAuth win app\OneAuth\bin\x64\Release\net8.0-windows10.0.19041.0\win-x64\publish\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\OneAuth"; Filename: "{app}\OneAuth.exe"
Name: "{autodesktop}\OneAuth"; Filename: "{app}\OneAuth.exe"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked
