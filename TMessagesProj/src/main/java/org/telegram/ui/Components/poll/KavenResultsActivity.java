package org.telegram.ui.Components.poll;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.kaven.KavenAbResults;
import org.telegram.messenger.kaven.KavenAbTag;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Owner-only A/B poll results screen with Compare and per-version tabs, 95% confidence ranges,
 * votes over time chart, country/language breakdowns, and CSV / Excel (.xlsx) / PNG exports.
 */
public class KavenResultsActivity extends BaseFragment {

    private static final int MENU_EXPORT = 1;

    private static final int COLOR_A = 0xFF2AABEE;
    private static final int COLOR_B = 0xFF2ECC71;
    private static final int COLOR_N = 0xFF8E99A4;

    private final MessageObject anchorMessage;
    private final String channelTitle;

    private KavenAbResults.Report report;
    private int selectedQuestionIndex = 0;
    private int selectedTabIndex = 0; // 0 = Compare, 1 = A, 2 = B, 3 = N

    private FrameLayout rootLayout;
    private ProgressBar loadingSpinner;
    private ScrollView scrollView;
    private LinearLayout contentContainer;
    private HorizontalScrollView questionBarScroll;
    private LinearLayout questionChipsRow;
    private LinearLayout tabsRow;
    private LinearLayout bodyContainer;

