package org.telegram.messenger.kaven;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

/**
 * Kaven A/B polls on the reader's side (KAVEN.md, decision 7): each account sees one version of a versioned poll,
 * and the app hides the others.
 */
public final class KavenAbPolls {

    private KavenAbPolls() {
    }

    /** The tag of a versioned poll, or null for any other message. */
    public static KavenAbTag tagOf(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return null;
        }
        return tagOf(messageObject.messageOwner.media);
    }

    /** The tag of a versioned poll, or null. Any answer may carry it: an answer with media has server-chosen bytes. */
    public static KavenAbTag tagOf(TLRPC.MessageMedia media) {
        if (!(media instanceof TLRPC.TL_messageMediaPoll)) {
            return null;
        }
        TLRPC.Poll poll = ((TLRPC.TL_messageMediaPoll) media).poll;
        if (poll == null || poll.answers == null) {
            return null;
        }
        for (int a = 0, N = poll.answers.size(); a < N; a++) {
            TLRPC.PollAnswer answer = poll.answers.get(a);
            KavenAbTag tag = answer != null ? KavenAbTag.decode(answer.option) : null;
            if (tag != null) {
                return tag;
            }
        }
        return null;
    }

    /** True when the message is a version of a poll that this account is not assigned to see. */
    public static boolean isHiddenVersion(MessageObject messageObject, int account) {
        KavenAbTag tag = tagOf(messageObject);
        if (tag == null) {
            return false;
        }
        return tag.versionFor(UserConfig.getInstance(account).getClientUserId()) != tag.version;
    }
}
