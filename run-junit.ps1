$ErrorActionPreference = 'Stop'
$runtimeVersion = '1.13.4'
$artifact = "junit-platform-console-standalone-$runtimeVersion.jar"
$output = (New-Item -ItemType Directory -Force -Path (Join-Path $PSScriptRoot 'out')).FullName
$console = Join-Path $output $artifact

if (!(Test-Path -LiteralPath $console)) {
    $download = "$console.$([guid]::NewGuid()).partial"
    try {
        $repository = 'https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone'
        Invoke-WebRequest -UseBasicParsing -TimeoutSec 60 -Uri "$repository/$runtimeVersion/$artifact" -OutFile $download
        Move-Item -LiteralPath $download -Destination $console -ErrorAction Stop
    } finally {
        if (Test-Path -LiteralPath $download) { Remove-Item -LiteralPath $download }
    }
}

$roots = @((Join-Path $PSScriptRoot 'src'), (Join-Path $PSScriptRoot 'tests-junit'))
$sources = @(Get-ChildItem -LiteralPath $roots -Recurse -Filter '*.java' | ForEach-Object FullName)
$classes = (New-Item -ItemType Directory -Path (Join-Path $output ('junit-classes-' + [guid]::NewGuid()))).FullName
try {
    javac -encoding UTF-8 -Xlint:all -cp $console -d $classes @sources
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    java '-Djava.awt.headless=true' -jar $console execute --class-path $classes --scan-class-path --fail-if-no-tests --disable-ansi-colors
    exit $LASTEXITCODE
} finally {
    $resolvedClasses = (Resolve-Path -LiteralPath $classes).Path
    if ((Split-Path -Parent $resolvedClasses) -eq $output) {
        Remove-Item -LiteralPath $resolvedClasses -Recurse -Force
    }
}
