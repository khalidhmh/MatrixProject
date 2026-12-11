package matrix;

public class CorrectnessTester {
    private static final double TOLERANCE = 1e-9;

    public static void main(String[] args) {
        MatrixMultiplier seq = new SequentialMatrixMultiplier();
        MatrixMultiplier rowParallel = new ForkJoinMatrixMultiplier(32);
        MatrixMultiplier blockParallel = new ForkJoinBlockMatrixMultiplier(32);

        System.out.println("=== Running Correctness & Edge Case Tests ===");

        // 1) مصفوفات صغيرة معروفة الناتج
        Matrix aSmall = new Matrix(new double[][]{{1, 2}, {3, 4}});
        Matrix bSmall = new Matrix(new double[][]{{5, 6}, {7, 8}});
        Matrix expSmall = new Matrix(new double[][]{{19, 22}, {43, 50}});
        verifyExpected("Known 2x2", expSmall, seq.multiply(aSmall, bSmall),
                rowParallel.multiply(aSmall, bSmall), blockParallel.multiply(aSmall, bSmall));

        // 2) حالات خاصة (Edge Cases) من الـ Rubric
        compareAll("Edge Case: 1xN * Nx1 (1x150 * 150x1)",
                Matrix.random(1, 150, 10), Matrix.random(150, 1, 20),
                seq, rowParallel, blockParallel);

        compareAll("Edge Case: Nx1 * 1xN (100x1 * 1x100)",
                Matrix.random(100, 1, 30), Matrix.random(1, 100, 40),
                seq, rowParallel, blockParallel);

        Matrix rand100 = Matrix.random(100, 100, 50);
        Matrix id100 = Matrix.identity(100);
        verifyExpected("Edge Case: Identity Matrix (A * I == A)", rand100,
                seq.multiply(rand100, id100),
                rowParallel.multiply(rand100, id100),
                blockParallel.multiply(rand100, id100));

        Matrix zero100 = Matrix.zero(100, 100);
        verifyExpected("Edge Case: Zero Matrix (A * 0 == 0)", zero100,
                seq.multiply(rand100, zero100),
                rowParallel.multiply(rand100, zero100),
                blockParallel.multiply(rand100, zero100));

        // 3) مصفوفات غير مربعة ومربعة عشوائية متعددة
        compareAll("Non-square (130x95 * 95x170)",
                Matrix.random(130, 95, 101), Matrix.random(95, 170, 202),
                seq, rowParallel, blockParallel);

        compareAll("Random Square (200x200) - Test 1",
                Matrix.random(200, 200, 303), Matrix.random(200, 200, 404),
                seq, rowParallel, blockParallel);

        compareAll("Random Square (257x257 odd size) - Test 2",
                Matrix.random(257, 257, 505), Matrix.random(257, 257, 606),
                seq, rowParallel, blockParallel);

        // 4) التحقق من رفض الأبعاد غير الصالحة في التلات طرق
        testInvalidDimensions("Sequential", seq);
        testInvalidDimensions("ForkJoin Row", rowParallel);
        testInvalidDimensions("ForkJoin Block", blockParallel);

        System.out.println("=== All Tests Completed ===");
    }

    private static void compareAll(String label, Matrix a, Matrix b,
                                   MatrixMultiplier seq,
                                   MatrixMultiplier rowPar,
                                   MatrixMultiplier blockPar) {
        Matrix cSeq = seq.multiply(a, b);
        Matrix cRow = rowPar.multiply(a, b);
        Matrix cBlock = blockPar.multiply(a, b);

        boolean rowOk = cSeq.equalsWithTolerance(cRow, TOLERANCE);
        boolean blockOk = cSeq.equalsWithTolerance(cBlock, TOLERANCE);

        System.out.printf("%-45s | Row: %s | Block: %s%n",
                label, rowOk ? "PASS" : "FAIL", blockOk ? "PASS" : "FAIL");
    }

    private static void verifyExpected(String label, Matrix expected,
                                       Matrix cSeq, Matrix cRow, Matrix cBlock) {
        boolean seqOk = expected.equalsWithTolerance(cSeq, TOLERANCE);
        boolean rowOk = expected.equalsWithTolerance(cRow, TOLERANCE);
        boolean blockOk = expected.equalsWithTolerance(cBlock, TOLERANCE);

        System.out.printf("%-45s | Seq: %s | Row: %s | Block: %s%n",
                label, seqOk ? "PASS" : "FAIL", rowOk ? "PASS" : "FAIL", blockOk ? "PASS" : "FAIL");
    }

    private static void testInvalidDimensions(String name, MatrixMultiplier multiplier) {
        try {
            multiplier.multiply(Matrix.zero(4, 5), Matrix.zero(3, 4));
            System.out.println("Invalid Dimensions (" + name + "): FAIL (no exception thrown)");
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid Dimensions (" + name + "): PASS");
        }
    }
}