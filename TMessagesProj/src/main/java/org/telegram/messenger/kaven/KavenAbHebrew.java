package org.telegram.messenger.kaven;

import android.util.SparseArray;

import org.telegram.messenger.R;

import java.util.Locale;

/**
 * Built-in Hebrew translations for all Kaven A/B poll strings so switching Telegram's in-app language to Hebrew
 * (a cloud langpack that does not carry custom Kaven keys) translates every Kaven row, badge, preview, and results
 * screen immediately without falling back to English.
 */
public final class KavenAbHebrew {

    private static volatile SparseArray<String> strings;

    private KavenAbHebrew() {
    }

    public static boolean isHebrew(Locale locale, String langCode) {
        if (langCode != null) {
            String lower = langCode.toLowerCase(Locale.US);
            if (lower.equals("he") || lower.equals("iw") || lower.startsWith("he_") || lower.startsWith("he-")) {
                return true;
            }
        }
        if (locale != null) {
            String lang = locale.getLanguage();
            return "he".equalsIgnoreCase(lang) || "iw".equalsIgnoreCase(lang);
        }
        return false;
    }

    public static String get(int stringRes) {
        if (stringRes == 0) {
            return null;
        }
        SparseArray<String> map = strings;
        if (map == null) {
            synchronized (KavenAbHebrew.class) {
                map = strings;
                if (map == null) {
                    map = buildMap();
                    strings = map;
                }
            }
        }
        return map.get(stringRes);
    }

