param(
    [string]$JosmJar = $env:JOSM_JAR
)

$ErrorActionPreference = 'Stop'
if (-not $JosmJar) {
    throw 'Укажите путь к josm-latest.jar: .\build.ps1 -JosmJar "C:\path\to\josm-latest.jar"'
}
if (-not (Test-Path $JosmJar)) {
    throw "Не найден JOSM jar: $JosmJar"
}

$root = $PSScriptRoot
$classes = Join-Path $root 'build\classes'
if (Test-Path $classes) {
    Remove-Item -Recurse -Force $classes
}
New-Item -ItemType Directory -Force $classes | Out-Null

$files = Get-ChildItem (Join-Path $root 'src') -Recurse -Filter *.java
javac --release 17 -encoding UTF-8 -cp $JosmJar -d $classes $files.FullName
if ($LASTEXITCODE -ne 0) {
    throw 'javac завершился с ошибкой'
}

$jar = Join-Path $root 'egrn-offset.jar'
if (Test-Path $jar) {
    Remove-Item -Force $jar
}
jar cfm $jar (Join-Path $root 'manifest.txt') -C $classes .
Write-Host "Собрано: $jar"
