package dev.kavodll;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class KavoEditor {
    private static final Color BG = new Color(17, 15, 27);
    private static final Color PANEL = new Color(29, 24, 43);
    private static final Color PURPLE = new Color(125, 45, 205);
    private final JFrame frame = new JFrame("KavoDLL | Java Editor");
    private final JTextArea editor = new JTextArea("""
            public class Script {
                public static void main(String[] args) {
                    System.out.println("Hello from KavoDLL!");
                }
            }
            """);
    private final JTextArea console = new JTextArea(9, 60);
    private final JButton execute = button("Execute");
    private final JButton stop = button("Stop");
    private final AtomicReference<Process> active = new AtomicReference<>();
    private boolean running;
    private volatile boolean cancelled;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new KavoEditor().show());
    }

    private static JButton button(String name) {
        JButton b = new JButton(name);
        b.setBackground(PURPLE);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        return b;
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { cancel(); }
        });
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(BG);
        JLabel header = new JLabel("KavoDLL  /  Java 21  /  Local workspace");
        header.setForeground(new Color(203, 160, 255));
        header.setFont(header.getFont().deriveFont(Font.BOLD, 21f));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.setBackground(BG);
        JButton open = button("Open"), save = button("Save"), clear = button("Clear");
        for (JButton b : new JButton[]{execute, stop, open, save, clear}) toolbar.add(b);
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG);
        top.add(header, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        for (JTextArea a : new JTextArea[]{editor, console}) {
            a.setBackground(PANEL);
            a.setForeground(Color.WHITE);
            a.setCaretColor(Color.WHITE);
            a.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
            a.setBorder(new EmptyBorder(8, 8, 8, 8));
        }
        console.setEditable(false);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(editor), new JScrollPane(console));
        split.setResizeWeight(0.75);
        root.add(split, BorderLayout.CENTER);
        JLabel footer = new JLabel("Local execution only. Run only trusted Java source.");
        footer.setForeground(Color.LIGHT_GRAY);
        root.add(footer, BorderLayout.SOUTH);
        execute.addActionListener(e -> runScript());
        stop.addActionListener(e -> cancel());
        stop.setEnabled(false);
        open.addActionListener(e -> chooseFile(false));
        save.addActionListener(e -> chooseFile(true));
        clear.addActionListener(e -> editor.setText(""));
        frame.setContentPane(root);
        frame.setSize(900, 650);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        split.setDividerLocation(0.72);
    }

    private void chooseFile(boolean save) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Java source", "java"));
        int choice = save ? chooser.showSaveDialog(frame) : chooser.showOpenDialog(frame);
        if (choice != JFileChooser.APPROVE_OPTION) return;
        Path file = chooser.getSelectedFile().toPath();
        try {
            if (save) {
                if (!file.toString().endsWith(".java")) file = Path.of(file + ".java");
                if (Files.exists(file) && JOptionPane.showConfirmDialog(frame,
                        "Replace existing file?", "Save", JOptionPane.YES_NO_OPTION)
                        != JOptionPane.YES_OPTION) return;
                Files.writeString(file, editor.getText(), StandardCharsets.UTF_8);
            } else editor.setText(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException ex) { log(ex.toString()); }
    }

    private void log(String line) {
        SwingUtilities.invokeLater(() -> {
            console.append(line + System.lineSeparator());
            if (console.getDocument().getLength() > 200_000) {
                try { console.getDocument().remove(0, 100_000); }
                catch (javax.swing.text.BadLocationException ignored) {}
            }
            console.setCaretPosition(console.getDocument().getLength());
        });
    }

    private void cancel() {
        cancelled = true;
        Process p = active.get();
        if (p != null) p.destroyForcibly();
    }

    private void runScript() {
        if (running) return;
        if (JOptionPane.showConfirmDialog(frame,
                "Java code runs with your OS permissions, not in a sandbox. Run only your own trusted code.",
                "Execute Java", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        String code = editor.getText();
        console.setText("");
        running = true;
        cancelled = false;
        execute.setEnabled(false);
        stop.setEnabled(true);
        Thread.ofVirtual().start(() -> {
            Path dir = null;
            Process p = null;
            try {
                dir = Files.createTempDirectory("kavo-script-");
                Path script = dir.resolve("Script.java");
                Files.writeString(script, code, StandardCharsets.UTF_8);
                String binary = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
                Path java = Path.of(System.getProperty("java.home"), "bin", binary);
                if (cancelled) return;
                p = new ProcessBuilder(java.toString(), "-Dfile.encoding=UTF-8", script.toString())
                        .directory(dir.toFile()).redirectErrorStream(true).start();
                active.set(p);
                p.getOutputStream().close();
                if (cancelled) p.destroyForcibly();
                try (BufferedReader reader = p.inputReader(StandardCharsets.UTF_8)) {
                    String line;
                    while ((line = reader.readLine()) != null) log(line);
                }
                log("Exit code: " + p.waitFor());
            } catch (Exception ex) { log(ex.toString()); }
            finally {
                if (p != null && p.isAlive()) {
                    p.destroyForcibly();
                    try { p.waitFor(2, TimeUnit.SECONDS); }
                    catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
                }
                active.set(null);
                if (dir != null) {
                    try (var files = Files.walk(dir)) {
                        for (Path path : files.sorted(java.util.Comparator.reverseOrder()).toList())
                            Files.deleteIfExists(path);
                    } catch (IOException ex) { log("Cleanup: " + ex.getMessage()); }
                }
                SwingUtilities.invokeLater(() -> {
                    running = false;
                    execute.setEnabled(true);
                    stop.setEnabled(false);
                });
            }
        });
    }
}
