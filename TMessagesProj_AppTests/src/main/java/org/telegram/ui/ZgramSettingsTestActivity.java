package org.telegram.ui;

import android.app.Activity;
import android.os.Bundle;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

/** Hosts Zgram settings in the test app without opening onboarding or requesting a login. */
public final class ZgramSettingsTestActivity extends Activity {
    INavigationLayout navigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ApplicationLoader.postInitApplication();
        AndroidUtilities.checkDisplaySize(this, getResources().getConfiguration());
        AndroidUtilities.fillStatusBarHeight(this, false);
        Theme.createCommonChatResources();
        Theme.createDialogsResources(this);
        navigation = INavigationLayout.newLayout(this, false);
        navigation.setFragmentStack(new ArrayList<>());
        setContentView(navigation.getView());
        navigation.addFragmentToStack(new ZgramPowerUserActivity());
        navigation.showLastFragment();
    }
}
