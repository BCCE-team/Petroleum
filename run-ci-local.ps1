$ErrorActionPreference = 'Stop'
$flags = @{
    '-ValidateOnly' = '--validate-only'; '-DryRun' = '--dry-run'; '-ListSteps' = '--list-steps';
    '-From' = '--from'; '-RunId' = '--run-id'; '-Target' = '--target'; '-Offline' = '--offline'
}
$runnerArgs = @($args | ForEach-Object { if ($flags.ContainsKey($_)) { $flags[$_] } else { $_ } })
$script = Join-Path $PSScriptRoot 'scripts/run-ci-local.py'
if ($env:PYTHON) { & $env:PYTHON $script @runnerArgs; exit $LASTEXITCODE }
if ($python = Get-Command python.exe -ErrorAction SilentlyContinue) { & $python.Source $script @runnerArgs; exit $LASTEXITCODE }
if ($py = Get-Command py.exe -ErrorAction SilentlyContinue) { & $py.Source -3 $script @runnerArgs; exit $LASTEXITCODE }
throw 'Python 3.11+ is required for the BuildCraft Petroleum local CI runner.'
