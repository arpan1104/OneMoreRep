param(
    [Parameter(Mandatory = $true)]
    [string]$ServiceRoleKey,
    [int]$VersionCode = 3,
    [string]$VersionName = "1.0.2",
    [string]$ReleaseNotes = "Added red bodyweight-scaled muscle strength map, Supabase in-app updater, Excel export, and typo-tolerant search.",
    [switch]$Mandatory,
    [int]$RowId = 1,
    [string]$TargetEmail = "",
    [string]$ApkPath = "app\build\outputs\apk\release\app-release.apk"
)

$ErrorActionPreference = "Stop"

$localProps = @{}
if (Test-Path "local.properties") {
    Get-Content "local.properties" | ForEach-Object {
        if ($_ -match '^([^#=]+)=(.*)$') {
            $localProps[$matches[1].Trim()] = $matches[2].Trim()
        }
    }
}

$supabaseUrl = $localProps["SUPABASE_URL"]
if (-not $supabaseUrl) {
    throw "SUPABASE_URL missing from local.properties"
}
$supabaseUrl = $supabaseUrl.TrimEnd('/')

if (-not (Test-Path $ApkPath)) {
    throw "APK not found at $ApkPath. Run '.\gradlew.bat assembleRelease' first."
}

$uploadUrl = "$supabaseUrl/storage/v1/object/app-releases/latest.apk"
$headers = @{
    "Authorization" = "Bearer $ServiceRoleKey"
    "apikey"        = $ServiceRoleKey
    "x-upsert"      = "true"
}

Write-Host "Uploading $ApkPath to $uploadUrl (overwriting single active APK)..."
Invoke-RestMethod -Method Post -Uri $uploadUrl -Headers $headers -ContentType "application/vnd.android.package-archive" -InFile $ApkPath | Out-Null

$publicApkUrl = "$supabaseUrl/storage/v1/object/public/app-releases/latest.apk"
$payload = @{
    id            = $RowId
    version_code  = $VersionCode
    version_name  = $VersionName
    apk_url       = $publicApkUrl
    release_notes = $ReleaseNotes
    is_mandatory  = [bool]$Mandatory
    target_email  = $(if ([string]::IsNullOrWhiteSpace($TargetEmail)) { $null } else { $TargetEmail.Trim().ToLower() })
    updated_at    = (Get-Date).ToUniversalTime().ToString("o")
} | ConvertTo-Json

$restHeaders = @{
    "Authorization" = "Bearer $ServiceRoleKey"
    "apikey"        = $ServiceRoleKey
    "Content-Type"  = "application/json"
    "Prefer"        = "resolution=merge-duplicates,return=representation"
}

Write-Host "Updating row (id = $RowId, target_email = '$TargetEmail') in public.app_releases..."
$result = Invoke-RestMethod -Method Post -Uri "$supabaseUrl/rest/v1/app_releases" -Headers $restHeaders -Body $payload
$result | Format-List
