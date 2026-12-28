$ErrorActionPreference = 'Stop'
$code = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../src/main/java/cn/mukai/underneathtime/gear'))
$outDir = Join-Path $PSScriptRoot 'build/circuit-test'
New-Item -Path $outDir -ItemType Directory -Force | Out-Null
$source = @('Mount.java','Rune.java','Circuit.java') | ForEach-Object {Join-Path $code $_}
& javac.exe --release 17 -encoding UTF-8 -d $outDir @source (Join-Path $PSScriptRoot 'CircuitTest.java')
if ($LASTEXITCODE -ne 0) { throw "Could not compile circuit checks." }
& java.exe -cp $outDir cn.mukai.underneathtime.gear.CircuitTest
if ($LASTEXITCODE -ne 0) { throw "Circuit validation failed." }
