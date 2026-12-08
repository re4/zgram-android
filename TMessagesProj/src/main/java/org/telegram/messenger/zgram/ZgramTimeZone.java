package org.telegram.messenger.zgram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

public final class ZgramTimeZone {
    private static final String KEY = "zgramTimeZone";
    private static final Set<String> ZONES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(TimeZone.getAvailableIDs())));
    // Keep one choice for the life of the process so existing message-day indexes stay valid.
    private static volatile String activeId;

    private ZgramTimeZone() {}

    public static String savedId() {
        SharedPreferences preferences = preferences();
        if (preferences == null) return "";
        String id = preferences.getString(KEY, "");
        return ZONES.contains(id) ? id : "";
    }

    public static void save(String id) {
        if (!id.isEmpty() && !ZONES.contains(id)) {
            throw new IllegalArgumentException("Unknown time zone");
        }
        get();
        preferences().edit().putString(KEY, id).apply();
    }

    public static Set<String> zoneIds() {
        return ZONES;
    }

    public static TimeZone get() {
        String id = activeId;
        if (id == null && ApplicationLoader.applicationContext != null) {
            synchronized (ZgramTimeZone.class) {
                if (activeId == null) activeId = savedId();
                id = activeId;
            }
        }
        return id == null || id.isEmpty() ? TimeZone.getDefault() : TimeZone.getTimeZone(id);
    }

    public static ZoneId zoneId() {
        TimeZone zone = get();
        try {
            return ZoneId.of(zone.getID(), ZoneId.SHORT_IDS);
        } catch (DateTimeException e) {
            return ZoneOffset.ofTotalSeconds(zone.getOffset(System.currentTimeMillis()) / 1000);
        }
    }

    public static Calendar calendar() {
        return Calendar.getInstance(get());
    }

    private static SharedPreferences preferences() {
        Context context = ApplicationLoader.applicationContext;
        return context == null ? null : context.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
    }
}
