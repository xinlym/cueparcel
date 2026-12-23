package cueparcel;

import java.io.*;
import java.util.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;
import java.util.zip.*;
import java.text.Normalizer;
import static cueparcel.Words.Key.*;

public final class Engine {
    public static final int MAX_FILES = 64, FILE_BYTES = 2 * 1024 * 1024, TOTAL_BYTES = 8 * 1024 * 1024;
    public interface Source {
        String name() throws IOException;
        InputStream open() throws IOException;
    }
    public static final class Row {
        public final String name, before, after;
        public final int count;
        public final Words.Key error;
        private Row(String name, String before, String after, int count, Words.Key error) {
            this.name = name;
            this.before = before;
            this.after = after;
            this.count = count;
            this.error = error;
        }
    }
    public static final class Preview {
        public final List<Row> rows;
        public final int valid;
        public final Words.Key error;
        private final List<Document> files;
        private final int delta;

        private Preview(Words.Key error) {
            this(Collections.<Row>emptyList(), Collections.<Document>emptyList(), 0, error);
        }

        private Preview(List<Row> rows, List<Document> files, int delta, Words.Key error) {
            this.rows = Collections.unmodifiableList(rows);
            this.files = files;
            this.delta = delta;
            this.valid = files.size();
            this.error = error;
        }
        // Writes a complete archive and closes the destination.
        public void write(OutputStream destination) throws IOException {
            if (files.isEmpty()) {
                destination.close();
                throw new IOException();
            }
            try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(destination))) {
                Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                for (Document doc : files) {
                    zip.putNextEntry(new ZipEntry(entryName(doc.name, names)));
                    doc.write(zip, delta);
                    zip.closeEntry();
                }
            }
        }
    }
    public static final class Batch {
        private boolean tooMany;
        private final List<Document> documents = new ArrayList<>();

        public Preview preview(String milliseconds, boolean later) {
            if (tooMany) return new Preview(TOO_MANY);
            if (milliseconds == null || !milliseconds.matches("[0-9]{1,9}") || Integer.parseInt(milliseconds) == 0) {
                return new Preview(INVALID);
            }
            int delta = Integer.parseInt(milliseconds) * (later ? 1 : -1);
            List<Row> rows = new ArrayList<>();
            List<Document> files = new ArrayList<>();
            for (Document doc : documents) {
                Words.Key reason = doc.error;
                if (reason == null && doc.minimum + delta < 0) reason = NEGATIVE;
                if (reason == null && doc.maximum + delta >= 360000000) reason = OVERFLOW;
                if (reason != null) {
                    rows.add(new Row(doc.name, "", "", 0, reason));
                } else {
                    rows.add(new Row(doc.name, clock(doc.first), clock(doc.first + delta), doc.count, null));
                    files.add(doc);
                }
            }
            return new Preview(rows, files, delta, null);
        }
    }

    // Pass only the first MAX_FILES sources. Set excess if the picker returned more.
    public static Batch load(List<? extends Source> sources, boolean excess) {
        Batch batch = new Batch();
        if (excess || sources.size() > MAX_FILES) {
            batch.tooMany = true;
            return batch;
        }
        int remaining = TOTAL_BYTES;
        byte[] buffer = new byte[FILE_BYTES + 1];
        for (Source source : sources) {
            Document doc = new Document();
            batch.documents.add(doc);
            try {
                String name = source.name();
                if (name == null || name.isEmpty() || name.length() > 1024) {
                    doc.error = READ_FAILED;
                    continue;
                }
                doc.name = name;
                if (!name.toLowerCase(Locale.ROOT).endsWith(".srt")) {
                    doc.error = TYPE;
                    continue;
                }
                if (remaining <= 0) {
                    doc.error = TOTAL;
                    continue;
                }
                int limit = Math.min(remaining, FILE_BYTES);
                try (InputStream in = source.open()) {
                    int used = 0;
                    while (used <= limit) {
                        int n = in.read(buffer, used, limit + 1 - used);
                        if (n < 0) break;
                        if (n == 0) throw new IOException();
                        used += n;
                        remaining -= n;
                    }
                    if (used > limit) {
                        doc.error = limit == FILE_BYTES ? LARGE : TOTAL;
                        continue;
                    }
                    doc.parse(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(buffer, 0, used)).toString());
                }
            } catch (CharacterCodingException invalid) {
                doc.error = UTF8;
            } catch (IOException | RuntimeException failure) {
                doc.error = READ_FAILED;
            }
        }
        return batch;
    }

    private static String entryName(String original, Set<String> names) {
        int start = 1 + Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\'));
        String base = Normalizer.normalize(original.substring(start, original.length() - 4), Normalizer.Form.NFC);
        if (base.codePointCount(0, base.length()) > 56) base = base.substring(0, base.offsetByCodePoints(0, 56));
        base = base.replaceAll("[<>:\"|?*\\p{Cc}\\p{Cf}\\p{Cs}]", "_").replaceAll("^[ .]+|[ .]+$", "");
        if (base.isEmpty()) base = "CueParcel";
        if (base.matches("(?i)(CON|PRN|AUX|NUL|COM[0-9¹²³]|LPT[0-9¹²³]) *(\\..*)?")) base = "_" + base;
        String candidate = base + ".srt";
        for (int suffix = 2; !names.add(candidate); suffix++) candidate = base + " (" + suffix + ").srt";
        return candidate;
    }

    private static final Pattern INDEX = Pattern.compile("[0-9]+");
    // A second timing line in the body usually means a missing blank separator.
    private static final Pattern STRAY_TIME = Pattern.compile("[ \\t]*[0-9]+:[0-9]+:.*-->.*");
    private static final Pattern TIMING = Pattern.compile(
            "([0-9]{2}:[0-9]{2}:[0-9]{2},[0-9]{3})[ \\t]+-->[ \\t]+" +
            "([0-9]{2}:[0-9]{2}:[0-9]{2},[0-9]{3})");

    private static final class Document {
        String name = "";
        int count, first, minimum = 360000000, maximum;
        Words.Key error;
        String content;
        private static final Pattern CLOCK_LINE = Pattern.compile("(?<=[\\r\\n])" + TIMING.pattern() + "(?=[\\r\\n])");

        void write(OutputStream out, int delta) throws IOException {
            Writer writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
            Matcher matches = CLOCK_LINE.matcher(content);
            int cursor = 0;
            while (matches.find()) {
                for (int group = 1; group <= 2; group++) {
                    writer.write(content, cursor, matches.start(group) - cursor);
                    writer.write(clock(value(matches.group(group)) + delta));
                    cursor = matches.end(group);
                }
            }
            writer.write(content, cursor, content.length() - cursor);
            writer.flush();
        }

        void parse(String text) throws IOException {
            error = MALFORMED;
            if (text.indexOf('\0') >= 0) return;
            BufferedReader lines = new BufferedReader(new StringReader(text));
            String line;
            boolean initial = true;
            while ((line = lines.readLine()) != null) {
                if (initial && line.startsWith("\ufeff")) line = line.substring(1);
                initial = false;
                if (line.trim().isEmpty()) continue;
                if (!INDEX.matcher(line).matches()) return;
                line = lines.readLine();
                if (line == null) return;
                Matcher m = TIMING.matcher(line);
                if (!m.matches()) return;
                int start = value(m.group(1)), end = value(m.group(2));
                if (start < 0 || end <= start) {
                    error = TIME;
                    return;
                }
                if (count++ == 0) first = start;
                minimum = Math.min(minimum, start);
                maximum = Math.max(maximum, end);
                boolean body = false;
                while ((line = lines.readLine()) != null && !line.trim().isEmpty()) {
                    if (STRAY_TIME.matcher(line).matches()) return;
                    body = true;
                }
                if (!body) return;
            }
            if (count > 0) {
                content = text;
                error = null;
            }
        }
    }

    private static int value(String s) {
        if (s.charAt(3) > '5' || s.charAt(6) > '5') return -1;
        return Integer.parseInt(s.substring(0, 2)) * 3600000 + Integer.parseInt(s.substring(3, 5)) * 60000
                + Integer.parseInt(s.substring(6, 8)) * 1000 + Integer.parseInt(s.substring(9));
    }

    private static String clock(int ms) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d,%03d", ms / 3600000,
                ms / 60000 % 60, ms / 1000 % 60, ms % 1000);
    }
    private Engine() {}
}
