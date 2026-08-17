[CmdletBinding()]
param(
    [Parameter()]
    [string]$Url = "http://127.0.0.1:8080/api/v1/integrations/bluecard/heartbeat",

    [Parameter()]
    [string]$ParkNumber = $env:BLUECARD_PARK_NUMBER,

    [Parameter()]
    [string]$SignKey = $env:BLUECARD_SIGN_KEY,

    [Parameter()]
    [ValidateSet("success", "invalid-signature")]
    [string]$Mode = "success",

    [Parameter()]
    [switch]$AllowRemoteWrite
)

$ErrorActionPreference = "Stop"

function Get-LowercaseMd5([string]$Value) {
    $md5 = [System.Security.Cryptography.MD5]::Create()
    try {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($Value)
        $hash = $md5.ComputeHash($bytes)
        return ([System.BitConverter]::ToString($hash) -replace "-", "").ToLowerInvariant()
    }
    finally {
        $md5.Dispose()
    }
}

if ([string]::IsNullOrWhiteSpace($ParkNumber)) {
    throw "Provide the park number through -ParkNumber or BLUECARD_PARK_NUMBER."
}

if ($Mode -eq "success" -and [string]::IsNullOrWhiteSpace($SignKey)) {
    $secureKey = Read-Host "Enter the Bluecard sign key (input is hidden)" -AsSecureString
    $keyPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureKey)
    try {
        $SignKey = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($keyPointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($keyPointer)
    }
}

$target = [Uri]$Url
if ($target.Scheme -notin @("http", "https")) {
    throw "Url must use http or https."
}
$loopbackHosts = @("127.0.0.1", "localhost", "::1")
$isLoopback = $target.Host -in $loopbackHosts
if ($target.Scheme -eq "http" -and -not $isLoopback) {
    throw "A non-loopback target must use https to protect the signature in transit."
}
if ($Mode -eq "success" -and -not $isLoopback -and -not $AllowRemoteWrite) {
    throw "A valid remote POST writes sample data. Add -AllowRemoteWrite only after confirming the target."
}

$parkName = -join ([char[]](0x592A, 0x4ED3, 0x7AD9))
$aboveGroundAreaName = -join ([char[]](0x5730, 0x4E0A, 0x505C, 0x8F66, 0x573A))
$undergroundAreaName = -join ([char[]](0x5730, 0x4E0B, 0x505C, 0x8F66, 0x573A))

$payload = [ordered]@{
    parkNumber     = $ParkNumber
    parkName       = $parkName
    spaceCount     = 400
    freeSpaceCount = 100
    bookSpaceCount = 100
    bookInParkCount = 50
    areaList       = @(
        [ordered]@{
            areaName       = $aboveGroundAreaName
            spaceCount     = 200
            lastSpaceCount = 60
            bookSpaceCount = 50
            bookInParkCount = 20
            areaId         = 1
        },
        [ordered]@{
            areaName       = $undergroundAreaName
            spaceCount     = 200
            lastSpaceCount = 40
            bookSpaceCount = 50
            bookInParkCount = 30
            areaId         = 2
        }
    )
}

$json = $payload | ConvertTo-Json -Depth 5 -Compress
$sign = if ($Mode -eq "invalid-signature") {
    "00000000000000000000000000000000"
}
else {
    Get-LowercaseMd5 ($SignKey + $ParkNumber)
}

Add-Type -AssemblyName System.Net.Http
$client = [System.Net.Http.HttpClient]::new()
$request = [System.Net.Http.HttpRequestMessage]::new(
    [System.Net.Http.HttpMethod]::Post,
    $target)
$utf8WithoutBom = [System.Text.UTF8Encoding]::new($false)
$request.Content = [System.Net.Http.StringContent]::new(
    $json,
    $utf8WithoutBom,
    "application/json")
[void]$request.Headers.TryAddWithoutValidation("sign", $sign)
$response = $null

try {
    Write-Host "POST $Url"
    Write-Host "Park number: $ParkNumber"
    Write-Host "Test mode: $Mode"

    $response = $client.SendAsync($request).GetAwaiter().GetResult()
    $rawBody = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    $statusCode = [int]$response.StatusCode

    Write-Host "HTTP status: $statusCode"
    Write-Host "Response body: $rawBody"

    try {
        $result = $rawBody | ConvertFrom-Json
    }
    catch {
        throw "The endpoint did not return valid JSON."
    }

    if ($Mode -eq "success") {
        if ($statusCode -ne 200 -or $result.status -ne "success") {
            throw "The valid-signature test failed."
        }
        if ($null -eq $result.datas -or $result.datas.timeStamp -notmatch "^\d{13,14}$") {
            throw "The success response has no valid datas.timeStamp."
        }
        Write-Host "PASS: the signed request was accepted." -ForegroundColor Green
    }
    else {
        if ($statusCode -ne 401 -or $result.status -ne "fail") {
            throw "The invalid signature was not rejected as expected."
        }
        Write-Host "PASS: the invalid signature was rejected." -ForegroundColor Green
    }
}
finally {
    if ($null -ne $response) {
        $response.Dispose()
    }
    $request.Dispose()
    $client.Dispose()
    $SignKey = $null
    $sign = $null
}
