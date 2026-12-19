param(
    [string]$JavaHome=$env:JAVA_HOME,
    [string]$Tools="$env:ANDROID_HOME\build-tools\35.0.0",
    [string]$Platform="$env:ANDROID_HOME\platforms\android-35\android.jar",
    [string]$Keys="$PSScriptRoot\..\signing"
)
$ErrorActionPreference="Stop"
function Invoke-BuildStep($exe) {
    & $exe @args
    if ($LASTEXITCODE -ne 0) {throw "Build failed: $exe"}
}
Set-Location $PSScriptRoot
$bin="$JavaHome\bin"
$src="$PSScriptRoot\app\src\main"
$build="$PSScriptRoot\build"
$run="$build\$([guid]::NewGuid().ToString('N').Substring(0,8))"
New-Item -ItemType Directory -Path "$run\gen","$run\classes","$run\dex",$Keys -Force | Out-Null
Invoke-BuildStep "$Tools\aapt2.exe" compile --dir "$src\res" -o "$run\res.zip"
Invoke-BuildStep "$Tools\aapt2.exe" link -I $Platform --manifest "$src\AndroidManifest.xml" -A "$src\assets" --java "$run\gen" -o "$run\unsigned.apk" "$run\res.zip"
$sources=(Get-ChildItem "$src\java","$run\gen" -Filter *.java -Recurse).FullName
Invoke-BuildStep "$bin\javac.exe" -encoding UTF-8 -source 8 -target 8 -classpath "$PSScriptRoot\libs\*" -bootclasspath "$Platform;$Tools\core-lambda-stubs.jar" -d "$run\classes" @sources
Invoke-BuildStep "$bin\jar.exe" cf "$run\classes.jar" -C "$run\classes" .
$libs=(Get-ChildItem "$PSScriptRoot\libs\*.jar").FullName
Invoke-BuildStep "$bin\java.exe" -cp "$Tools\lib\d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $Platform --output "$run\dex" "$run\classes.jar" @libs
Push-Location "$run\dex"
try { foreach ($dex in Get-ChildItem *.dex){ Invoke-BuildStep "$Tools\aapt.exe" add "$run\unsigned.apk" $dex.Name } } finally {Pop-Location}
Invoke-BuildStep "$Tools\zipalign.exe" -f 4 "$run\unsigned.apk" "$run\aligned.apk"
$ks="$Keys\nearbox.p12"
$pass="$Keys\pass.txt"
if (!(Test-Path -LiteralPath $ks)) {
    $data=New-Object byte[] 32
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($data)
    [IO.File]::WriteAllText($pass,[Convert]::ToBase64String($data))
    Invoke-BuildStep "$bin\keytool.exe" -genkeypair -storetype PKCS12 -keystore $ks "-storepass:file" $pass "-keypass:file" $pass -keyalg RSA -keysize 3072 -validity 12000 -alias nearbox -dname "CN=NearBox Local"
}
Invoke-BuildStep "$bin\java.exe" -jar "$Tools\lib\apksigner.jar" sign --ks $ks --ks-pass "file:$pass" --out "$build\NearBox.apk" "$run\aligned.apk"
Invoke-BuildStep "$bin\java.exe" -jar "$Tools\lib\apksigner.jar" verify --verbose "$build\NearBox.apk"
Invoke-BuildStep "$Tools\zipalign.exe" -c 4 "$build\NearBox.apk"
Get-FileHash "$build\NearBox.apk"

