# MetaGuard - build + local test server smoke test.
# 1. Builds the plugin with Gradle.
# 2. Downloads Paper 1.21.4 into .\test-server (first run only).
# 3. Starts the server, runs a few /mg commands from the console, then stops it.
# Everything is logged to .\test-run-log.txt

$ErrorActionPreference = 'Continue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$root = Split-Path -Parent $PSScriptRoot
$log = Join-Path $root 'test-run-log.txt'
$mcVersion = '1.21.4'
$headers = @{ 'User-Agent' = 'MetaGuard-local-test/1.0' }

Start-Transcript -Path $log -Force | Out-Null

function Step($text) { Write-Host ""; Write-Host "==== $text ====" -ForegroundColor Cyan }

try {
    Step 'Java version'
    & java -version 2>&1 | ForEach-Object { "$_" }

    Step 'Building MetaGuard'
    Push-Location $root
    & .\gradlew.bat build --no-daemon 2>&1 | ForEach-Object { "$_" }
    $buildCode = $LASTEXITCODE
    Pop-Location
    if ($buildCode -ne 0) { throw "Gradle build failed (exit $buildCode)" }

    $jar = Get-ChildItem (Join-Path $root 'build\libs') -Filter 'MetaGuard-*.jar' | Select-Object -First 1
    if (-not $jar) { throw 'No JAR found in build\libs' }
    Write-Host "Built: $($jar.FullName) ($($jar.Length) bytes)"

    Step 'Preparing test server'
    $srv = Join-Path $root 'test-server'
    New-Item -ItemType Directory -Force (Join-Path $srv 'plugins') | Out-Null
    $paper = Join-Path $srv 'paper.jar'
    if (-not (Test-Path $paper)) {
        $url = $null
        try {
            $latest = Invoke-RestMethod "https://fill.papermc.io/v3/projects/paper/versions/$mcVersion/builds/latest" -Headers $headers
            $url = $latest.downloads.'server:default'.url
            Write-Host "Paper build $($latest.id) (fill API)"
        } catch {
            Write-Host "fill API failed ($($_.Exception.Message)), trying v2 API"
            $builds = Invoke-RestMethod "https://api.papermc.io/v2/projects/paper/versions/$mcVersion/builds" -Headers $headers
            $last = $builds.builds[-1]
            $url = "https://api.papermc.io/v2/projects/paper/versions/$mcVersion/builds/$($last.build)/downloads/$($last.downloads.application.name)"
            Write-Host "Paper build $($last.build) (v2 API)"
        }
        Write-Host "Downloading $url"
        Invoke-WebRequest $url -OutFile $paper -Headers $headers -UseBasicParsing
    }
    Copy-Item $jar.FullName (Join-Path $srv 'plugins\MetaGuard.jar') -Force
    Set-Content (Join-Path $srv 'eula.txt') 'eula=true' -Encoding ASCII
    $props = Join-Path $srv 'server.properties'
    if (-not (Test-Path $props)) {
        Set-Content $props @('motd=MetaGuard Test Server', 'spawn-protection=0', 'online-mode=true', 'view-distance=6') -Encoding ASCII
    }
    $latestLog = Join-Path $srv 'logs\latest.log'
    if (Test-Path $latestLog) { Remove-Item $latestLog -Force }

    Step 'Starting server (smoke test)'
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = 'java'
    $psi.Arguments = '-Xms1G -Xmx2G -jar paper.jar --nogui'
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
    if (-not $ready) { throw 'Server did not finish starting in time (or crashed). See test-server\logs\latest.log' }

    $commands = @('plugins', 'mg status', 'mg preset balanced', 'mg status', 'mg preset no-crystal', 'mg status',
                  'mg preset lifesteal', 'mg preset vanilla', 'mg reload', 'mg status', 'mg help', 'stop')
    foreach ($cmd in $commands) {
        Write-Host "> $cmd"
        $proc.StandardInput.WriteLine($cmd)
        $proc.StandardInput.Flush()
        Start-Sleep -Seconds 2
    }
    if (-not $proc.WaitForExit(120000)) { $proc.Kill(); Write-Host 'Server had to be killed.' }

    Step 'Smoke test finished'
    Write-Host 'Server log: test-server\logs\latest.log'
    Write-Host 'To play on it: double-click start-server.bat, then join localhost in Minecraft 1.21.4.'
} catch {
    Write-Host "FAILED: $($_.Exception.Message)" -ForegroundColor Red
} finally {
    Stop-Transcript | Out-Null
}
