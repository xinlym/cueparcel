package cueparcel;

import android.os.Handler;
import android.os.Looper;
import java.util.*;
import static cueparcel.Words.Key.*;

final class Session {
    boolean later = true;
    Words.Key status;
    String offset = "1500";
    Engine.Batch batch = new Engine.Batch();
    Runnable changed;

    Words.Key action(Words.Key failure) {
        if (status == failure) return RETRY;
        return failure == READ_FAILED ? CHOOSE : EXPORT;
    }

    static String newName() {
        return "CueParcel-" + UUID.randomUUID() + ".zip";
    }

    boolean busy() { return status == LOADING || status == SAVING; }

    Engine.Preview preview() {
        return (status == LOADING ? new Engine.Batch() : batch).preview(offset, later);
    }

    Words.Key notice(Engine.Preview result) {
        if (status != null) return status;
        if (result.error != null) return result.error;
        return result.rows.isEmpty() ? EMPTY : null;
    }

    void finish(Words.Key message) {
        status = message;
        if (changed != null) changed.run();
    }

    void load(List<Engine.Source> sources, boolean excess) {
        finish(LOADING);
        new Thread(() -> {
            Engine.Batch result = Engine.load(sources, excess);
            new Handler(Looper.getMainLooper()).post(() -> {
                batch = result;
                finish(null);
            });
        }, "Read SRT").start();
    }

    private Engine.Batch pending;
    private String pendingOffset;
    private boolean pendingLater;

    boolean beginExport() {
        if (busy() || pending != null || preview().valid == 0) return false;
        pending = batch;
        pendingOffset = offset;
        pendingLater = later;
        return true;
    }

    Engine.Preview takeExport() {
        Engine.Batch previous = pending;
        pending = null;
        if (busy() || previous != batch || !offset.equals(pendingOffset) || pendingLater != later) return null;
        return preview();
    }

    String saved;
    interface Archive { String write() throws java.io.IOException; }

    void save(Archive archive) {
        finish(SAVING);
        new Thread(() -> {
            Handler main = new Handler(Looper.getMainLooper());
            try {
                String name = archive.write();
                main.post(() -> {
                    saved = name;
                    finish(SUCCESS);
                });
            } catch (java.io.IOException | RuntimeException failure) {
                main.post(() -> finish(SAVE_FAILED));
            }
        }, "Export ZIP").start();
    }
}
