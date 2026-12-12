param(
    [Parameter(Mandatory = $true)]
    [string]$Device,

    [string]$Adb = "adb",

    [switch]$SkipCompile
)

$ErrorActionPreference = "Stop"

function Invoke-Adb {
    param([string[]]$Args)
    & $Adb -s $Device @Args
    if ($LASTEXITCODE -ne 0) {
        throw "adb fallo: $($Args -join ' ')"
    }
}

Write-Host "Conectando a $Device ..."
& $Adb connect $Device | Out-Host

Write-Host "Aplicando ajustes de rendimiento..."
Invoke-Adb @("shell", "settings", "put", "global", "window_animation_scale", "0.0")
Invoke-Adb @("shell", "settings", "put", "global", "transition_animation_scale", "0.0")
Invoke-Adb @("shell", "settings", "put", "global", "animator_duration_scale", "0.0")
Invoke-Adb @("shell", "settings", "put", "global", "background_process_limit", "3")
Invoke-Adb @("shell", "settings", "put", "global", "wifi_scan_always_enabled", "0")
Invoke-Adb @("shell", "settings", "put", "global", "netstats_enabled", "0")
Invoke-Adb @("shell", "settings", "put", "secure", "send_action_app_error", "0")

Write-Host "Limpiando logs y caches temporales..."
Invoke-Adb @("shell", "logcat", "-b", "all", "-c")
Invoke-Adb @("shell", "rm", "-rf", "/sdcard/Android/data/*/cache/*")

if (-not $SkipCompile) {
    Write-Host "Compilando launcher instalado (si existe)..."
    & $Adb -s $Device shell "cmd package compile -m speed -f com.focuslauncher.tv" | Out-Host
}

Write-Host "Estado de almacenamiento:"
Invoke-Adb @("shell", "df", "-h", "/data")

Write-Host "Listo. No se desinstalaron apps."
