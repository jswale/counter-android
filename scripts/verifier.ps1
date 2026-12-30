<#
.SYNOPSIS
Compile Instants, lance l'analyse lint et tous les contrôles sur un émulateur.
.EXAMPLE
.\scripts\verifier.ps1
#>
param([string]$Avd)
. "$PSScriptRoot\commun.ps1"

Write-Host 'Compilation et analyse...'
Gradle assembleDebug assembleDebugAndroidTest lintDebug
try {
    Demarrer-Emulateur $Avd
    Installer "$Racine\app\build\outputs\apk\debug\app-debug.apk"
    Installer "$Racine\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
    $resultat = (Adb shell am instrument -w "$Paquet.test/$Paquet.CounterChecks") -join "`n"
    if ($resultat -notmatch 'checks passed') { throw "Contrôles en échec :`n$resultat" }
    Write-Host $resultat.Trim() -ForegroundColor Green
} finally { Arreter-Emulateur }
