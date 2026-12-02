param([switch]$Show)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
[Console]::OutputEncoding=[System.Text.Encoding]::UTF8
$OutputEncoding=[System.Text.Encoding]::UTF8
New-Item -ItemType Directory -Force lib,out,screenshots | Out-Null
if (!(Get-ChildItem lib -Filter 'sqlite-jdbc*.jar')) {
    Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.53.4.0/sqlite-jdbc-3.53.4.0.jar' -OutFile lib/sqlite-jdbc-3.53.4.0.jar
}
javac -encoding UTF-8 -d out src/Main.java
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
$javaArgs=@('--enable-native-access=ALL-UNNAMED','-Dfile.encoding=UTF-8','-cp','out;lib/*','Main')
if($Show){$javaArgs+='--show'}
Remove-Item screenshots/results.txt -ErrorAction SilentlyContinue; java @javaArgs | ForEach-Object { Write-Output $_; $_ | Out-File -FilePath screenshots/results.txt -Encoding utf8 -Append }
if ($LASTEXITCODE -ne 0) { throw 'Execution failed' }