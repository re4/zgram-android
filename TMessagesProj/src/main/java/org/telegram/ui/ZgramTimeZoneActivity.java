package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.zgram.ZgramTimeZone;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Locale;
import java.util.TimeZone;

final class ZgramTimeZoneActivity extends ZgramSearchableActivity {
    private static final int ID_DEVICE = 1;
    private static final int ID_ZONE = 2;
    private final ArrayList<String> zones = new ArrayList<>();

    ZgramTimeZoneActivity() {
        for (String id : ZgramTimeZone.zoneIds()) {
            if (id.contains("/") && !id.startsWith("Etc/") && !id.startsWith("SystemV/")) {
                zones.add(id);
            }
        }
        zones.add("UTC");
        zones.sort(Collator.getInstance(LocaleController.getInstance().getCurrentLocale()));
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.ZgramLarpZone);
    }

    @Override
    protected CharSequence searchHint() {
        return getString(R.string.ZgramLarpZoneSearch);
    }

    static String zoneName(String id) {
        return id.isEmpty() ? getString(R.string.ZgramLarpZoneDevice) : id.replace('_', ' ');
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        String selected = ZgramTimeZone.savedId();
        String query = query().trim().toLowerCase(Locale.ROOT);
        if (TextUtils.isEmpty(query)) {
            items.add(UItem.asRadio(ID_DEVICE, getString(R.string.ZgramLarpZoneDevice)).setChecked(selected.isEmpty()));
            items.add(UItem.asShadow(getString(R.string.ZgramLarpZoneAbout)));
        }
        long now = System.currentTimeMillis();
        int count = 0;
        for (String id : zones) {
            String name = zoneName(id);
            TimeZone zone = TimeZone.getTimeZone(id);
            int minutes = zone.getOffset(now) / 60000;
            String offset = String.format(Locale.ROOT, "UTC%s%02d:%02d",
                    minutes < 0 ? "−" : "+", Math.abs(minutes) / 60, Math.abs(minutes) % 60);
            if (!query.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(query)
                    && !id.toLowerCase(Locale.ROOT).contains(query)
                    && !offset.toLowerCase(Locale.ROOT).replace('−', '-').contains(query)) {
                continue;
            }
            UItem item = UItem.asRadio(ID_ZONE, name, offset).setChecked(id.equals(selected));
            item.object = id;
            items.add(item);
            count++;
        }
        if (count == 0) items.add(UItem.asShadow(getString(R.string.SearchEmptyViewTitle)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id != ID_DEVICE && item.id != ID_ZONE) return;
        String id = item.id == ID_DEVICE ? "" : (String) item.object;
        if (!id.equals(ZgramTimeZone.savedId())) {
            ZgramTimeZone.save(id);
            listView.adapter.update(true);
            BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check,
                    getString(R.string.ZgramLarpZoneRestart)).show();
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
