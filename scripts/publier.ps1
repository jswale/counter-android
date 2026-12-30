<#
.SYNOPSIS
Publie une nouvelle version sur GitHub, après tous les contrôles et une confirmation.
.DESCRIPTION
Commitez d'abord vos changements, puis écrivez les nouveautés dans notes.md à la racine (ignoré par Git).
Rien n'est commité ni envoyé avant la confirmation. En cas d'échec ou de refus, build.gradle reprend son contenu.
.EXAMPLE
.\scripts\publier.ps1 1.5
#>
param([Parameter(Mandatory)][ValidatePattern('^\d+\.\d+(\.\d+)?$')][string]$Version, [string]$Notes, [string]$Avd)
. "$PSScriptRoot\commun.ps1"
if (-not $Notes) { $Notes = "$Racine\notes.md" }

if (-not (Test-Path $Notes) -or -not (Get-Content $Notes -Raw)) { throw "Écrivez les nouveautés dans $Notes." }
if ((git -C $Racine branch --show-current) -ne 'main') { throw 'Placez-vous sur la branche main.' }
if (git -C $Racine status --porcelain) { throw "Des fichiers ne sont pas commités : commitez-les d'abord." }
git -C $Racine fetch -q --tags origin; Verifier-Code 'git fetch'
if ([int](git -C $Racine rev-list --count HEAD..origin/main) -gt 0) { throw 'main est en retard sur GitHub : lancez git pull.' }
if (git -C $Racine tag -l $Version) { throw "La version $Version existe déjà." }
gh auth status | Out-Null; Verifier-Code 'connexion à GitHub (gh auth login)'

$gradle = "$Racine\app\build.gradle"
$original = [IO.File]::ReadAllText($gradle)
$code = [int][regex]::Match($original, 'versionCode (\d+)').Groups[1].Value
$actuelle = [regex]::Match($original, "versionName '([^']+)'").Groups[1].Value
if ([version]$Version -le [version]$actuelle) { throw "La version doit être supérieure à $actuelle." }

$commite = $false
try {
    [IO.File]::WriteAllText($gradle, $original.Replace("versionCode $code;", "versionCode $($code + 1);").Replace("versionName '$actuelle'", "versionName '$Version'"))
    & "$PSScriptRoot\verifier.ps1" -Avd $Avd
    & "$PSScriptRoot\compiler.ps1"
    & "$PSScriptRoot\tester-mise-a-jour.ps1" -Avd $Avd

    Write-Host "`nNouveautés de la $Version :" -ForegroundColor Cyan
    Get-Content $Notes -Encoding UTF8 | Write-Host
    Write-Host "`nCommits envoyés avec cette version :" -ForegroundColor Cyan
    git -C $Racine log --oneline origin/main..HEAD | Write-Host
    if ((Read-Host "`nPublier $actuelle -> $Version sur GitHub ? (oui/non)") -ne 'oui') { Write-Host 'Publication annulée.'; return }

    git -C $Racine commit -q -m "Passer en version $Version" -- app/build.gradle; Verifier-Code 'git commit'
    $commite = $true
} finally { if (-not $commite) { [IO.File]::WriteAllText($gradle, $original) } }

$apk = "$Racine\app\build\Instants.apk"
$commit = git -C $Racine rev-parse HEAD
$reprise = "Le commit de version est fait. Pour reprendre :`n  git push origin main`n  gh release create $Version `"$apk`" -R $Depot --target $commit --title $Version --notes-file `"$Notes`" --latest"
git -C $Racine push -q origin main; if ($LASTEXITCODE) { throw $reprise }
gh release create $Version $apk -R $Depot --target $commit --title $Version --notes-file $Notes --latest; if ($LASTEXITCODE) { throw $reprise }

$enLigne = "$env:TEMP\instants-en-ligne.apk"
gh release download $Version -R $Depot -p Instants.apk -O $enLigne --clobber; Verifier-Code 'téléchargement de contrôle'
if ((Get-FileHash $enLigne).Hash -ne (Get-FileHash $apk).Hash) { throw "L'APK en ligne diffère de l'APK local." }
Write-Host "Version $Version publiée, APK en ligne identique à l'APK local." -ForegroundColor Green
