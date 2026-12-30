<#
.SYNOPSIS
Vérifie sur émulateur que app\build\Instants.apk s'installe par-dessus la dernière version publiée en gardant les compteurs.
.EXAMPLE
.\scripts\compiler.ps1; .\scripts\tester-mise-a-jour.ps1
#>
param([string]$Avd)
. "$PSScriptRoot\commun.ps1"

$nouveau = "$Racine\app\build\Instants.apk"
if (-not (Test-Path $nouveau)) { throw "Lancez d'abord compiler.ps1." }
$ancien = "$env:TEMP\instants-publie.apk"
gh release download -R $Depot -p Instants.apk -O $ancien --clobber
Verifier-Code 'téléchargement de la version publiée'
function Version-Installee { [regex]::Match(((Adb shell dumpsys package $Paquet) -join "`n"), 'versionName=(\S+)').Groups[1].Value }
try {
    Demarrer-Emulateur $Avd
    if ((Adb shell pm list packages $Paquet) -contains "package:$Paquet") { Adb uninstall $Paquet | Out-Null }
    Installer $ancien
    $avant = Version-Installee
    Ouvrir-Instants
    Toucher 'Ajouter un compteur'
    Toucher 'Enregistrer'
    Attendre-Texte 'Supprimer ce compteur' | Out-Null
    Installer $nouveau
    Ouvrir-Instants
    Toucher 'Chronomètre'
    Attendre-Texte 'Supprimer ce compteur' | Out-Null
    Write-Host "Mise à jour $avant -> $(Version-Installee) : le compteur est conservé." -ForegroundColor Green
} finally { Arreter-Emulateur }
