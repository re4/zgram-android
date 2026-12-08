package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.messenger.zgram.ZgramLocalData;
import org.telegram.messenger.zgram.ZgramSettings;
import org.telegram.messenger.zgram.ZgramTimeZone;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

public class ZgramPowerUserActivity extends ZgramSettingsActivity {

    private static final int ID_PALETTE = 1;
    private static final int ID_BOOKMARKS = 2;
    private static final int ID_ARCHIVE = 3;
    private static final int ID_CHAT_TOOLS = 4;
    private static final int ID_APPEARANCE = 5;
    private static final int ID_FOLDERS = 6;
    private static final int ID_DATA = 7;
    private static final int ID_UPDATES = 8;
    private static final int ID_PROFILE_INFO = 9;
    private static final int ID_DENSITY = 10;
    private static final int ID_WALLPAPER = 11;
    private static final int ID_TIME_ZONE = 12;
    private static final int ID_SWIPE_REPLY = 13;
    private static final int ID_DOUBLE_TAP = 14;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.ZgramPowerUserTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final ZgramLocalData data = ZgramLocalData.get(currentAccount);
        final int bookmarks = data.bookmarkCount();
        final int archived = data.archiveCount();
        final String stats = LocaleController.formatString(
                R.string.ZgramPowerUserStats,
                bookmarks,
                archived,
                AndroidUtilities.formatFileSize(data.storageSize()));

        items.add(UItem.asHeader(getString(R.string.ZgramPowerUserAppearance)));
        items.add(setting(ID_APPEARANCE, IconBackgroundColors.PURPLE, R.drawable.msg_theme,
                getString(R.string.SettingsChat), getString(R.string.ZgramPowerUserAppearanceDetail), null));
        items.add(setting(ID_WALLPAPER, IconBackgroundColors.CYAN, R.drawable.msg_background,
                getString(R.string.ChatBackground), null, null));
        items.add(setting(ID_DENSITY, IconBackgroundColors.BLUE, R.drawable.settings_chat,
                getString(R.string.ZgramLayoutDensity), null,
                getString(SharedConfig.zgramCompactChatList ? R.string.ZgramLayoutCompact : R.string.ZgramLayoutComfortable)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.ZgramPowerUserMessageActions)));
        items.add(UItem.asCheck(ID_SWIPE_REPLY, getString(R.string.SwipeToReplyHint)).setChecked(ZgramSettings.swipeToReply()));
        items.add(UItem.asCheck(ID_DOUBLE_TAP, getString(R.string.ZgramDoubleTapReaction)).setChecked(ZgramSettings.doubleTapReaction()));
        items.add(UItem.asCheck(ID_PROFILE_INFO, getString(R.string.ZgramShowProfileInfo)).setChecked(ZgramSettings.showProfileInfo()));
        items.add(UItem.asShadow(getString(R.string.ZgramProfileInfoAbout)));

        items.add(UItem.asHeader(getString(R.string.ZgramPowerUserTools)));
        items.add(setting(ID_PALETTE, IconBackgroundColors.BLUE, R.drawable.msg_search,
                getString(R.string.ZgramCommandPaletteTitle), getString(R.string.ZgramPaletteShortcut), null));
        items.add(setting(ID_TIME_ZONE, IconBackgroundColors.CYAN, R.drawable.msg_autodelete,
                getString(R.string.ZgramLarpZone), ZgramTimeZoneActivity.zoneName(ZgramTimeZone.savedId()), null));
        items.add(setting(ID_CHAT_TOOLS, IconBackgroundColors.PURPLE, R.drawable.msg_settings,
                getString(R.string.ZgramChatTools), null, null));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.ZgramCommandPaletteLocalData)));
        items.add(setting(ID_ARCHIVE, IconBackgroundColors.GREEN, R.drawable.msg_archive,
                getString(R.string.ZgramLocalArchiveTitle), null, Integer.toString(archived)));
        items.add(setting(ID_BOOKMARKS, IconBackgroundColors.ORANGE, R.drawable.msg_fave,
                getString(R.string.ZgramLocalBookmarksTitle), null, Integer.toString(bookmarks)));
        items.add(UItem.asShadow(stats));

        items.add(UItem.asHeader(getString(R.string.ZgramPowerUserShortcuts)));
        items.add(setting(ID_FOLDERS, IconBackgroundColors.BLUE_ALT, R.drawable.settings_folders,
                getString(R.string.SettingsFolders), null, null));
        items.add(setting(ID_DATA, IconBackgroundColors.BLUE_DEEP, R.drawable.settings_data,
                getString(R.string.DataSettings), null, null));
        items.add(setting(ID_UPDATES, IconBackgroundColors.CYAN, R.drawable.msg_channel,
                getString(R.string.ZgramOfficialUpdates), null, "@zgram_io"));
        items.add(UItem.asShadow(getString(R.string.ZgramPowerUserFooter)));
    }

    private static UItem setting(int id, IconBackgroundColors color, int icon, CharSequence title, CharSequence subtitle, CharSequence value) {
        return SettingsActivity.SettingCell.Factory.of(id, color.top, color.bottom, icon, title, subtitle, value);
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_PALETTE) {
            presentFragment(new ZgramCommandPaletteActivity());
        } else if (item.id == ID_BOOKMARKS) {
            presentFragment(new ZgramBookmarksActivity());
        } else if (item.id == ID_ARCHIVE) {
            presentFragment(new ZgramArchiveActivity());
        } else if (item.id == ID_CHAT_TOOLS) {
            new AlertDialog.Builder(getContext(), getResourceProvider())
                    .setTitle(getString(R.string.ZgramChatTools))
                    .setMessage(getString(R.string.ZgramChatToolsHowTo))
                    .setPositiveButton(getString(R.string.OK), null)
                    .show();
        } else if (item.id == ID_APPEARANCE) {
            presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
        } else if (item.id == ID_WALLPAPER) {
            presentFragment(new WallpapersListActivity(WallpapersListActivity.TYPE_ALL));
        } else if (item.id == ID_DENSITY) {
            new AlertDialog.Builder(getContext(), getResourceProvider())
                    .setTitle(getString(R.string.ZgramLayoutDensity))
                    .setItems(new CharSequence[] {
                            getString(R.string.ZgramLayoutComfortable), getString(R.string.ZgramLayoutCompact)
                    }, (dialog, which) -> {
                        SharedConfig.setZgramCompactChatList(which == 1);
                        listView.adapter.update(true);
                    })
                    .show();
        } else if (item.id == ID_TIME_ZONE) {
            presentFragment(new ZgramTimeZoneActivity());
        } else if (item.id == ID_FOLDERS) {
            presentFragment(new FiltersSetupActivity());
        } else if (item.id == ID_DATA) {
            presentFragment(new DataSettingsActivity());
        } else if (item.id == ID_UPDATES) {
            Browser.openUrl(getContext(), "https://t.me/zgram_io");
        } else if (item.id == ID_PROFILE_INFO) {
            ZgramSettings.setShowProfileInfo(!ZgramSettings.showProfileInfo());
            listView.adapter.update(true);
        } else if (item.id == ID_SWIPE_REPLY) {
            ZgramSettings.setSwipeToReply(!ZgramSettings.swipeToReply());
            listView.adapter.update(true);
        } else if (item.id == ID_DOUBLE_TAP) {
            ZgramSettings.setDoubleTapReaction(!ZgramSettings.doubleTapReaction());
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null) {
            listView.adapter.update(true);
        }
    }
}
