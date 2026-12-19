package com.habittracker.app.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import androidx.room.InvalidationTracker;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.habittracker.app.reminders.ReminderScheduler;
import com.habittracker.app.widget.HabitWidgetProvider;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** A single paired user's Room cache and MySQL database. */
public final class MySqlSync {
    private static final String[] TABLES = {"habits", "habit_logs", "habit_schedules", "focus_presets", "focus_sessions"};
    private static final int LIMIT = 16 * 1024 * 1024;
    private static MySqlSync instance;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> pending;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Context context;
    private final AppDatabase db;
    private final SharedPreferences prefs;
    private volatile Runnable refresh;

    public static synchronized MySqlSync get(Context context) {
        if (instance == null) instance = new MySqlSync(context.getApplicationContext());
        return instance;
    }

    private MySqlSync(Context context) {
        this.context = context;
        db = AppDatabase.getInstance(context);
        prefs = context.getSharedPreferences("mysql_sync", Context.MODE_PRIVATE);
        db.getInvalidationTracker().addObserver(new InvalidationTracker.Observer(TABLES) {
            @Override public void onInvalidated(Set<String> tables) { schedule(2); }
        });
    }

    public void setRefresh(Runnable callback) { refresh = callback; }

    public synchronized void schedule(int seconds) {
        if (!prefs.contains("url")) return;
        if (pending != null) pending.cancel(false);
        pending = worker.schedule(this::sync, seconds, TimeUnit.SECONDS);
    }

    public Map<String, Object> status() {
        Map<String, Object> result = new HashMap<>();
        result.put("url", prefs.getString("url", ""));
        result.put("message", prefs.getString("message", "Stored on this phone"));
        result.put("last", prefs.getLong("last", 0));
        return result;
    }

    public void run(String url, String token, Consumer<Map<String, Object>> done) {
        worker.execute(() -> {
            if (url != null && url.isEmpty()) {
                prefs.edit().clear().commit();
            } else {
                if (url != null) {
                    if (!valid(url) || token == null || !token.matches("[a-zA-Z0-9_-]{32,128}")) {
                        main.post(() -> done.accept(Collections.singletonMap("error",
                                "Enter an HTTPS address or the USB address and a valid pairing key.")));
                        return;
                    }
                    if (!url.equals(prefs.getString("url", null)) ||
                            !token.equals(prefs.getString("key", null))) {
                        prefs.edit().clear().putString("url", url).putString("key", token).commit();
                    }
                }
                sync();
            }
            main.post(() -> done.accept(status()));
        });
    }

    private static boolean valid(String url) {
        try {
            URI uri = URI.create(url);
            return url.equals("http://127.0.0.1:8787") ||
                    ("https".equals(uri.getScheme()) && uri.getHost() != null &&
                     uri.getUserInfo() == null && uri.getQuery() == null && uri.getFragment() == null);
        } catch (IllegalArgumentException invalid) { return false; }
    }

    private static boolean empty(JSONObject data) throws Exception {
        for (String table : TABLES) if (data.getJSONArray(table).length() > 0) return false;
        return true;
    }

    private void sync() {
        if (!prefs.contains("url")) return;
        try {
            JSONObject remote = request(null);
            JSONObject local = db.runInTransaction((Callable<JSONObject>) this::snapshot);
            String localHash = hash(local);
            String remoteHash = hash(remote);
            String base = prefs.getString("base", null);
            if (!localHash.equals(remoteHash)) {
                boolean upload = base == null ? empty(remote)
                        : remoteHash.equals(base);
                boolean download = base == null ? empty(local)
                        : localHash.equals(base);
                if (upload) {
                    remoteHash = hash(request(local));
                    if (!localHash.equals(remoteHash)) throw new IOException();
                } else if (download && !empty(remote)) {
                    restore(localHash, remote);
                } else {
                    throw new SyncConflictException("Conflicting histories. Sync paused. Both copies are preserved.");
                }
            }
            prefs.edit().putString("base", remoteHash).putLong("last", System.currentTimeMillis())
                    .putString("message", "Synced with MySQL").commit();
        } catch (SyncConflictException conflict) {
            message(conflict.getMessage());
        } catch (Exception error) {
            message(error instanceof SecurityException ? "Pairing key rejected. Reconnect to retry."
                    : "Sync pending. Check your server connection. Changes are saved locally.");
            if (!(error instanceof SecurityException)) schedule(60);
        }
    }

