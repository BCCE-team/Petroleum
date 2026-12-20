$Repo = Split-Path -Parent $MyInvocation.MyCommand.Path
$Python = if ($env:PYTHON) { $env:PYTHON } else { 'python' }
& $Python (Join-Path $Repo 'scripts/build.py') @args
exit $LASTEXITCODE
