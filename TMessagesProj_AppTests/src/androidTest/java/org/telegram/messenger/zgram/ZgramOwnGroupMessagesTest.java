package org.telegram.messenger.zgram;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.telegram.tgnet.TLRPC;

@RunWith(AndroidJUnit4.class)
public class ZgramOwnGroupMessagesTest {
    @Test
    public void deleteCandidatesMustBeOwnMessagesInTheExactGroupBeforeConfirmation() {
        TLRPC.TL_message message = new TLRPC.TL_message();
        message.id = 12;
        message.out = true;
        message.date = 99;
        message.from_id = new TLRPC.TL_peerUser();
        message.from_id.user_id = 5;
        message.peer_id = new TLRPC.TL_peerChannel();
        message.peer_id.channel_id = 32;
        assertTrue(ZgramOwnGroupMessages.isOwnMessage(message, 5, 100, 32, 32));
        assertFalse(ZgramOwnGroupMessages.isOwnMessage(message, 5, 100, 33, 33));
        assertFalse(ZgramOwnGroupMessages.isOwnMessage(message, 6, 100, 32, 32));
        assertFalse(ZgramOwnGroupMessages.isOwnMessage(message, 5, 98, 32, 32));
        message.out = false;
        assertFalse(ZgramOwnGroupMessages.isOwnMessage(message, 5, 100, 32, 32));
        message.out = true;
        message.from_id = new TLRPC.TL_peerChannel();
        message.from_id.channel_id = 32;
        assertFalse(ZgramOwnGroupMessages.isOwnMessage(message, 5, 100, 32, 32));
        message.from_id = new TLRPC.TL_peerUser();
        message.from_id.user_id = 5;
        message.peer_id = new TLRPC.TL_peerChat();
        message.peer_id.chat_id = 32;
        assertFalse(ZgramOwnGroupMessages.isOwnMessage(message, 5, 100, 32, 32));
        assertTrue(ZgramOwnGroupMessages.isOwnMessage(message, 5, 100, 32, 0));
    }
}
