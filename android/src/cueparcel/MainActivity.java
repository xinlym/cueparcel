package cueparcel;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.provider.DocumentsContract;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import com.xinlym.cueparcel.R;
import java.io.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static cueparcel.Words.Key.*;

public final class MainActivity extends Activity {
    private static final int WHITE = 0xffffffff, BLUE = 0xff095ada, INK = 0xff161c26,
            MUTED = 0xff535e70, LINE = 0xffd6dce4, LIGHT = 0xffeff2f6, RED = 0xffac2a22;
    private static final int PICK = 1, SAVE_TREE = 2;
    private Session page;
    private Words words;
    private Button earlier, later, choose, export;
    private TextView notice, summary;
    private EditText offset;
    private LinearLayout list;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        page = (Session) getLastNonConfigurationInstance();
        if (page == null) page = new Session();
        page.changed = this::refresh;
        build();
    }

    @Override public Object onRetainNonConfigurationInstance() { return page; }

    @Override protected void onDestroy() {
        page.changed = null;
        super.onDestroy();
    }

    private void pick() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        try {
            startActivityForResult(intent, PICK);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            page.finish(READ_FAILED);
        }
    }

    private void exportZip() {
        if (!page.beginExport()) return;
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                    .putExtra(Intent.EXTRA_LOCAL_ONLY, true), SAVE_TREE);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            page.takeExport();
            page.finish(SAVE_FAILED);
        }
    }

    // Only the provider's newly created child can be opened for output. Never open a picked file for writing.
    private static String writeZip(ContentResolver resolver, Uri tree, Engine.Preview snapshot) throws IOException {
        if (tree == null || !ContentResolver.SCHEME_CONTENT.equals(tree.getScheme()) || !DocumentsContract.isTreeUri(tree)) {
            throw new IOException();
        }
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        Uri child = DocumentsContract.createDocument(resolver, parent, "application/zip", Session.newName());
        if (child == null) throw new IOException();
        try {
            String name = displayName(resolver, child);
            OutputStream stream = resolver.openOutputStream(child, "w");
            if (stream == null) throw new IOException();
            snapshot.write(stream);
            return name;
        } catch (IOException | RuntimeException error) {
            try { DocumentsContract.deleteDocument(resolver, child); }
            catch (IOException | RuntimeException ignored) { /* A provider may reject cleanup. */ }
            throw error;
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == SAVE_TREE) {
            Engine.Preview snapshot = page.takeExport();
            if (result == RESULT_OK && data != null) {
                ContentResolver resolver = getContentResolver();
                Uri tree = data.getData();
                if (snapshot == null) page.finish(SAVE_FAILED);
                else page.save(() -> writeZip(resolver, tree, snapshot));
            }
            return;
        }
        if (result != RESULT_OK || data == null) return;
        if (request == PICK) {
            List<Engine.Source> sources = new ArrayList<>();
            ClipData clips = data.getClipData();
            int size = clips == null ? 1 : clips.getItemCount();
            for (int i = 0; i < Math.min(size, Engine.MAX_FILES); i++) {
                Uri uri = clips == null ? data.getData() : clips.getItemAt(i).getUri();
                sources.add(source(getContentResolver(), uri));
            }
            page.load(sources, size > Engine.MAX_FILES);
        }
    }

    private static Engine.Source source(ContentResolver resolver, Uri uri) {
        return new Engine.Source() {
            public String name() throws IOException { return displayName(resolver, uri); }
            public InputStream open() throws IOException { return resolver.openInputStream(uri); }
        };
    }

    private static String displayName(ContentResolver resolver, Uri uri) throws IOException {
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) throw new IOException();
        try (Cursor c = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c == null || !c.moveToFirst() || c.isNull(0)) throw new IOException();
            return c.getString(0);
        }
    }

    private void build() {
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        String choice = prefs.getString("language", "auto");
        words = new Words(choice, Locale.getDefault());
        int index = Math.max(0, Arrays.asList(Words.CODES).indexOf(choice));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(WHITE);
        scroll.setFitsSystemWindows(true);
        scroll.setFillViewport(true);
        LinearLayout form = column();
        form.setFocusableInTouchMode(true);
        int edge = dp(Math.max(16, (getResources().getConfiguration().screenWidthDp - 560) / 2));
        form.setPadding(edge, dp(8), edge, dp(24));
        scroll.addView(form, MATCH_PARENT, WRAP_CONTENT);
        LinearLayout header = row();
        TextView title = label("CueParcel", 20, INK, true);
        title.setCompoundDrawablesWithIntrinsicBounds(R.drawable.icon, 0, 0, 0);
        title.setCompoundDrawablePadding(dp(8));
        Button language = button(words.options()[index] + "  ▾");
        language.setTextSize(14);
        language.setContentDescription(words.get(LANGUAGE) + ", " + words.options()[index]);
        language.setBackground(surface(WHITE, WHITE));
        language.setTextColor(BLUE);
        language.setOnClickListener(anchor -> {
            PopupMenu menu = new PopupMenu(this, anchor);
            String[] options = words.options();
            for (int i = 0; i < options.length; i++) menu.getMenu().add(0, i, i, options[i]);
            menu.setOnMenuItemClickListener(item -> {
                prefs.edit().putString("language", Words.CODES[item.getItemId()]).apply();
                build();
                return true;
            });
            menu.show();
        });
        if (getResources().getConfiguration().screenWidthDp / getResources().getConfiguration().fontScale < 300) {
            header.setOrientation(LinearLayout.VERTICAL);
            header.addView(title);
        } else header.addView(title, stretch());
        header.addView(language, WRAP_CONTENT, WRAP_CONTENT);
        add(form, header, 0);
        choose = button(words.get(CHOOSE));
        choose.setOnClickListener(v -> pick());
        add(form, choose, 16);
        add(form, label(words.get(HINT), 13, MUTED, false), 8);

        TextView units = label(words.get(OFFSET), 14, MUTED, true);
        add(form, units, 24);
        offset = new EditText(this);
        offset.setId(View.generateViewId());
        offset.setSaveEnabled(false);
        units.setLabelFor(offset.getId());
        offset.setInputType(InputType.TYPE_CLASS_NUMBER);
        offset.setImeOptions(EditorInfo.IME_ACTION_DONE);
        offset.setSingleLine();
        offset.setTextSize(20);
        offset.setTextColor(INK);
        offset.setText(page.offset);
        offset.setSelectAllOnFocus(true);
        offset.setMinHeight(dp(48));
        offset.setBackground(surface(LIGHT, LINE));
        offset.setPadding(dp(12), dp(6), dp(12), dp(6));
        offset.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                page.offset = s.toString();
                page.status = null;
                refresh();
            }
        });
        add(form, offset, 8);
        LinearLayout direction = row();
        earlier = button(words.get(EARLIER));
        later = button(words.get(LATER));
        earlier.setOnClickListener(v -> changeDirection(false));
        later.setOnClickListener(v -> changeDirection(true));
        direction.addView(earlier, stretch());
        direction.addView(new Space(this), dp(8), 1);
        direction.addView(later, stretch());
        add(form, direction, 8);
        summary = label("", 16, INK, true);
        summary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(form, summary, 24);
        notice = label("", 15, MUTED, false);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(form, notice, 8);
        export = button(words.get(EXPORT));
        export.setOnClickListener(v -> exportZip());
        add(form, export, 16);
        list = column();
        add(form, list, 16);
        setContentView(scroll);
        form.requestFocus();
        refresh();
    }

    private void changeDirection(boolean forward) {
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(offset.getWindowToken(), 0);
        offset.clearFocus();
        page.later = forward;
        page.status = null;
        refresh();
    }

    private void refresh() {
        boolean enabled = !page.busy();
        offset.setEnabled(enabled);
        style(earlier, enabled, !page.later);
        style(later, enabled, page.later);
        earlier.setSelected(!page.later);
        later.setSelected(page.later);
        earlier.setText((page.later ? "" : "✓ ") + words.get(EARLIER));
        later.setText((page.later ? "✓ " : "") + words.get(LATER));
        Engine.Preview result = page.preview();
        choose.setText(words.get(page.action(READ_FAILED)));
        export.setText(words.get(page.action(SAVE_FAILED)));
        style(choose, enabled, result.valid == 0);
        style(export, enabled && result.valid > 0, true);
        summary.setText(result.rows.isEmpty() ? words.get(FILES)
                : words.get(SUMMARY, result.valid, result.rows.size() - result.valid));
        Words.Key message = page.notice(result);
        notice.setVisibility(message == null ? View.GONE : View.VISIBLE);
        if (message != null) {
            notice.setTextColor(message == SUCCESS ? BLUE : message == EMPTY || !enabled ? MUTED : RED);
            notice.setText(words.get(message, page.saved));
        }
        list.removeAllViews();
        for (Engine.Row file : result.rows) {
            View rule = new View(this);
            rule.setBackgroundColor(LINE);
            list.addView(rule, MATCH_PARENT, 1);
            LinearLayout heading = row();
            String name = file.name.isEmpty() ? words.get(UNNAMED) : file.name;
            heading.addView(label(name, 15, INK, true), stretch());
            if (file.error == null) heading.addView(label("  " + words.get(CUES, file.count), 13, MUTED, false));
            add(list, heading, 12);
            TextView details;
            if (file.error == null) {
                details = label(file.before + " → " + file.after, 14, BLUE, false);
                details.setTypeface(Typeface.MONOSPACE);
                details.setTextDirection(View.TEXT_DIRECTION_LTR);
            } else details = label(words.get(SKIPPED, words.get(file.error)), 14, RED, false);
            details.setPadding(0, 0, 0, dp(12));
            add(list, details, 4);
        }
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private LinearLayout column() {
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        return group;
    }

    private LinearLayout row() {
        LinearLayout group = new LinearLayout(this);
        group.setGravity(Gravity.CENTER_VERTICAL);
        return group;
    }

    private LinearLayout.LayoutParams stretch() { return new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1); }

    private void add(LinearLayout group, View view, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(margin);
        group.addView(view, params);
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setTextLocale(words.locale());
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    private GradientDrawable fill(int color, int stroke, int width) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(4));
        shape.setColor(color);
        shape.setStroke(dp(width), stroke);
        return shape;
    }

    private StateListDrawable surface(int color, int stroke) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, fill(color == BLUE ? 0xff003a91 : 0xffc5dcff, BLUE, 2));
        states.addState(new int[]{android.R.attr.state_focused}, fill(color, color == BLUE ? INK : BLUE, 2));
        states.addState(new int[0], fill(color, stroke, 1));
        return states;
    }

    private Button button(String text) {
        Button view = new Button(this);
        view.setTextLocale(words.locale());
        view.setText(text);
        view.setTextSize(15);
        view.setAllCaps(false);
        view.setMinHeight(dp(48));
        view.setMinWidth(dp(48));
        view.setPadding(dp(8), dp(6), dp(8), dp(6));
        view.setStateListAnimator(null);
        return view;
    }

    private void style(Button button, boolean enabled, boolean primary) {
        int background = !enabled ? LIGHT : primary ? BLUE : WHITE;
        button.setEnabled(enabled);
        button.setTextColor(!enabled ? MUTED : primary ? WHITE : BLUE);
        button.setBackground(surface(background, primary || !enabled ? background : LINE));
    }
}
