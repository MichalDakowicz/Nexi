param(
    [Parameter(Mandatory = $true)]
    [string]$ProfileDirectory
)

$ErrorActionPreference = 'Stop'
$profilePath = [System.IO.Path]::GetFullPath($ProfileDirectory).TrimEnd([char[]]'\/')
$javaProcesses = Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'"
foreach ($javaProcess in $javaProcesses) {
    if ([string]::IsNullOrWhiteSpace($javaProcess.CommandLine)) {
        continue
    }
    $gameDirectoryArgument = [regex]::Match($javaProcess.CommandLine,
        '(?:^|\s)--gameDir(?:\s+|=)(?:"([^"]+)"|(\S+))', [System.Text.RegularExpressions.RegexOptions]::IgnoreCase)
    if (-not $gameDirectoryArgument.Success) {
        continue
    }
    $gameDirectory = if ($gameDirectoryArgument.Groups[1].Success) {
        $gameDirectoryArgument.Groups[1].Value
    } else {
        $gameDirectoryArgument.Groups[2].Value
    }
    $gamePath = [System.IO.Path]::GetFullPath($gameDirectory).TrimEnd([char[]]'\/')
    if ([string]::Equals($gamePath, $profilePath, [System.StringComparison]::OrdinalIgnoreCase)) {
        # Emit identifiers only: launcher command lines can also contain authentication arguments.
        Write-Output $javaProcess.ProcessId
    }
}
