package cueparcel;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static cueparcel.Words.Key.*;

public final class AndroidCheck {
    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get("android", path)), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        assert Files.isRegularFile(Paths.get("android/AndroidManifest.xml")) : "Android entry point";
        String manifest = read("AndroidManifest.xml");
        assert manifest.contains("com.xinlym.cueparcel") && manifest.contains("cueparcel.MainActivity");
        assert manifest.contains("minSdkVersion=\"26\"") && manifest.contains("targetSdkVersion=\"36\"");
        assert !manifest.contains("uses-permission") && manifest.contains("allowBackup=\"false\"");
        Session page = new Session();
        assert page.later && "1500".equals(page.offset) : "Later by 1500 ms";
        assert page.preview().valid == 0 && page.notice(page.preview()) == EMPTY;
        page.offset = "0";
        assert page.notice(page.preview()) == INVALID;
        page.offset = "12345678901";
        assert page.notice(page.preview()) == INVALID;
        page.offset = "1500";
        assert page.notice(page.preview()) == EMPTY;
        String ui = read("src/cueparcel/MainActivity.java");
        assert ui.contains("setContentView") && ui.contains("ScrollView") : "Reachable narrow controls";
        assert ui.contains("WHITE = 0xffffffff") && ui.contains("ScrollView scroll = new ScrollView(this);")
                && ui.contains("scroll.setBackgroundColor(WHITE);") && ui.contains("setContentView(scroll);")
                : "Root ScrollView must have an opaque white background";
        assert ui.contains("TextWatcher") && ui.contains("setSelected") && ui.contains("setLabelFor");
        assert ui.contains("state_focused") && ui.contains("setMinHeight(dp(48))");
        assert read("res/drawable/icon.xml").contains("#095ADA");
        assert read("res/values/styles.xml").contains("#095ADA");
        assert ui.contains("getPreferences") && ui.contains("putString") : "Persist language";
        assert ui.contains("words.options()") && ui.contains("onRetainNonConfigurationInstance");
        assert ui.contains("getLastNonConfigurationInstance") && ui.contains("getString(\"language\", \"auto\")");
        page.status = LOADING;
        assert page.notice(page.preview()) == LOADING : "Hide stale list when loading";
        page.batch = Engine.load(Arrays.asList(new Engine.Source() {
            public String name() { return "Harbor.srt"; }
            public InputStream open() {
                String srt = "1\n00:00:01,000 --> 00:00:02,000\nHarbor\n";
                return new ByteArrayInputStream(srt.getBytes(StandardCharsets.UTF_8));
            }
        }), false);
        assert page.preview().valid == 0;
        page.status = null;
        assert page.preview().valid == 1 && page.preview().rows.get(0).after.equals("00:00:02,500");
        page.later = false;
        assert page.preview().valid == 0 && page.preview().rows.get(0).error == NEGATIVE;
        assert ui.contains("ACTION_OPEN_DOCUMENT") && ui.contains("EXTRA_ALLOW_MULTIPLE");
        assert ui.contains("*/*") && ui.contains("getClipData()") && ui.contains("MAX_FILES");
        assert ui.contains("SKIPPED") && ui.contains("MONOSPACE") && ui.contains("CUES");
        page.later = true;
        page.finish(SAVING);
        assert page.busy() && page.notice(page.preview()) == SAVING : "Block changes during export";
        page.finish(SAVE_FAILED);
        assert !page.busy() && page.preview().valid == 1 && page.notice(page.preview()) == SAVE_FAILED;
        assert ui.contains("ACTION_OPEN_DOCUMENT_TREE") && ui.contains("DocumentsContract.createDocument") : "Create ZIP in selected tree";
        assert !ui.contains("ACTION_CREATE_DOCUMENT") && !ui.contains("takePersistableUriPermission");
        assert ui.contains("SAVE_FAILED") && ui.contains("SUCCESS");
        page.finish(SUCCESS);
        assert page.notice(page.preview()) == SUCCESS && !page.busy();
        page.later = false;
        assert !page.beginExport() : "Reject empty archive before opening picker";
        page.later = true;
        assert page.beginExport() && !page.beginExport() : "Single active save picker";
        Engine.Preview snapshot = page.takeExport();
        assert snapshot.valid == 1 && page.takeExport() == null : "Consume once";
        assert page.beginExport();
        page.offset = "0";
        assert page.takeExport() == null : "Discard stale picker results";
        page.offset = "1500";
        page.status = SAVE_FAILED;
        assert page.action(SAVE_FAILED) == RETRY : "Offer retry after failed save";
        assert page.action(READ_FAILED) == CHOOSE;
        page.status = READ_FAILED;
        assert page.action(READ_FAILED) == RETRY && page.action(SAVE_FAILED) == EXPORT;
        assert ui.contains("ACTION_OPEN_DOCUMENT)") && ui.contains("EXTRA_LOCAL_ONLY");
        String output = Session.newName();
        assert output.startsWith("CueParcel-") && output.endsWith(".zip") && !output.equals(Session.newName()) : "unique destination";
        System.out.println("AndroidCheck passed");
    }
}
