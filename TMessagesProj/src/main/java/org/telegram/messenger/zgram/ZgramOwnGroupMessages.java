package org.telegram.messenger.zgram;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLMethod;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;

/** One explicit deletion operation for the signed-in user's messages in a group. */
public final class ZgramOwnGroupMessages {
    public enum Result { DELETED, EMPTY, PARTIAL, FAILED }

    private static final int PAGE_SIZE = 100;
    private static final int REQUEST_FLAGS = ConnectionsManager.RequestFlagFailOnServerErrors
            | ConnectionsManager.RequestFlagDoNotWaitFloodWait;
    // Starts and callbacks run on the UI thread.
    private static final HashSet<String> activeGroups = new HashSet<>();

    private ZgramOwnGroupMessages() {}

    public static boolean canDelete(TLRPC.Chat chat) {
        return ChatObject.isInChat(chat) && !ChatObject.isMonoForum(chat)
                && (chat instanceof TLRPC.TL_chat || ChatObject.isMegagroup(chat));
    }

    public static boolean isRunning(int account, long chatId) {
        return activeGroups.contains(account + ":" + chatId);
    }

    public static boolean start(int account, TLRPC.Chat chat, TLRPC.ChatFull full,
                                Utilities.Callback<Result> done) {
        long userId = UserConfig.getInstance(account).getClientUserId();
        if (!canDelete(chat) || userId <= 0) {
            done.run(Result.FAILED);
            return false;
        }
        String key = account + ":" + chat.id;
        if (!activeGroups.add(key)) return false;
        long migratedId = ChatObject.isChannel(chat) && full != null && full.id == chat.id
                ? full.migrated_from_chat_id : 0;
        new Operation(account, chat, migratedId, userId, key, done).search();
        return true;
    }

    static boolean matchesGroup(TLRPC.Message message, long chatId, long channelId) {
        return message.peer_id != null && (channelId != 0
                ? message.peer_id.channel_id == channelId : message.peer_id.chat_id == chatId);
    }

    static boolean isOwnMessage(TLRPC.Message message, long userId, int cutoff, long chatId, long channelId) {
        return message instanceof TLRPC.TL_message && message.id > 0 && message.out
                && message.from_id instanceof TLRPC.TL_peerUser && message.from_id.user_id == userId
                && message.date <= cutoff && matchesGroup(message, chatId, channelId)
                && DialogObject.getPeerDialogId(message.peer_id) == -chatId;
    }

    private static final class Operation {
        private final int account;
        private final TLRPC.Chat group;
        private final long userId;
        private final String key;
        private final Utilities.Callback<Result> done;
        private final MessagesController controller;
        private final ConnectionsManager connection;
        private final int cutoff;
        private final ArrayDeque<ArrayList<Integer>> batches = new ArrayDeque<>();
        private long chatId;
        private long migratedId;
        private long channelId;
        private int before;
        private boolean deleted;
        private boolean skipped;

        Operation(int account, TLRPC.Chat group, long migratedId, long userId,
                  String key, Utilities.Callback<Result> done) {
            this.account = account;
            this.group = group;
            this.chatId = group.id;
            this.channelId = ChatObject.isChannel(group) ? group.id : 0;
            this.migratedId = migratedId;
            this.userId = userId;
            this.key = key;
            this.done = done;
            controller = MessagesController.getInstance(account);
            connection = ConnectionsManager.getInstance(account);
            cutoff = connection.getCurrentTime();
        }

        private boolean isCurrentAccount() {
            return UserConfig.getInstance(account).getClientUserId() == userId;
        }

