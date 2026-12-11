#!/bin/bash
if command -v javac >/dev/null 2>&1; then
    mkdir -p out
    echo "Compiling..."
    javac -d out src/matrix/*.java || exit 1
fi

while true; do
    echo "==============================================="
    echo " Parallel Matrix Multiplication (Fork/Join)"
    echo "==============================================="
    echo " 1. Run Correctness Tests (Edge Cases)"
    echo " 2. Run Full CLI Benchmark (3 Experiments)"
    echo " 3. Open Benchmark GUI (Bonus)"
    echo " 4. Exit"
    echo "==============================================="
    read -p "Choose an option (1-4): " choice
    case $choice in
        1) java -cp out matrix.CorrectnessTester ;;
        2) java -cp out matrix.MatrixBenchmark ;;
        3) java -cp out matrix.BenchmarkGUI ;;
        4) exit 0 ;;
        *) echo "Invalid option." ;;
    esac
    echo ""
done