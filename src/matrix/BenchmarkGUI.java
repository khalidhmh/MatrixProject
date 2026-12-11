package matrix;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class BenchmarkGUI extends JFrame {
    private final JComboBox<Integer> sizeBox;
    private final JSpinner threadsSpinner;
    private final JComboBox<Integer> thresholdBox;
    private final JSpinner runsSpinner;
    private final JButton runBtn;
    private final JButton runSuiteBtn;
    private final JButton clearBtn;
    private final JLabel statusLabel;
    private final DefaultTableModel tableModel;
    private final SpeedupChartPanel chartPanel;

    public BenchmarkGUI() {
        super("Parallel Matrix Multiplication Benchmark (Fork/Join)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        int maxCores = Runtime.getRuntime().availableProcessors();

        // 1) لوحة التحكم العلوية
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        controlPanel.setBorder(BorderFactory.createTitledBorder("Benchmark Configuration"));

        sizeBox = new JComboBox<>(new Integer[]{128, 256, 512, 768, 1024});
        sizeBox.setSelectedItem(512);

        threadsSpinner = new JSpinner(new SpinnerNumberModel(maxCores, 1, maxCores, 1));

        thresholdBox = new JComboBox<>(new Integer[]{8, 16, 32, 64, 128, 256});
        thresholdBox.setSelectedItem(64);

        runsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));

        runBtn = new JButton("Run Benchmark");
        runSuiteBtn = new JButton("Run Suite (256/512/1024)");
        clearBtn = new JButton("Clear");

        controlPanel.add(new JLabel("Matrix Size:"));
        controlPanel.add(sizeBox);
        controlPanel.add(new JLabel("Threads:"));
        controlPanel.add(threadsSpinner);
        controlPanel.add(new JLabel("Threshold:"));
        controlPanel.add(thresholdBox);
        controlPanel.add(new JLabel("Runs:"));
        controlPanel.add(runsSpinner);
        controlPanel.add(runBtn);
        controlPanel.add(runSuiteBtn);
        controlPanel.add(clearBtn);

        add(controlPanel, BorderLayout.NORTH);

        // 2) جدول النتائج
        String[] columns = {
                "Size", "Threads", "Threshold",
                "Seq (ms)", "Row (ms)", "Row Speedup",
                "Block (ms)", "Block Speedup", "Valid"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable resultsTable = new JTable(tableModel);
        resultsTable.setRowHeight(24);
        JScrollPane tableScroll = new JScrollPane(resultsTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Measured Results"));

        // 3) الرسم البياني للـ Speedup
        chartPanel = new SpeedupChartPanel();
        chartPanel.setBorder(BorderFactory.createTitledBorder("Speedup Comparison (Latest Run)"));
        chartPanel.setPreferredSize(new Dimension(900, 240));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, chartPanel);
        splitPane.setDividerLocation(260);
        splitPane.setResizeWeight(0.5);
        add(splitPane, BorderLayout.CENTER);

        // 4) شريط الحالة السفلي
        statusLabel = new JLabel("Ready. Available logical processors: " + maxCores);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 8, 10));
        add(statusLabel, BorderLayout.SOUTH);

        // الأحداث (Button Actions)
        runBtn.addActionListener(e -> {
            int size = (Integer) sizeBox.getSelectedItem();
            runBenchmarksInBackground(new int[]{size});
        });

        runSuiteBtn.addActionListener(e -> runBenchmarksInBackground(new int[]{256, 512, 1024}));

        clearBtn.addActionListener(e -> {
            tableModel.setRowCount(0);
            chartPanel.setResult(null);
            statusLabel.setText("Cleared.");
        });
    }

    private void runBenchmarksInBackground(int[] sizes) {
        int threads = (Integer) threadsSpinner.getValue();
        int threshold = (Integer) thresholdBox.getSelectedItem();
        int runs = (Integer) runsSpinner.getValue();

        setControlsEnabled(false);
        statusLabel.setText("Running benchmark... Please wait.");

        // تشغيل الحسابات في Background Thread عشان الشاشة متوقفش
        SwingWorker<Void, MatrixBenchmark.BenchmarkResult> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                for (int size : sizes) {
                    MatrixBenchmark.BenchmarkResult res =
                            MatrixBenchmark.runSingleBenchmark(size, threads, threshold, 1, runs);
                    publish(res);
                }
                return null;
            }

            @Override
            protected void process(List<MatrixBenchmark.BenchmarkResult> chunks) {
                for (MatrixBenchmark.BenchmarkResult r : chunks) {
                    tableModel.addRow(new Object[]{
                            r.size + "x" + r.size,
                            r.threads,
                            r.threshold,
                            String.format("%.2f", r.seqTimeMs),
                            String.format("%.2f", r.rowTimeMs),
                            String.format("%.2fx", r.rowSpeedup),
                            String.format("%.2f", r.blockTimeMs),
                            String.format("%.2fx", r.blockSpeedup),
                            (r.rowValid && r.blockValid) ? "PASS" : "FAIL"
                    });
                    chartPanel.setResult(r);
                    statusLabel.setText("Completed " + r.size + "x" + r.size + " benchmark.");
                }
            }

            @Override
            protected void done() {
                setControlsEnabled(true);
                statusLabel.setText("Done! All selected benchmarks finished.");
            }
        };

        worker.execute();
    }

    private void setControlsEnabled(boolean enabled) {
        sizeBox.setEnabled(enabled);
        threadsSpinner.setEnabled(enabled);
        thresholdBox.setEnabled(enabled);
        runsSpinner.setEnabled(enabled);
        runBtn.setEnabled(enabled);
        runSuiteBtn.setEnabled(enabled);
        clearBtn.setEnabled(enabled);
    }

    // Panel بسيط لرسم Bar Chart بدون أي مكتبات خارجية
    private static class SpeedupChartPanel extends JPanel {
        private MatrixBenchmark.BenchmarkResult result;

        public void setResult(MatrixBenchmark.BenchmarkResult result) {
            this.result = result;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (result == null) {
                g2.setColor(Color.GRAY);
                g2.drawString("Run a benchmark to visualize Speedup comparison.", 30, getHeight() / 2);
                return;
            }

            int width = getWidth();
            int height = getHeight();
            int bottomMargin = 45;
            int topMargin = 40;
            int chartHeight = height - bottomMargin - topMargin;

            String[] labels = {
                    String.format("Sequential (%.1f ms)", result.seqTimeMs),
                    String.format("Fork/Join Row (%.1f ms)", result.rowTimeMs),
                    String.format("Fork/Join Block (%.1f ms)", result.blockTimeMs)
            };
            double[] speedups = {1.0, result.rowSpeedup, result.blockSpeedup};
            Color[] colors = {
                    new Color(120, 144, 156),
                    new Color(33, 150, 243),
                    new Color(76, 175, 80)
            };

            double maxSpeedup = Math.max(2.0, Math.max(speedups[1], speedups[2])) * 1.15;

            int barWidth = 110;
            int spacing = (width - (barWidth * 3)) / 4;

            // عنوان الرسم
            g2.setColor(Color.DARK_GRAY);
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            String title = String.format("Matrix %dx%d | Threads: %d | Threshold: %d",
                    result.size, result.size, result.threads, result.threshold);
            g2.drawString(title, 25, 25);

            // خط الأساس
            int baseY = height - bottomMargin;
            g2.setColor(Color.LIGHT_GRAY);
            g2.drawLine(25, baseY, width - 25, baseY);

            // رسم الأعمدة
            for (int i = 0; i < 3; i++) {
                int barHeight = (int) ((speedups[i] / maxSpeedup) * chartHeight);
                int x = spacing + i * (barWidth + spacing);
                int y = baseY - barHeight;

                g2.setColor(colors[i]);
                g2.fillRect(x, y, barWidth, barHeight);
                g2.setColor(Color.DARK_GRAY);
                g2.drawRect(x, y, barWidth, barHeight);

                // قيمة الـ Speedup فوق العمود
                String valText = String.format("%.2fx", speedups[i]);
                int valWidth = g2.getFontMetrics().stringWidth(valText);
                g2.drawString(valText, x + (barWidth - valWidth) / 2, y - 6);

                // التسمية تحت العمود
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                int labelWidth = g2.getFontMetrics().stringWidth(labels[i]);
                g2.drawString(labels[i], x + (barWidth - labelWidth) / 2, baseY + 20);
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BenchmarkGUI().setVisible(true));
    }
}