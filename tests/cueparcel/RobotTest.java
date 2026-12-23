package cueparcel;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.zip.*;
import static java.awt.event.KeyEvent.*;
import static cueparcel.Words.Key.*;

/** Run in a fresh Xvfb session. The first argument is the screenshot directory. */
public final class RobotTest {
    private static final String HARBOR = "1\r\n00:00:02,000 --> 00:00:03,500\r\nHarbor lights\r\n\r\n"
            + "2\r\n00:00:05,000 --> 00:00:06,000\r\nA boat passes.\r\n";
    private static final String GARDEN = "1\n00:00:02,000 --> 00:00:04,250\nFlowers in the rain.";

    static void fixtures(Path dir) throws IOException {
        Files.write(dir.resolve("Harbor.srt"), HARBOR.getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("Garden.srt"), GARDEN.getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("Broken.srt"), "1\nMissing timing line".getBytes(StandardCharsets.UTF_8));
    }
    private static void require(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }

    static void checkZip(Path path) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            require(zip.size() == 2 && zip.getEntry("Broken.srt") == null, "Expected two valid files");
            checkEntry(zip, "Harbor.srt", HARBOR.replace("02,000 --> 00:00:03,500", "03,500 --> 00:00:05,000")
                    .replace("05,000 --> 00:00:06,000", "06,500 --> 00:00:07,500"));
            checkEntry(zip, "Garden.srt", GARDEN.replace("02,000", "03,500").replace("04,250", "05,750"));
        }
    }

    private static void checkEntry(ZipFile zip, String name, String expected) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        require(entry != null, name);
        try (InputStream input = zip.getInputStream(entry)) {
            for (byte b : expected.getBytes(StandardCharsets.UTF_8)) require(input.read() == (b & 255), name);
            require(input.read() == -1, name);
        }
    }

    private static Robot robot;
    private static JFrame frame;
    private static Path shots;

    private static <T> T ui(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static void await(String label, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        while (System.nanoTime() < deadline) {
            if (ui(condition)) return;
            Thread.sleep(50);
        }
        throw new AssertionError("Timed out waiting for " + label);
    }

    private static Component find(Component root, Predicate<Component> test) {
        if (test.test(root)) return root;
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                Component match = find(child, test);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static Component control(String name) {
        Component c = find(frame, item -> name.equals(item.getName()));
        if (c == null) throw new AssertionError("Missing control " + name);
        return c;
    }

    private static boolean displays(String fragment) {
        return find(frame, c -> {
            String value = c instanceof JLabel ? ((JLabel)c).getText() :
                    c instanceof JTextArea ? ((JTextArea)c).getText() :
                    c instanceof AbstractButton ? ((AbstractButton)c).getText() : "";
            return value != null && value.contains(fragment);
        }) != null;
    }

    private static void click(Component component) throws Exception {
        Point p = ui(() -> {
            require(component.isShowing() && component.isEnabled(), "Inactive " + component.getName());
            Point origin = component.getLocationOnScreen();
            origin.translate(component.getWidth() / 2, component.getHeight() / 2);
            return origin;
        });
        robot.mouseMove(p.x, p.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
    }

    private static void press(int key) {
        robot.keyPress(key);
        robot.keyRelease(key);
        robot.waitForIdle();
    }

    private static void input(String number) throws Exception {
        click(ui(() -> control("offset")));
        robot.keyPress(VK_CONTROL);
        press(VK_A);
        robot.keyRelease(VK_CONTROL);
        for (char digit : number.toCharArray()) press(VK_0 + digit - '0');
        await(number, () -> number.equals(((JTextField) control("offset")).getText()));
    }

    private static JFileChooser chooser() {
        for (Window w : Window.getWindows()) {
            if (!w.isShowing() || !(w instanceof JDialog)) continue;
            Component found = find(w, c -> c instanceof JFileChooser);
            if (found != null) return (JFileChooser)found;
        }
        return null;
    }

    private static void select(boolean save, Path folder, String... names) throws Exception {
        click(ui(() -> control(save ? "export" : "choose")));
        await("file chooser", () -> chooser() != null);
        JFileChooser picker = ui(RobotTest::chooser);
        ui(() -> {
            require(picker.getDialogType() == (save ? JFileChooser.SAVE_DIALOG : JFileChooser.OPEN_DIALOG), "dialog type");
            picker.setCurrentDirectory(folder.toFile());
            return null;
        });
        robot.waitForIdle();
        File[] files = Arrays.stream(names).map(n -> folder.resolve(n).toFile()).toArray(File[]::new);
        ui(() -> {
            if (save) picker.setSelectedFile(files[0]);
            else {
                require(picker.isMultiSelectionEnabled(), "multiple selection");
                picker.setSelectedFiles(files);
            }
            return null;
        });
        robot.waitForIdle();
        JButton approve = ui(() -> picker.getUI().getDefaultButton(picker));
        require(approve != null, "Missing chooser approval button");
        click(approve);
        await("dialog closed", () -> chooser() == null);
    }

    private static void screenshot(String name) throws Exception {
        robot.mouseMove(2, 2);
        robot.waitForIdle();
        robot.delay(160);
        Rectangle area = ui(() -> new Rectangle(frame.getContentPane().getLocationOnScreen(), frame.getContentPane().getSize()));
        ImageIO.write(robot.createScreenCapture(area), "png", shots.resolve(name + ".png").toFile());
    }

    private static void language(int index) throws Exception {
        ui(() -> {
            ((JComboBox<?>) control("language")).setSelectedIndex(index);
            return null;
        });
        verifyLanguage(index);
    }

    private static void verifyLanguage(int index) throws Exception {
        Words words = new Words(Words.CODES[index], Locale.getDefault(Locale.Category.DISPLAY));
        await("language " + index, () -> ((JComboBox<?>)control("language")).getSelectedIndex() == index
                && displays(words.get(CHOOSE)) && displays(words.get(LATER)));
    }

    private static void start() throws Exception {
        if (frame != null) ui(() -> { frame.dispose(); return null; });
        CueParcel.main(new String[0]);
        await("main window", () -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JFrame && window.isShowing()) {
                    frame = (JFrame) window;
                    return frame.isActive();
                }
            }
            return false;
        });
    }

    public static void main(String[] args) throws Exception {
        Path work = Files.createTempDirectory("cueparcel-robot-");
        shots = args.length == 0 ? work : Files.createDirectories(Paths.get(args[0]));
        System.setProperty("java.util.prefs.userRoot", work.toString());
        System.setProperty("user.home", work.toString());
        Locale.setDefault(Locale.FRANCE);
        fixtures(work);
        robot = new Robot();
        robot.setAutoDelay(42);
        try {
            start();
            verifyLanguage(0); // unsupported system locale
            screenshot("empty");
            click(ui(() -> control("offset")));
            press(VK_TAB);
            await("keyboard focus", () -> frame.getFocusOwner() != null && !control("offset").isFocusOwner());
            screenshot("focus");
            select(false, work, "Harbor.srt", "Garden.srt", "Broken.srt");
            await("preview", () -> control("export").isEnabled() && displays("00:00:02,000")
                    && displays("00:00:03,500") && displays("Broken.srt") && displays("Invalid SRT structure"));
            screenshot("populated");
            click(ui(() -> control("earlier")));
            await("earlier preview", () -> displays("00:00:00,500"));
            click(ui(() -> control("later")));
            input("123456789012345");
            await("invalid offset", () -> !control("export").isEnabled());
            input("1500");
            await("offset recovery", () -> control("export").isEnabled() && displays("00:00:03,500"));
            Path zip = work.resolve("CueParcel.zip");
            Files.write(zip, new byte[]{42});
            select(true, work, "CueParcel.zip");
            await("name collision", () -> displays("File exists"));
            require(Arrays.equals(new byte[]{42}, Files.readAllBytes(zip)), "Existing ZIP changed");
            select(true, work, "Saved.zip");
            await("saved ZIP", () -> displays("Saved.zip") && control("export").isEnabled());
            checkZip(work.resolve("Saved.zip"));
            require(Arrays.equals(Files.readAllBytes(work.resolve("Harbor.srt")), HARBOR.getBytes(StandardCharsets.UTF_8)), "Source changed");
            for (int i = 1; i <= 4; i++) {
                language(i);
                await("preserved results", () -> displays("Saved.zip") && displays("00:00:03,500"));
                screenshot(Words.CODES[i]);
            }
            start();
            verifyLanguage(4);
            language(0);
            start();
            verifyLanguage(0);
            String longName = String.join("", Collections.nCopies(24, "LongName")) + ".srt";
            Files.write(work.resolve(longName), GARDEN.getBytes(StandardCharsets.UTF_8));
            ui(() -> { frame.setSize(frame.getMinimumSize()); return null; });
            select(false, work, longName, "Harbor.srt", "Garden.srt", "Broken.srt");
            await("wrapped filename", () -> displays(longName) && control("export").isEnabled());
            screenshot("narrow");
            System.out.println("RobotTest passed. Screenshots in " + shots);
        } finally {
            ui(() -> { for (Window w : Window.getWindows()) w.dispose(); return null; });
        }
    }
}
