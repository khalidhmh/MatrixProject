package matrix;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class ForkJoinBlockMatrixMultiplier implements MatrixMultiplier {
    private final int blockThreshold;
    private final int parallelism;

    public ForkJoinBlockMatrixMultiplier(int blockThreshold) {
        this(blockThreshold, Runtime.getRuntime().availableProcessors());
    }

    public ForkJoinBlockMatrixMultiplier(int blockThreshold, int parallelism) {
        if (blockThreshold <= 0) {
            throw new IllegalArgumentException("Block threshold must be positive.");
        }
        if (parallelism <= 0) {
            throw new IllegalArgumentException("Parallelism (threads) must be positive.");
        }
        this.blockThreshold = blockThreshold;
        this.parallelism = parallelism;
    }

    public int getBlockThreshold() {
        return blockThreshold;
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
            BlockMultiplyTask rootTask = new BlockMultiplyTask(
                    a.rawData(), b.rawData(), result.rawData(),
                    0, m, 0, p, blockThreshold
            );
            pool.invoke(rootTask);
        } finally {
            pool.shutdown();
        }

        return result;
    }

    private static class BlockMultiplyTask extends RecursiveTask<Void> {
        private final double[][] a;
        private final double[][] b;
        private final double[][] c;
        private final int rowStart, rowEnd;
        private final int colStart, colEnd;
        private final int threshold;

        BlockMultiplyTask(double[][] a, double[][] b, double[][] c,
                          int rowStart, int rowEnd, int colStart, int colEnd,
                          int threshold) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.rowStart = rowStart;
            this.rowEnd = rowEnd;
            this.colStart = colStart;
            this.colEnd = colEnd;
            this.threshold = threshold;
        }

        @Override
        protected Void compute() {
            int rowCount = rowEnd - rowStart;
            int colCount = colEnd - colStart;

            if (rowCount <= threshold && colCount <= threshold) {
                int n = a[0].length;
                for (int i = rowStart; i < rowEnd; i++) {
                    double[] aRow = a[i];
                    double[] cRow = c[i];
                    for (int k = 0; k < n; k++) {
                        double aVal = aRow[k];
                        double[] bRow = b[k];
                        for (int j = colStart; j < colEnd; j++) {
                            cRow[j] += aVal * bRow[j];
                        }
                    }
                }
                return null;
            }

            BlockMultiplyTask first;
            BlockMultiplyTask second;

            if (rowCount >= colCount) {
                int midRow = rowStart + (rowCount / 2);
                first = new BlockMultiplyTask(a, b, c, rowStart, midRow, colStart, colEnd, threshold);
                second = new BlockMultiplyTask(a, b, c, midRow, rowEnd, colStart, colEnd, threshold);
            } else {
                int midCol = colStart + (colCount / 2);
                first = new BlockMultiplyTask(a, b, c, rowStart, rowEnd, colStart, midCol, threshold);
                second = new BlockMultiplyTask(a, b, c, rowStart, rowEnd, midCol, colEnd, threshold);
            }

            first.fork();
            second.compute();
            first.join();

            return null;
        }
    }
}