        private void search() {
            if (!isCurrentAccount()) {
                fail();
                return;
            }
            TLRPC.TL_messages_search request = new TLRPC.TL_messages_search();
            if (channelId != 0) {
                request.peer = MessagesController.getInputPeer(group);
            } else {
                TLRPC.TL_inputPeerChat peer = new TLRPC.TL_inputPeerChat();
                peer.chat_id = chatId;
                request.peer = peer;
            }
            request.q = "";
            request.from_id = new TLRPC.TL_inputPeerSelf();
            request.saved_reaction = null;
            request.filter = new TLRPC.TL_inputMessagesFilterEmpty();
            request.limit = PAGE_SIZE;
            request.max_id = before;
            request.max_date = cutoff;
            connection.sendRequestTyped(request, AndroidUtilities::runOnUIThread, (result, error) -> {
                if (error != null || result == null || result instanceof TLRPC.TL_messages_messagesNotModified
                        || !isCurrentAccount()) {
                    fail();
                } else {
                    received(result.messages);
                }
            }, REQUEST_FLAGS);
        }

        private void received(ArrayList<TLRPC.Message> messages) {
            if (messages.isEmpty()) {
                if (migratedId > 0) {
                    chatId = migratedId;
                    channelId = 0;
                    migratedId = 0;
                    before = 0;
                    search();
                } else {
                    finish(skipped ? Result.PARTIAL : deleted ? Result.DELETED : Result.EMPTY);
                }
                return;
            }
            int next = 0;
            ArrayList<Integer> ids = new ArrayList<>();
            for (TLRPC.Message message : messages) {
                if (message.id <= 0 || before != 0 && message.id >= before) continue;
                if (message.peer_id == null) {
                    if (next == 0 || message.id < next) next = message.id;
                    continue;
                }
                if (!matchesGroup(message, chatId, channelId)) continue;
                if (next == 0 || message.id < next) next = message.id;
                // Check sender and peer again even though the server search is scoped to self.
                if (!isOwnMessage(message, userId, cutoff, chatId, channelId)) continue;
                if ((channelId == 0 && (long) connection.getCurrentTime() - message.date > controller.revokeTimeLimit)
                        || !MessageObject.canDeleteMessage(account, false, message, channelId == 0 ? null : group)) {
                    skipped = true;
                } else if (!ids.contains(message.id)) {
                    ids.add(message.id);
                }
            }
            if (next == 0) {
                fail();
                return;
            }
            before = next;
            if (!ids.isEmpty()) batches.add(ids);
            deleteNext();
        }

        private void deleteNext() {
            if (!isCurrentAccount()) {
                fail();
                return;
            }
            ArrayList<Integer> ids = batches.pollFirst();
            if (ids == null) {
                search();
                return;
            }
            TLMethod<TLRPC.TL_messages_affectedMessages> request;
            if (channelId != 0) {
                TLRPC.TL_channels_deleteMessages deletion = new TLRPC.TL_channels_deleteMessages();
                deletion.channel = MessagesController.getInputChannel(group);
                deletion.id = ids;
                request = deletion;
            } else {
                TLRPC.TL_messages_deleteMessages deletion = new TLRPC.TL_messages_deleteMessages();
                deletion.revoke = true;
                deletion.id = ids;
                request = deletion;
            }
            connection.sendRequestTyped(request, AndroidUtilities::runOnUIThread, (result, error) -> {
                if (!isCurrentAccount()) {
                    fail();
                    return;
                } else if (error == null && result != null) {
                    controller.applyConfirmedMessageDeletion(userId, -chatId, channelId, ids, result);
                    deleted = true;
                } else if (error != null && isMessageError(error.text)) {
                    if (ids.size() == 1) {
                        skipped = true;
                    } else {
                        int middle = ids.size() / 2;
                        batches.addFirst(new ArrayList<>(ids.subList(middle, ids.size())));
                        batches.addFirst(new ArrayList<>(ids.subList(0, middle)));
                    }
                } else {
                    fail();
                    return;
                }
                deleteNext();
            }, REQUEST_FLAGS);
        }

        private static boolean isMessageError(String error) {
            return "MESSAGE_DELETE_FORBIDDEN".equals(error) || "MESSAGE_ID_INVALID".equals(error)
                    || "MSG_ID_INVALID".equals(error);
        }

        private void fail() {
            finish(deleted ? Result.PARTIAL : Result.FAILED);
        }

        private void finish(Result result) {
            activeGroups.remove(key);
            done.run(result);
        }
    }
}
