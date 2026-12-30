<#
.SYNOPSIS
Produit l'APK signé dans app\build\Instants.apk et contrôle sa signature.
.DESCRIPTION
Demande keystore.properties à la racine (voir le README).
.EXAMPLE
.\scripts\compiler.ps1
#>
. "$PSScriptRoot\commun.ps1"
# Empreinte de la clé des versions publiées depuis la 1.2 : une autre clé empêcherait les mises à jour.
$Empreinte = '6da13b6885ff94f99d4a8dd4a4173d4c0b7f395a76cb6e5fb9a0db558fcdb2a1'

if (-not (Test-Path "$Racine\keystore.properties")) { throw 'keystore.properties est absent : impossible de signer.' }
Write-Host "Compilation de l'APK signé..."
Gradle assembleRelease
$apk = "$Racine\app\build\Instants.apk"
Copy-Item "$Racine\app\build\outputs\apk\release\app-release.apk" $apk -Force

$outils = (Get-ChildItem "$Sdk\build-tools" -Directory | Sort-Object { [version]($_.Name -replace '-.*') } | Select-Object -Last 1).FullName
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
$signature = (& $java -jar "$outils\lib\apksigner.jar" verify --print-certs $apk) -join "`n"
Verifier-Code 'contrôle de la signature'
if ($signature -notmatch $Empreinte) { throw "Cet APK n'est pas signé avec la clé habituelle." }
$version = [regex]::Match(((& "$outils\aapt2.exe" dump badging $apk) -join "`n"), "versionName='([^']+)'").Groups[1].Value
Write-Host "Version $version signée : $apk" -ForegroundColor Green
