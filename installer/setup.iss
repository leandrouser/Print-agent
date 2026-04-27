; Script Inno Setup - D'Lara Print Agent

#define AppName "D'Lara Print Agent"
#define AppVersion "1.0.0"
#define InstallDir "C:\PrintAgent"

[Setup]
AppName={#AppName}
AppVersion={#AppVersion}
DefaultDirName={#InstallDir}
DefaultGroupName=DLara
OutputBaseFilename=PrintAgentSetup
Compression=lzma
SolidCompression=yes
PrivilegesRequired=admin
DisableDirPage=yes

[Files]
Source: "..\target\print-agent-1.0.0.jar"; DestDir: "{app}"; DestName: "print-agent.jar"
Source: "winsw\WinSW-x64.exe"; DestDir: "{app}"; DestName: "print-agent-service.exe"
Source: "print-agent-service.xml"; DestDir: "{app}"

[Dirs]
Name: "{app}\logs"

[Run]
Filename: "{app}\print-agent-service.exe"; Parameters: "install"; \
  StatusMsg: "Registrando servico Windows..."; Flags: runhidden waituntilterminated

Filename: "{app}\print-agent-service.exe"; Parameters: "start"; \
  StatusMsg: "Iniciando Print Agent..."; Flags: runhidden waituntilterminated

[UninstallRun]
Filename: "{app}\print-agent-service.exe"; Parameters: "stop"; Flags: runhidden
Filename: "{app}\print-agent-service.exe"; Parameters: "uninstall"; Flags: runhidden

[Code]
procedure VerificarJava();
var
  ResultCode: Integer;
begin
  if not Exec('cmd.exe', '/c java -version', '', SW_HIDE, ewWaitUntilTerminated, ResultCode) or (ResultCode <> 0) then
  begin
    if MsgBox('Java nao encontrado. Deseja abrir a pagina de download?', mbConfirmation, MB_YESNO) = IDYES then
    begin
      ShellExec('open', 'https://adoptium.net/temurin/releases/?version=21', '', '', SW_SHOW, ewNoWait, ResultCode);
    end;
    Abort();
  end;
end;

procedure InitializeWizard();
begin
  VerificarJava();
end;