package org.telegram.ui;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.zgram.ZgramOwnGroupMessages;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.lang.ref.WeakReference;

final class ZgramGroupActions {
    private ZgramGroupActions() {}

    static boolean canDeleteMyMessages(int account, TLRPC.Chat group) {
        return ZgramOwnGroupMessages.canDelete(group) && !MessagesController.getInstance(account).isFrozen();
    }

    static void confirmDeleteMyMessages(BaseFragment fragment, TLRPC.Chat group, TLRPC.ChatFull info) {
        final int account = fragment.getCurrentAccount();
        if (!canDeleteMyMessages(account, group) || fragment.getParentActivity() == null) return;
        if (ZgramOwnGroupMessages.isRunning(account, group.id)) {
            showResult(fragment, R.string.ZgramDeleteMyMessagesBusy);
            return;
        }

        final WeakReference<BaseFragment> source = new WeakReference<>(fragment);
        new AlertDialog.Builder(fragment.getContext(), fragment.getResourceProvider())
                .setTitle(getString(R.string.ZgramDeleteMyMessages))
                .setMessage(formatString(ChatObject.isForum(group) ? R.string.ZgramDeleteMyMessagesConfirmForum
                        : R.string.ZgramDeleteMyMessagesConfirm, group.title))
                .setPositiveButton(getString(R.string.Delete), (dialog, which) -> {
                    BaseFragment parent = source.get();
                    if (parent == null || parent.getParentActivity() == null || !canDeleteMyMessages(account, group)) return;
                    if (ZgramOwnGroupMessages.start(account, group, info, result -> {
                        BaseFragment screen = source.get();
                        if (screen == null || screen.getParentActivity() == null) return;
                        int message;
                        switch (result) {
                            case DELETED: message = R.string.ZgramDeleteMyMessagesDone; break;
                            case EMPTY: message = R.string.ZgramDeleteMyMessagesEmpty; break;
                            case PARTIAL: message = R.string.ZgramDeleteMyMessagesPartial; break;
                            default: message = R.string.ZgramDeleteMyMessagesFailed; break;
                        }
                        showResult(screen, message);
                    })) {
                        showResult(parent, R.string.ZgramDeleteMyMessagesBusy);
                    }
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .makeRed(AlertDialog.BUTTON_POSITIVE)
                .show();
    }

    private static void showResult(BaseFragment fragment, int message) {
        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.chats_infotip, getString(message)).show();
    }
}
