<#
.SYNOPSIS
Refait les huit captures d'écran du README avec des compteurs de démonstration.
.EXAMPLE
.\scripts\captures.ps1
.EXAMPLE
.\scripts\captures.ps1 -Sortie C:\Temp\captures
#>
param([string]$Sortie, [string]$Avd)
. "$PSScriptRoot\commun.ps1"
Add-Type -AssemblyName System.Drawing
if (-not $Sortie) { $Sortie = "$Racine\docs\captures" }
$Sortie = (New-Item -ItemType Directory -Force $Sortie).FullName

function Ecrire-Preferences([string]$nom, [string]$contenu) {
    $fichier = "$env:TEMP\instants-$nom.xml"
    [IO.File]::WriteAllText($fichier, "<?xml version='1.0' encoding='utf-8'?><map>$contenu</map>")
    Adb push -q $fichier "/data/local/tmp/$nom.xml" | Out-Null
    Adb shell "cat /data/local/tmp/$nom.xml | run-as $Paquet sh -c 'mkdir -p shared_prefs; cat > shared_prefs/$nom.xml'"
    Verifier-Code "écriture de $nom"
}
function Capturer([string]$nom) {
    # Barre d'état neutre : 9:41, batterie pleine, aucune notification.
    $commandes = 'enter', 'clock -e hhmm 0941', 'battery -e level 100 -e plugged false', 'network -e wifi show -e level 4 -e mobile hide', 'notifications -e visible false'
    Adb shell (($commandes | ForEach-Object { "am broadcast -a com.android.systemui.demo -e command $_" }) -join ';') | Out-Null
    Start-Sleep 1
    Adb shell screencap -p /sdcard/capture.png
    Adb pull -q /sdcard/capture.png "$env:TEMP\instants-capture.png" | Out-Null
    Verifier-Code "capture $nom"
    $source = [Drawing.Image]::FromFile("$env:TEMP\instants-capture.png")
    $image = New-Object Drawing.Bitmap 540, ([int]($source.Height * 540 / $source.Width))
    $dessin = [Drawing.Graphics]::FromImage($image)
    $dessin.InterpolationMode = 'HighQualityBicubic'
    $dessin.DrawImage($source, 0, 0, $image.Width, $image.Height)
    $image.Save("$Sortie\$nom.png", [Drawing.Imaging.ImageFormat]::Png)
    $dessin.Dispose(); $image.Dispose(); $source.Dispose()
    Write-Host "  $nom.png"
}
# Affichage : 0 Classique, 1 Mosaïque, 2 Anneaux, 3 Typographique.
function Afficher([int]$style, [string]$nuit, [string]$compteur) {
    Adb shell am force-stop $Paquet
    Adb shell cmd uimode night $nuit | Out-Null
    Ecrire-Preferences 'settings' "<int name=`"style`" value=`"$style`"/>"
    Ouvrir-Instants $compteur
}

Write-Host 'Compilation...'
Gradle assembleDebug
try {
    Demarrer-Emulateur $Avd
    # Désinstaller retire aussi les anciens widgets de l'écran d'accueil.
    if ((Adb shell pm list packages $Paquet) -contains "package:$Paquet") { Adb uninstall $Paquet | Out-Null }
    Installer "$Racine\app\build\outputs\apk\debug\app-debug.apk"
    foreach ($app in $Paquet, 'com.google.android.apps.nexuslauncher') { Adb shell cmd locale set-app-locales $app --locales fr-FR | Out-Null }
    Adb shell settings put global sysui_demo_allowed 1
    $m = [DateTimeOffset]::Now.ToUnixTimeMilliseconds(); $jour = 86400000
    $compteurs = @(
        @{ id = 'demo0'; name = 'Sans tabac 🚭'; countdown = $false; reference = $m - 128 * $jour - 25920000; duration = 1; color = -4589951
           history = @(@(($m - 190 * $jour), ($m - 169 * $jour)), @(($m - 169 * $jour), ($m - 128 * $jour - 25920000))) }
        @{ id = 'demo1'; name = 'Vacances ✈️'; countdown = $true; reference = $m + 23 * $jour + 20400000; duration = 60 * $jour; color = -7939585 }
        @{ id = 'demo2'; name = 'Gâteau au four 🍰'; countdown = $true; reference = $m + 2100000; duration = 3600000; color = -14720 }
        @{ id = 'demo3'; name = 'Arrosage des plantes 🌿'; countdown = $false; reference = $m - 3 * $jour - 15900000; duration = 1; color = -3558145 }
    )
    $json = ConvertTo-Json $compteurs -Depth 5 -Compress
    Adb shell am force-stop $Paquet
    Ecrire-Preferences 'instants' "<string name=`"counters`">$([Security.SecurityElement]::Escape($json))</string>"

    Write-Host "Captures dans $Sortie :"
    Afficher 0 no; Capturer 'classique'
    Afficher 1 no; Capturer 'mosaique'
    Afficher 2 yes; Capturer 'anneaux'
    Afficher 3 yes; Capturer 'typographique'
    Afficher 2 yes 'demo1'; Capturer 'fiche'
    Afficher 1 no 'demo0'; Capturer 'fiche-mosaique'
    foreach ($n in 0..3) {
        Ouvrir-Instants "demo$n"
        Toucher 'Ajouter un widget'
        Attendre-Texte 'Ajouter à l*' | Out-Null
        if ($n -eq 0) { Capturer 'apercu' }
        Toucher 'Ajouter à l*'
        Start-Sleep 2
    }
    Adb shell input keyevent KEYCODE_HOME
    Capturer 'widgets'
    Write-Host 'Captures terminées.' -ForegroundColor Green
} finally { Arreter-Emulateur }
