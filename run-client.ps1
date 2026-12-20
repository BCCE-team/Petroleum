$ErrorActionPreference = 'Stop'
$script = Join-Path $PSScriptRoot 'scripts/run_client.py'
if ($env:PYTHON) { & $env:PYTHON $script @args; exit $LASTEXITCODE }
if ($python = Get-Command python.exe -ErrorAction SilentlyContinue) { & $python.Source $script @args; exit $LASTEXITCODE }
if ($py = Get-Command py.exe -ErrorAction SilentlyContinue) { & $py.Source -3 $script @args; exit $LASTEXITCODE }
throw 'Python 3.11+ is required for the BuildCraft Petroleum launcher.'
