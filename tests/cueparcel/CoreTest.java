package cueparcel;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import cueparcel.Engine.*;
import static cueparcel.Words.Key.*;

public final class CoreTest {
    private static final String TIME_LINE = "00:00:02,000 --> 00:00:03,500";
    private static final String ONE = "1\n" + TIME_LINE + "\nHarbor\n";
    private static Source file(final String name, final byte[] bytes) {
        return new Source() {
            public String name() { return name; }
            public InputStream open() { return new ByteArrayInputStream(bytes); }
        };
    }
    private static Source srt(String text) {
        return file("Harbor.srt", text.getBytes(StandardCharsets.UTF_8));
    }
    private static Batch batch(Source... sources) {
        return Engine.load(Arrays.asList(sources), false);
    }
    private static Preview show(String text) {
        return batch(srt(text)).preview("1500", true);
    }
    private static Map<String,String> unzip(Preview preview) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            preview.write(bytes);
        } catch (UnsupportedOperationException missing) {
            throw new AssertionError("write ZIP", missing);
        }
        Map<String,String> entries = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            ZipEntry entry;
            byte[] copy = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                int n;
                while ((n = zip.read(copy)) != -1) out.write(copy, 0, n);
                entries.put(entry.getName(), out.toString("UTF-8"));
            }
        }
        return entries;
    }
    public static void main(String[] args) throws Exception {
        Preview first = show(ONE + "\n2\n00:01:10,000 --> 00:01:11,000\nGarden");
        assert first.valid == 1 : "Later preview";
        Row row = first.rows.get(0);
        assert row.name.equals("Harbor.srt") && row.count == 2 && row.error == null;
        assert row.before.equals("00:00:02,000") && row.after.equals("00:00:03,500");
        Batch sample = batch(srt(ONE));
        assert sample.preview("2000", false).rows.get(0).after.equals("00:00:00,000") : "Earlier to zero";
        for (String invalid : Arrays.asList("0", "", "-1", "+3", "1.5", " 2", "999999999999999999999", "１２３")) {
            assert sample.preview(invalid, true).error == INVALID : "invalid offset " + invalid;
        }
        for (String bad : Arrays.asList("", "oops", TIME_LINE + "\nhello", "1\n" + TIME_LINE + "\n",
                ONE + "\n2\nbad\ntext", ONE + "2\n" + TIME_LINE + "\ntext", "1\n" + TIME_LINE + " junk\ntext")) {
            assert show(bad).rows.get(0).error == MALFORMED : "malformed block " + bad;
        }
        assert show("\ufeff" + ONE.replace("\n", "\r") + "\r9\r" + TIME_LINE + "\rText --> verbatim").rows.get(0).count == 2;
        for (String bad : Arrays.asList("00:60:01,000", "00:00:60,000", "00:00:03,501", "00:00:03,500")) {
            assert show(ONE.replace("00:00:02,000", bad)).rows.get(0).error == TIME : "bad time " + bad;
        }
        Batch unsorted = batch(srt(ONE + "\n2\n00:00:00,001 --> 99:59:59,998\nend"));
        assert unsorted.preview("2", false).rows.get(0).error == NEGATIVE : "later cue underflow";
        assert unsorted.preview("2", true).rows.get(0).error == OVERFLOW : "end overflow";
        assert unsorted.preview("1", true).valid == 1 && unsorted.preview("1", false).valid == 1;
        byte[] binary = ONE.getBytes(StandardCharsets.UTF_8);
        binary[binary.length - 2] = (byte) 0xff;
        assert batch(file("x.srt", binary)).preview("1", true).rows.get(0).error == UTF8 : "strict UTF-8";
        Source missing = new Source() {
            public String name() { return "missing.srt"; }
            public InputStream open() { throw new SecurityException(); }
        };
        assert batch(file("notes.txt", binary)).preview("1", true).rows.get(0).error == TYPE : "filter extension";
        Preview mixed = batch(missing, file("FILE.SRT", ONE.getBytes(StandardCharsets.UTF_8))).preview("1", true);
        assert mixed.valid == 1 && mixed.rows.get(0).error == READ_FAILED;
        assert Engine.load(Collections.nCopies(65, srt(ONE)), false).preview("1", true).error == TOO_MANY : "count limit";
        assert Engine.load(Collections.singletonList(srt(ONE)), true).preview("1", true).error == TOO_MANY;
        byte[] two = Arrays.copyOf(ONE.getBytes(StandardCharsets.UTF_8), Engine.FILE_BYTES);
        Arrays.fill(two, ONE.length(), two.length, (byte) 'x');
        Source full = file("full.srt", two);
        assert batch(file("big.srt", Arrays.copyOf(two, two.length + 1))).preview("1", true).rows.get(0).error == LARGE : "file limit";
        Preview budget = batch(full, full, full, full, srt(ONE)).preview("1", true);
        assert budget.valid == 4 && budget.rows.get(4).error == TOTAL : "batch limit";
        String original = "\ufeff1\r\n" + TIME_LINE + "\r\n海港\n<i>" + TIME_LINE + "</i>\r\n\r\n2\r00:59:59,500   -->\t01:00:01,001\r庭園";
        Preview archive = batch(srt(original), missing, srt("no")).preview("1500", true);
        Map<String,String> entries = unzip(archive);
        assert entries.size() == 1 : "valid copies only";
        assert entries.get("Harbor.srt").equals(original.replaceFirst(TIME_LINE, "00:00:03,500 --> 00:00:05,000")
                .replace("00:59:59,500", "01:00:01,000").replace("01:00:01,001", "01:00:02,501")) : "byte preservation";
        byte[] data = ONE.getBytes(StandardCharsets.UTF_8);
        String[] odd = {"../A.srt", "C:\\foo\\a.SRT", "A (2).srt", "CON.txt.srt", " .srt", "x:\u202e*.srt",
                "a.srt", "e\u0301.srt", "é.srt", new String(new char[200]).replace('\0', '界') + ".srt"};
        List<Source> names = new ArrayList<>();
        for (String name : odd) names.add(file(name, data));
        Set<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String key : unzip(Engine.load(names, false).preview("1", true)).keySet()) {
            assert key.matches("[^.:*/\\\\\\p{C} ][^:*/\\\\\\p{C}]*\\.srt") && !key.startsWith("CON.") : "unsafe " + key;
            assert key.getBytes(StandardCharsets.UTF_8).length <= 240;
            assert unique.add(java.text.Normalizer.normalize(key, java.text.Normalizer.Form.NFC)) : key;
        }
        assert unique.size() == odd.length;
        boolean refused = false;
        try { unzip(show("bad")); } catch (IOException expected) { refused = true; }
        assert refused : "don't create empty archives";
        assert new Words("auto", Locale.TAIWAN).locale().toLanguageTag().startsWith("zh-Hant") : "traditional";
        assert new Words("auto", Locale.forLanguageTag("zh-Hans-HK")).locale().toLanguageTag().startsWith("zh-Hans");
        assert new Words("auto", Locale.forLanguageTag("zh-MO")).locale().toLanguageTag().startsWith("zh-Hant");
        assert new Words("auto", Locale.JAPAN).locale().getLanguage().equals("ja");
        assert new Words("auto", Locale.FRANCE).locale().equals(Locale.ENGLISH);
        assert new Words("en", Locale.JAPAN).locale().equals(Locale.ENGLISH);
        for (int i = 1; i < Words.CODES.length; i++) {
            Words words = new Words(Words.CODES[i], Locale.ENGLISH);
            assert words.options().length == 5 && words.options()[1].equals("English") : "selector names";
            for (Words.Key key : Words.Key.values()) {
                String phrase = words.get(key, 12, 34);
                assert !phrase.isEmpty() && !phrase.equals(key.name()) && !phrase.contains("%") : key;
            }
            assert words.get(SUMMARY, 12, 34).contains("34") && words.get(SUCCESS, "A.zip").contains("A.zip");
        }
        assert show(ONE + "\0payload").rows.get(0).error == MALFORMED : "binary NUL in subtitle";
        assert show(ONE + "2\n00:00:05.000 --> 00:00:06,000\nmissing separator").valid == 0 : "broken timing embedded in text";
        String longProviderName = new String(new char[50000]).replace('\0', 'x') + ".srt";
        Row bounded = batch(file(longProviderName, data)).preview("1", true).rows.get(0);
        assert bounded.name.length() <= 1024 && bounded.error != null : "unbounded provider metadata";
        System.out.println("CoreTest passed");
    }
}
