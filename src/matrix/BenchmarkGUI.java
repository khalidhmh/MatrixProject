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


        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll);
        splitPane.setDividerLocation(260);
        splitPane.setResizeWeight(0.5);
        add(splitPane, BorderLayout.CENTER);

        statusLabel = new JLabel("Ready. Available logical processors: " + maxCores);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 8, 10));
        add(statusLabel, BorderLayout.SOUTH);

        runBtn.addActionListener(e -> {
            int size = (Integer) sizeBox.getSelectedItem();
            runBenchmarksInBackground(new int[]{size});
        });

        runSuiteBtn.addActionListener(e -> runBenchmarksInBackground(new int[]{256, 512, 1024}));

        clearBtn.addActionListener(e -> {
            tableModel.setRowCount(0);
            statusLabel.setText("Cleared.");
        });
    }

    private void runBenchmarksInBackground(int[] sizes) {
        int threads = (Integer) threadsSpinner.getValue();
        int threshold = (Integer) thresholdBox.getSelectedItem();
        int runs = (Integer) runsSpinner.getValue();

        setControlsEnabled(false);
        statusLabel.setText("Running benchmark... Please wait.");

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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BenchmarkGUI().setVisible(true));
    }
}