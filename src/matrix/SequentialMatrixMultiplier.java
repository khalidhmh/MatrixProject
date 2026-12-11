package matrix;

public class SequentialMatrixMultiplier implements MatrixMultiplier {

    @Override
    public Matrix multiply(Matrix a, Matrix b) {
        MatrixMultiplier.validateDimensions(a, b);

        int m = a.getRowCount();
        int n = a.getColCount();
        int p = b.getColCount();

        Matrix result = new Matrix(m, p);
        double[][] aData = a.rawData();
        double[][] bData = b.rawData();
        double[][] cData = result.rawData();

        for (int i = 0; i < m; i++) {
            for (int j = 0; j < p; j++) {
                double sum = 0.0;
                for (int k = 0; k < n; k++) {
                    sum += aData[i][k] * bData[k][j];
                }
                cData[i][j] = sum;
            }
        }

        return result;
    }
}