package cueparcel;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import static cueparcel.Words.Key.*;

public final class CueParcel {
    static Path destination(File selected) {
        Path path = selected.toPath();
        String name = selected.getName();
        return name.toLowerCase(Locale.ROOT).endsWith(".zip") ? path : path.resolveSibling(name + ".zip");
    }

    static Engine.Batch read(File[] files) {
        ArrayList<Engine.Source> sources = new ArrayList<>();
        for (int i = 0; i < Math.min(Engine.MAX_FILES, files.length); i++) {
            File file = files[i];
            sources.add(new Engine.Source() {
                public String name() { return file.getName(); }
                public InputStream open() throws IOException {
                    if (!file.isFile()) throw new IOException();
                    return Files.newInputStream(file.toPath());
                }
            });
        }
        return Engine.load(sources, files.length > Engine.MAX_FILES);
    }

    static void save(Engine.Preview preview, Path target) throws IOException {
        OutputStream output = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW);
        try {
            preview.write(output);
        } catch (IOException | RuntimeException failure) {
            Files.deleteIfExists(target);
            throw failure;
        }
    }

    final JButton choose = new JButton(), export = new JButton();
    final JToggleButton earlier = new JToggleButton(), later = new JToggleButton();
    final JTextField offset = new JTextField();
    final JLabel status = new JLabel();
    final JComboBox<String> language = new JComboBox<>();
    final JPanel root = new JPanel();
    final JPanel list = new JPanel();
    private static final Color BLUE = new Color(0x095ADA), INK = new Color(0x17202C),
            GRAY = new Color(0x515D6D), LINE = new Color(0xD8DEE6), RED = new Color(0xA72824);
    private static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
    private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 15);
    private final JLabel languageLabel = label(), direction = label(), offsetLabel = label(),
            heading = label(), hint = label(), empty = label();
    private final JScrollPane scroll = new JScrollPane(list);
    private final Locale system = Locale.getDefault(Locale.Category.DISPLAY);
    private Words words = new Words("auto", system);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("CueParcel");
            CueParcel app = new CueParcel();
            frame.setContentPane(app.root);
            frame.setIconImage(mark());
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setMinimumSize(new Dimension(630, 410));
            frame.setSize(780, 560);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static BufferedImage mark() {
        BufferedImage icon = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setColor(BLUE);
        g.fillRect(0, 5, 18, 4);
        g.fillRect(4, 14, 23, 4);
        g.fillRect(8, 23, 13, 4);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(4));
        g.drawPolyline(new int[]{23, 29, 23}, new int[]{10, 16, 22}, 3);
        g.dispose();
        return icon;
    }

    private static JLabel label() {
        JLabel item = new JLabel();
        item.setFont(BODY);
        item.setForeground(GRAY);
        return item;
    }

    private static JPanel pair(Component first, Component last, String position) {
        JPanel p = new JPanel(new BorderLayout(16, 8));
        p.setOpaque(false);
        p.add(first, position);
        p.add(last, BorderLayout.CENTER);
        return p;
    }

    private void control(JComponent item, String name, int width) {
        item.setName(name);
        item.setPreferredSize(new Dimension(width, 44));
        item.setFont(BODY);
        item.setForeground(INK);
        item.setBackground(Color.WHITE);
        if (item instanceof AbstractButton) {
            AbstractButton b = (AbstractButton) item;
            b.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
                @Override protected void paintText(Graphics g, AbstractButton button, Rectangle bounds, String text) {
                    g.setColor(button.getForeground());
                    g.drawString(text, bounds.x, bounds.y + g.getFontMetrics().getAscent());
                }
            });
            b.setFocusPainted(false);
            b.setContentAreaFilled(false);
            b.setOpaque(true);
            b.setRolloverEnabled(true);
            b.addChangeListener(e -> {
                boolean blue = b.isSelected() || name.equals("export");
                boolean hovered = b.getModel().isRollover() || b.getModel().isPressed();
                b.setBackground(!b.isEnabled() ? new Color(0xE4E9F0) : blue ? hovered ? new Color(0x0047B2) : BLUE
                        : hovered ? new Color(0xEDF5FF) : Color.WHITE);
                b.setForeground(!b.isEnabled() ? GRAY : blue ? Color.WHITE : BLUE);
            });
            b.setForeground(BLUE);
        }
        item.setBorder(new AbstractBorder() {
            @Override public Insets getBorderInsets(Component c, Insets i) {
                i.set(2, 10, 2, 10);
                return i;
            }
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                boolean active = c.isFocusOwner();
                boolean primary = c.getBackground().equals(BLUE);
                g.setColor(active ? INK : !c.isEnabled() ? LINE : primary || c == choose ? BLUE : new Color(0x919CAC));
                g.drawRect(x, y, w - 1, h - 1);
                if (active) {
                    g.drawRect(x + 1, y + 1, w - 3, h - 3);
                    g.setColor(Color.WHITE);
                    g.drawRect(x + 2, y + 2, w - 5, h - 5);
                }
            }
        });
        item.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) { item.repaint(); }
            public void focusLost(java.awt.event.FocusEvent e) { item.repaint(); }
        });
    }

    CueParcel() {
        language.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        int x = getWidth() / 2, y = getHeight() / 2;
                        g.setColor(INK);
                        g.fillPolygon(new int[]{x - 5, x + 5, x}, new int[]{y - 2, y - 2, y + 3}, 3);
                    }
                };
                arrow.setBorderPainted(false);
                return arrow;
            }
        });
        control(language, "language", 160);
        control(choose, "choose", 188);
        control(offset, "offset", 136);
        control(earlier, "earlier", 96);
        control(later, "later", 96);
        control(export, "export", 168);
        status.setName("status");
        status.setFont(BODY);
        status.putClientProperty("html.disable", true);
        status.addPropertyChangeListener("text", e -> {
            String text = status.getText();
            // Keep arbitrary filenames out of Swing's HTML renderer.
            status.setToolTipText(text == null || text.isEmpty() ? null : " " + text);
        });
        list.setName("list");
        languageLabel.setLabelFor(language);
        offsetLabel.setLabelFor(offset);
        direction.setLabelFor(earlier);
        offset.setText("1500");
        offset.setFont(MONO);
        offset.setHorizontalAlignment(JTextField.RIGHT);
        ButtonGroup group = new ButtonGroup();
        group.add(earlier);
        group.add(later);
        later.setSelected(true);
        export.setEnabled(false);
        JLabel title = label();
        title.setText("CueParcel");
        title.setIcon(new ImageIcon(mark()));
        title.setIconTextGap(12);
        title.setFont(BODY.deriveFont(Font.BOLD, 20f));
        title.setForeground(INK);
        JPanel top = pair(pair(language, languageLabel, BorderLayout.EAST), title, BorderLayout.EAST);
        top.setBorder(new EmptyBorder(0, 0, 16, 0));
        JPanel buttons = new JPanel(new GridLayout(1, 2));
        buttons.add(earlier);
        buttons.add(later);
        JPanel inputs = pair(pair(offsetLabel, offset, BorderLayout.NORTH),
                pair(direction, buttons, BorderLayout.NORTH), BorderLayout.EAST);
        JPanel options = pair(pair(choose, Box.createGlue(), BorderLayout.SOUTH), inputs, BorderLayout.WEST);
        heading.setFont(BODY.deriveFont(Font.BOLD));
        heading.setForeground(INK);
        JPanel captions = pair(hint, heading, BorderLayout.EAST);
        captions.setBorder(new EmptyBorder(16, 0, 8, 0));
        JPanel header = pair(top, pair(captions, options, BorderLayout.SOUTH), BorderLayout.NORTH);
        list.setLayout(new GridBagLayout());
        list.setBackground(Color.WHITE);
        list.add(empty);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, LINE));
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getViewport().setBackground(Color.WHITE);
        JPanel footer = pair(export, status, BorderLayout.EAST);
        footer.setBorder(new EmptyBorder(16, 0, 0, 0));
        root.setBorder(new EmptyBorder(16, 24, 24, 24));
        root.setLayout(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        choose.addActionListener(e -> pick(false));
        export.addActionListener(e -> pick(true));
        earlier.addActionListener(e -> refresh());
        later.addActionListener(e -> refresh());
        offset.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { refresh(); }
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
        });
        String code = "auto";
        try { code = settings().get("language", code); }
        catch (RuntimeException unavailable) { /* Fall back to automatic. */ }
        localize(Math.max(0, Arrays.asList(Words.CODES).indexOf(code)));
        language.addActionListener(e -> {
            int choice = language.getSelectedIndex();
            if (choice < 0) return;
            localize(choice);
            try { settings().put("language", Words.CODES[choice]); }
            catch (RuntimeException unavailable) { /* Keep the choice for this session. */ }
        });
    }

    private static Preferences settings() {
        return Preferences.userNodeForPackage(CueParcel.class);
    }

    private void localize(int choice) {
        words = new Words(Words.CODES[choice], system);
        languageLabel.setText(words.get(LANGUAGE));
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>(words.options());
        model.setSelectedItem(model.getElementAt(choice));
        language.setModel(model);
        choose.setText(words.get(CHOOSE));
        earlier.setText(words.get(EARLIER));
        later.setText(words.get(LATER));
        offsetLabel.setText(words.get(OFFSET));
        direction.setText(words.get(DIRECTION));
        heading.setText(words.get(FILES));
        hint.setText(words.get(HINT));
        empty.setText(words.get(EMPTY));
        export.setText(words.get(EXPORT));
        Words.Key state = message;
        refresh();
        if (state != null) progress(state);
    }

    private Engine.Batch batch = new Engine.Batch();
    Engine.Preview preview;

    void showBatch(Engine.Batch loaded) {
        batch = loaded;
        scroll.getVerticalScrollBar().setValue(0);
        refresh();
    }

    private void refresh() {
        message = null;
        export.setText(words.get(EXPORT));
        preview = batch.preview(offset.getText(), later.isSelected());
        list.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (Engine.Row item : preview.rows) {
            JLabel detail = label();
            if (item.error != null) {
                detail.setText(words.get(SKIPPED, words.get(item.error)));
                detail.setForeground(RED);
            } else {
                detail.setFont(MONO);
                detail.setForeground(INK);
                detail.setText(item.before + " → " + item.after);
            }
            JLabel count = label();
            if (item.error == null) count.setText(words.get(CUES, item.count));
            JPanel timing = pair(detail, count, BorderLayout.EAST);
            JTextArea name = new JTextArea(item.name.isEmpty() ? words.get(UNNAMED) : item.name);
            name.setFont(BODY);
            name.setEditable(false);
            name.setFocusable(false);
            name.setLineWrap(true);
            name.setForeground(INK);
            name.setOpaque(false);
            JPanel line = new JPanel(new BorderLayout(16, 0)) {
                @Override public Dimension getPreferredSize() {
                    int width = Math.max(480, list.getWidth());
                    name.setSize(Math.max(64, width - timing.getPreferredSize().width - 16), Short.MAX_VALUE);
                    return new Dimension(1, 33 + Math.max(name.getPreferredSize().height, timing.getPreferredSize().height));
                }
                @Override public Dimension getMinimumSize() { return getPreferredSize(); }
            };
            line.setOpaque(false);
            line.add(name, BorderLayout.CENTER);
            line.add(timing, BorderLayout.EAST);
            line.setBorder(new CompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    new EmptyBorder(16, 0, 16, 0)));
            list.add(line, c);
        }
        c.weighty = 1;
        c.fill = GridBagConstraints.NONE;
        list.add(preview.rows.isEmpty() && preview.error == null ? empty : Box.createGlue(), c);
        list.revalidate();
        list.repaint();
        status.setForeground(preview.error != null || preview.valid == 0 ? RED : INK);
        status.setText(preview.error != null ? words.get(preview.error) : preview.rows.isEmpty() ? ""
                : words.get(SUMMARY, preview.valid, preview.rows.size() - preview.valid));
        export.setEnabled(preview.valid > 0);
    }

    private File directory;
    private Words.Key message;
    private String saved;

    void progress(Words.Key key) {
        if (key == LOADING) {
            list.removeAll();
            list.revalidate();
            list.repaint();
        } else if (key == READ_FAILED) {
            refresh();
        }
        message = key;
        export.setText(words.get(key == SAVE_FAILED || key == EXISTS ? RETRY : EXPORT));
        boolean busy = key == SAVING || key == LOADING;
        for (JComponent input : new JComponent[]{choose, offset, earlier, later, language}) input.setEnabled(!busy);
        export.setEnabled(!busy && preview.valid > 0);
        if (key != null) {
            status.setForeground(busy || key == SUCCESS ? BLUE : RED);
            status.setText(words.get(key, saved));
        }
    }

    JFileChooser chooser(boolean save) {
        Locale locale = words.locale();
        if ("Hans".equals(locale.getScript())) locale = Locale.SIMPLIFIED_CHINESE;
        if ("Hant".equals(locale.getScript())) locale = Locale.TRADITIONAL_CHINESE;
        // Swing falls back to the JVM default before its English base bundle.
        // Keep the captured display locale for Automatic across chooser changes.
        Locale display = Locale.getDefault(Locale.Category.DISPLAY);
        Locale.setDefault(locale);
        Locale.setDefault(Locale.Category.DISPLAY, display);
        JComponent.setDefaultLocale(locale);
        JFileChooser dialog = new JFileChooser(directory);
        dialog.setMultiSelectionEnabled(!save);
        dialog.setAcceptAllFileFilterUsed(false);
        dialog.setFileFilter(new FileNameExtensionFilter(words.get(save ? ZIP : SRT), save ? "zip" : "srt"));
        dialog.setApproveButtonText(words.get(save ? SAVE : OPEN));
        dialog.setDialogTitle(words.get(save ? EXPORT : CHOOSE));
        if (save) dialog.setSelectedFile(new File(dialog.getCurrentDirectory(), "CueParcel.zip"));
        return dialog;
    }

    private void pick(boolean saving) {
        JFileChooser picker = chooser(saving);
        int result = saving ? picker.showSaveDialog(root) : picker.showOpenDialog(root);
        if (result != JFileChooser.APPROVE_OPTION) return;
        directory = picker.getCurrentDirectory();
        File[] files = picker.getSelectedFiles();
        File target = picker.getSelectedFile();
        Engine.Preview current = preview;
        progress(saving ? SAVING : LOADING);
        new SwingWorker<Engine.Batch, Void>() {
            @Override protected Engine.Batch doInBackground() throws IOException {
                if (!saving) return read(files);
                Path path = destination(target);
                save(current, path);
                saved = path.getFileName().toString();
                return null;
            }

            @Override protected void done() {
                try {
                    Engine.Batch result = get();
                    progress(saving ? SUCCESS : null);
                    if (!saving) showBatch(result);
                } catch (java.util.concurrent.ExecutionException failure) {
                    progress(failure.getCause() instanceof FileAlreadyExistsException ? EXISTS : saving ? SAVE_FAILED : READ_FAILED);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    progress(saving ? SAVE_FAILED : READ_FAILED);
                }
            }
        }.execute();
    }
}
