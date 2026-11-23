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
import java.util.WeakHashMap;

/**
 * Kaven A/B polls on the reader's side (KAVEN.md, decision 7): each account sees one version of a versioned poll,
 * and the app hides the others. A version with a picture stays blurred until the reader taps it; a version with a
 * video has to be played to the end. Only then can they vote. The tap, the end of the clip and the vote are logged.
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

    /** Nothing stands between the reader and the vote. */
    public static final int LOCK_NONE = 0;
    /** The version's picture hasn't been tapped yet. */
    public static final int LOCK_PICTURE = 1;
    /** The version's video hasn't been played to the end yet. */
    public static final int LOCK_VIDEO = 2;

    private static TLRPC.MessageMedia attachedMedia(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null || !(messageObject.messageOwner.media instanceof TLRPC.TL_messageMediaPoll)) {
            return null;
        }
        return ((TLRPC.TL_messageMediaPoll) messageObject.messageOwner.media).attached_media;
    }

    /** True when the poll's question carries a picture. */
    public static boolean hasPicture(MessageObject messageObject) {
        return attachedMedia(messageObject) instanceof TLRPC.TL_messageMediaPhoto;
    }

    /** True when the poll's question carries a video. */
    public static boolean hasVideo(MessageObject messageObject) {
        TLRPC.MessageMedia attached = attachedMedia(messageObject);
        return attached instanceof TLRPC.TL_messageMediaDocument && MessageObject.isVideoDocument(attached.document);
    }

    public static boolean isRevealed(MessageObject messageObject, int account) {
        return preferences(account).contains(revealKey(messageObject));
    }

    public static boolean isWatched(MessageObject messageObject, int account) {
        return preferences(account).contains(watchedKey(messageObject));
    }

    /**
     * What still stands between this reader and the vote on a versioned poll: its picture not tapped yet, or its video
     * not played to the end yet. A poll already voted on, or closed, is never locked.
     */
    public static int lockReason(MessageObject messageObject, int account) {
        if (tagOf(messageObject) == null || messageObject.isVoted()) {
            return LOCK_NONE;
        }
        TLRPC.Poll poll = ((TLRPC.TL_messageMediaPoll) messageObject.messageOwner.media).poll;
        if (poll != null && poll.closed) {
            return LOCK_NONE;
        }
        if (hasPicture(messageObject)) {
            return isRevealed(messageObject, account) ? LOCK_NONE : LOCK_PICTURE;
        }
        if (hasVideo(messageObject)) {
            return isWatched(messageObject, account) ? LOCK_NONE : LOCK_VIDEO;
        }
        return LOCK_NONE;
    }

    public static boolean isVoteLocked(MessageObject messageObject, int account) {
        return lockReason(messageObject, account) != LOCK_NONE;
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

    /** The reader played the version's video to the end: remember it, so the vote stays unlocked, and log it. */
    public static void markWatched(MessageObject messageObject, int account) {
        if (isWatched(messageObject, account)) {
            return;
        }
        final long now = System.currentTimeMillis();
        preferences(account).edit().putLong(watchedKey(messageObject), now).apply();
        logEvent(account, "watched", messageObject, tagOf(messageObject), -1, now);
    }

    /**
     * The full-screen viewer plays a copy of the poll message that carries the video as its media, so the copy is
     * linked here to the poll it came from. Only on the UI thread.
     */
    private static final WeakHashMap<MessageObject, MessageObject> viewerSources = new WeakHashMap<>();
    private static final WeakHashMap<MessageObject, Long> viewerPositions = new WeakHashMap<>();

    public static void trackVideo(MessageObject viewerMessage, MessageObject pollMessage) {
        if (viewerMessage != null && tagOf(pollMessage) != null && hasVideo(pollMessage)) {
            viewerSources.put(viewerMessage, pollMessage);
        }
    }

    /**
     * Called as the viewer plays. Clips of up to 30 seconds loop instead of ending, so the end counts as reached when
     * the position comes within a quarter second of the end, or jumps back to the start from the clip's last fifth.
     */
    public static void onVideoProgress(MessageObject viewerMessage, long positionMs, long durationMs) {
        final MessageObject pollMessage = viewerMessage != null ? viewerSources.get(viewerMessage) : null;
        if (pollMessage == null || durationMs <= 0 || positionMs < 0) {
            return;
        }
        final Long last = viewerPositions.put(viewerMessage, positionMs);
        final boolean reachedEnd = positionMs >= durationMs - 250;
        final boolean wrapped = last != null && last >= durationMs * 4 / 5 && positionMs < last - 500;
        if (reachedEnd || wrapped) {
            markWatched(pollMessage, pollMessage.currentAccount);
        }
    }

    /** Called when the viewer's player ends a clip that doesn't loop. */
    public static void onVideoEnded(MessageObject viewerMessage) {
        final MessageObject pollMessage = viewerMessage != null ? viewerSources.get(viewerMessage) : null;
        if (pollMessage != null) {
            markWatched(pollMessage, pollMessage.currentAccount);
        }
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

    private static String watchedKey(MessageObject messageObject) {
        KavenAbTag tag = tagOf(messageObject);
        if (tag != null) {
            return "watched_" + messageObject.getDialogId() + "_" + tag.groupId + "_" + tag.questionIndex;
        }
        return "watched_" + messageObject.getDialogId() + "_" + messageObject.getId();
    }
}
