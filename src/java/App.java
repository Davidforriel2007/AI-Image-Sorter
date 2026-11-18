import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Entry point for the desktop app and its headless command line mode. */
public final class App {
    private static final Path SCRIPT = Path.of("src", "python", "classify.py");
    private final JFrame frame = new JFrame("AI Image Sorter");
    private final JLabel selected = new JLabel("No folder selected");
    private final JTextArea results = new JTextArea(8, 55);
    private final JButton sortButton = new JButton("Sort Images");
    private Path input;

    public static void main(String[] args) {
        if (args.length > 0) {
            if (args.length < 2 || args.length > 3) {
                System.err.println("Usage: java App <input-folder> <output-folder> [python-command]");
                System.exit(2);
            }
            try {
                System.out.println(ImageSorter.sort(Path.of(args[0]), Path.of(args[1]),
                        args.length == 3 ? args[2] : "python", SCRIPT));
            } catch (IOException | InterruptedException exception) {
                System.err.println(exception.getMessage());
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                System.exit(1);
            }
            return;
        }
        SwingUtilities.invokeLater(() -> new App().show());
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton chooseButton = new JButton("Choose Folder");
        chooseButton.addActionListener(event -> chooseFolder());
        controls.add(chooseButton);
        controls.add(selected);
        sortButton.setEnabled(false);
        sortButton.addActionListener(event -> sort());
        controls.add(sortButton);
        results.setEditable(false);
        results.setLineWrap(true);
        results.setWrapStyleWord(true);
        frame.add(controls, BorderLayout.NORTH);
        frame.add(new JScrollPane(results), BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            input = chooser.getSelectedFile().toPath();
            selected.setText(input.toString());
            sortButton.setEnabled(true);
        }
    }

    private void sort() {
        Path output = input.resolveSibling(input.getFileName() + "-sorted");
        sortButton.setEnabled(false);
        results.setText("Sorting images... The first run may download the AI model.\n");
        new SwingWorker<ImageSorter.Result, Void>() {
            @Override
            protected ImageSorter.Result doInBackground() throws Exception {
                return ImageSorter.sort(input, output, "python", SCRIPT);
            }

            @Override
            protected void done() {
                sortButton.setEnabled(true);
                try {
                    results.append(get().toString() + "\n");
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    results.append("Sorting failed: " + cause.getMessage() + "\n");
                    JOptionPane.showMessageDialog(frame, cause.getMessage(),
                            "Sorting failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
