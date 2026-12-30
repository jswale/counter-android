# Fonctions partagées, chargées par les autres scripts. Ne fait rien seul.
$ErrorActionPreference = 'Stop'
$Racine = Split-Path $PSScriptRoot
$Paquet = 'fr.instants.app'
$Depot = 'jswale/counter-android'
$Sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$Appareil = 'emulator-5580' # port réservé aux scripts : un émulateur déjà ouvert n'est jamais touché

function Verifier-Code([string]$etape) { if ($LASTEXITCODE -ne 0) { throw "Échec : $etape (code $LASTEXITCODE)" } }
function Gradle { & "$Racine\gradlew.bat" -p $Racine -q @args; Verifier-Code "gradlew $args" }
function Adb { & "$Sdk\platform-tools\adb.exe" -s $Appareil @args }
function Installer([string]$apk) { Adb install -r $apk | Out-Null; Verifier-Code "installation de $apk" }

# Lance l'émulateur sans fenêtre et en lecture seule : l'appareil virtuel n'est pas modifié.
function Demarrer-Emulateur([string]$avd) {
    if (-not $avd) { $avd = & "$Sdk\emulator\emulator.exe" -list-avds | Select-Object -First 1 }
    if (-not $avd) { throw 'Aucun appareil virtuel. Créez-en un dans Android Studio (Device Manager).' }
    if ((& "$Sdk\platform-tools\adb.exe" devices) -match $Appareil) { throw "$Appareil tourne déjà : attendez la fin de l'autre script." }
    Write-Host "Démarrage de l'émulateur $avd..."
    $processus = Start-Process "$Sdk\emulator\emulator.exe" "-avd $avd -port 5580 -read-only -no-snapshot-save -no-window -no-audio -gpu swiftshader_indirect" -WindowStyle Hidden -PassThru
    $limite = (Get-Date).AddMinutes(3)
    while ($true) {
        if ($processus.HasExited) { throw "L'émulateur s'est arrêté au démarrage." }
        if ((& "$Sdk\platform-tools\adb.exe" devices) -match "$Appareil\s+device") {
            if ("$(Adb shell getprop sys.boot_completed)".Trim() -eq '1') { break }
        }
        if ((Get-Date) -gt $limite) { Arreter-Emulateur; throw "L'émulateur n'a pas démarré en 3 minutes." }
        Start-Sleep 2
    }
    # Un démarrage lent peut afficher « System UI ne répond pas » par-dessus l'application.
    Adb shell settings put global hide_error_dialogs 1
    do {
        Start-Sleep 3
        $charge = [double](("$(Adb shell cat /proc/loadavg)" -split ' ')[0])
    } while ($charge -gt 4 -and (Get-Date) -lt $limite)
    Adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS | Out-Null
}
function Arreter-Emulateur {
    if (-not ((& "$Sdk\platform-tools\adb.exe" devices) -match $Appareil)) { return }
    Adb emu kill | Out-Null
    for ($i = 0; $i -lt 30 -and ((& "$Sdk\platform-tools\adb.exe" devices) -match $Appareil); $i++) { Start-Sleep 1 }
}

# Attend qu'un texte soit affiché (majuscules ignorées, * accepté) et renvoie l'élément.
function Attendre-Texte([string]$texte) {
    $fichier = "$env:TEMP\instants-ecran.xml"
    for ($i = 0; $i -lt 10; $i++) {
        Adb shell 'uiautomator dump /sdcard/ecran.xml >/dev/null 2>&1' | Out-Null
        Adb pull -q /sdcard/ecran.xml $fichier | Out-Null
        if ($LASTEXITCODE -eq 0) {
            $ecran = [xml](Get-Content $fichier -Raw -Encoding UTF8)
            $element = $ecran.SelectNodes('//node') | Where-Object { $_.text -like $texte -or $_.'content-desc' -like $texte } | Select-Object -First 1
            if ($element) { return $element }
        }
        Start-Sleep -Milliseconds 500
    }
    throw "Texte introuvable à l'écran : $texte"
}
function Toucher([string]$texte) {
    $b = [regex]::Matches((Attendre-Texte $texte).bounds, '\d+') | ForEach-Object { [int]$_.Value }
    Adb shell input tap ([int](($b[0] + $b[2]) / 2)) ([int](($b[1] + $b[3]) / 2))
}
function Ouvrir-Instants([string]$compteur) {
    $extra = if ($compteur) { '--es', 'counter', $compteur } else { @() }
    Adb shell am start -S -W -n "$Paquet/.MainActivity" @extra | Out-Null
    Verifier-Code "ouverture d'Instants"
}
