import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;

public class SubsetSumScheduler extends JFrame {
    private JTextField txtQueue, txtCapacity;
    private JTable tblMatrix;
    private JTextArea txtOutput;
    private DefaultTableModel tableModel;

    public SubsetSumScheduler() {
        setTitle("Linux Server Payload Request Matcher (Subset-Sum)");
        setSize(850, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel pnlInput = new JPanel(new GridLayout(2, 3, 5, 5));
        pnlInput.setBorder(BorderFactory.createTitledBorder("System Input Parameters"));
        pnlInput.add(new JLabel(" Ready Queue Slices A (e.g. 3,5,7,1,4,2):"));
        txtQueue = new JTextField("3,5,7,1,4,2");
        pnlInput.add(txtQueue);

        JButton btnCompute = new JButton("Run Scheduler Optimization");
        pnlInput.add(btnCompute);

        pnlInput.add(new JLabel(" Core Target Capacity Ceiling (S):"));
        txtCapacity = new JTextField("10");
        pnlInput.add(txtCapacity);

        add(pnlInput, BorderLayout.NORTH);

        tableModel = new DefaultTableModel();
        tblMatrix = new JTable(tableModel);
        tblMatrix.setFillsViewportHeight(true);
        JScrollPane scrollTable = new JScrollPane(tblMatrix);
        scrollTable.setBorder(BorderFactory.createTitledBorder("Dynamic Programming State Matrix M[i][j]"));

        txtOutput = new JTextArea(5, 50);
        txtOutput.setEditable(false);
        txtOutput.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollOutput = new JScrollPane(txtOutput);
        scrollOutput.setBorder(BorderFactory.createTitledBorder("Optimization Solution & Binary Metrics"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollTable, scrollOutput);
        splitPane.setResizeWeight(0.7);
        splitPane.setOneTouchExpandable(true);
        add(splitPane, BorderLayout.CENTER);
        btnCompute.addActionListener(e -> runOptimization());
    }

    private void runOptimization() {
        try {
            String[] tokens = txtQueue.getText().split(",");
            int n = tokens.length;
            int[] q = new int[n];
            for (int i = 0; i < n; i++) {
                q[i] = Integer.parseInt(tokens[i].trim());
            }
            int S = Integer.parseInt(txtCapacity.getText().trim());

            boolean[][] M = new boolean[n + 1][S + 1];
            for (int i = 0; i <= n; i++) M[i][0] = true;

            long startMatrix = System.nanoTime();
            for (int i = 1; i <= n; i++) {
                for (int j = 1; j <= S; j++) {
                    if (q[i - 1] > j) {
                        M[i][j] = M[i - 1][j];
                    } else {
                        M[i][j] = M[i - 1][j] || M[i - 1][j - q[i - 1]];
                    }
                }
            }
            long endMatrix = System.nanoTime();
            double matrixLatencyUs = (endMatrix - startMatrix) / 1000.0;

            int S_star = 0;
            for (int j = S; j >= 0; j--) {
                if (M[n][j]) {
                    S_star = j;
                    break;
                }
            }

            long startBacktrack = System.nanoTime();
            int[] x = new int[n];
            int c = S_star;
            for (int i = n; i >= 1; i--) {
                if (M[i][c] == M[i - 1][c]) {
                    x[i - 1] = 0;
                } else {
                    x[i - 1] = 1;
                    c = c - q[i - 1];
                }
            }
            long endBacktrack = System.nanoTime();
            double backtrackLatencyUs = (endBacktrack - startBacktrack) / 1000.0;
            updateVisualMatrix(M, n, S, q);

            StringBuilder sb = new StringBuilder();
            sb.append(String.format("DP Matrix Pop. Latency : %.3f μs\n", matrixLatencyUs));
            sb.append(String.format("Backtracking Latency  : %.3f μs\n", backtrackLatencyUs));
            sb.append(String.format("Core Pipeline Saturation Accuracy: %.1f%%\n", (S_star / (double) S) * 100));
            sb.append(String.format("Target Budget S: %d | Achieved Target S*: %d\n", S, S_star));
            sb.append("Binary Selection Matrix (x_i Variable Assignment):\n");
            for (int i = 0; i < n; i++) {
                sb.append(String.format("  Task Thread %d [Weight q_%d = %d] -> Selection Value x_%d = %d\n",
                        i + 1, i + 1, q[i], i + 1, x[i]));
            }
            txtOutput.setText(sb.toString());

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error processing inputs. Please verify parameters.",
                    "Execution Fault", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateVisualMatrix(boolean[][] M, int n, int S, int[] q) {
        String[] columnHeaders = new String[S + 2];
        columnHeaders[0] = "Thread Matrix Layer";
        for (int j = 0; j <= S; j++) {
            columnHeaders[j + 1] = "Cap " + j;
        }

        Object[][] data = new Object[n + 1][S + 2];
        data[0][0] = "Base Bounds Initialization";
        for (int j = 0; j <= S; j++) {
            data[0][j + 1] = M[0][j] ? "T" : "F";
        }

        for (int i = 1; i <= n; i++) {
            data[i][0] = String.format("Thread %d (q_%d=%d)", i, i, q[i - 1]);
            for (int j = 0; j <= S; j++) {
                data[i][j + 1] = M[i][j] ? "T" : "F";
            }
        }
        tableModel.setDataVector(data, columnHeaders);
        tblMatrix.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object val, boolean isSel, boolean hasFocus, int row, int col) {
                Component comp = super.getTableCellRendererComponent(table, val, isSel, hasFocus, row, col);
                if (col == 0) {
                    comp.setBackground(Color.LIGHT_GRAY);
                    comp.setForeground(Color.BLACK);
                } else if ("T".equals(val)) {
                    comp.setBackground(new Color(200, 250, 200));
                    comp.setForeground(new Color(0, 100, 0));
                } else {
                    comp.setBackground(new Color(255, 220, 220));
                    comp.setForeground(Color.RED);
                }
                return comp;
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SubsetSumScheduler().setVisible(true));
    }
}
