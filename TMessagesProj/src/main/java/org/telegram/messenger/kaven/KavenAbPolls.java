package org.telegram.messenger.kaven;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;

/**
 * Kaven A/B polls on the reader's side (KAVEN.md, decision 7): each account sees one version of a versioned poll,
 * and the app hides the others. A version with a picture stays blurred until the reader taps it, and only then can
 * they vote. The tap and the vote are logged.
 */
public final class KavenAbPolls {

    private static final String PREFERENCES = "kaven_ab_polls";
    /** One JSON object per line, in the app's files folder: reveals and votes on versioned polls. */
    public static final String EVENTS_FILE = "kaven_ab_events.jsonl";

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

    /** True when the poll's question carries a picture or a video. */
    public static boolean hasPicture(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null || !(messageObject.messageOwner.media instanceof TLRPC.TL_messageMediaPoll)) {
            return false;
        }
        TLRPC.MessageMedia attached = ((TLRPC.TL_messageMediaPoll) messageObject.messageOwner.media).attached_media;
        return attached instanceof TLRPC.TL_messageMediaPhoto
            || attached instanceof TLRPC.TL_messageMediaDocument && MessageObject.isVideoDocument(attached.document);
    }

    public static boolean isRevealed(MessageObject messageObject, int account) {
        return preferences(account).contains(revealKey(messageObject));
    }

    /**
     * Blurred and locked: a versioned poll with a picture that this reader hasn't tapped yet. A poll already voted on,
     * or closed, is never locked.
     */
    public static boolean isVoteLocked(MessageObject messageObject, int account) {
        if (tagOf(messageObject) == null || !hasPicture(messageObject) || messageObject.isVoted()) {
            return false;
        }
        TLRPC.Poll poll = ((TLRPC.TL_messageMediaPoll) messageObject.messageOwner.media).poll;
        if (poll != null && poll.closed) {
            return false;
        }
        return !isRevealed(messageObject, account);
    }

    /** The reader tapped the blurred picture: remember it, so it stays revealed, and log it. */
    public static void markRevealed(MessageObject messageObject, int account) {
        if (isRevealed(messageObject, account)) {
            return;
        }
        final long now = System.currentTimeMillis();
        preferences(account).edit().putLong(revealKey(messageObject), now).apply();
        logEvent(account, "reveal", messageObject, tagOf(messageObject), -1, now);
    }

    /** Logs a vote (or, with no answers, a retracted vote) on a versioned poll. */
    public static void logVote(MessageObject messageObject, ArrayList<TLRPC.PollAnswer> answers, int account) {
        final KavenAbTag tag = tagOf(messageObject);
        if (tag == null) {
            return;
        }
        final long now = System.currentTimeMillis();
        if (answers == null || answers.isEmpty()) {
            logEvent(account, "unvote", messageObject, tag, -1, now);
            return;
        }
        for (int a = 0; a < answers.size(); a++) {
            KavenAbTag answerTag = answers.get(a) != null ? KavenAbTag.decode(answers.get(a).option) : null;
            logEvent(account, "vote", messageObject, tag, answerTag != null ? answerTag.answerIndex : -1, now);
        }
    }

    private static void logEvent(int account, String type, MessageObject messageObject, KavenAbTag tag, int answerIndex, long at) {
        final String line;
        try {
            JSONObject event = new JSONObject();
            event.put("type", type);
            event.put("at", at);
            event.put("user", UserConfig.getInstance(account).getClientUserId());
            event.put("dialog", messageObject.getDialogId());
            event.put("message", messageObject.getId());
            if (tag != null) {
                event.put("group", tag.groupId);
                event.put("question", tag.questionIndex);
                event.put("version", String.valueOf(tag.version));
            }
            if (answerIndex >= 0) {
                event.put("answer", answerIndex);
            }
            line = event.toString();
        } catch (Exception e) {
            FileLog.e(e);
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try (FileWriter writer = new FileWriter(new File(ApplicationLoader.getFilesDirFixed(), EVENTS_FILE), true)) {
                writer.write(line);
                writer.write('\n');
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private static SharedPreferences preferences(int account) {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFERENCES + account, Context.MODE_PRIVATE);
    }

    /**
     * Keyed by the poll's group and question, not the message ID: a poll that was just posted has a temporary ID
     * until the server confirms it, and a tap made in that moment must still count afterwards.
     */
    private static String revealKey(MessageObject messageObject) {
        KavenAbTag tag = tagOf(messageObject);
        if (tag != null) {
            return "revealed_" + messageObject.getDialogId() + "_" + tag.groupId + "_" + tag.questionIndex;
        }
        return "revealed_" + messageObject.getDialogId() + "_" + messageObject.getId();
    }
}