    public KavenResultsActivity(MessageObject anchorMessage, String channelTitle) {
        this.anchorMessage = anchorMessage;
        this.channelTitle = channelTitle != null ? channelTitle : "";
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString(R.string.KavenPollCompareVersions));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_EXPORT) {
                    showExportSheet();
                }
            }
        });

        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(MENU_EXPORT, R.drawable.msg_share);

        rootLayout = new FrameLayout(context);
        rootLayout.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));

        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setVisibility(View.GONE);
        rootLayout.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        contentContainer = new LinearLayout(context);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(12), dp(10), dp(12), dp(24));
        scrollView.addView(contentContainer, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        // Optional multi-question switcher
        questionBarScroll = new HorizontalScrollView(context);
        questionBarScroll.setFillViewport(true);
        questionBarScroll.setHorizontalScrollBarEnabled(false);
        questionBarScroll.setVisibility(View.GONE);
        questionChipsRow = new LinearLayout(context);
        questionChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        questionChipsRow.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        questionBarScroll.addView(questionChipsRow, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        contentContainer.addView(questionBarScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        // Segmented tab bar (Compare | Version A | Version B [| Neutral])
        tabsRow = new LinearLayout(context);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setPadding(dp(3), dp(3), dp(3), dp(3));
        GradientDrawable tabsBg = new GradientDrawable();
        tabsBg.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
        tabsBg.setCornerRadius(dp(12));
        tabsRow.setBackground(tabsBg);
        contentContainer.addView(tabsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        bodyContainer = new LinearLayout(context);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.addView(bodyContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        loadingSpinner = new ProgressBar(context);
        rootLayout.addView(loadingSpinner, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

        KavenAbResults.loadReport(currentAccount, anchorMessage, channelTitle, loaded -> {
            if (getParentActivity() == null) {
                return;
            }
            loadingSpinner.setVisibility(View.GONE);
            if (loaded == null || loaded.questions.isEmpty()) {
                finishFragment();
                return;
            }
            report = loaded;
            KavenAbTag anchorTag = org.telegram.messenger.kaven.KavenAbPolls.tagOf(anchorMessage);
            if (anchorTag != null) {
                for (int i = 0; i < report.questions.size(); i++) {
                    if (report.questions.get(i).questionIndex == anchorTag.questionIndex) {
                        selectedQuestionIndex = i;
                        break;
                    }
                }
            }
            scrollView.setVisibility(View.VISIBLE);
            rebuildQuestionChips();
            rebuildTabs();
            rebuildBody();
        });

        fragmentView = rootLayout;
        return fragmentView;
    }

    private void rebuildQuestionChips() {
        Context ctx = getParentActivity();
        if (ctx == null || report == null) {
            return;
        }
        if (report.questions.size() <= 1) {
            questionBarScroll.setVisibility(View.GONE);
            return;
        }
        questionBarScroll.setVisibility(View.VISIBLE);
        questionChipsRow.removeAllViews();
        int accent = getThemedColor(Theme.key_featuredStickers_addButton);
        int cardBg = getThemedColor(Theme.key_windowBackgroundWhite);
        int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);

        final int qCount = report.questions.size();
        for (int k = 0; k < qCount; k++) {
            final int idx = LocaleController.isRTL ? (qCount - 1 - k) : k;
            boolean active = idx == selectedQuestionIndex;
            TextView chip = new TextView(ctx);
            chip.setText(LocaleController.formatString(R.string.KavenPollQuestionNum, report.questions.get(idx).questionIndex + 1));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            chip.setTypeface(AndroidUtilities.bold());
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            chip.setTextColor(active ? 0xFFFFFFFF : textColor);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? accent : cardBg);
            bg.setCornerRadius(dp(16));
            chip.setBackground(bg);
            chip.setOnClickListener(v -> {
                if (selectedQuestionIndex != idx) {
                    selectedQuestionIndex = idx;
                    rebuildQuestionChips();
                    rebuildTabs();
                    rebuildBody();
                }
            });
            LinearLayout.LayoutParams lp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                LocaleController.isRTL ? (k == 0 ? 0 : 8) : 0, 0, LocaleController.isRTL ? 0 : (k == qCount - 1 ? 0 : 8), 0);
            questionChipsRow.addView(chip, lp);
        }
    }

    private void rebuildTabs() {
        Context ctx = getParentActivity();
        if (ctx == null || report == null) {
            return;
        }
        KavenAbResults.QuestionReport qr = report.questions.get(selectedQuestionIndex);
        int tabCount = 1 + qr.versions.size();
        if (selectedTabIndex >= tabCount) {
            selectedTabIndex = 0;
        }
        tabsRow.removeAllViews();
        int accent = getThemedColor(Theme.key_featuredStickers_addButton);
        int muted = getThemedColor(Theme.key_windowBackgroundWhiteGrayText);

        for (int k = 0; k < tabCount; k++) {
            final int idx = LocaleController.isRTL ? (tabCount - 1 - k) : k;
            boolean active = idx == selectedTabIndex;
            String title;
            if (idx == 0) {
                title = LocaleController.getString(R.string.KavenPollTabCompare);
            } else {
                char v = qr.versions.get(idx - 1).version;
                title = versionDisplayName(v);
            }
            TextView tab = new TextView(ctx);
            tab.setText(title);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setEllipsize(TextUtils.TruncateAt.END);
            tab.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            tab.setTypeface(AndroidUtilities.bold());
            tab.setPadding(dp(6), dp(9), dp(6), dp(9));
            tab.setTextColor(active ? 0xFFFFFFFF : muted);
            if (active) {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(accent);
                bg.setCornerRadius(dp(9));
                tab.setBackground(bg);
            }
            tab.setOnClickListener(v -> {
                if (selectedTabIndex != idx) {
                    selectedTabIndex = idx;
                    rebuildTabs();
                    rebuildBody();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
            tabsRow.addView(tab, lp);
        }
    }

    private void rebuildBody() {
        Context ctx = getParentActivity();
        if (ctx == null || report == null) {
            return;
        }
        bodyContainer.removeAllViews();
        KavenAbResults.QuestionReport qr = report.questions.get(selectedQuestionIndex);
        if (selectedTabIndex == 0) {
            buildCompareTab(ctx, qr);
        } else {
            int vIdx = Math.min(selectedTabIndex - 1, qr.versions.size() - 1);
            buildVersionTab(ctx, qr, qr.versions.get(vIdx));
        }
        buildBottomExportButton(ctx);
    }

    private void buildCompareTab(Context ctx, KavenAbResults.QuestionReport qr) {
        int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
        int subColor = getThemedColor(Theme.key_windowBackgroundWhiteGrayText);

        // 1. Question & headline hero card
        LinearLayout heroCard = createCard(ctx);
        String testTypeLabel = qr.testType == KavenAbResults.TEST_PICTURE
            ? LocaleController.getString(R.string.KavenPollResultsTestPicture)
            : (qr.testType == KavenAbResults.TEST_VIDEO
                ? LocaleController.getString(R.string.KavenPollResultsTestVideo)
                : LocaleController.getString(R.string.KavenPollResultsTestWording));

        TextView metaTv = makeLabel(ctx,
            LocaleController.formatString(
                R.string.KavenPollResultsVersionsMeta,
                testTypeLabel, qr.versionCount, KavenAbResults.formatInt(qr.totalVotesAllVersions())
            ),
            12, subColor, false
        );
        heroCard.addView(metaTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        if (qr.testType == KavenAbResults.TEST_WORDING && qr.versions.size() >= 2
            && !TextUtils.equals(qr.versions.get(0).question, qr.versions.get(1).question)) {
            heroCard.addView(makeVersionQuestionLine(ctx, 'A', qr.versions.get(0).question, textColor),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));
            heroCard.addView(makeVersionQuestionLine(ctx, 'B', qr.versions.get(1).question, textColor),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));
        } else {
            TextView qTv = makeLabel(ctx, qr.versions.get(0).question, 16, textColor, true);
            heroCard.addView(qTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));
        }

        // Headline callout box
        LinearLayout callout = new LinearLayout(ctx);
        callout.setOrientation(LinearLayout.VERTICAL);
        callout.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable calloutBg = new GradientDrawable();
        int tintColor = qr.primaryGap.significant
            ? (qr.primaryGap.diffPts > 0 ? COLOR_B : COLOR_A)
            : COLOR_N;
        calloutBg.setColor((tintColor & 0x00FFFFFF) | 0x1A000000);
        calloutBg.setCornerRadius(dp(12));
        callout.setBackground(calloutBg);

        TextView headlineTv = makeLabel(ctx, KavenAbResults.formatHeadline(qr.primaryGap), 16, textColor, true);
        callout.addView(headlineTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        if (!qr.primaryGap.significant) {
            TextView subHeadline = makeLabel(ctx,
                LocaleController.formatString(
                    R.string.KavenPollResultsTooCloseSub,
                    KavenAbResults.formatSignedPts(qr.primaryGap.diffPts),
                    qr.primaryGap.answerText,
                    KavenAbResults.formatSignedPts(qr.primaryGap.lowPts),
                    KavenAbResults.formatSignedPts(qr.primaryGap.highPts)
                ),
                12.5f, subColor, false
            );
            callout.addView(subHeadline, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));
        }

        GapIntervalView gapView = new GapIntervalView(ctx, qr.primaryGap, subColor);
        callout.addView(gapView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52, 0, 10, 0, 0));

        TextView ciCaption = makeLabel(ctx, LocaleController.getString(R.string.KavenPollResultsConfidenceNote), 11, subColor, false);
        ciCaption.setGravity(Gravity.CENTER_HORIZONTAL);
        callout.addView(ciCaption, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        heroCard.addView(callout, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        bodyContainer.addView(heroCard, cardLayoutParams());

        // 2. Answers by version card
        LinearLayout answersCard = createCard(ctx);
        answersCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsAnswersTitle)),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        // Legend row
        LinearLayout legendRow = new LinearLayout(ctx);
        legendRow.setOrientation(LinearLayout.HORIZONTAL);
        legendRow.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        final int vCount = qr.versions.size();
        for (int k = 0; k < vCount; k++) {
            KavenAbResults.VersionStat vs = qr.versions.get(LocaleController.isRTL ? (vCount - 1 - k) : k);
            legendRow.addView(makeLegendItem(ctx, vs.version, versionColor(vs.version), subColor),
                LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                    LocaleController.isRTL ? (k == 0 ? 0 : 14) : 0, 0, LocaleController.isRTL ? 0 : (k == vCount - 1 ? 0 : 14), 0));
        }
        answersCard.addView(legendRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        int answerCount = qr.versions.get(0).answers.size();
        for (int a = 0; a < answerCount; a++) {
            String ansTitle = qr.versions.get(0).answers.get(a).text;
            TextView ansTv = makeLabel(ctx, ansTitle, 14, textColor, true);
            answersCard.addView(ansTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, a == 0 ? 0 : 12, 0, 6));

            for (KavenAbResults.VersionStat vs : qr.versions) {
                KavenAbResults.AnswerStat as = vs.answers.get(a);
                answersCard.addView(buildAnswerBarRow(ctx, String.valueOf(vs.version), versionColor(vs.version), as, textColor, subColor),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 5));
            }
        }

        // Total votes footer
        StringBuilder totalsSb = new StringBuilder();
        for (int i = 0; i < qr.versions.size(); i++) {
            KavenAbResults.VersionStat vs = qr.versions.get(i);
            if (i > 0) totalsSb.append("  ·  ");
            totalsSb.append(vs.version == 'N' ? LocaleController.getString(R.string.KavenPollPreviewNeutral) : String.valueOf(vs.version))
                .append(": ").append(KavenAbResults.formatInt(vs.totalVotes));
        }
        TextView totalsTv = makeLabel(ctx, totalsSb.toString(), 12, subColor, false);
        answersCard.addView(totalsTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 10, 0, 0));
        bodyContainer.addView(answersCard, cardLayoutParams());

        // 3. Against neutral card (3-version polls only)
        if (qr.aVsNeutral != null && qr.bVsNeutral != null) {
            LinearLayout neutralCard = createCard(ctx);
            neutralCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsVersusNeutral)),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
            neutralCard.addView(buildVsNeutralRow(ctx, 'A', qr.aVsNeutral, textColor, subColor),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
            neutralCard.addView(buildVsNeutralRow(ctx, 'B', qr.bVsNeutral, textColor, subColor),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            bodyContainer.addView(neutralCard, cardLayoutParams());
        }

        // 4. Votes over time chart card
        LinearLayout chartCard = createCard(ctx);
        chartCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsOverTime)),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        OverTimeChartView chart = new OverTimeChartView(ctx, qr.versions, subColor);
        chartCard.addView(chart, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 175));
        bodyContainer.addView(chartCard, cardLayoutParams());

        // 5. By country card
        LinearLayout countryCard = createCard(ctx);
        countryCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsByCountry)),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        buildSegmentTable(ctx, countryCard, qr.countries, qr.versionCount == 3, textColor, subColor);
        bodyContainer.addView(countryCard, cardLayoutParams());

        // 6. By language card
        LinearLayout langCard = createCard(ctx);
        langCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsByLanguage)),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        buildSegmentTable(ctx, langCard, qr.languages, qr.versionCount == 3, textColor, subColor);
        bodyContainer.addView(langCard, cardLayoutParams());
    }

    private void buildVersionTab(Context ctx, KavenAbResults.QuestionReport qr, KavenAbResults.VersionStat vs) {
        int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
        int subColor = getThemedColor(Theme.key_windowBackgroundWhiteGrayText);
        int vColor = versionColor(vs.version);

        // 1. Version summary card
        LinearLayout headerCard = createCard(ctx);
        TextView badge = makeLabel(ctx, versionDisplayName(vs.version), 12.5f, vColor, true);
        headerCard.addView(badge, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        TextView qTv = makeLabel(ctx, vs.question, 16, textColor, true);
        headerCard.addView(qTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        // 2 stat tiles side by side
        LinearLayout kpiRow = new LinearLayout(ctx);
        kpiRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout firstTile = makeKpiBox(ctx, LocaleController.getString(R.string.KavenPollResultsTotalVotes),
            KavenAbResults.formatInt(vs.totalVotes), null, textColor, subColor);

        String secondTitle;
        String secondVal;
        String secondSub;
        if (qr.testType == KavenAbResults.TEST_PICTURE) {
            secondTitle = LocaleController.getString(R.string.KavenPollResultsRevealedBeforeVote);
            secondVal = KavenAbResults.formatInt(vs.seenCount);
            secondSub = KavenAbResults.formatPct(vs.seenPct);
        } else if (qr.testType == KavenAbResults.TEST_VIDEO) {
            secondTitle = LocaleController.getString(R.string.KavenPollResultsWatchedBeforeVote);
            secondVal = KavenAbResults.formatInt(vs.seenCount);
            secondSub = KavenAbResults.formatPct(vs.seenPct);
        } else {
            int totalAll = Math.max(1, qr.totalVotesAllVersions());
            secondTitle = LocaleController.getString(R.string.KavenPollResultsShareOfTotal);
            secondVal = KavenAbResults.formatPct(100.0 * vs.totalVotes / totalAll);
            secondSub = null;
        }
        LinearLayout secondTile = makeKpiBox(ctx, secondTitle, secondVal, secondSub, textColor, subColor);
        if (LocaleController.isRTL) {
            kpiRow.addView(secondTile, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
            kpiRow.addView(new View(ctx), LayoutHelper.createLinear(10, 1));
            kpiRow.addView(firstTile, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
        } else {
            kpiRow.addView(firstTile, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
            kpiRow.addView(new View(ctx), LayoutHelper.createLinear(10, 1));
            kpiRow.addView(secondTile, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        headerCard.addView(kpiRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        bodyContainer.addView(headerCard, cardLayoutParams());

        // 2. Answers detail card
        LinearLayout ansCard = createCard(ctx);
        ansCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsAnswersSingle)),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        for (int i = 0; i < vs.answers.size(); i++) {
            KavenAbResults.AnswerStat as = vs.answers.get(i);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.VERTICAL);

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = makeLabel(ctx, as.text, 14.5f, textColor, true);
            TextView pct = makeLabel(ctx, KavenAbResults.formatPct(as.sharePct), 14.5f, vColor, true);
            if (LocaleController.isRTL) {
                top.addView(pct, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 8, 0));
                top.addView(name, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
            } else {
                top.addView(name, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
                top.addView(pct, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 8, 0, 0, 0));
            }
            row.addView(top, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 5));

            row.addView(new ProgressBarView(ctx, (float) (as.sharePct / 100.0), vColor, subColor),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8, 0, 0, 0, 5));

            String meta = LocaleController.formatString(R.string.KavenPollResultsVotesCount, KavenAbResults.formatInt(as.votes))
                + "  ·  "
                + LocaleController.formatString(R.string.KavenPollResultsRange, KavenAbResults.formatPct(as.lowPct), KavenAbResults.formatPct(as.highPct));
            TextView sub = makeLabel(ctx, meta, 12, subColor, false);
            row.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            ansCard.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, i == 0 ? 0 : 14, 0, 0));
        }
        bodyContainer.addView(ansCard, cardLayoutParams());

        // 3. Single-version curve card
        LinearLayout chartCard = createCard(ctx);
        chartCard.addView(makeSectionTitle(ctx, LocaleController.getString(R.string.KavenPollResultsOverTime)),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        OverTimeChartView chart = new OverTimeChartView(ctx, java.util.Collections.singletonList(vs), subColor);
        chartCard.addView(chart, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 165));
        bodyContainer.addView(chartCard, cardLayoutParams());
    }

    private void buildBottomExportButton(Context ctx) {
        TextView btn = new TextView(ctx);
        btn.setText(LocaleController.getString(R.string.KavenPollResultsExport));
        btn.setTextColor(0xFFFFFFFF);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        btn.setTypeface(AndroidUtilities.bold());
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(16), dp(13), dp(16), dp(13));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(getThemedColor(Theme.key_featuredStickers_addButton));
        bg.setCornerRadius(dp(12));
        btn.setBackground(bg);
        btn.setOnClickListener(v -> showExportSheet());
        bodyContainer.addView(btn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 8));
    }

    private void showExportSheet() {
        Context ctx = getParentActivity();
        if (ctx == null || report == null) {
            return;
        }
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, false, getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.KavenPollResultsExportTitle), true);
        CharSequence[] items = new CharSequence[]{
            LocaleController.getString(R.string.KavenPollResultsExportCsv),
            LocaleController.getString(R.string.KavenPollResultsExportExcel),
            LocaleController.getString(R.string.KavenPollResultsExportImage)
        };
        int[] icons = new int[]{
            R.drawable.msg_download,
            R.drawable.msg_stats,
            R.drawable.msg_gallery
        };
        builder.setItems(items, icons, (dialog, which) -> runExport(which));
        showDialog(builder.create());
    }

    private void runExport(int format) {
        if (report == null) {
            return;
        }
        final KavenAbResults.Report currentReport = report;
        final int qIdx = selectedQuestionIndex;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                final File out;
                final String mime;
                if (format == 0) {
                    out = KavenAbResults.exportCsv(currentReport);
                    mime = "text/csv";
                } else if (format == 1) {
                    out = KavenAbResults.exportXlsx(currentReport);
                    mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                } else {
                    out = KavenAbResults.exportImage(currentReport, qIdx);
                    mime = "image/png";
                }
                AndroidUtilities.runOnUIThread(() -> shareFile(out, mime));
            } catch (Exception e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> {
                    Context ctx = getParentActivity();
                    if (ctx != null) {
                        Toast.makeText(ctx, LocaleController.getString(R.string.KavenPollResultsExportFailed), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void shareFile(File file, String mime) {
        Context ctx = getParentActivity();
        if (ctx == null || file == null || !file.exists()) {
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(ctx, ApplicationLoader.getApplicationId() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mime);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(intent, LocaleController.getString(R.string.KavenPollResultsExportTitle)));
        } catch (Exception e) {
            FileLog.e(e);
            Toast.makeText(ctx, LocaleController.getString(R.string.KavenPollResultsExportFailed), Toast.LENGTH_SHORT).show();
        }
    }

    // --- UI helpers ---

    private LinearLayout createCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
        bg.setCornerRadius(dp(14));
        card.setBackground(bg);
        return card;
    }

    private LinearLayout.LayoutParams cardLayoutParams() {
        return LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12);
    }

    private TextView makeSectionTitle(Context ctx, String text) {
        return makeLabel(ctx, text, 14, getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader), true);
    }

    private TextView makeLabel(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(AndroidUtilities.bold());
        }
        tv.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        return tv;
    }

    private LinearLayout makeVersionQuestionLine(Context ctx, char version, String text, int textColor) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        TextView tag = makeLabel(ctx, String.valueOf(version), 12, 0xFFFFFFFF, true);
        tag.setGravity(Gravity.CENTER);
        tag.setPadding(dp(6), dp(2), dp(6), dp(2));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(versionColor(version));
        bg.setCornerRadius(dp(6));
        tag.setBackground(bg);
        TextView tv = makeLabel(ctx, text, 14.5f, textColor, true);
        if (LocaleController.isRTL) {
            row.addView(tv, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
            row.addView(tag, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 8, 2, 0, 0));
        } else {
            row.addView(tag, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 8, 0));
            row.addView(tv, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        return row;
    }

    private LinearLayout makeLegendItem(Context ctx, char version, int color, int textColor) {
        LinearLayout item = new LinearLayout(ctx);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(ctx);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        dot.setBackground(d);
        TextView lbl = makeLabel(ctx, versionDisplayName(version), 12, textColor, true);
        if (LocaleController.isRTL) {
            item.addView(lbl);
            item.addView(dot, LayoutHelper.createLinear(9, 9, 6, 0, 0, 0));
        } else {
            item.addView(dot, LayoutHelper.createLinear(9, 9, 0, 0, 6, 0));
            item.addView(lbl);
        }
        return item;
    }

    private LinearLayout buildAnswerBarRow(Context ctx, String tag, int barColor, KavenAbResults.AnswerStat as, int textColor, int subColor) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView letter = makeLabel(ctx, tag, 12, barColor, true);
        letter.setGravity(Gravity.CENTER);

        ProgressBarView bar = new ProgressBarView(ctx, (float) (as.sharePct / 100.0), barColor, subColor);

        String stat = String.format(Locale.US, "%.1f%%", as.sharePct);
        TextView pctTv = makeLabel(ctx, stat, 12.5f, textColor, true);

        String range = String.format(Locale.US, "(%.1f–%.1f)", as.lowPct, as.highPct);
        TextView rangeTv = makeLabel(ctx, range, 11, subColor, false);

        if (LocaleController.isRTL) {
            rangeTv.setPadding(0, 0, dp(4), 0);
            pctTv.setPadding(0, 0, dp(8), 0);
            row.addView(rangeTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            row.addView(pctTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            row.addView(bar, new LinearLayout.LayoutParams(0, dp(9), 1f));
            row.addView(letter, LayoutHelper.createLinear(18, LayoutHelper.WRAP_CONTENT, 6, 0, 0, 0));
        } else {
            pctTv.setPadding(dp(8), 0, dp(4), 0);
            row.addView(letter, LayoutHelper.createLinear(18, LayoutHelper.WRAP_CONTENT, 0, 0, 6, 0));
            row.addView(bar, new LinearLayout.LayoutParams(0, dp(9), 1f));
            row.addView(pctTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            row.addView(rangeTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        }

        return row;
    }

    private LinearLayout buildVsNeutralRow(Context ctx, char version, KavenAbResults.GapStat gap, int textColor, int subColor) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView left = makeLabel(ctx, LocaleController.formatString(R.string.KavenPollResultsVsNeutralRow, String.valueOf(version)),
            14, textColor, true);

        String valueText;
        int valColor;
        if (gap.significant) {
            valueText = LocaleController.formatString(
                R.string.KavenPollResultsPointsRange,
                KavenAbResults.formatSignedPts(gap.diffPts),
                KavenAbResults.formatSignedPts(gap.lowPts),
                KavenAbResults.formatSignedPts(gap.highPts)
            );
            valColor = versionColor(version);
        } else {
            valueText = LocaleController.formatString(
                R.string.KavenPollResultsNoDelta,
                KavenAbResults.formatSignedPts(gap.lowPts),
                KavenAbResults.formatSignedPts(gap.highPts)
            );
            valColor = subColor;
        }
        TextView right = makeLabel(ctx, valueText, 13, valColor, gap.significant);
        if (LocaleController.isRTL) {
            right.setGravity(Gravity.LEFT);
            row.addView(right, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 12, 0));
            row.addView(left, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
        } else {
            right.setGravity(Gravity.RIGHT);
            row.addView(left, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
            row.addView(right, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 12, 0, 0, 0));
        }
        return row;
    }

    private void buildSegmentTable(Context ctx, LinearLayout container, List<KavenAbResults.SegmentRow> rows,
                                   boolean hasNeutral, int textColor, int subColor) {
        for (int i = 0; i < rows.size(); i++) {
            KavenAbResults.SegmentRow r = rows.get(i);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(5), 0, dp(5));

            LinearLayout leftCol = new LinearLayout(ctx);
            leftCol.setOrientation(LinearLayout.VERTICAL);
            leftCol.addView(makeLabel(ctx, localizedSegmentName(r.name), 14, textColor, false),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            leftCol.addView(makeLabel(ctx, LocaleController.formatString(R.string.KavenPollResultsVotesCount, KavenAbResults.formatInt(r.totalVotes)), 11.5f, subColor, false),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            String rightStr = hasNeutral && r.shareNPct >= 0
                ? String.format(Locale.US, "A %.0f%% · B %.0f%% · N %.0f%%", r.shareAPct, r.shareBPct, r.shareNPct)
                : String.format(Locale.US, "A %.0f%%  ·  B %.0f%%", r.shareAPct, r.shareBPct);
            TextView right = makeLabel(ctx, rightStr, 13, textColor, true);

            if (LocaleController.isRTL) {
                right.setGravity(Gravity.LEFT);
                row.addView(right, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 12, 0));
                row.addView(leftCol, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
            } else {
                right.setGravity(Gravity.RIGHT);
                row.addView(leftCol, new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f));
                row.addView(right, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 12, 0, 0, 0));
            }

            container.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
    }

    private LinearLayout makeKpiBox(Context ctx, String label, String value, String sub, int textColor, int subColor) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor((subColor & 0x00FFFFFF) | 0x16000000);
        bg.setCornerRadius(dp(10));
        box.setBackground(bg);

        box.addView(makeLabel(ctx, label, 11.5f, subColor, false), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        box.addView(makeLabel(ctx, value, 20, textColor, true), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 3, 0, 0));
        if (!TextUtils.isEmpty(sub)) {
            box.addView(makeLabel(ctx, sub, 12, COLOR_B, true), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 1, 0, 0));
        }
        return box;
    }

    private static String localizedSegmentName(String name) {
        if (!LocaleController.isRTL) {
            return name;
        }
        switch (name) {
            case "United States": return "ארצות הברית";
            case "Germany": return "גרמניה";
            case "Israel": return "ישראל";
            case "United Kingdom": return "בריטניה";
            case "Brazil": return "ברזיל";
            case "English": return "אנגלית";
            case "Hebrew": return "עברית";
            case "Russian": return "רוסית";
            case "Spanish": return "ספרדית";
            default: return name;
        }
    }

    private String versionDisplayName(char version) {
        if (version == KavenAbTag.VERSION_A) {
            return LocaleController.getString(R.string.KavenPollPreviewVersionA);
        } else if (version == KavenAbTag.VERSION_B) {
            return LocaleController.getString(R.string.KavenPollPreviewVersionB);
        }
        return LocaleController.getString(R.string.KavenPollPreviewNeutral);
    }

    private static int versionColor(char version) {
        if (version == KavenAbTag.VERSION_A) return COLOR_A;
        if (version == KavenAbTag.VERSION_B) return COLOR_B;
        return COLOR_N;
    }

    /** Thin rounded horizontal progress bar. */
    private static final class ProgressBarView extends View {
        private final float fraction;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        ProgressBarView(Context ctx, float fraction, int color, int mutedColor) {
            super(ctx);
            this.fraction = Math.max(0f, Math.min(1f, fraction));
            trackPaint.setColor((mutedColor & 0x00FFFFFF) | 0x24000000);
            fillPaint.setColor(color);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float r = h / 2f;
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, trackPaint);
            float fw = Math.max(h, w * fraction);
            if (LocaleController.isRTL) {
                rect.set(w - fw, 0, w, h);
            } else {
                rect.set(0, 0, fw, h);
            }
            canvas.drawRoundRect(rect, r, r, fillPaint);
        }
    }

    /** Draws the 95% confidence interval for B − A relative to zero. */
    private static final class GapIntervalView extends View {
        private final KavenAbResults.GapStat gap;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint zeroPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ciPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GapIntervalView(Context ctx, KavenAbResults.GapStat gap, int mutedColor) {
            super(ctx);
            this.gap = gap;
            trackPaint.setColor((mutedColor & 0x00FFFFFF) | 0x38000000);
            trackPaint.setStrokeWidth(dp(4));
            trackPaint.setStrokeCap(Paint.Cap.ROUND);

            zeroPaint.setColor(mutedColor);
            zeroPaint.setStrokeWidth(dp(1.5f));

            int col = gap.significant ? (gap.diffPts > 0 ? COLOR_B : COLOR_A) : COLOR_N;
            ciPaint.setColor(col);
            ciPaint.setStrokeWidth(dp(8));
            ciPaint.setStrokeCap(Paint.Cap.ROUND);

            textPaint.setColor(mutedColor);
            textPaint.setTextSize(dp(11));
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float left = dp(12);
            float right = getWidth() - dp(12);
            if (right <= left) return;
            float y = dp(20);
            float mid = (left + right) / 2f;
            float half = (right - left) / 2f;
            double maxAbs = Math.max(15.0, Math.ceil(Math.max(Math.abs(gap.lowPts), Math.abs(gap.highPts)) / 5.0) * 5.0);

            canvas.drawLine(left, y, right, y, trackPaint);
            canvas.drawLine(mid, y - dp(10), mid, y + dp(10), zeroPaint);

            float loX = (float) (mid + (gap.lowPts / maxAbs) * half);
            float hiX = (float) (mid + (gap.highPts / maxAbs) * half);
            float ptX = (float) (mid + (gap.diffPts / maxAbs) * half);
            canvas.drawLine(loX, y, hiX, y, ciPaint);
            canvas.drawCircle(ptX, y, dp(6.5f), ciPaint);

            String leftLbl = String.format(Locale.US, "−%.0f", maxAbs);
            String zeroLbl = "0";
            String rightLbl = String.format(Locale.US, "+%.0f", maxAbs);
            float textY = dp(44);
            textPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(leftLbl, left, textY, textPaint);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(zeroLbl, mid, textY, textPaint);
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(rightLbl, right, textY, textPaint);
        }
    }

    /** Multi-line cumulative votes over 24 hours chart. */
    private static final class OverTimeChartView extends View {
        private final List<KavenAbResults.VersionStat> versions;
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        OverTimeChartView(Context ctx, List<KavenAbResults.VersionStat> versions, int mutedColor) {
            super(ctx);
            this.versions = versions;
            gridPaint.setColor((mutedColor & 0x00FFFFFF) | 0x26000000);
            gridPaint.setStrokeWidth(dp(1));

            axisPaint.setColor(mutedColor);
            axisPaint.setTextSize(dp(10.5f));

            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setStrokeWidth(dp(2.5f));
            linePaint.setStrokeCap(Paint.Cap.ROUND);
            linePaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0 || versions.isEmpty()) return;

            float padLeft = dp(38);
            float padRight = dp(10);
            float padTop = dp(10);
            float padBottom = dp(24);
            float chartW = w - padLeft - padRight;
            float chartH = h - padTop - padBottom;
            if (chartW <= 0 || chartH <= 0) return;

            int maxV = 1;
            for (KavenAbResults.VersionStat vs : versions) {
                maxV = Math.max(maxV, vs.totalVotes);
            }

            // Horizontal gridlines
            axisPaint.setTextAlign(Paint.Align.RIGHT);
            for (int g = 0; g <= 2; g++) {
                float gy = padTop + chartH * (1f - g / 2f);
                canvas.drawLine(padLeft, gy, w - padRight, gy, gridPaint);
                String lbl = g == 0 ? "0" : (g == 2
                    ? String.format(Locale.US, "%.1fK", maxV / 1000.0)
                    : String.format(Locale.US, "%.1fK", maxV / 2000.0));
                canvas.drawText(lbl, padLeft - dp(6), gy + dp(4), axisPaint);
            }

            // Lines
            for (KavenAbResults.VersionStat vs : versions) {
                linePaint.setColor(versionColor(vs.version));
                linePaint.setPathEffect(vs.version == KavenAbTag.VERSION_NEUTRAL
                    ? new DashPathEffect(new float[]{dp(6), dp(4)}, 0) : null);
                path.reset();
                int pts = vs.cumulative24h.length;
                for (int i = 0; i < pts; i++) {
                    float px = padLeft + chartW * (i / (float) (pts - 1));
                    float py = padTop + chartH * (1f - (float) vs.cumulative24h[i] / maxV);
                    if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                }
                canvas.drawPath(path, linePaint);
            }

            // X labels
            String[] xLabels = {"0h", "6h", "12h", "18h", "24h"};
            for (int i = 0; i < xLabels.length; i++) {
                float lx = padLeft + chartW * (i / 4f);
                axisPaint.setTextAlign(i == 0 ? Paint.Align.LEFT : (i == 4 ? Paint.Align.RIGHT : Paint.Align.CENTER));
                canvas.drawText(xLabels[i], lx, h - dp(4), axisPaint);
            }
        }
    }
}
