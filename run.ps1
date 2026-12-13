param([switch]$Show)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
[Console]::OutputEncoding=[System.Text.Encoding]::UTF8
$OutputEncoding=[System.Text.Encoding]::UTF8
& "$env:WINDIR\System32\chcp.com" 65001 > $null
New-Item -ItemType Directory -Force lib,out,screenshots | Out-Null
if (!(Get-ChildItem lib -Filter 'sqlite-jdbc*.jar')) {
    Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.53.4.0/sqlite-jdbc-3.53.4.0.jar' -OutFile lib/sqlite-jdbc-3.53.4.0.jar
}
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -d out src/Main.java
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
$javaArgs=@('--enable-native-access=ALL-UNNAMED','-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','-Dstderr.encoding=UTF-8','-cp','out;lib/*','Main')
if($Show){$javaArgs+='--show'}
Remove-Item screenshots/results.txt -ErrorAction SilentlyContinue; & "$env:JAVA_HOME\bin\java.exe" @javaArgs | ForEach-Object { Write-Output $_; $_ | Out-File -FilePath screenshots/results.txt -Encoding utf8 -Append }
if ($LASTEXITCODE -ne 0) { throw 'Execution failed' }