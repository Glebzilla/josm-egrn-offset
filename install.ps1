$ErrorActionPreference = 'Stop'

$jar = Join-Path $PSScriptRoot 'egrn-offset.jar'
if (-not (Test-Path $jar)) {
    throw 'Сначала соберите плагин: .\build.ps1'
}

$josm = Get-Process java,javaw -ErrorAction SilentlyContinue |
    Where-Object { $_.MainWindowTitle -match 'JOSM|OpenStreetMap' }
if ($josm) {
    throw 'JOSM запущен. Закройте его: подмена jar у работающего JOSM приводит к NoClassDefFoundError.'
}

$plugins = Join-Path $env:APPDATA 'JOSM\plugins'
New-Item -ItemType Directory -Force $plugins | Out-Null
Copy-Item $jar (Join-Path $plugins 'egrn-offset.jar') -Force
Write-Host 'Установлено. Запустите JOSM; при необходимости включите egrn-offset в Настройки → Плагины.'
