package matrix;

public interface MatrixMultiplier {
    Matrix multiply(Matrix a, Matrix b);

    // دالة مشتركة للتحقق من صلاحية الأبعاد قبل الضرب
    static void validateDimensions(Matrix a, Matrix b) {
        if (a == null || b == null) {
            throw new IllegalArgumentException("Input matrices cannot be null.");
        }
        if (a.getColCount() != b.getRowCount()) {
            throw new IllegalArgumentException(
                    String.format(
                            "Invalid dimensions for multiplication: (%dx%d) and (%dx%d). A.cols must equal B.rows.",
                            a.getRowCount(), a.getColCount(), b.getRowCount(), b.getColCount()
                    )
            );
        }
    }
}