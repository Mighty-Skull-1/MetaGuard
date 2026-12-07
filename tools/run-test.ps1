# MetaGuard - build + local test server smoke test.
# 1. Builds the plugin with Gradle.
# 2. Downloads Paper 1.21.11 into .\test-server (first run only).
# 3. Starts the server, runs a few /mg commands from the console, then stops it.
# Everything is logged to .\test-run-log.txt

$ErrorActionPreference = 'Continue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$root = Split-Path -Parent $PSScriptRoot
$log = Join-Path $root 'test-run-log.txt'
$mcVersion = '1.21.11'
$headers = @{ 'User-Agent' = 'MetaGuard-local-test/1.0' }

Start-Transcript -Path $log -Force | Out-Null

function Step($text) { Write-Host ""; Write-Host "==== $text ====" -ForegroundColor Cyan }

Add-Type -AssemblyName System.IO.Compression.FileSystem
function Test-JarOk($path) {
    if (-not (Test-Path $path)) { return $false }
    try { $zip = [System.IO.Compression.ZipFile]::OpenRead($path); $zip.Dispose(); return $true } catch { return $false }
}

try {
    Step 'Java version'
    & java -version 2>&1 | ForEach-Object { "$_" }

    Step 'Building MetaGuard'
    Push-Location $root
    & .\gradlew.bat build --no-daemon 2>&1 | ForEach-Object { "$_" }
    $buildCode = $LASTEXITCODE
    Pop-Location
    if ($buildCode -ne 0) { throw "Gradle build failed (exit $buildCode)" }

    $jar = Get-ChildItem (Join-Path $root 'build\libs') -Filter 'MetaGuard-*.jar' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $jar) { throw 'No JAR found in build\libs' }
    Write-Host "Built: $($jar.FullName) ($($jar.Length) bytes)"

    Step 'Preparing test server'
    $srv = Join-Path $root 'test-server'
    New-Item -ItemType Directory -Force (Join-Path $srv 'plugins') | Out-Null
    $paperName = "paper-$mcVersion.jar"
    $paper = Join-Path $srv $paperName
    if ((Test-Path $paper) -and -not (Test-JarOk $paper)) {
        Write-Host "$paperName is broken. Downloading it again."
    }
    if (-not (Test-JarOk $paper)) {
        $url = $null
        $sha = $null
        try {
            $latest = Invoke-RestMethod "https://fill.papermc.io/v3/projects/paper/versions/$mcVersion/builds/latest" -Headers $headers
            $url = $latest.downloads.'server:default'.url
            $sha = $latest.downloads.'server:default'.checksums.sha256
            Write-Host "Paper $mcVersion build $($latest.id) (fill API)"
        } catch {
            Write-Host "fill API failed ($($_.Exception.Message)), trying v2 API"
            $builds = Invoke-RestMethod "https://api.papermc.io/v2/projects/paper/versions/$mcVersion/builds" -Headers $headers
            $last = $builds.builds[-1]
            $url = "https://api.papermc.io/v2/projects/paper/versions/$mcVersion/builds/$($last.build)/downloads/$($last.downloads.application.name)"
            $sha = $last.downloads.application.sha256
            Write-Host "Paper $mcVersion build $($last.build) (v2 API)"
        }
        $tmp = "$paper.download"
        for ($try = 1; $try -le 3; $try++) {
            Write-Host "Downloading $url (try $try)"
            $client = New-Object System.Net.WebClient
            $client.Headers.Add('User-Agent', $headers['User-Agent'])
            $client.DownloadFile($url, $tmp)
            $client.Dispose()
            $got = (Get-FileHash $tmp -Algorithm SHA256).Hash.ToLower()
            if ((-not $sha) -or ($got -eq $sha.ToLower())) { break }
            Write-Host "Checksum did not match ($got). Retrying..."
        }
        if (-not (Test-JarOk $tmp)) { throw "Downloaded Paper JAR is still broken." }
        Move-Item $tmp $paper -Force
        Write-Host "Paper JAR OK (SHA-256 checked)."
    }
    Copy-Item $jar.FullName (Join-Path $srv 'plugins\MetaGuard.jar') -Force
    Set-Content (Join-Path $srv 'eula.txt') 'eula=true' -Encoding ASCII
    $props = Join-Path $srv 'server.properties'
    if (-not (Test-Path $props)) {
        Set-Content $props @('motd=MetaGuard Test Server', 'spawn-protection=0', 'online-mode=true', 'view-distance=6') -Encoding ASCII
    }
    $latestLog = Join-Path $srv 'logs\latest.log'
    if (Test-Path $latestLog) { Remove-Item $latestLog -Force }

    # Wait for any old test server to be closed (it holds the port and the world).
    $waited = 0
    while (Get-NetTCPConnection -LocalPort 25565 -State Listen -ErrorAction SilentlyContinue) {
        if ($waited -eq 0) { Write-Host 'A server is already running on port 25565. Close its window (or type stop in it) to continue...' -ForegroundColor Yellow }
        Start-Sleep -Seconds 3
        $waited += 3
        if ($waited -ge 600) { throw 'Port 25565 is still in use after 10 minutes.' }
    }

    Step 'Starting server (smoke test)'
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    # Run through cmd so the server's console output is saved to test-server\console.txt
    $psi.FileName = 'cmd.exe'
    $psi.Arguments = "/c java -Xms1G -Xmx2G -jar $paperName --nogui > console.txt 2>&1"
    $psi.WorkingDirectory = $srv
    $psi.UseShellExecute = $false
    $psi.RedirectStandardInput = $true
    $proc = [System.Diagnostics.Process]::Start($psi)

    $deadline = (Get-Date).AddMinutes(6)
    $ready = $false
    while ((Get-Date) -lt $deadline -and -not $proc.HasExited) {
        Start-Sleep -Seconds 3
        if ((Test-Path $latestLog) -and (Select-String -Path $latestLog -Pattern 'Done \(' -Quiet)) { $ready = $true; break }
    }
    if (-not $ready) { Get-Content (Join-Path $srv 'console.txt') -ErrorAction SilentlyContinue | Select-Object -Last 40 | ForEach-Object { "$_" }
        throw 'Server did not finish starting in time (or crashed). See test-server\console.txt' }

    $commands = @('plugins', 'mg help', 'mg preset list', 'mg kit',
                  'mg preset lifesteal', 'mg status', 'mg preset donutsmp', 'mg preset unstable',
                  'mg preset bliss-infuse', 'mg preset netherite-pot', 'mg preset mace-smp', 'mg status',
                  'mg preset cpvp', 'mg preset diamond-smp', 'mg status', 'mg preset vanilla-plus',
                  'mg preset save my-test', 'mg preset list', 'mg preset delete my-test',
                  'mg preset vanilla', 'mg reload', 'mg status', 'stop')
    foreach ($cmd in $commands) {
        Write-Host "> $cmd"
        $proc.StandardInput.WriteLine($cmd)
        $proc.StandardInput.Flush()
        Start-Sleep -Seconds 2
    }
    if (-not $proc.WaitForExit(120000)) { $proc.Kill(); Write-Host 'Server had to be killed.' }

    Step 'Smoke test finished'
    Write-Host 'Server log: test-server\logs\latest.log'
    Write-Host 'To play on it: double-click start-server.bat, then join localhost in Minecraft 1.21.11.'
} catch {
    Write-Host "FAILED: $($_.Exception.Message)" -ForegroundColor Red
} finally {
    Stop-Transcript | Out-Null
}
