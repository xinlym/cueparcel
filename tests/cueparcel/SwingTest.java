package cueparcel;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.swing.*;
import static cueparcel.Words.Key.*;

public final class SwingTest {
    private static boolean button(java.awt.Container root, String label) {
        for (java.awt.Component item : root.getComponents()) {
            if (item instanceof JButton && label.equals(((JButton)item).getText())) return true;
            if (item instanceof java.awt.Container && button((java.awt.Container)item, label)) return true;
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.FRANCE);
        System.setProperty("java.util.prefs.userRoot", Files.createTempDirectory("cueparcel-prefs-").toString());
        Path dir = Files.createTempDirectory("cueparcel-test-");
        try {
            assert CueParcel.destination(dir.resolve("Archive").toFile()).equals(dir.resolve("Archive.zip")) : "append .zip";
            assert CueParcel.destination(dir.resolve("Archive.ZIP").toFile()).equals(dir.resolve("Archive.ZIP"));
            Path srt = dir.resolve("Harbor.srt");
            byte[] source = "1\n00:00:02,000 --> 00:00:03,500\nHarbor".getBytes("UTF-8");
            Files.write(srt, source);
            File[] files = {srt.toFile(), dir.resolve("Missing.srt").toFile()};
            Engine.Batch batch = CueParcel.read(files);
            Engine.Preview preview = batch.preview("1500", true);
            assert preview.valid == 1 : "load real SRT";
            assert preview.rows.get(1).error == READ_FAILED;
            assert CueParcel.read(new File[65]).preview("1", true).error == TOO_MANY;
            Path archive = dir.resolve("Archive.zip");
            CueParcel.save(preview, archive);
            assert Files.isRegularFile(archive) : "create ZIP";
            try (ZipFile zip = new ZipFile(archive.toFile())) {
                assert zip.size() == 1 && zip.getEntry("Harbor.srt") != null;
            }
            assert Arrays.equals(source, Files.readAllBytes(srt));
            Files.write(archive, source);
            try {
                CueParcel.save(preview, archive);
                throw new AssertionError("existing ZIP overwritten");
            } catch (FileAlreadyExistsException expected) {
                assert Arrays.equals(source, Files.readAllBytes(archive));
            }
            Files.delete(archive);
            try {
                CueParcel.save(batch.preview("0", false), archive);
                throw new AssertionError("invalid preview saved");
            } catch (IOException expected) {
                assert !Files.exists(archive) : "partial ZIP left behind";
            }
            SwingUtilities.invokeAndWait(() -> {
                CueParcel app = new CueParcel();
                assert button(app.chooser(false), "Cancel") : "fallback chooser must also be English";
                assert app.later.isSelected() && app.offset.getText().equals("1500") : "initial shift";
                assert !app.export.isEnabled() && app.choose.isEnabled();
                assert app.root.getComponentCount() > 0;
                for (JComponent c : new JComponent[]{app.offset, app.language, app.earlier, app.later, app.choose, app.export}) {
                    assert c.getPreferredSize().height >= 44 : c.getName();
                }
                assert app.language.getItemCount() == 5 : "language selector";
                for (int i : new int[]{1, 2, 3, 4, 0}) {
                    app.language.setSelectedIndex(i);
                    Words expected = new Words(Words.CODES[i], Locale.getDefault(Locale.Category.DISPLAY));
                    assert app.choose.getText().equals(expected.get(CHOOSE));
                    assert app.export.getText().equals(expected.get(EXPORT));
                    assert new CueParcel().language.getSelectedIndex() == i : "restart";
                }
                app.showBatch(batch);
                assert app.export.isEnabled() && app.list.getComponentCount() >= 2 : "show loaded batch";
                assert app.preview.rows.get(0).after.equals("00:00:03,500");
                app.earlier.doClick(0);
                assert app.preview.rows.get(0).after.equals("00:00:00,500");
                app.offset.setText("2100");
                assert app.preview.rows.get(0).error == NEGATIVE && !app.export.isEnabled();
                app.offset.setText("-");
                assert app.preview.error == INVALID && !app.export.isEnabled();
                app.later.doClick(0);
                app.offset.setText("500");
                app.language.setSelectedIndex(4);
                assert app.preview.rows.get(0).after.equals("00:00:02,500") && app.export.isEnabled();
                assert app.status.getText().equals(new Words("ja", Locale.ENGLISH).get(SUMMARY, 1, 1));
                assert app.choose.getActionListeners().length > 0 : "picker actions";
                JFileChooser open = app.chooser(false), save = app.chooser(true);
                assert open.isMultiSelectionEnabled() && !save.isMultiSelectionEnabled();
                assert open.accept(srt.toFile()) && !open.accept(archive.toFile());
                assert save.getSelectedFile().getName().equals("CueParcel.zip");
                assert open.getLocale().getLanguage().equals("ja");
                assert save.getApproveButtonText().equals(new Words("ja", Locale.ENGLISH).get(SAVE));
                app.progress(SAVE_FAILED);
                assert app.export.getText().equals(new Words("ja", Locale.ENGLISH).get(RETRY)) : "retry failed export";
                app.progress(SAVING);
                assert app.status.getToolTipText() != null && app.status.getToolTipText().trim().equals(app.status.getText())
                        : "full status when clipped";
                assert !app.export.isEnabled() && !app.choose.isEnabled();
                app.progress(EXISTS);
                assert app.export.isEnabled() && app.choose.isEnabled();
                app.language.setSelectedIndex(1);
                assert app.status.getText().equals(new Words("en", Locale.ENGLISH).get(EXISTS));
                assert !app.choose.isContentAreaFilled() : "no native button motion";
                assert app.later.getBackground().equals(new java.awt.Color(0x095ADA)) : "blue selected button";
                app.earlier.doClick(0);
                assert app.earlier.getBackground().equals(new java.awt.Color(0x095ADA));
                assert app.earlier.getBorder().getBorderInsets(app.earlier).top >= 2 : "focus border";
                char[] longName = new char[180];
                Arrays.fill(longName, 'a');
                app.showBatch(CueParcel.read(new File[]{new File(new String(longName) + ".srt"), srt.toFile()}));
                app.list.setSize(524, 188);
                app.list.doLayout();
                assert app.list.getComponent(0).getHeight() > app.list.getComponent(1).getHeight() : "wrap names";
                assert app.list.getPreferredSize().width <= 524;
                assert app.list.getComponent(1).getY() > app.list.getComponent(0).getY();
                assert app.language.getUI().getClass() != javax.swing.plaf.metal.MetalComboBoxUI.class : "single language border";
                app.language.setSelectedIndex(4);
                app.status.setText("<html>untrusted.zip を保存しました");
                assert app.status.getClientProperty("html") == null : "filename rendered as markup";
                app.progress(LOADING);
                assert app.list.getComponentCount() == 0 : "stale preview while loading";
                app.progress(READ_FAILED);
                assert app.list.getComponentCount() >= 2 && app.export.isEnabled() : "recover from load failure";
            });
        } finally {
            Files.deleteIfExists(dir.resolve("Archive.zip"));
            Files.deleteIfExists(dir.resolve("Harbor.srt"));
            Files.delete(dir);
        }
        System.out.println("SwingTest passed");
    }
}