    private void message(String value) { prefs.edit().putString("message", value).apply(); }

    private JSONObject snapshot() throws Exception {
        JSONObject data = new JSONObject().put("version", 5);
        for (String table : TABLES) {
            JSONArray rows = new JSONArray();
            try (Cursor cursor = db.getOpenHelper().getReadableDatabase()
                    .query("SELECT * FROM " + table + " ORDER BY id")) {
                while (cursor.moveToNext()) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < cursor.getColumnCount(); i++) {
                        Object value = cursor.isNull(i) ? JSONObject.NULL :
                                cursor.getType(i) == Cursor.FIELD_TYPE_INTEGER ?
                                        Long.valueOf(cursor.getLong(i)) : cursor.getString(i);
                        row.put(cursor.getColumnName(i), value);
                    }
                    rows.put(row);
                }
            }
            data.put(table, rows);
        }
        return data;
    }

    private static String hash(JSONObject data) throws Exception {
        if (data.getInt("version") != 5) throw new IOException();
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (String table : TABLES) {
            // Preserve the v4 baseline until the first focus row is added.
            if (table.startsWith("focus_") && data.getJSONArray(table).length() == 0) continue;
            digest.update(table.getBytes(StandardCharsets.UTF_8));
            JSONArray rows = data.getJSONArray(table);
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                JSONObject ordered = new JSONObject();
                TreeSet<String> keys = new TreeSet<>();
                Iterator<String> names = row.keys();
                while (names.hasNext()) keys.add(names.next());
                for (String key : keys) ordered.put(key, row.get(key));
                digest.update(ordered.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        return android.util.Base64.encodeToString(digest.digest(), android.util.Base64.NO_WRAP);
    }

    private void restore(String expected, JSONObject data) throws Exception {
        db.runInTransaction((Callable<Void>) () -> {
            JSONObject current = snapshot();
            if (!hash(current).equals(expected)) throw new IOException();
            SupportSQLiteDatabase sql = db.getOpenHelper().getWritableDatabase();
            sql.delete("focus_sessions", null, null);
            sql.delete("focus_presets", null, null);
            sql.delete("habits", null, null);
            for (String table : TABLES) {
                JSONArray rows = data.getJSONArray(table);
                try (Cursor columns = sql.query("SELECT * FROM " + table + " LIMIT 0")) {
                    for (int i = 0; i < rows.length(); i++) {
                        JSONObject row = rows.getJSONObject(i);
                        ContentValues values = new ContentValues();
                        for (String name : columns.getColumnNames()) {
                            Object value = row.get(name);
                            if (value == JSONObject.NULL) values.putNull(name);
                            else if (value instanceof Number) values.put(name, ((Number) value).longValue());
                            else values.put(name, (String) value);
                        }
                        sql.insert(table, SQLiteDatabase.CONFLICT_ABORT, values);
                    }
                }
            }
            if (!hash(snapshot()).equals(hash(data))) throw new IOException();
            return null;
        });
        new ReminderScheduler(context).reconcileReminders(new HabitRepository(db), new SettingsRepository(context));
        HabitWidgetProvider.requestRefresh(context);
        main.post(() -> { Runnable callback = refresh; if (callback != null) callback.run(); });
    }

    private String tag;

    private JSONObject request(JSONObject body) throws Exception {
        URL url = new URL(prefs.getString("url", "") + "/v1/habits");
        HttpURLConnection http = (HttpURLConnection) url.openConnection();
        try {
            http.setInstanceFollowRedirects(false);
            http.setConnectTimeout(8000);
            http.setReadTimeout(20000);
            http.setRequestProperty("Authorization", "Bearer " + prefs.getString("key", ""));
            if (body != null) {
                http.setRequestMethod("PUT");
                http.setRequestProperty("Content-Type", "application/json");
                http.setRequestProperty("If-Match", tag);
                http.setDoOutput(true);
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                if (bytes.length > LIMIT) throw new IOException();
                try (OutputStream out = http.getOutputStream()) { out.write(bytes); }
            }
            if (http.getResponseCode() == 401) throw new SecurityException();
            if (http.getResponseCode() != 200) throw new IOException();
            tag = http.getHeaderField("ETag");
            if (tag == null) throw new IOException();
            try (InputStream in = http.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (out.size() + count > LIMIT) throw new IOException();
                    out.write(buffer, 0, count);
                }
                return new JSONObject(out.toString("UTF-8"));
            }
        } finally { http.disconnect(); }
    }
}
