# Arma las dos apps firmadas en esta PC y las publica como release de GitHub (android-<commits>).
# Las apps instaladas lo ven al abrirse o con "Buscar actualizaciones".
# Uso: .\publish.ps1   (desde android/, con todo commiteado)
$ErrorActionPreference = 'Continue'
Set-Location $PSScriptRoot
$repo = 'nmanuelides/vampire-familiar'

function Assert-Ok($what) { if ($LASTEXITCODE -ne 0) { throw "Falló: $what" } }

$props = Join-Path $HOME '.android-keys/vampire-familiar-release.properties'
if (-not (Test-Path $props)) { throw "Falta la clave de firma: $props" }
$key = @{}
Get-Content $props | ForEach-Object { if ($_ -match '^([^=]+)=(.*)$') { $key[$Matches[1]] = $Matches[2].Trim() } }

# El número de versión es la cantidad de commits: sin commit nuevo no hay versión nueva.
if (git status --porcelain -- .) { throw 'Hay cambios sin commitear en android/. Commiteá primero.' }
$code = [int](git rev-list --count HEAD)
$tag = "android-$code"

$env:GH_TOKEN = gh auth token -u nmanuelides
Assert-Ok 'leer el token de GitHub de nmanuelides (gh auth login)'
gh release view $tag -R $repo *> $null
if ($LASTEXITCODE -eq 0) { throw "La versión 0.$code ya está publicada. Hacé un commit nuevo." }

Write-Host "Armando Vampire Familiar 0.$code..." -ForegroundColor DarkRed
$env:RELEASE_KEYSTORE = $key['storeFile']
$env:RELEASE_KEYSTORE_PASSWORD = $key['password']
$env:RELEASE_KEY_PASSWORD = $key['password']
$env:RELEASE_KEY_ALIAS = $key['alias']
.\gradlew.bat :master:assembleRelease :companion:assembleRelease -q
Assert-Ok 'el build'

New-Item -ItemType Directory -Force dist | Out-Null
$narrador = 'dist/vampire-familiar-narrador.apk'
$jugador = 'dist/vampire-familiar-jugador.apk'
Copy-Item master/build/outputs/apk/release/master-release.apk $narrador -Force
Copy-Item companion/build/outputs/apk/release/companion-release.apk $jugador -Force

# El release apunta al commit, así que tiene que estar en GitHub.
$branch = git branch --show-current
git -c credential.helper= -c 'credential.helper=!f(){ echo username=nmanuelides; echo password=$GH_TOKEN; }; f' push -q origin $branch
Assert-Ok "push de $branch"

# Notas: los commits desde el release anterior.
$prev = gh release list -R $repo -L 1 --json tagName --jq '.[0].tagName'
git fetch -q --tags origin
$range = if ($prev) { "$prev..HEAD" } else { 'HEAD~1..HEAD' }
$notes = (git log --pretty='- %s' $range -- .) -join "`n"
if (-not $notes) { $notes = '- Mejoras' }

gh release create $tag $narrador $jugador -R $repo --target (git rev-parse HEAD) --title "Vampire Familiar 0.$code" --notes $notes
Assert-Ok 'crear el release'
Write-Host "Publicada la 0.$code. Las apps la van a ofrecer al abrirse." -ForegroundColor Green
