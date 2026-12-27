param([switch]$Welcome)
$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
$root=New-Item -ItemType Directory -Force $(if($Welcome){"WelcomeCheck"}else{"LayoutCheck"})
Copy-Item ../app "$root" -Force -Recurse
Copy-Item ../build.ps1 "$root" -Force
$entry=if($Welcome){"OnboardingProbe"}else{"Probe"}
Copy-Item "$entry.java" "$root/app/src/main/java/cn/daynote/$entry.java" -Force
foreach($f in (Get-ChildItem $root -Recurse -File | Where-Object {($_.FullName -notmatch '\\build\\') -and ($_.Extension -in '.ps1','.java','.xml')})){
 $raw=(Get-Content $f -Raw).Replace("cn.daynote","cn.daynote.layoutcheck").Replace('cn\daynote\R.java','cn\daynote\layoutcheck\R.java')
 if($f.Name -eq 'AndroidManifest.xml'){
 $raw=$raw.Replace('android:label="拾日"','android:debuggable="true" android:label="拾日 · 预览"').Replace('android:name=".Main"','android:name=".Probe"').Replace('<uses-permission android:name="android.permission.INTERNET"/>','')
 $raw=$raw.Replace('android:name=".Probe"',('android:name=".'+$entry+'"'))
 $raw=$raw.Substring(0,$raw.IndexOf(' <activity android:name=".Snap"'))+'</application></manifest>'
 }
 Set-Content $f $raw -Encoding utf8NoBOM
}
& "$root/build.ps1"