    private static SparseArray<String> buildMap() {
        SparseArray<String> m = new SparseArray<>(128);
        m.put(R.string.KavenPollVersions, "מבחן A/B");
        m.put(R.string.KavenPollVersionsInfo, "חלק קוראים באקראי בין גרסה A (ביקורת) לגרסה B (וריאנט) כדי לראות מה עובד טוב יותר.");
        m.put(R.string.KavenPollVersionBHint, "גרסה B: ניסוח חדש, תמונה או סרטון");
        m.put(R.string.KavenPollNeutralHint, "גרסה ניטרלית (אופציונלי)");
        m.put(R.string.KavenPollVersionsNoMedia, "בסקר מבחן A/B, רק לגרסאות יכולה להיות תמונה או סרטון. הסר אותם מהתשובה או כבה מבחן A/B.");
        m.put(R.string.KavenPollRevealHint, "הקש כדי לראות את התמונה");
        m.put(R.string.KavenPollRevealFirst, "הקש על התמונה תחילה, ואז הצבע.");
        m.put(R.string.KavenPollWithVersions, "סקר מבחן A/B");
        m.put(R.string.KavenPollVersionsPosted, "פורסמו %1$d גרסאות. חשבון זה רואה את גרסה %2$s.");
        m.put(R.string.KavenPollVersionsPostedNeutral, "פורסמו %1$d גרסאות. חשבון זה רואה את הגרסה הניטרלית.");
        m.put(R.string.KavenPollWatchHint, "צפה עד הסוף כדי להצביע");
        m.put(R.string.KavenPollWatchFirst, "צפה בסרטון עד הסוף, ואז הצבע.");
        m.put(R.string.KavenPollModeWording, "ניסוח");
        m.put(R.string.KavenPollModePicture, "תמונה");
        m.put(R.string.KavenPollModeVideo, "וידאו");
        m.put(R.string.KavenPollModeHintWording, "השווה שני ניסוחים לשאלה · אותן תשובות");
        m.put(R.string.KavenPollModeHintPicture, "השווה תמונות מטושטשות · נחשפות לפני ההצבעה");
        m.put(R.string.KavenPollModeHintVideo, "השווה סרטונים · נצפים עד הסוף לפני ההצבעה");
        m.put(R.string.KavenPollQuestionHeaderWording, "שאלות · A מול B");
        m.put(R.string.KavenPollQuestionHeaderShared, "שאלה משותפת");
        m.put(R.string.KavenPollVersionAWordingHint, "גרסה A (ביקורת) — כתוב את השאלה");
        m.put(R.string.KavenPollVersionBWordingHint, "גרסה B (וריאנט) — נסה ניסוח אחר");
        m.put(R.string.KavenPollVersionAPicture, "גרסה A · תמונת ביקורת");
        m.put(R.string.KavenPollVersionBPicture, "גרסה B · תמונת וריאנט");
        m.put(R.string.KavenPollNeutralPicture, "ניטרלית · תמונת בסיס");
        m.put(R.string.KavenPollVersionAVideo, "גרסה A · סרטון ביקורת");
        m.put(R.string.KavenPollVersionBVideo, "גרסה B · סרטון וריאנט");
        m.put(R.string.KavenPollNeutralVideo, "ניטרלית · סרטון בסיס");
        m.put(R.string.KavenPollPickPicture, "הקש לבחירת תמונה");
        m.put(R.string.KavenPollPickPictureOptional, "אופציונלי · הקש לבחירת תמונה");
        m.put(R.string.KavenPollPickVideo, "הקש לבחירת סרטון");
        m.put(R.string.KavenPollPickVideoOptional, "אופציונלי · הקש לבחירת סרטון");
        m.put(R.string.KavenPollPictureSelected, "תמונה נבחרה");
        m.put(R.string.KavenPollVideoSelected, "סרטון נבחר");
        m.put(R.string.KavenPollVersionsFooterWording, "הקוראים מחולקים באקראי בין שאלה A (ביקורת) לשאלה B (וריאנט) עם אותן אפשרויות תשובה.");
        m.put(R.string.KavenPollVersionsFooterPicture, "כל הגרסאות חולקות את השאלה והתשובות. התמונות נשארות מטושטשות עד להקשה; הוסף ניטרלית למדידת שיפור אמיתי.");
        m.put(R.string.KavenPollVersionsFooterVideo, "כל הגרסאות חולקות את השאלה והתשובות. יש לצפות בסרטון עד הסוף; הוסף ניטרלית למדידת שיפור אמיתי.");
        m.put(R.string.KavenPollPickPictureError, "בחר תמונה למבחן תמונה.");
        m.put(R.string.KavenPollPickVideoError, "בחר סרטון למבחן וידאו.");
        m.put(R.string.KavenPollVersionBWordingNeeded, "כתוב ניסוח עבור גרסה B.");
        m.put(R.string.KavenPollPicturesNeeded, "בחר תמונה גם לגרסה A וגם לגרסה B.");
        m.put(R.string.KavenPollVideosNeeded, "בחר סרטון גם לגרסה A וגם לגרסה B.");
        m.put(R.string.KavenPollWordingNoMedia, "במבחן ניסוח, הסר את התמונה או הסרטון מהשאלה, או עבור לתמונה או לווידאו.");
        m.put(R.string.KavenPollAnonymousTitle, "הצבעה אנונימית");
        m.put(R.string.KavenPollAnonymousInfo, "סקרים בערוץ לא מציגים מצביעים.");
        m.put(R.string.KavenPollAddQuestion, "הוסף שאלה");
        m.put(R.string.KavenPollExtraQuestionsInfo, "הקוראים עונים על שאלה אחת בכל פעם.");
        m.put(R.string.KavenPollQuestionHeader, "שאלה %1$d");
        m.put(R.string.KavenPollRemoveQuestion, "הסר");
        m.put(R.string.KavenPollFollowUpHint, "שאל שאלת המשך");
        m.put(R.string.KavenPollExtraOptionHint, "אפשרות %1$d");
        m.put(R.string.KavenPollExtraQuestionNeeded, "מלא את שאלה %1$d ולפחות 2 תשובות, או הסר אותה.");
        m.put(R.string.KavenPollQuestionOf, "שאלה %1$d מתוך %2$d");
        m.put(R.string.KavenPollQuestionNum, "שאלה %1$d");
        m.put(R.string.KavenPollMultiPosted, "פורסמו %1$d שאלות × %2$d גרסאות. חשבון זה רואה את גרסה %3$s.");
        m.put(R.string.KavenPollMultiPostedNeutral, "פורסמו %1$d שאלות × %2$d גרסאות. חשבון זה רואה את הגרסה הניטרלית.");
        m.put(R.string.KavenPollPreviewVersions, "תצוגה מקדימה למבחן A/B");
        m.put(R.string.KavenPollPreviewTitle, "תצוגה מקדימה");
        m.put(R.string.KavenPollPreviewVersionA, "גרסה A");
        m.put(R.string.KavenPollPreviewVersionB, "גרסה B");
        m.put(R.string.KavenPollPreviewNeutral, "ניטרלית");
        m.put(R.string.KavenPollPreviewResultsHidden, "התוצאות מוסתרות עד הסגירה");
        m.put(R.string.KavenPollPreviewWordingNote, "כל קורא רואה ניסוח אחד. התוצאות נשארות מוסתרות עד שהסקר נסגר.");
        m.put(R.string.KavenPollPreviewPictureNote, "תמונות נשלחות מטושטשות. הקש על התמונה למעלה כדי לבדוק את החשיפה.");
        m.put(R.string.KavenPollPreviewVideoNote, "יש לצפות בסרטון עד הסוף לפני ההצבעה. הקש על הסרטון למעלה כדי לבדוק פתיחה.");
        m.put(R.string.KavenPollPreviewFollowUpNote, "שאלת המשך זו מופיעה לאחר שהקורא עונה על השאלה הקודמת.");
        m.put(R.string.KavenPollPreviewWatched, "נצפה · ההצבעה נפתחה");
        m.put(R.string.KavenPollPreviewPost, "פרסם %1$d גרסאות");
        m.put(R.string.KavenPollPreviewPostMulti, "פרסם %1$d שאלות × %2$d גרסאות");
        m.put(R.string.KavenPollCompareVersions, "תוצאות A/B");
        m.put(R.string.KavenPollTabCompare, "השוואה");
        m.put(R.string.KavenPollResultsHeadline, "גרסה %1$s קיבלה %2$d נקודות יותר ב'%3$s' מגרסה %4$s, טווח %5$d עד %6$d.");
        m.put(R.string.KavenPollResultsTooClose, "צמוד מדי להכרעה.");
        m.put(R.string.KavenPollResultsTooCloseSub, "הפרש %1$s נק׳ ב'%2$s' (טווח 95%%: %3$s עד %4$s).");
        m.put(R.string.KavenPollResultsConfidenceNote, "רווח סמך 95%");
        m.put(R.string.KavenPollResultsClearWinner, "מנצח מובהק · ביטחון 95%");
        m.put(R.string.KavenPollResultsInconclusiveBadge, "צמוד מדי להכרעה");
        m.put(R.string.KavenPollResultsWinnerTag, "★ מנצח");
        m.put(R.string.KavenPollResultsLeadsOn, "גרסה %1$s מובילה ב'%2$s'");
        m.put(R.string.KavenPollResultsALeads, "A מובילה ←");
        m.put(R.string.KavenPollResultsBLeads, "→ B מובילה");
        m.put(R.string.KavenPollResultsModeAbsolute, "מוחלט (נק׳)");
        m.put(R.string.KavenPollResultsModeRelative, "יחסי (%)");
        m.put(R.string.KavenPollResultsRelativeLift, "שיפור יחסי של %1$s ב'%2$s'");
        m.put(R.string.KavenPollResultsSplitLabel, "חלוקה");
        m.put(R.string.KavenPollResultsRevealedShort, "נחשפו");
        m.put(R.string.KavenPollResultsWatchedShort, "נצפו");
        m.put(R.string.KavenPollResultsMarginShort, "טווח 95%");
        m.put(R.string.KavenPollResultsScrubHint, "גרור על הגרף לבדיקה לפי שעה");
        m.put(R.string.KavenPollResultsVotesCount, "%1$s הצבעות");
        m.put(R.string.KavenPollResultsRange, "%1$s עד %2$s");
        m.put(R.string.KavenPollResultsAnswersTitle, "תשובות לפי גרסה");
        m.put(R.string.KavenPollResultsAnswersSingle, "תשובות");
        m.put(R.string.KavenPollResultsVersusNeutral, "מול גרסה ניטרלית");
        m.put(R.string.KavenPollResultsVsNeutralRow, "גרסה %1$s מול ניטרלית");
        m.put(R.string.KavenPollResultsOverTime, "הצבעות לאורך זמן");
        m.put(R.string.KavenPollResultsByCountry, "לפי מדינה");
        m.put(R.string.KavenPollResultsByLanguage, "לפי שפה");
        m.put(R.string.KavenPollResultsTotalVotes, "סה״כ הצבעות");
        m.put(R.string.KavenPollResultsRevealedBeforeVote, "חשפו לפני ההצבעה");
        m.put(R.string.KavenPollResultsWatchedBeforeVote, "צפו לפני ההצבעה");
        m.put(R.string.KavenPollResultsShareOfTotal, "חלק מהסך");
        m.put(R.string.KavenPollResultsExport, "ייצוא תוצאות");
        m.put(R.string.KavenPollResultsExportTitle, "ייצוא תוצאות הסקר");
        m.put(R.string.KavenPollResultsExportCsv, "CSV (.csv)");
        m.put(R.string.KavenPollResultsExportCsvSub, "שורה לכל הצבעה, ללא שמות");
        m.put(R.string.KavenPollResultsExportExcel, "Excel (.xlsx)");
        m.put(R.string.KavenPollResultsExportExcelSub, "סיכום עם טווחים ושורות הצבעה");
        m.put(R.string.KavenPollResultsExportImage, "תמונת תוצאות (.png)");
        m.put(R.string.KavenPollResultsExportImageSub, "גרף השוואה מוכן לפרסום");
        m.put(R.string.KavenPollResultsExportFailed, "ייצוא התוצאות נכשל.");
        m.put(R.string.KavenPollResultsTestWording, "מבחן ניסוח");
        m.put(R.string.KavenPollResultsTestPicture, "מבחן תמונה");
        m.put(R.string.KavenPollResultsTestVideo, "מבחן וידאו");
        m.put(R.string.KavenPollResultsVersionsMeta, "%1$s · %2$d גרסאות · %3$s הצבעות");
        m.put(R.string.KavenPollResultsNoDelta, "צמוד מדי (%1$s עד %2$s)");
        m.put(R.string.KavenPollResultsPointsRange, "%1$s נק׳ (טווח %2$s עד %3$s)");
        m.put(R.string.KavenPollResultsFooter, "Kaven · תוצאות סקר A/B");
        return m;
    }
}
