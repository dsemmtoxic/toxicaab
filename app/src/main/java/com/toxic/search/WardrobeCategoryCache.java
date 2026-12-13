package com.toxic.search;

import android.util.AtomicFile;
import android.util.LruCache;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Only catalogue categories are cached here. */
final class WardrobeCategoryCache {
    private static final long DAY = TimeUnit.DAYS.toMillis(1);
    private static final int MAX_FILE_BYTES = 8 * 1024 * 1024;
    private final File directory;
    private final LruCache<String, Entry> memory;

    WardrobeCategoryCache(File cacheDirectory, int maxMemoryCategories) {
        directory = new File(cacheDirectory, "wardrobe_index_v2");
        memory = new LruCache<>(maxMemoryCategories);
    }

    JSONObject get(String type) {
        Entry entry = memory.get(type);
        return entry != null && System.currentTimeMillis() < entry.expiresAt ? entry.category : null;
    }

    void put(String type, JSONObject category, boolean fresh) {
        long duration = fresh ? DAY : TimeUnit.MINUTES.toMillis(5);
        memory.put(type, new Entry(category, System.currentTimeMillis() + duration));
    }

    synchronized JSONObject read(String type, boolean freshOnly) {
        try {
            File file = fileFor(type);
            long size = file.length();
            long age = System.currentTimeMillis() - file.lastModified();
            if (size == 0 || size > MAX_FILE_BYTES || (freshOnly && (age < 0L || age >= DAY))) return null;
            JSONObject category = new JSONObject(new String(new AtomicFile(file).readFully(), StandardCharsets.UTF_8));
            return category.optJSONArray("items") != null ? category : null;
        } catch (Exception unavailable) {
            return null;
        }
    }

    synchronized void write(String type, JSONObject category) {
        if (ProfileTaskScope.isRequestCancelled()) return;
        if (!directory.isDirectory() && !directory.mkdirs()) return;
        AtomicFile file = new AtomicFile(fileFor(type));
        FileOutputStream output = null;
        try {
            output = file.startWrite();
            OutputStreamWriter writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
            writer.write(category.toString());
            writer.flush();
            if (ProfileTaskScope.isRequestCancelled() || output.getChannel().size() > MAX_FILE_BYTES) {
                file.failWrite(output);
            } else {
                file.finishWrite(output);
            }
        } catch (Exception unavailable) {
            if (output != null) file.failWrite(output);
        }
    }

    void clearMemory() {
        memory.evictAll();
    }

    private File fileFor(String type) {
        return new File(directory, type + ".json");
    }

    private static final class Entry {
        final JSONObject category;
        final long expiresAt;

        Entry(JSONObject category, long expiresAt) {
            this.category = category;
            this.expiresAt = expiresAt;
        }
    }
}
