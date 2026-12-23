package cueparcel;

import java.util.Locale;

public final class Words {
    public enum Key {
        AUTO("Automatic", "跟随系统", "跟隨系統", "自動"),
        LANGUAGE("Language", "语言", "語言", "言語"),
        CHOOSE("Choose SRT files", "选择 SRT 文件", "選擇 SRT 檔案", "SRT を選択"),
        EARLIER("Earlier", "提前", "提前", "早める"),
        LATER("Later", "延后", "延後", "遅らせる"),
        OFFSET("Milliseconds", "毫秒", "毫秒", "ミリ秒"),
        FILES("Files", "文件", "檔案", "ファイル"),
        EMPTY("Choose subtitles to preview the shift.", "选择字幕文件，预览时间变化。", "選擇字幕檔案，預覽時間變化。", "字幕を選ぶと変更前後の時刻を確認できます。"),
        HINT("UTF-8 · 64 files · 2 MiB each · 8 MiB total", "UTF-8 · 最多 64 个 · 每个 2 MiB · 共 8 MiB", "UTF-8 · 最多 64 個 · 每個 2 MiB · 共 8 MiB", "UTF-8 · 64 件まで · 各 2 MiB · 合計 8 MiB"),
        LOADING("Reading subtitles…", "正在读取字幕…", "正在讀取字幕…", "字幕を読み込み中…"),
        SAVING("Writing ZIP…", "正在写入 ZIP…", "正在寫入 ZIP…", "ZIP を保存中…"),
        INVALID("Enter 1 to 999999999 milliseconds.", "请输入 1 至 999999999 的整数毫秒值。", "請輸入 1 至 999999999 的整數毫秒值。", "1～999999999 の整数を入力してください。"),
        TOO_MANY("Choose up to 64 files.", "最多可选择 64 个文件。", "最多可選擇 64 個檔案。", "64 件以内で選び直してください。"),
        SUMMARY("%s ready · %s skipped", "可导出 %s 个 · 已跳过 %s 个", "可匯出 %s 個 · 已略過 %s 個", "保存可能 %s 件 · スキップ %s 件"),
        CUES("%s cues", "%s 条字幕", "%s 則字幕", "字幕 %s 件"),
        EXPORT("Export ZIP", "导出 ZIP", "匯出 ZIP", "ZIP を保存"),
        SUCCESS("Saved %s", "已保存 %s", "已儲存 %s", "%s を保存しました"),
        SAVE_FAILED("Couldn’t save. Try another folder.", "无法保存，请换个文件夹重试。", "無法儲存，請換個資料夾重試。", "保存できません。別のフォルダを選んでください。"),
        READ_FAILED("Can’t read file. Choose again.", "无法读取，请重新选择。", "無法讀取，請重新選擇。", "読み込めません。選び直してください。"),
        EXISTS("File exists. Choose a new name.", "文件已存在，请换个名称。", "檔案已存在，請換個名稱。", "同名のファイルがあります。別の名前を指定してください。"),
        RETRY("Try again", "重试", "重試", "再試行"),
        CANCEL("Cancel", "取消", "取消", "キャンセル"),
        OPEN("Open", "打开", "開啟", "開く"),
        SAVE("Save", "保存", "儲存", "保存"),
        ZIP("ZIP archive", "ZIP 压缩包", "ZIP 壓縮檔", "ZIP ファイル"),
        SRT("SRT subtitles", "SRT 字幕", "SRT 字幕", "SRT 字幕"),
        TYPE("Choose an .srt file", "请选择 .srt 文件", "請選擇 .srt 檔案", ".srt ファイルを選んでください"),
        UTF8("Invalid UTF-8", "不是有效的 UTF-8", "無效的 UTF-8", "UTF-8 形式ではありません"),
        MALFORMED("Invalid SRT structure", "SRT 格式错误", "SRT 格式錯誤", "SRT の形式が無効です"),
        TIME("Invalid cue time", "字幕时间无效", "字幕時間無效", "字幕の時刻が無効です"),
        NEGATIVE("Starts before zero", "开始时间早于零", "開始時間早於零", "開始時刻が負になります"),
        OVERFLOW("Ends past 99:59:59,999", "结束时间超过 99:59:59,999", "結束時間超過 99:59:59,999", "終了時刻が 99:59:59,999 を超えます"),
        LARGE("Exceeds 2 MiB", "超过 2 MiB", "超過 2 MiB", "2 MiB を超えています"),
        TOTAL("8 MiB batch limit", "超出总计 8 MiB 的限制", "超出合計 8 MiB 的限制", "合計 8 MiB の上限を超えます"),
        UNNAMED("Unnamed file", "未命名文件", "未命名檔案", "名前のないファイル"),
        SKIPPED("Skipped · %s", "已跳过 · %s", "已略過 · %s", "スキップ · %s"),
        DIRECTION("Shift direction", "移动方向", "移動方向", "調整方向"),
        ALL_FILES("All files", "所有文件", "所有檔案", "すべてのファイル"),
        FOLDER("Folder", "文件夹", "資料夾", "フォルダ");

        private final String[] translations;
        Key(String en, String hans, String hant, String ja) {
            translations = new String[]{en, hans, hant, ja};
        }
    }
    public static final String[] CODES = {"auto", "en", "zh-Hans", "zh-Hant", "ja"};
    private final int language;

    public Words(String choice, Locale system) {
        int index = java.util.Arrays.asList(CODES).indexOf(choice);
        if (index <= 0) {
            index = 1;
            if ("ja".equals(system.getLanguage())) index = 4;
            if ("zh".equals(system.getLanguage())) {
                boolean traditional = "Hant".equals(system.getScript()) ||
                        (!"Hans".equals(system.getScript()) && system.getCountry().matches("HK|TW|MO"));
                index = traditional ? 3 : 2;
            }
        }
        language = index;
    }
    public Locale locale() { return Locale.forLanguageTag(CODES[language]); }
    public String[] options() {
        return new String[]{get(Key.AUTO), "English", "简体中文", "繁體中文", "日本語"};
    }
    public String get(Key key, Object... values) {
        if (key == Key.CUES && language == 1 && values.length > 0 && Integer.valueOf(1).equals(values[0])) return "1 cue";
        String template = key.translations[language - 1];
        return values.length == 0 ? template : String.format(Locale.ROOT, template, values);
    }
}
