@echo off
title Parallel Matrix Multiplication (Fork/Join)

where javac >nul 2>nul
if %errorlevel%==0 (
    if not exist out mkdir out
    echo Compiling...
    javac -d out src\matrix\*.java
)

:menu
cls
echo ===============================================
echo  Parallel Matrix Multiplication (Fork/Join)
echo ===============================================
echo  1. Run Correctness Tests (Edge Cases)
echo  2. Run Full CLI Benchmark (3 Experiments)
echo  3. Open Benchmark GUI (Bonus)
echo  4. Exit
echo ===============================================
set /p choice=Choose an option (1-4):

if "%choice%"=="1" (
    java -cp out matrix.CorrectnessTester
    pause
    goto menu
)
if "%choice%"=="2" (
    java -cp out matrix.MatrixBenchmark
    pause
    goto menu
)
if "%choice%"=="3" (
    java -cp out matrix.BenchmarkGUI
    goto menu
)
if "%choice%"=="4" exit /b 0
goto menu