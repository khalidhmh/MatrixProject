package matrix;

import java.util.ArrayList;
import java.util.List;

public class MatrixBenchmark {
    private static final double TOLERANCE = 1e-6;

    // كلاس بسيط لتخزين نتيجة كل تجربة (هنستخدمه في الجدول وفي الـ GUI كمان)
    public static class BenchmarkResult {
        public final int size;
        public final int threads;
        public final int threshold;
        public final double seqTimeMs;
        public final double rowTimeMs;
        public final double blockTimeMs;
        public final double rowSpeedup;
        public final double blockSpeedup;
        public final boolean rowValid;
        public final boolean blockValid;

        public BenchmarkResult(int size, int threads, int threshold,
                               double seqTimeMs, double rowTimeMs, double blockTimeMs,
                               boolean rowValid, boolean blockValid) {
            this.size = size;
            this.threads = threads;
            this.threshold = threshold;
            this.seqTimeMs = seqTimeMs;
            this.rowTimeMs = rowTimeMs;
            this.blockTimeMs = blockTimeMs;
            this.rowSpeedup = seqTimeMs / rowTimeMs;
            this.blockSpeedup = seqTimeMs / blockTimeMs;
            this.rowValid = rowValid;
            this.blockValid = blockValid;
        }
    }

    // دالة قابلة لإعادة الاستخدام لتشغيل قياس واحد بدقة (Warm-up + متوسط عدة مرات)
    public static BenchmarkResult runSingleBenchmark(int size, int threads, int threshold,
                                                     int warmupRuns, int measuredRuns) {
        Matrix a = Matrix.random(size, size, 42L);
        Matrix b = Matrix.random(size, size, 99L);

        MatrixMultiplier seq = new SequentialMatrixMultiplier();
        MatrixMultiplier rowPar = new ForkJoinMatrixMultiplier(threshold, threads);
        MatrixMultiplier blockPar = new ForkJoinBlockMatrixMultiplier(threshold, threads);

        // 1) JVM Warm-up (مش بنحسب وقته عشان الـ JIT Compiler يسخن الكود)
        for (int i = 0; i < warmupRuns; i++) {
            seq.multiply(a, b);
            rowPar.multiply(a, b);
            blockPar.multiply(a, b);
        }

        // 2) قياس متوسط زمن الـ Sequential
        Matrix seqResult = null;
        long seqTotalNs = 0;
        for (int i = 0; i < measuredRuns; i++) {
            long start = System.nanoTime();
            seqResult = seq.multiply(a, b);
            seqTotalNs += (System.nanoTime() - start);
        }
        double seqAvgMs = (seqTotalNs / (double) measuredRuns) / 1000000.0;

        // 3) قياس متوسط زمن الـ ForkJoin (Row-based)
        Matrix rowResult = null;
        long rowTotalNs = 0;
        for (int i = 0; i < measuredRuns; i++) {
            long start = System.nanoTime();
            rowResult = rowPar.multiply(a, b);
            rowTotalNs += (System.nanoTime() - start);
        }
        double rowAvgMs = (rowTotalNs / (double) measuredRuns) / 1_000_000.0;

        // 4) قياس متوسط زمن الـ ForkJoin (Block-based)
        Matrix blockResult = null;
        long blockTotalNs = 0;
        for (int i = 0; i < measuredRuns; i++) {
            long start = System.nanoTime();
            blockResult = blockPar.multiply(a, b);
            blockTotalNs += (System.nanoTime() - start);
        }
        double blockAvgMs = (blockTotalNs / (double) measuredRuns) / 1_000_000.0;

        // 5) التأكد من تطابق النتائج مع الـ Sequential
        boolean rowValid = seqResult.equalsWithTolerance(rowResult, TOLERANCE);
        boolean blockValid = seqResult.equalsWithTolerance(blockResult, TOLERANCE);

        return new BenchmarkResult(
                size, threads, threshold,
                seqAvgMs, rowAvgMs, blockAvgMs,
                rowValid, blockValid
        );
    }

    public static void main(String[] args) {
        int maxCores = Runtime.getRuntime().availableProcessors();
        System.out.println("===================================================================================");
        System.out.println(" Parallel Matrix Multiplication Benchmark (Fork/Join)");
        System.out.println(" Available Logical Processors: " + maxCores);
        System.out.println("===================================================================================\n");

        // تسخين أولي سريع للـ JVM قبل بدء التجارب
        System.out.println("Warming up JVM...");
        runSingleBenchmark(200, maxCores, 32, 2, 1);
        System.out.println("Warm-up complete.\n");

        // --- التجربة 1: مقارنة الأحجام المختلفة ---
        System.out.println(">>> Experiment 1: Matrix Size Scaling (Threads = " + maxCores + ", Threshold = 64, Runs = 3)");
        printHeader();
        int[] sizes = {256, 512, 1024};
        for (int size : sizes) {
            BenchmarkResult res = runSingleBenchmark(size, maxCores, 64, 1, 3);
            printRow(res);
        }
        System.out.println();

        // --- التجربة 2: تأثير عدد الـ Threads ---
        System.out.println(">>> Experiment 2: Thread Count Scaling (Size = 512x512, Threshold = 32, Runs = 3)");
        printHeader();
        for (int t : buildThreadCounts(maxCores)) {
            BenchmarkResult res = runSingleBenchmark(512, t, 32, 1, 3);
            printRow(res);
        }
        System.out.println();

        // --- التجربة 3 (بونص): تأثير تغيير الـ Threshold ---
        System.out.println(">>> Experiment 3: Threshold Tuning (Size = 512x512, Threads = " + maxCores + ", Runs = 3)");
        printHeader();
        int[] thresholds = {1, 8, 16, 32, 64, 128, 256, 512};
        for (int th : thresholds) {
            BenchmarkResult res = runSingleBenchmark(512, maxCores, th, 1, 3);
            printRow(res);
        }
        System.out.println("===================================================================================");
    }

    private static List<Integer> buildThreadCounts(int maxCores) {
        List<Integer> list = new ArrayList<>();
        int[] candidates = {1, 2, 4, 8, 12, 16};
        for (int c : candidates) {
            if (c < maxCores) {
                list.add(c);
            }
        }
        if (!list.contains(maxCores)) {
            list.add(maxCores);
        }
        return list;
    }

    private static void printHeader() {
        System.out.println("-----------------------------------------------------------------------------------");
        System.out.printf("%-8s | %-7s | %-9s | %-9s | %-9s | %-8s | %-9s | %-8s | %-5s%n",
                "Size", "Threads", "Threshold", "Seq (ms)", "Row (ms)", "Row Spd", "Blk (ms)", "Blk Spd", "Valid");
        System.out.println("-----------------------------------------------------------------------------------");
    }

    private static void printRow(BenchmarkResult r) {
        String valid = (r.rowValid && r.blockValid) ? "PASS" : "FAIL";
        System.out.printf("%-8s | %-7d | %-9d | %9.2f | %9.2f | %7.2fx | %9.2f | %7.2fx | %-5s%n",
                r.size + "x" + r.size,
                r.threads,
                r.threshold,
                r.seqTimeMs,
                r.rowTimeMs,
                r.rowSpeedup,
                r.blockTimeMs,
                r.blockSpeedup,
                valid);
    }
}