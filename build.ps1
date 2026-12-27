$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$bt="$env:ANDROID_HOME\build-tools\34.0.0"
$jar="$env:ANDROID_HOME\platforms\android-35\android.jar"
$src="app\src\main"
$out="build\"+[guid]::NewGuid().ToString('N')
New-Item -ItemType Directory "$out\classes","$out\dex" | Out-Null
function Invoke-BuildStep($program) { & $program @args; if($LASTEXITCODE -ne 0){throw "$program failed"} }
$xml=(Get-Content "$src\AndroidManifest.xml" -Raw -Encoding UTF8).Replace('<manifest ','<manifest package="cn.daynote" ')
[IO.File]::WriteAllText("$PSScriptRoot\$out\AndroidManifest.xml",$xml)
Invoke-BuildStep "$bt\aapt2.exe" compile --dir "$src\res" -o "$out\res.zip"
Invoke-BuildStep "$bt\aapt2.exe" link -I $jar --min-sdk-version 26 --target-sdk-version 35 --version-code 7 --version-name 0.7 --manifest "$out\AndroidManifest.xml" --java $out -o "$out\base.apk" "$out\res.zip"
$files=(Get-ChildItem "$src\java" -Recurse -Filter *.java).FullName
Invoke-BuildStep javac -encoding UTF-8 -source 8 -target 8 -classpath $jar -d "$out\classes" "$out\cn\daynote\R.java" @files
Invoke-BuildStep jar cf "$out\code.jar" -C "$out\classes" .
Invoke-BuildStep java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $jar --output "$out\dex" "$out\code.jar"
Invoke-BuildStep jar uf "$out\base.apk" -C "$out\dex" classes.dex
Invoke-BuildStep "$bt\zipalign.exe" -f 4 "$out\base.apk" "$out\aligned.apk"
if(!(Test-Path "$HOME\.android\debug.keystore")){throw 'Create Android debug keystore first'}
Invoke-BuildStep java -jar "$bt\lib\apksigner.jar" sign --ks "$HOME\.android\debug.keystore" --ks-pass pass:android --ks-key-alias androiddebugkey --out build\DayNote.apk "$out\aligned.apk"
Invoke-BuildStep java -jar "$bt\lib\apksigner.jar" verify --verbose build\DayNote.apk






