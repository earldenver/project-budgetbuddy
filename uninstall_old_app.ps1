# PowerShell script to uninstall old Budget Buddy app
# Replace the SDK path below with your actual Android SDK location

$sdkPath = "$env:LOCALAPPDATA\Android\Sdk"
$adbPath = Join-Path $sdkPath "platform-tools\adb.exe"

if (Test-Path $adbPath) {
    Write-Host "Uninstalling old app (com.example.budgetbuddyfinal)..."
    & $adbPath uninstall com.example.budgetbuddyfinal
    
    Write-Host "`nChecking installed packages..."
    & $adbPath shell pm list packages | Select-String "budgetbuddy"
    
    Write-Host "`nDone! You can now run the new app."
} else {
    Write-Host "ADB not found at: $adbPath"
    Write-Host "Please update the SDK path in this script or uninstall manually from device/emulator."
}

