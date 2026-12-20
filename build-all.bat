@echo off
if not defined PYTHON set "PYTHON=python"
"%PYTHON%" "%~dp0scripts\build.py" %*
exit /b %errorlevel%
