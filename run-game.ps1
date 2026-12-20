param(
    [Parameter(Position = 0)][ValidateSet('terminal','gui','server','client')][string]$Mode = 'terminal',
    [Parameter(Position = 1, ValueFromRemainingArguments = $true)][string[]]$GameArguments
)

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$version = '3.50.3.0'
$output = Join-Path $PSScriptRoot 'out'
$classes = Join-Path $output 'game-classes'
New-Item -ItemType Directory -Force -Path $classes | Out-Null

$sourceFiles = @(Get-ChildItem -LiteralPath 'src' -Recurse -Filter '*.java' | ForEach-Object FullName)
javac -encoding UTF-8 -d $classes $sourceFiles
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if ($Mode -eq 'terminal') {
    java -cp $classes cn.edu.whut.sept.zuul.Main
    exit $LASTEXITCODE
}

$driver = Join-Path $output "sqlite-jdbc-$version.jar"
if (!(Test-Path -LiteralPath $driver)) {
    $download = "$driver.$([guid]::NewGuid()).partial"
    try {
        Invoke-WebRequest -UseBasicParsing -TimeoutSec 60 -Uri "https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/$version/sqlite-jdbc-$version.jar" -OutFile $download
        Move-Item -LiteralPath $download -Destination $driver -ErrorAction Stop
    } finally {
        if (Test-Path -LiteralPath $download) { Remove-Item -LiteralPath $download }
    }
}
java -cp "$classes;$driver" cn.edu.whut.sept.zuul.GameLauncher $Mode @GameArguments
exit $LASTEXITCODE
