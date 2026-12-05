package matrix;

import java.util.Random;

public class Matrix {
    private final int rows;
    private final int cols;
    private final double[][] data;

    // إنشاء مصفوفة فارغة (أصفار) بأبعاد محددة
    public Matrix(int rows, int cols) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Matrix dimensions must be positive.");
        }
        this.rows = rows;
        this.cols = cols;
        this.data = new double[rows][cols];
    }

    // إنشاء مصفوفة من 2D array مع التحقق إنها مش فاضية ولا غير منتظمة (jagged)
    public Matrix(double[][] data) {
        if (data == null || data.length == 0 || data[0] == null || data[0].length == 0) {
            throw new IllegalArgumentException("Matrix data cannot be null or empty.");
        }
        this.rows = data.length;
        this.cols = data[0].length;
        this.data = new double[rows][cols];

        for (int i = 0; i < rows; i++) {
            if (data[i] == null || data[i].length != cols) {
                throw new IllegalArgumentException("All matrix rows must have the same length.");
            }
            System.arraycopy(data[i], 0, this.data[i], 0, cols);
        }
    }

    public int getRowCount() {
        return rows;
    }

    public int getColCount() {
        return cols;
    }

    public double get(int row, int col) {
        return data[row][col];
    }

    public void set(int row, int col, double value) {
        data[row][col] = value;
    }

    // وصول مباشر للمصفوفة داخل نفس الـ package بس عشان السرعة في اللوبات الكبيرة
    double[][] rawData() {
        return data;
    }

    // --- دوال جاهزة لتوليد مصفوفات للاختبار والـ Benchmark ---

    public static Matrix random(int rows, int cols, long seed) {
        Matrix m = new Matrix(rows, cols);
        Random rand = new Random(seed);
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                m.data[i][j] = rand.nextDouble() * 10.0; // أرقام عشوائية من 0 إلى 10
            }
        }
        return m;
    }

    public static Matrix zero(int rows, int cols) {
        return new Matrix(rows, cols);
    }

    public static Matrix identity(int size) {
        Matrix m = new Matrix(size, size);
        for (int i = 0; i < size; i++) {
            m.data[i][i] = 1.0;
        }
        return m;
    }

    // مقارنة مصفوفتين بهامش خطأ صغير لتجنب فروق التقريب في الـ double
    public boolean equalsWithTolerance(Matrix other, double tolerance) {
        if (other == null || this.rows != other.rows || this.cols != other.cols) {
            return false;
        }
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                if (Math.abs(this.data[i][j] - other.data[i][j]) > tolerance) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows; i++) {
            sb.append("[ ");
            for (int j = 0; j < cols; j++) {
                sb.append(String.format("%6.2f ", data[i][j]));
            }
            sb.append("]\n");
        }
        return sb.toString();
    }
}