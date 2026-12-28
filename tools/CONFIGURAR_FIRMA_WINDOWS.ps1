# Ejecutar una sola vez en Windows como propietario del repositorio.
# Requiere JDK 17+ (keytool) y GitHub CLI (gh).
# La clave es PRIVADA: nunca se incluye en el codigo fuente.
$ErrorActionPreference = "Stop"
$repo = "mariogonzalez-890918/CCTV_GMP"
$directory = Join-Path $env:LOCALAPPDATA "GMP_CCTV\firma"
$key = Join-Path $directory "GMP_CCTV_release.p12"
$alias = "gmp-cctv"

foreach ($tool in @("gh","keytool")) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "No se encontro $tool. Instala el JDK y GitHub CLI oficiales." }
}
& gh auth status --hostname github.com
if ($LASTEXITCODE -ne 0) { throw "Primero inicia sesion con: gh auth login --hostname github.com" }

$required = @("GMP_KEYSTORE_B64","GMP_STORE_PASSWORD","GMP_KEY_ALIAS","GMP_KEY_PASSWORD")
$existing = @(& gh secret list --repo $repo --json name --jq '.[].name')
if ($LASTEXITCODE -ne 0) { throw "No se pudieron consultar los secretos; verifica permisos." }

if (($required | Where-Object { $_ -notin $existing }).Count -eq 0) {
    Write-Host "Firma ya configurada. No se modifico ninguna clave." -ForegroundColor Green
    & gh workflow run android.yml --repo $repo --ref main
    if ($LASTEXITCODE -ne 0) { throw "No se pudo iniciar la publicacion automatica; la firma permanece configurada." }
    exit 0
}
if (($required | Where-Object { $_ -in $existing }).Count -gt 0) {
    throw "Hay una configuracion de firma parcial. No se sobrescribira. Verifica que los secretos correspondan al mismo almacen de claves."
}

New-Item -Path $directory -ItemType Directory -Force | Out-Null
$secret = Read-Host "Contrasena del almacen privado (minimo 12 caracteres; guardala de forma segura)" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
try {
    $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    if ($password.Length -lt 12) { throw "La contrasena debe contener al menos 12 caracteres." }
    $env:GMP_STORE_PASSWORD = $password
    if (-not (Test-Path $key)) {
        & keytool -genkeypair -keystore $key -storetype PKCS12 -alias $alias -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=GMP CCTV, O=GMP CCTV" -storepass:env GMP_STORE_PASSWORD -keypass:env GMP_STORE_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw "No se pudo generar la clave de firma." }
    } else {
        & keytool -list -keystore $key -alias $alias -storepass:env GMP_STORE_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw "La clave existente no coincide. No se reemplazara." }
    }
    Write-Host "La clave se conserva localmente en $key. Haz una copia PRIVADA de seguridad; sin esta clave no podras actualizar la APK."
    $answer = Read-Host "Guardar estos cuatro secretos cifrados en GitHub Actions de $repo? Escribe SI"
    if ($answer -ne "SI") { throw "Cancelado. No se enviaron secretos." }
    $values = @{
        GMP_KEYSTORE_B64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($key))
        GMP_STORE_PASSWORD = $password
        GMP_KEY_ALIAS = $alias
        GMP_KEY_PASSWORD = $password
    }
    foreach ($name in $required) {
        $info = New-Object System.Diagnostics.ProcessStartInfo
        $info.FileName = (Get-Command gh).Source
        $info.Arguments = "secret set $name --repo $repo"
        $info.UseShellExecute = $false
        $info.RedirectStandardInput = $true
        $process = [System.Diagnostics.Process]::Start($info)
        $process.StandardInput.Write($values[$name])
        $process.StandardInput.Close()
        $process.WaitForExit()
        if ($process.ExitCode -ne 0) { throw "No se pudo configurar $name. Verifica la configuracion parcial; no borres la clave." }
        $process.Dispose()
    }
    Write-Host "Firma estable configurada. Conserva el archivo privado y su contrasena para futuras actualizaciones." -ForegroundColor Green
    & gh workflow run android.yml --repo $repo --ref main
    if ($LASTEXITCODE -ne 0) { throw "No se pudo iniciar la publicacion automatica; la firma permanece configurada." }
    Write-Host "Compilacion firmada iniciada en GitHub Actions." -ForegroundColor Green
} finally {
    Remove-Item Env:GMP_STORE_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    $password = $null
    $values = $null
}
