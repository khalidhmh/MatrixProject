package matrix;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class ForkJoinMatrixMultiplier implements MatrixMultiplier {
    private final int threshold;
    private final int parallelism;

    public ForkJoinMatrixMultiplier(int threshold) {
        this(threshold, Runtime.getRuntime().availableProcessors());
    }

    public ForkJoinMatrixMultiplier(int threshold, int parallelism) {
        if (threshold <= 0) {
            throw new IllegalArgumentException("Threshold must be positive.");
        }
        if (parallelism <= 0) {
            throw new IllegalArgumentException("Parallelism (threads) must be positive.");
        }
        this.threshold = threshold;
        this.parallelism = parallelism;
    }

    public int getThreshold() {
        return threshold;
    }

    public int getParallelism() {
        return parallelism;
    }

    @Override
    public Matrix multiply(Matrix a, Matrix b) {
        MatrixMultiplier.validateDimensions(a, b);

        int m = a.getRowCount();
        int p = b.getColCount();
        Matrix result = new Matrix(m, p);

        ForkJoinPool pool = new ForkJoinPool(parallelism);
        try {
            MultiplyTask rootTask = new MultiplyTask(
                    a.rawData(), b.rawData(), result.rawData(), 0, m, threshold
            );
            pool.invoke(rootTask);
        } finally {
            pool.shutdown();
        }

        return result;
    }

    private static class MultiplyTask extends RecursiveTask<Void> {
        private final double[][] a;
        private final double[][] b;
        private final double[][] c;
        private final int startRow;
        private final int endRow;
        private final int threshold;

        MultiplyTask(double[][] a, double[][] b, double[][] c,
                     int startRow, int endRow, int threshold) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.startRow = startRow;
            this.endRow = endRow;
            this.threshold = threshold;
        }

        @Override
        protected Void compute() {
            int rowCount = endRow - startRow;

            if (rowCount <= threshold) {
                int n = a[0].length;
                int p = b[0].length;

                for (int i = startRow; i < endRow; i++) {
                    for (int j = 0; j < p; j++) {
                        double sum = 0.0;
                        for (int k = 0; k < n; k++) {
                            sum += a[i][k] * b[k][j];
                        }
                        c[i][j] = sum;
                    }
                }
                return null;
            }

            int midRow = startRow + (rowCount / 2);
            MultiplyTask topTask = new MultiplyTask(a, b, c, startRow, midRow, threshold);
            MultiplyTask bottomTask = new MultiplyTask(a, b, c, midRow, endRow, threshold);

            topTask.fork();    
            bottomTask.compute();
            topTask.join();

            return null;
        }
    }
}