package com.habittracker.app.bridge;

import com.habittracker.app.data.db.FocusDao;
import com.habittracker.app.data.db.FocusPreset;
import com.habittracker.app.data.db.FocusSession;
import io.flutter.plugin.common.MethodCall;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FocusBridge {
    public static Object handle(FocusDao dao, MethodCall call) {
        List<Map<String, Object>> rows = new ArrayList<>();
        String action = call.argument("action");
        switch (action) {
            case "save":
                FocusPreset p = new FocusPreset();
                p.mode = call.argument("mode");
                p.minutes = number(call, "minutes", 180);
                p.rest = number(call, "rest", 180);
                p.longRest = flag(call, "longRest");
                p.autoNext = flag(call, "autoNext");
                p.fullOnly = flag(call, "fullOnly");
                p.id = p.mode + "-" + p.minutes + "-" + p.rest + "-" + p.longRest + p.autoNext + p.fullOnly;
                dao.save(p);
                return null;
            case "remove":
                dao.remove(call.argument("id"));
                return null;
            case "record":
                FocusSession s = new FocusSession();
                s.id = UUID.randomUUID().toString();
                s.mode = call.argument("mode");
                s.label = call.argument("label");
                s.seconds = number(call, "seconds", Integer.MAX_VALUE);
                s.ended = number(call, "ended", Long.MAX_VALUE);
                dao.save(s);
                return null;
            case "presets":
                for (FocusPreset preset : dao.presets()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", preset.id);
                    row.put("mode", preset.mode);
                    row.put("minutes", preset.minutes);
                    row.put("rest", preset.rest);
                    row.put("longRest", preset.longRest != 0);
                    row.put("autoNext", preset.autoNext != 0);
                    row.put("fullOnly", preset.fullOnly != 0);
                    rows.add(row);
                }
                return rows;
            case "history":
                for (FocusSession session : dao.history()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("mode", session.mode);
                    row.put("label", session.label);
                    row.put("seconds", session.seconds);
                    row.put("ended", session.ended);
                    rows.add(row);
                }
                return rows;
            default:
                throw new IllegalArgumentException("Unknown focus action");
        }
    }

    private static long number(MethodCall call, String key, long max) {
        Number value = call.argument(key);
        if (value.longValue() < 1 || value.longValue() > max) throw new IllegalArgumentException(key);
        return value.longValue();
    }

    private static long flag(MethodCall call, String key) {
        return Boolean.TRUE.equals(call.argument(key)) ? 1 : 0;
    }
}
