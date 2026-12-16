package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.text.BreakIterator;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class GuideAskPanel extends LinearLayout {
    private static final String TAG = "HeimdallGuideAsk";
    interface Listener {
        void afterTextInput(Runnable action);
        void observeRom(Consumer<GuideRomObservation> callback);
        void validateBeforeDelivery(Consumer<Boolean> callback);
        boolean isOpen();
        boolean isCurrent();
        void onSource(GuideAskSearch.Source source);
        void onGameChanged();
        void onServiceSettings();
    }

    private static final int MAX_GAME = 100;
    private static final int MAX_QUESTION = 170;
    private static final int MAX_SCREEN = 240;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "HeimdallGuideAsk");
        thread.setDaemon(true);
        return thread;
    });
    private static final ExecutorService FRAME_WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "HeimdallGuideFrame");
        thread.setDaemon(true);
        return thread;
    });

    private final Listener listener;
    private final GuideAskSession session;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<GuideEntry> guides;
    private final GuideFrameOcr ocr = new GuideFrameOcr();
    private final String boundPackage;
    private final String boundGame;
    private GuideNativeGame foregroundGame;
    private final GuideAiSettings.Service provider;
    private GuideAiSettings.ScreenInput screenInput;
    private TextView screenInputNotice;
    private boolean answerUsesOnlyOcr;
    private final LinearLayout header;
    private final View headerDivider;
    private EditText compactInput;
    private final TextView chosenGame;
    private final AutoCompleteTextView gameInput;
    private final Button confirmGame;
    private final ImageButton changeGame;
    private final LinearLayout gameEditor;
    private final TextView gameNotice;
    private final TextView scenePreview;
    private final LinearLayout clarifications;
    private final Button boundToggle;
    private final LinearLayout boundChoices;
    private final EditText question;
    private final Button ask;
    private final Button capture;
    private final Button followUp;
    private final Button verifyAnswer;
    private final Button newTopic;
    private final View welcome;
    private final LinearLayout earlierTurns;
    private final View answerIdentity;
    private final LinearLayout questionRow;
    private final View footerDivider;
    private final TextView askedQuestion;
    private final TextView status;
    private final TextView answerText;
    private final Button sourceAccess;
    private final Button saveResult;
    private final LinearLayout sourceList;
    private final ScrollView body;
    private GuideAskSession.Turn displayedTurn;
    private GuideAskTopic.Lookup lookupMode = GuideAskTopic.Lookup.AUTOMATIC;
    private boolean choosingGameOnly;
    private final GameProfile guideProfile;
    private String confirmedGame = "";
    private String screenText = "";
    private String frame = "";
    private String pendingQuestion = "";
    private String archivedScene = "";
    private String clarificationBase = "";
    private boolean clarificationUsed;
    private boolean confirmedQuestion;
    private GuideAskTrace trace;
    private GuideAskCloud.Scene capturedScene;
    private boolean captured;
    private boolean selectingGame;
    private List<GuideAskSearch.Source> answerSources = Collections.emptyList();
    private GuideRomObservation currentObservation;
    private GameContextSnapshot manuallyConfirmedRom = GameContextSnapshot.UNKNOWN;
    private String manuallyConfirmedTitle = "";
    private boolean boundExpanded;
    private boolean released;
    private boolean capturing;
    private boolean asking;
    private int requestId;
    private Future<?> work;

    private static final class PreparedQuestion {
        final GuideWork game;
        final GuideAskCloud cloud;
        final GuideAskCloud.Scene text;

        PreparedQuestion(GuideWork game, GuideAskCloud cloud, GuideAskCloud.Scene text) {
            this.game = game;
            this.cloud = cloud;
            this.text = text;
        }
    }

    GuideAskPanel(Context context, List<GuideEntry> guides, GameProfile profile,
            String boundPackage, Button library, GuideAskSession session, Listener listener) {
        super(context);
        this.guides = new ArrayList<>(guides);
        this.boundPackage = boundPackage;
        this.session = session;
        confirmedGame = session.game;
        guideProfile = profile;
        GameContextBinding binding = profile.safeGameContextBinding();
        this.boundGame = binding.isBound() && !binding.isPlatformBinding()
                ? GuideAskSearch.bounded(binding.label, MAX_GAME) : "";
        this.listener = listener;
        GuideAiSettings guideSettings = TranslationSettingsStore.loadGuide(context);
        provider = guideSettings.service(TranslationSettingsStore.load(context));
        screenInput = guideSettings.screenInput(provider);
        setOrientation(VERTICAL);
        setFocusableInTouchMode(true);
        setDescendantFocusability(FOCUS_BEFORE_DESCENDANTS);
        setPadding(dp(14), dp(8), dp(14), dp(10));
        setBackground(HeimdallUi.isFreyaFamily(context)
                ? HeimdallUi.cncFlush(context, 12)
                : HeimdallUi.glassSurface(context, ThemeGlassColors.OPAQUE_CHROME, 12, 1));

        header = row();
        LinearLayout heading = new LinearLayout(context);
        heading.setOrientation(VERTICAL);
        TextView title = label(HeimdallUi.TYPE_SECTION_TITLE);
        title.setTypeface(HeimdallUi.typeface(true));
        title.setText(R.string.guide_ask_title);
        heading.addView(title, new LayoutParams(-1, -2));
        chosenGame = label(HeimdallUi.TYPE_HELP);
        chosenGame.setTextColor(HeimdallUi.mutedTextColor(context));
        chosenGame.setSingleLine(true);
        chosenGame.setEllipsize(TextUtils.TruncateAt.END);
        heading.addView(chosenGame, new LayoutParams(-1, -2));
        header.addView(heading, new LayoutParams(0, -2, 1));
        changeGame = iconButton(R.drawable.ic_edit, R.string.guide_ask_change_game,
                this::changeSelection);
        LayoutParams editParams = new LayoutParams(dp(44), dp(44));
        editParams.setMarginEnd(dp(6));
        header.addView(changeGame, editParams);
        newTopic = button(R.string.guide_ask_new_topic,
                () -> listener.afterTextInput(this::startNewTopic));
        HeimdallUi.applySectionButton(context, newTopic, false);
        LayoutParams topicParams = new LayoutParams(-2, dp(44));
        topicParams.setMarginEnd(dp(6));
        header.addView(newTopic, topicParams);
        header.addView(library, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(44)));
        addView(header, new LayoutParams(-1, dp(50)));
        LayoutParams dividerParams = new LayoutParams(-1, dp(1));
        dividerParams.bottomMargin = dp(8);
        headerDivider = divider();
        addView(headerDivider, dividerParams);

        body = new ScrollView(context);
        body.setFillViewport(true);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(VERTICAL);
        body.addView(content, new ScrollView.LayoutParams(-1, -2));
        addView(body, new LayoutParams(-1, 0, 1));

        welcome = createWelcome();
        content.addView(welcome, new LayoutParams(-1, -2));
        earlierTurns = new LinearLayout(context);
        earlierTurns.setOrientation(VERTICAL);
        content.addView(earlierTurns, new LayoutParams(-1, -2));

        scenePreview = label(HeimdallUi.TYPE_BODY);
        scenePreview.setPadding(0, dp(4), 0, dp(8));
        scenePreview.setVisibility(GONE);
        content.addView(scenePreview, new LayoutParams(-1, -2));
        gameEditor = row();
        gameInput = new AutoCompleteTextView(context);
        styleField(gameInput, R.string.guide_ask_game_hint, MAX_GAME);
        gameInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        gameInput.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            confirmSelection();
            return true;
        });
        gameEditor.addView(gameInput, new LayoutParams(0, dp(44), 1));
        confirmGame = button(R.string.guide_ask_confirm_game, this::confirmSelection);
        HeimdallUi.applySelectedButton(context, confirmGame);
        LayoutParams confirmParams = new LayoutParams(-2, dp(44));
        confirmParams.setMarginStart(dp(6));
        gameEditor.addView(confirmGame, confirmParams);
        content.addView(gameEditor, new LayoutParams(-1, dp(46)));
        gameNotice = label(HeimdallUi.TYPE_HELP);
        gameNotice.setTextColor(HeimdallUi.mutedTextColor(context));
        gameNotice.setPadding(0, dp(4), 0, dp(8));
        gameNotice.setVisibility(View.GONE);
        content.addView(gameNotice, new LayoutParams(-1, -2));
        boundToggle = button(R.string.guide_ask_bound_games, () -> {
            boundExpanded = !boundExpanded;
            updateControls();
        });
        boundToggle.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        content.addView(boundToggle, new LayoutParams(-1, dp(44)));
        boundChoices = new LinearLayout(context);
        boundChoices.setOrientation(VERTICAL);
        content.addView(boundChoices, new LayoutParams(-1, -2));

        askedQuestion = label(HeimdallUi.TYPE_BODY);
        askedQuestion.setPadding(dp(12), dp(8), dp(12), dp(8));
        askedQuestion.setBackground(HeimdallUi.fieldPanel(context, 12));
        LayoutParams questionParams = new LayoutParams(-2, -2);
        questionParams.gravity = Gravity.END;
        questionParams.topMargin = dp(8);
        questionParams.bottomMargin = dp(8);
        content.addView(askedQuestion, questionParams);
        status = label(HeimdallUi.TYPE_HELP);
        status.setPadding(0, dp(10), 0, dp(10));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setTextColor(HeimdallUi.mutedTextColor(context));
        content.addView(status, new LayoutParams(-1, -2));
        clarifications = new LinearLayout(context);
        clarifications.setOrientation(VERTICAL);
        content.addView(clarifications, new LayoutParams(-1, -2));
        LinearLayout identity = row();
        identity.addView(characterArt(R.drawable.guide_ask_avatar), new LayoutParams(dp(34), dp(34)));
        TextView sender = label(HeimdallUi.TYPE_HELP);
        sender.setText(R.string.guide_ask_sender);
        LayoutParams senderParams = new LayoutParams(-2, -2);
        senderParams.setMarginStart(dp(8));
        identity.addView(sender, senderParams);
        answerIdentity = identity;
        content.addView(answerIdentity, new LayoutParams(-1, -2));
        answerText = label(HeimdallUi.TYPE_BODY + 2);
        answerText.setGravity(Gravity.TOP | Gravity.START);
        answerText.setLineSpacing(dp(5), 1f);
        answerText.setPadding(0, dp(10), 0, dp(10));
        answerText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(answerText, new LayoutParams(-1, -2));
        sourceAccess = button(R.string.guide_ask_open_source, this::openSources);
        HeimdallUi.applySectionButton(context, sourceAccess, false);
        sourceAccess.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        LayoutParams sourceParams = new LayoutParams(-2, dp(44));
        sourceParams.gravity = Gravity.START;
        LinearLayout resultActions = row();
        resultActions.addView(sourceAccess, sourceParams);
        followUp = button(R.string.guide_ask_follow_up, () ->
                submitQuestion(getContext().getString(R.string.guide_ask_follow_up), true));
        HeimdallUi.applySectionButton(context, followUp, false);
        followUp.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        LayoutParams followParams = new LayoutParams(-2, dp(44));
        followParams.setMarginStart(dp(4));
        resultActions.addView(followUp, followParams);
        verifyAnswer = button(R.string.guide_ask_verify, () -> {
            GuideAskSession.Turn turn = displayedTurn;
            if (turn != null) submitQuestion(turn.prompt, true, GuideAskTopic.Lookup.SOURCES);
        });
        HeimdallUi.applySectionButton(context, verifyAnswer, false);
        verifyAnswer.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        LayoutParams verifyParams = new LayoutParams(-2, dp(44));
        verifyParams.setMarginStart(dp(4));
        resultActions.addView(verifyAnswer, verifyParams);
        saveResult = button(R.string.guide_ask_save_result, this::saveResult);
        HeimdallUi.applySectionButton(context, saveResult, false);
        saveResult.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        LayoutParams saveParams = new LayoutParams(-2, dp(44));
        saveParams.setMarginStart(dp(6));
        resultActions.addView(saveResult, saveParams);
        content.addView(resultActions, new LayoutParams(-1, -2));
        sourceList = new LinearLayout(context);
        sourceList.setOrientation(VERTICAL);
        content.addView(sourceList, new LayoutParams(-1, -2));

        footerDivider = divider();
        LayoutParams footerDividerParams = new LayoutParams(-1, dp(1));
        footerDividerParams.topMargin = dp(6);
        footerDividerParams.bottomMargin = dp(8);
        addView(footerDivider, footerDividerParams);

        questionRow = row();
        capture = button(R.string.guide_ask_screen_action,
                () -> listener.afterTextInput(this::captureScreen));
        HeimdallUi.applySectionButton(context, capture, false);
        question = new EditText(context);
        styleField(question, R.string.guide_ask_question, MAX_QUESTION);
        question.setImeOptions(EditorInfo.IME_ACTION_SEND);
        question.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEND) return false;
            requestAnswer();
            return true;
        });
        questionRow.addView(question, new LayoutParams(0, dp(46), 1));
        LayoutParams captureParams = new LayoutParams(-2, dp(46));
        captureParams.setMarginStart(dp(6));
        questionRow.addView(capture, captureParams);
        ask = button(R.string.guide_ask_send, this::requestAnswer);
        HeimdallUi.applyPrimaryActionButton(context, ask);
        LayoutParams sendParams = new LayoutParams(-2, dp(46));
        sendParams.setMarginStart(dp(6));
        questionRow.addView(ask, sendParams);
        addView(questionRow, new LayoutParams(-1, dp(46)));
        question.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateSend();
            }
            @Override public void afterTextChanged(Editable value) {}
        });
        clearResult();
        question.setText(session.draft);
        displayedTurn = session.latest();
        renderEarlierTurns();
        if (displayedTurn != null) renderTurn(displayedTurn);
        updateControls();
        int savedScroll = session.scrollY;
        body.post(() -> body.scrollTo(0, savedScroll));
    }

    private View createWelcome() {
        LinearLayout layout = row();
        layout.setPadding(dp(4), dp(14), dp(4), dp(12));
        ImageView mark = characterArt(R.drawable.guide_ask_welcome_art);
        LayoutParams markParams = new LayoutParams(dp(86), dp(86));
        markParams.setMarginEnd(dp(12));
        layout.addView(mark, markParams);

        LinearLayout actions = new LinearLayout(getContext());
        actions.setOrientation(VERTICAL);
        addStarter(actions, R.string.guide_ask_starter_screen,
                () -> listener.afterTextInput(this::captureScreen));
        addStarter(actions, R.string.guide_ask_starter_hint, () ->
                submitQuestion(getContext().getString(R.string.guide_ask_starter_hint), false));
        addStarter(actions, R.string.guide_ask_starter_item, () ->
                submitQuestion(getContext().getString(R.string.guide_ask_starter_item), false));
        screenInputNotice = label(HeimdallUi.TYPE_HELP);
        updateScreenInputNotice();
        screenInputNotice.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        actions.addView(screenInputNotice, new LayoutParams(-1, -2));
        if (provider == null) {
            Button setup = button(R.string.ai_service_title,
                    () -> listener.afterTextInput(listener::onServiceSettings));
            HeimdallUi.applySectionButton(getContext(), setup, false);
            actions.addView(setup, new LayoutParams(-2, dp(44)));
        }
        layout.addView(actions, new LayoutParams(0, -2, 1));
        return layout;
    }

    private ImageView characterArt(int resource) {
        ImageView image = new ImageView(getContext());
        image.setImageResource(resource);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private void addStarter(LinearLayout actions, int title, Runnable action) {
        Button button = button(title, action);
        HeimdallUi.applySectionButton(getContext(), button, false);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setMinHeight(dp(44));
        LayoutParams params = new LayoutParams(-1, -2);
        params.bottomMargin = dp(6);
        actions.addView(button, params);
    }

    EditText[] inputs() {
        return new EditText[] {gameInput, question};
    }

    void refreshGameTitle() {
        if (released || !listener.isOpen() || asking || capturing || selectingGame) return;
        int generation = requestId;
        listener.observeRom(observation -> {
            if (generation != requestId || released || !listener.isOpen()) return;
            if (session.conflictsWith(observation)) {
                session.clearConversation();
                confirmedGame = "";
                displayedTurn = null;
                clearResult();
                renderEarlierTurns();
            }
            String title = observation.verifiedTitle();
            if (!title.isEmpty()) {
                confirmGameContext(session.canReuseGame(observation) ? session.game : title, observation);
            }
            updateControls();
        });
    }

    void setForegroundGame(GuideNativeGame game) {
        foregroundGame = game;
        updateGameLabel();
    }

    void setCompactInput(EditText input) {
        if (compactInput == input) return;
        compactInput = input;
        boolean compact = input != null;
        header.setVisibility(compact ? GONE : VISIBLE);
        headerDivider.setVisibility(compact ? GONE : VISIBLE);
        body.setVisibility(input == question ? GONE : VISIBLE);
        capture.setVisibility(input == question ? GONE : VISIBLE);
        setPadding(dp(14), dp(compact ? 4 : 8), dp(14), dp(compact ? 4 : 10));
        updateControls();
    }

    private void confirmSelection() {
        String choice = gameInput.getText().toString().trim();
        if (choice.isEmpty()) {
            setStatus(R.string.guide_ask_choose);
            return;
        }
        listener.afterTextInput(() -> {
            if (!isUsable()) return;
            gameInput.dismissDropDown();
            session.confirmManually(choice, currentObservation);
            confirmedGame = session.game;
            renderEarlierTurns();
            trace.field("game_resolution", "manual");
            selectingGame = false;
            if (canRememberSelection(currentObservation)) {
                manuallyConfirmedRom = currentObservation.game;
                manuallyConfirmedTitle = choice;
            }
            gameNotice.setVisibility(View.GONE);
            updateControls();
            if (choosingGameOnly) {
                trace.finish("game_selected");
                choosingGameOnly = false;
                displayedTurn = session.latest();
                renderEarlierTurns();
                if (displayedTurn != null) renderTurn(displayedTurn);
                else setStatus(0);
                updateControls();
            } else if (captured || !pendingQuestion.isEmpty()) {
                answerCapturedFrame();
            } else {
                captureFrame();
            }
        });
    }

    private void startNewTopic() {
        if (!isUsable()) return;
        requestId++;
        if (work != null) work.cancel(true);
        work = null;
        if (trace != null) trace.finish("new_topic");
        trace = null;
        asking = false;
        capturing = false;
        selectingGame = false;
        choosingGameOnly = false;
        lookupMode = GuideAskTopic.Lookup.AUTOMATIC;
        pendingQuestion = "";
        clarificationBase = "";
        screenText = "";
        frame = "";
        capturedScene = null;
        captured = false;
        displayedTurn = null;
        session.newTopic();
        confirmedGame = session.game;
        question.setText("");
        clearResult();
        renderEarlierTurns();
        updateControls();
        body.post(() -> body.scrollTo(0, 0));
    }

    private void changeSelection() {
        listener.afterTextInput(() -> checkRom(true, "", false, true, GuideAskTopic.Lookup.AUTOMATIC));
    }

    void captureScreen() {
        checkRom(false, "", false, true, GuideAskTopic.Lookup.AUTOMATIC);
    }

    private void checkRom(boolean choose, String typedQuestion, boolean continued,
            boolean keepTopic, GuideAskTopic.Lookup lookup) {
        if (released || !listener.isOpen() || capturing || asking) return;
        boolean verify = lookup != GuideAskTopic.Lookup.AUTOMATIC;
        int generation = ++requestId;
        if (!keepTopic) session.newTopic();
        choosingGameOnly = choose;
        lookupMode = lookup;
        capturing = true;
        if (trace != null) trace.finish("replaced");
        trace = new GuideAskTrace(getContext(), choose ? "game"
                : verify ? "verify" : continued ? "detail"
                : typedQuestion.isEmpty() ? "screen" : keepTopic ? "follow_up" : "typed");
        pendingQuestion = typedQuestion;
        clarificationBase = "";
        clarificationUsed = continued;
        confirmedQuestion = false;
        clearResult();
        displayedTurn = null;
        renderEarlierTurns();
        screenText = "";
        frame = "";
        capturedScene = null;
        captured = false;
        selectingGame = false;
        updateControls();
        setStatus(R.string.guide_ask_checking_game);
        scrollToCurrent();
        listener.observeRom(observation -> {
            if (generation != requestId || !isUsable()) return;
            currentObservation = observation;
            GameContextSnapshot game = observation.game;
            trace.field("rom", game.state.name());
            trace.mark("rom_checked");
            boolean conflict = session.conflictsWith(observation);
            if (conflict) {
                session.clearConversation();
                confirmedGame = "";
                renderEarlierTurns();
            }
            if (!choose && session.canReuseGame(observation)) {
                confirmedGame = session.game;
                if (observation.hasCurrentGame() || observation.hasFreshLaunchTitle()) {
                    confirmGameContext(confirmedGame, observation);
                }
                gameNotice.setVisibility(GONE);
                trace.field("game_resolution", "session");
                continueAfterGameCheck();
                return;
            }
            boolean confirmedBefore = canRememberSelection(observation)
                    && game.pid == manuallyConfirmedRom.pid
                    && game.packageName.equals(manuallyConfirmedRom.packageName)
                    && game.kind.equals(manuallyConfirmedRom.kind)
                    && game.identityKey.equals(manuallyConfirmedRom.identityKey);
            String verified = observation.verifiedTitle();
            if (!choose && (!verified.isEmpty() || (!conflict && confirmedBefore))) {
                confirmGameContext(confirmedBefore && !conflict ? manuallyConfirmedTitle
                        : GuideAskSearch.bounded(verified, MAX_GAME), observation);
                trace.field("game_resolution", observation.nativeApp == null ? "rom" : "native_app");
                gameNotice.setVisibility(GONE);
                continueAfterGameCheck();
                return;
            }
            GuideNativeGame nativeApp = observation.nativeApp;
            if (!choose && !conflict && nativeApp == null && !verify
                    && provider != null && !typedQuestion.isEmpty()
                    && !GuideAskIntent.needsFreshScreen(typedQuestion, session.latest() != null)) {
                confirmGameContext("", observation);
                trace.field("game_resolution", "unspecified");
                continueAfterGameCheck();
                return;
            }
            String candidate = observation.detectedCandidate();
            if (candidate.isEmpty() && nativeApp != null) candidate = nativeApp.title;
            if (candidate.isEmpty() && observation.canSuggestBinding(boundPackage)) {
                candidate = boundGame;
            }
            if (choose && !confirmedGame.isEmpty()) candidate = confirmedGame;
            confirmedGame = "";
            selectingGame = true;
            gameInput.setText(GuideAskSearch.bounded(candidate, MAX_GAME), false);
            populateBoundChoices(observation.boundTitles, candidate);
            gameNotice.setText(game.state == GameContextSnapshot.State.NONE
                    ? R.string.guide_ask_no_running_game : observation.usesHistory()
                    ? R.string.guide_ask_confirm_history : R.string.guide_ask_check_unconfirmed);
            continueAfterGameCheck();
        });
    }

    private void confirmGameContext(String title, GuideRomObservation observation) {
        session.confirm(title, observation);
        confirmedGame = session.game;
        renderEarlierTurns();
    }

    private void continueAfterGameCheck() {
        if (choosingGameOnly) {
            capturing = false;
            finishGamePreview(GuideAskCloud.Scene.EMPTY);
            scrollToCurrent();
            return;
        }
        if (pendingQuestion.isEmpty()) {
            captureFrame();
            return;
        }
        capturing = false;
        if (selectingGame) {
            finishGamePreview(GuideAskCloud.Scene.EMPTY);
            scrollToCurrent();
        } else {
            answerCapturedFrame();
        }
    }

    private static boolean canRememberSelection(GuideRomObservation observation) {
        return observation != null && observation.upper != null
                && observation.game.state == GameContextSnapshot.State.ACTIVE
                && observation.game.pid > 0 && !observation.game.identityKey.isEmpty()
                && observation.upper.packageName.equals(observation.game.packageName);
    }

    private void populateBoundChoices(List<String> titles, String candidate) {
        boundChoices.removeAllViews();
        boundExpanded = candidate.isEmpty();
        for (String title : titles) {
            if (title.equals(candidate)) continue;
            Button row = HeimdallUi.baseButton(getContext(), title, () -> {
                gameInput.setText(title, false);
                confirmSelection();
            });
            row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            LayoutParams params = new LayoutParams(-1, dp(44));
            params.topMargin = dp(4);
            boundChoices.addView(row, params);
        }
    }

    private void captureFrame() {
        captureFrame(this::finishCapture);
    }

    private void captureFrame(BiConsumer<String, Integer> completed) {
        capturing = true;
        updateControls();
        if (screenInput == GuideAiSettings.ScreenInput.ASK) {
            int generation = requestId;
            setStatus(R.string.guide_ai_screen_choice_prompt);
            addStarter(clarifications, R.string.guide_ai_screen_send, () ->
                    chooseScreenInput(generation, GuideAiSettings.ScreenInput.IMAGE, completed));
            addStarter(clarifications, R.string.guide_ai_screen_ocr, () ->
                    chooseScreenInput(generation, GuideAiSettings.ScreenInput.OCR, completed));
            addStarter(clarifications, android.R.string.cancel, () -> {
                if (generation == requestId && isUsable()) cancelScreenInput(0, "screen_choice_cancelled");
            });
            clarifications.setVisibility(VISIBLE);
            scrollToCurrent();
            return;
        }
        takeScreenshot(completed);
    }

    private void updateScreenInputNotice() {
        screenInputNotice.setText(provider == null ? R.string.guide_ask_cloud_setup
                : screenInput == GuideAiSettings.ScreenInput.IMAGE ? R.string.guide_ai_image_notice
                : screenInput == GuideAiSettings.ScreenInput.OCR ? R.string.guide_ai_text_notice
                : R.string.guide_ai_screen_choice_prompt);
    }

    private void chooseScreenInput(int generation, GuideAiSettings.ScreenInput choice,
            BiConsumer<String, Integer> completed) {
        if (generation != requestId || !isUsable() || screenInput != GuideAiSettings.ScreenInput.ASK) return;
        if (!TranslationSettingsStore.saveGuideScreenInput(getContext(), provider, choice)) {
            cancelScreenInput(R.string.guide_ai_screen_choice_failed, "screen_choice_save_failed");
            return;
        }
        screenInput = choice;
        updateScreenInputNotice();
        clarifications.removeAllViews();
        clarifications.setVisibility(GONE);
        takeScreenshot(completed);
    }

    private void cancelScreenInput(int message, String outcome) {
        capturing = false;
        selectingGame = false;
        trace.finish(outcome);
        trace = null;
        String draft = pendingQuestion;
        pendingQuestion = "";
        clearResult();
        displayedTurn = session.latest();
        renderEarlierTurns();
        if (displayedTurn != null) renderTurn(displayedTurn);
        if (!draft.isEmpty()) question.setText(draft);
        if (message != 0) setStatus(message);
        updateControls();
    }

    private void takeScreenshot(BiConsumer<String, Integer> completed) {
        int generation = requestId;
        boolean sendImage = screenInput == GuideAiSettings.ScreenInput.IMAGE;
        setStatus(R.string.guide_ask_capturing);
        ThorAccessibilityService.captureDisplayRegion(getContext(), Display.DEFAULT_DISPLAY,
                0f, 0f, 1f, 1f, 1920, new ThorAccessibilityService.ScreenshotCallback() {
                    @Override public void onCaptured(Bitmap bitmap) {
                        FRAME_WORKER.execute(() -> {
                            String encoded = sendImage ? encodeFrame(bitmap) : "";
                            main.post(() -> {
                                if (generation != requestId || !isUsable()) {
                                    bitmap.recycle();
                                    return;
                                }
                                frame = encoded;
                                ocr.read(bitmap, uiLocale(), text -> {
                                    if (generation == requestId && !released) completed.accept(text, 0);
                                });
                            });
                        });
                    }

                    @Override public void onError(String message) {
                        main.post(() -> {
                            if (generation == requestId && !released) {
                                completed.accept("", R.string.guide_ask_capture_failed);
                            }
                        });
                    }
                });
    }

    private static String encodeFrame(Bitmap bitmap) {
        try (ByteArrayOutputStream jpeg = new ByteArrayOutputStream()) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, jpeg)) return "";
            return Base64.getEncoder().encodeToString(jpeg.toByteArray());
        } catch (Exception unavailable) {
            return "";
        }
    }

    private void finishCapture(String text, int failure) {
        if (!isUsable()) return;
        recordCapture(text, failure);
        if (failure == 0) {
            if (selectingGame) previewBeforeGameChoice();
            else answerCapturedFrame();
            return;
        }
        if (selectingGame) gameNotice.setVisibility(VISIBLE);
        if (!selectingGame) trace.finish("capture_unavailable");
        setStatus(failure);
        updateControls();
    }

    private void recordCapture(String text, int failure) {
        capturing = false;
        trace.field("capture", failure != 0 ? "failed" : frame.isEmpty() ? "ocr_only" : "image");
        trace.mark("capture_checked");
        screenText = GuideAskSearch.bounded(text.replaceAll("\\s+", " "), MAX_SCREEN);
        captured = failure == 0;
    }

    private void previewBeforeGameChoice() {
        if (provider == null || !pendingQuestion.isEmpty()
                || (frame.isEmpty() && screenText.isEmpty())) {
            finishGamePreview(GuideAskCloud.Scene.EMPTY);
            return;
        }
        asking = true;
        updateControls();
        setStatus(R.string.guide_ask_analyzing_image);
        int request = ++requestId;
        String jpeg = frame;
        String ocrText = screenText;
        String prompt = pendingQuestion.isEmpty()
                ? getContext().getString(R.string.guide_ask_next_step) : pendingQuestion;
        Locale locale = uiLocale();
        GuideAskTrace requestTrace = trace;
        work = WORKER.submit(() -> {
            GuideAskCloud.Scene scene;
            try {
                scene = new GuideAskCloud(provider, requestTrace)
                        .analyze(null, prompt, ocrText, jpeg, locale);
            } catch (InterruptedException cancelled) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception unavailable) {
                scene = GuideAskCloud.Scene.EMPTY;
            }
            GuideAskCloud.Scene result = scene;
            main.post(() -> {
                if (request == requestId && isUsable()) finishGamePreview(result);
            });
        });
    }

    private void finishGamePreview(GuideAskCloud.Scene scene) {
        asking = false;
        work = null;
        showScene(scene);
        gameNotice.setVisibility(VISIBLE);
        setStatus(0);
        updateControls();
    }

    private void answerCapturedFrame() {
        if (!pendingQuestion.isEmpty()) question.setText("");
        runAnswer(pendingQuestion.isEmpty()
                ? getContext().getString(R.string.guide_ask_next_step) : pendingQuestion);
    }

    private void requestAnswer() {
        submitQuestion(question.getText().toString().trim(), false);
    }

    private void submitQuestion(String typed, boolean explicitFollowUp) {
        GuideAskTopic.Lookup lookup = GuideAskTopic.lookup(typed);
        GuideAskSession.Turn previous = session.latest();
        if (previous != null && GuideAskTopic.isSourceFollowUp(typed)) {
            submitQuestion(previous.prompt, true, lookup);
        } else {
            submitQuestion(typed, explicitFollowUp, lookup);
        }
    }

    private void submitQuestion(String typed, boolean explicitFollowUp, GuideAskTopic.Lookup lookup) {
        if (typed.isEmpty() || released || asking || capturing) return;
        boolean continued = lookup == GuideAskTopic.Lookup.AUTOMATIC && !clarificationBase.isEmpty()
                && GuideAskTopic.isClarificationReply(typed);
        if (continued && !isUsable()) return;
        String prompt = continued ? clarificationBase + "\n" + typed : typed;
        boolean keepTopic = continued || (session.latest() != null
                && (explicitFollowUp || GuideAskTopic.continues(typed)));
        listener.afterTextInput(() -> checkRom(false, prompt, continued, keepTopic, lookup));
    }

    private void runAnswer(String prompt) {
        runAnswer(prompt, null);
    }

    private void runAnswer(String prompt, PreparedQuestion prepared) {
        if (!isUsable() || asking || capturing
                || (confirmedGame.isEmpty() && (provider == null || pendingQuestion.isEmpty()))) return;
        int request = ++requestId;
        String title = confirmedGame;
        String screen = screenText;
        String jpeg = frame;
        boolean hasCapture = captured;
        List<GuideAskSession.Turn> recent = session.context();
        boolean recentEvidence = recent.stream().anyMatch(turn -> turn.verified);
        boolean verify = lookupMode != GuideAskTopic.Lookup.AUTOMATIC;
        boolean webRequested = lookupMode == GuideAskTopic.Lookup.WEB;
        boolean localRequested = lookupMode == GuideAskTopic.Lookup.LOCAL;
        String playerQuestion = pendingQuestion;
        boolean allowClarification = !clarificationUsed;
        boolean confirmed = confirmedQuestion;
        GuideAskTrace requestTrace = trace;
        if (!title.contains("/") && !title.contains("\\")) {
            requestTrace.field("game", GuideAskSearch.bounded(title, MAX_GAME));
        }
        Locale locale = uiLocale();
        List<GuideEntry> library = new ArrayList<>(guides);
        GuideRomObservation confirmedObservation = session.observation;
        String boundName = confirmedObservation == null
                ? "" : confirmedObservation.boundGuideName(
                        guideProfile, title, session.confirmedManually);
        Context app = getContext().getApplicationContext();
        asking = true;
        answerUsesOnlyOcr = false;
        updateControls();
        askedQuestion.setText(pendingQuestion.isEmpty()
                ? getContext().getString(R.string.guide_ask_starter_screen) : pendingQuestion);
        askedQuestion.setVisibility(VISIBLE);
        setStatus(R.string.guide_ask_analyzing_question);
        scrollToCurrent();
        work = WORKER.submit(() -> {
            List<GuideAskSearch.Source> local = Collections.emptyList();
            List<GuideAskSearch.Source> retrieved = new ArrayList<>();
            String result = "cancelled";
            boolean waitingForCapture = false;
            try {
                GuideWork game = GuideWork.forProfile(title, boundName, library);
                if (provider == null) {
                    if (!hasCapture) requestTrace.field("capture", "skipped");
                    boolean alternativeRoute = !confirmed
                            && GuideAskSearch.mentionsAlternativeRoute(game, playerQuestion);
                    local = GuideAskSearch.find(app, library, prompt, "",
                            playerQuestion.isEmpty() || confirmed ? screen : "", game,
                            alternativeRoute);
                    requestTrace.add("local_passages", local.size());
                    result = local.isEmpty() ? "provider_unavailable" : "local_passages_only";
                    deliver(request, local.isEmpty() ? R.string.guide_ask_cloud_setup
                            : R.string.guide_ask_local_matches, null, local);
                    return;
                }
                GuideAskCloud cloud = prepared == null
                        ? new GuideAskCloud(provider, requestTrace) : prepared.cloud;
                boolean webPreferred = GuideAskTopic.benefitsFromWebGuide(playerQuestion);
                if (title.isEmpty() || (!verify && !confirmed && !hasCapture
                        && !playerQuestion.isEmpty() && library.isEmpty() && !webPreferred
                        && !recentEvidence
                        && !GuideAskIntent.needsFreshScreen(playerQuestion, !recent.isEmpty()))) {
                    requestTrace.field("capture", "skipped");
                    requestTrace.field("context_used", "text");
                    result = deliverDirect(request, cloud, title, prompt, "", "", locale, recent);
                    return;
                }
                if (prepared != null) {
                    game = prepared.game;
                } else {
                    boolean hasBoundAlias = !GuideWork.key(game.searchTitle).equals(GuideWork.key(title));
                    if (hasBoundAlias) requestTrace.field("guide_identity", "bound_profile");
                    boolean useCachedWork = localRequested || hasBoundAlias
                            || !game.chineseSearchTitle(locale).isEmpty()
                            || (webRequested && "zh".equals(locale.getLanguage()));
                    game = useCachedWork ? GuideGameCatalog.cached(game) : GuideGameCatalog.resolve(title);
                    requestTrace.field("catalog", game.catalogId.isEmpty() ? "literal" : "matched");
                    requestTrace.mark("catalog_ready");
                }
                if (game.needsWorkSelection()) {
                    result = "needs_game_selection";
                    deliver(request, R.string.guide_ask_select_work, null, local);
                    return;
                }
                boolean alternativeRoute = !confirmed
                        && GuideAskSearch.mentionsAlternativeRoute(game, playerQuestion);
                requestTrace.field("route", alternativeRoute ? "alternative" : "normal");
                GuideAskCloud.Scene textAnalysis = prepared == null
                        ? GuideAskCloud.Scene.EMPTY : prepared.text;
                if (prepared == null && !playerQuestion.isEmpty() && !confirmed) {
                    stage(request, R.string.guide_ask_analyzing_question);
                    try {
                        textAnalysis = cloud.analyze(game, prompt, "", "", locale, recent);
                    } catch (InterruptedException cancelled) {
                        throw cancelled;
                    } catch (Exception unavailable) {
                        requestTrace.field("text_analysis", "unavailable");
                    }
                    requestTrace.field("text_specific",
                            String.valueOf(GuideAskIntent.hasSpecificQuestion(textAnalysis)));
                    requestTrace.field("text_needs_screen", String.valueOf(textAnalysis.requiresScreen));
                }
                boolean usesScreen = recent.isEmpty()
                        ? GuideAskIntent.usesScreen(playerQuestion, confirmed, textAnalysis)
                        : playerQuestion.isEmpty() || confirmed
                            || GuideAskIntent.needsFreshScreen(playerQuestion, true);
                if (usesScreen && !hasCapture && prepared == null && !playerQuestion.isEmpty()) {
                    PreparedQuestion next = new PreparedQuestion(game, cloud, textAnalysis);
                    waitingForCapture = true;
                    main.post(() -> captureForQuestion(request, prompt, next));
                    return;
                }
                if (!usesScreen && !hasCapture) requestTrace.field("capture", "skipped");
                String relevantScreen = usesScreen ? screen : "";
                String relevantImage = usesScreen ? jpeg : "";
                requestTrace.field("context_used", !relevantImage.isEmpty() ? "image"
                        : !relevantScreen.isEmpty() ? "ocr" : "text");
                GuideAskCloud.Scene sceneAnalysis = textAnalysis;
                if (usesScreen && (!relevantImage.isEmpty() || !relevantScreen.isEmpty())) {
                    stage(request, R.string.guide_ask_analyzing_image);
                    try {
                        GuideAskCloud.ScreenAnalysis analysis = cloud.analyzeScreen(game, prompt,
                                relevantScreen, relevantImage, locale, recent);
                        sceneAnalysis = analysis.scene;
                        relevantImage = analysis.image;
                    } catch (InterruptedException cancelled) {
                        throw cancelled;
                    } catch (Exception unavailable) {
                        if (playerQuestion.isEmpty()) throw unavailable;
                        requestTrace.field("image_analysis", "unavailable");
                        relevantImage = "";
                    }
                }
                boolean ocrOnly = relevantImage.isEmpty() && !relevantScreen.isEmpty();
                if (ocrOnly) requestTrace.field("context_used", "ocr");
                GuideAskCloud.Scene scene = sceneAnalysis;
                if (playerQuestion.isEmpty() && relevantImage.isEmpty() && relevantScreen.isEmpty()) {
                    result = "no_screen_clues";
                    deliverUnanswered(request, scene, false, allowClarification);
                    return;
                }
                main.post(() -> {
                    if (request == requestId && !released) {
                        archivedScene = scene.visible;
                        answerUsesOnlyOcr = ocrOnly;
                    }
                });
                GuideAskIntent intent = GuideAskIntent.resolve(
                        playerQuestion, confirmed, textAnalysis, scene);
                String objective = intent.primary();
                String clues = intent.context();
                requestTrace.field("intent", intent.playerLed ? "player" : "screen");
                requestTrace.mark("intent_ready");
                Log.d(TAG, "scene image=" + !relevantImage.isEmpty() + " clues=" + !clues.isEmpty()
                        + " objective=" + !objective.isEmpty() + " questions=" + scene.questions.size());
                if (!intent.playerLed && !scene.screenIdentifiesQuestion && allowClarification
                        && !scene.questions.isEmpty()) {
                    result = "clarify_screen";
                    deliverUnanswered(request, scene, false, true);
                    return;
                }
                if (!webRequested) {
                    local = GuideAskSearch.find(app, library, objective, clues, relevantScreen, game,
                            alternativeRoute);
                    requestTrace.add("local_passages", local.size());
                    requestTrace.mark("library_checked");
                    retrieved.addAll(local);
                    List<GuideAskSearch.Source> available = new ArrayList<>(local);
                    if (!usesScreen) {
                        for (int i = recent.size() - 1; i >= 0; i--) {
                            GuideAskSession.Turn turn = recent.get(i);
                            if (!turn.verified) continue;
                            for (GuideAskSearch.Source source : turn.sources) {
                                if ((!localRequested || source.guide != null)
                                        && GuideAskSearch.allowsRoute(game, source.title, alternativeRoute)) {
                                    available.add(source);
                                }
                            }
                        }
                    }
                    if (!available.isEmpty()) {
                        stage(request, R.string.guide_ask_reading_sources);
                        GuideAskCloud.Answer answer = cloud.answer(game, prompt, relevantScreen,
                                scene, intent, relevantImage, locale, uniqueSources(available),
                                alternativeRoute, recent);
                        if (answer != null) {
                            boolean usesWebEvidence = answer.sources.stream()
                                    .anyMatch(source -> source.guide == null);
                            result = usesWebEvidence ? "answered_with_prior_web" : "answered_local";
                            deliver(request, usesWebEvidence ? R.string.guide_ask_web_answer
                                    : R.string.guide_ask_local_answer, answer, answer.sources);
                            return;
                        }
                    }
                }
                if (!localRequested && (verify || usesScreen || webPreferred || recentEvidence)) {
                    GuideAskPublicWeb web = new GuideAskPublicWeb(requestTrace);
                    List<String> links = GuideAskWebSources.profileLinks(library, prompt,
                            objective + " " + clues);
                    if (!links.isEmpty()) {
                        stage(request, R.string.guide_ask_reading_links);
                        List<GuideAskSearch.Source> matches = web.readSaved(game, links, intent,
                                relevantScreen, alternativeRoute);
                        retrieved.addAll(matches);
                        GuideAskCloud.Answer answer = cloud.answer(game, prompt, relevantScreen,
                                scene, intent, relevantImage, locale, matches, alternativeRoute, recent);
                        if (answer != null) {
                            result = "answered_saved_link";
                            deliver(request, R.string.guide_ask_link_answer, answer, answer.sources);
                            return;
                        }
                    }
                    stage(request, R.string.guide_ask_searching_web);
                    List<GuideAskSearch.Source> matches = web.search(game, intent, relevantScreen,
                            alternativeRoute, locale);
                    retrieved.addAll(matches);
                    GuideAskCloud.Answer answer = cloud.answer(game, prompt, relevantScreen, scene,
                            intent, relevantImage, locale, matches, alternativeRoute, recent);
                    if (answer != null) {
                        result = "answered_web";
                        deliver(request, R.string.guide_ask_web_answer, answer, answer.sources);
                        return;
                    }
                }
                if (!retrieved.isEmpty()) {
                    result = requestTrace.unanswered();
                    deliverSourceFallback(request, R.string.guide_ask_source_fallback, retrieved);
                } else if (verify) {
                    result = requestTrace.unanswered();
                    if (localRequested) {
                        deliver(request, R.string.guide_ai_no_local_evidence, null, local,
                                allowClarification ? scene.missingDetail : "");
                    } else {
                        deliverUnanswered(request, scene, intent.playerLed, allowClarification);
                    }
                } else {
                    result = deliverDirect(request, cloud, title, prompt, relevantScreen,
                            relevantImage, locale, recent);
                }
            } catch (InterruptedException cancelled) {
                Thread.currentThread().interrupt();
            } catch (SocketTimeoutException timeout) {
                result = "model_timeout";
                deliverSourceFallback(request, R.string.guide_ask_model_timeout, retrieved);
            } catch (GuideAskCloud.IncompleteReply incomplete) {
                result = "model_incomplete";
                deliverSourceFallback(request, R.string.guide_ask_reply_incomplete, retrieved);
            } catch (Exception failure) {
                result = "request_failed";
                requestTrace.field("error", failure.getClass().getSimpleName());
                Log.d(TAG, "request failure=" + failure.getClass().getSimpleName());
                deliverSourceFallback(request, R.string.guide_ask_request_failed, retrieved);
            } finally {
                if (!waitingForCapture) requestTrace.finish(result);
            }
        });
    }

    private void deliverSourceFallback(int request, int message,
            List<GuideAskSearch.Source> sources) {
        GuideAskSearch.rankEvidence(sources);
        deliver(request, message, null, sources.isEmpty() ? Collections.emptyList()
                : Collections.singletonList(sources.get(0)));
    }

    private String deliverDirect(int request, GuideAskCloud cloud, String title, String question,
            String screen, String image, Locale locale, List<GuideAskSession.Turn> recent)
            throws Exception {
        stage(request, R.string.guide_ask_analyzing_question);
        GuideAskCloud.Answer answer = cloud.directAnswer(title, question, screen, image, locale, recent);
        if (!answer.text.isEmpty()) {
            deliver(request, R.string.guide_ask_unverified, answer, Collections.emptyList());
            return "answered_unverified";
        }
        deliver(request, R.string.guide_ask_no_direct_answer, null, Collections.emptyList(),
                answer.clarification);
        return answer.clarification.isEmpty() ? "no_direct_answer" : "clarify_direct";
    }

    private void captureForQuestion(int request, String prompt, PreparedQuestion prepared) {
        if (request != requestId || !isUsable()) return;
        asking = false;
        work = null;
        captureFrame((text, failure) -> {
            if (request != requestId || !isUsable()) return;
            recordCapture(text, failure);
            runAnswer(prompt, prepared);
        });
    }

    private void stage(int request, int message) {
        main.post(() -> {
            if (request == requestId && isUsable()) setStatus(message);
        });
    }

    private void deliverUnanswered(int request, GuideAskCloud.Scene scene, boolean playerLed,
            boolean allowClarification) {
        int noEvidence = playerLed ? R.string.guide_ask_no_text_evidence
                : R.string.guide_ask_no_evidence;
        if (allowClarification && playerLed && !scene.missingDetail.isEmpty()) {
            deliver(request, noEvidence, null, Collections.emptyList(),
                    scene.missingDetail);
            return;
        }
        if (!allowClarification || playerLed || scene.questions.isEmpty()) {
            deliver(request, noEvidence, null, Collections.emptyList());
            return;
        }
        main.post(() -> {
            if (request != requestId || !isUsable()) return;
            asking = false;
            work = null;
            capturedScene = scene;
            setStatus(R.string.guide_ask_confirm_question);
            showScene(scene);
            for (String question : scene.questions) {
                Button option = HeimdallUi.baseButton(getContext(), question,
                        () -> listener.afterTextInput(() -> answerClarification(question)));
                option.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                option.setMinHeight(dp(44));
                LayoutParams params = new LayoutParams(-1, -2);
                params.bottomMargin = dp(6);
                clarifications.addView(option, params);
            }
            clarifications.setVisibility(VISIBLE);
            showSaveResult();
            updateControls();
        });
    }

    private void answerClarification(String question) {
        if (!isUsable() || asking || capturing || capturedScene == null) return;
        trace = new GuideAskTrace(getContext(), "selected");
        trace.field("capture", "reused");
        clarificationUsed = true;
        confirmedQuestion = true;
        pendingQuestion = question;
        capturedScene = null;
        clearResult();
        runAnswer(question);
    }

    private void showScene(GuideAskCloud.Scene scene) {
        scenePreview.setText(scene.visible);
        scenePreview.setVisibility(scene.visible.isEmpty() ? GONE : VISIBLE);
    }

    private void deliver(int request, int message, GuideAskCloud.Answer answer,
            List<GuideAskSearch.Source> sources) {
        deliver(request, message, answer, sources, "");
    }

    private void deliver(int request, int message, GuideAskCloud.Answer answer,
            List<GuideAskSearch.Source> sources, String missingDetail) {
        main.post(() -> {
            if (request != requestId || !isUsable()) return;
            listener.validateBeforeDelivery(valid -> {
                if (request != requestId || !isUsable()) return;
                if (valid) {
                    showDeliveredAnswer(message, answer, sources, missingDetail);
                } else {
                    asking = false;
                    work = null;
                    updateControls();
                    setStatus(R.string.guide_ask_game_recheck);
                }
            });
        });
    }

    private void showDeliveredAnswer(int message, GuideAskCloud.Answer answer,
            List<GuideAskSearch.Source> sources, String missingDetail) {
        asking = false;
        work = null;
        frame = "";
        screenText = "";
        capturedScene = null;
        captured = false;
        scenePreview.setVisibility(GONE);
        updateControls();
        String questionLabel = pendingQuestion.isEmpty()
                ? getContext().getString(R.string.guide_ask_starter_screen) : pendingQuestion;
        String archivePrompt = pendingQuestion.isEmpty()
                ? getContext().getString(R.string.guide_ask_next_step) : pendingQuestion;
        if (pendingQuestion.isEmpty() && !archivedScene.isEmpty()) {
            archivePrompt += "\n" + archivedScene;
        }
        boolean verified = answer != null && !answer.sources.isEmpty();
        String statusText = !missingDetail.isEmpty() ? missingDetail
                : verified ? "" : getContext().getString(message);
        if (answer != null && answerUsesOnlyOcr) {
            String input = getContext().getString(R.string.guide_ai_ocr_answer);
            statusText = statusText.isEmpty() ? input : statusText + "\n" + input;
        }
        displayedTurn = new GuideAskSession.Turn(questionLabel, archivePrompt,
                answer == null ? "" : answer.text, statusText,
                missingDetail.isEmpty() ? "" : pendingQuestion, archivedScene,
                uniqueSources(sources), trace.startedAt, session.activeTopic(), verified);
        session.append(displayedTurn);
        renderEarlierTurns();
        renderTurn(displayedTurn);
        updateControls();
        scrollToCurrent();
    }

    private void renderTurn(GuideAskSession.Turn turn) {
        pendingQuestion = turn.prompt;
        clarificationBase = turn.clarification;
        askedQuestion.setText(turn.question);
        askedQuestion.setVisibility(VISIBLE);
        status.setText(turn.status);
        status.setVisibility(turn.status.isEmpty() ? GONE : VISIBLE);
        boolean answered = !turn.answer.isEmpty();
        answerText.setText(styleAnswer(turn.answer));
        answerText.setVisibility(answered ? VISIBLE : GONE);
        answerIdentity.setVisibility(answered ? VISIBLE : GONE);
        answerSources = turn.sources;
        sourceAccess.setVisibility(answerSources.isEmpty() ? GONE : VISIBLE);
        followUp.setVisibility(answered ? VISIBLE : GONE);
        verifyAnswer.setVisibility(answered && !turn.verified && provider != null ? VISIBLE : GONE);
        showSaveResult();
        if (turn.saved) {
            saveResult.setEnabled(false);
            saveResult.setText(R.string.guide_ask_saved);
        }
    }

    private CharSequence styleAnswer(String answer) {
        if (answer.isEmpty()) return answer;
        BreakIterator sentences = BreakIterator.getSentenceInstance(uiLocale());
        sentences.setText(answer);
        int end = sentences.next();
        int line = answer.indexOf('\n');
        if (line > 4 && (end == BreakIterator.DONE || line < end)) end = line;
        if (end == BreakIterator.DONE || end > 100) return answer;
        SpannableString styled = new SpannableString(answer);
        styled.setSpan(new StyleSpan(Typeface.BOLD), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new RelativeSizeSpan(1.22f), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return styled;
    }

    private void renderEarlierTurns() {
        earlierTurns.removeAllViews();
        for (GuideAskSession.Turn turn : session.turns) {
            if (turn == displayedTurn) continue;
            TextView previousQuestion = label(HeimdallUi.TYPE_HELP);
            previousQuestion.setText(turn.question);
            previousQuestion.setTextColor(HeimdallUi.mutedTextColor(getContext()));
            previousQuestion.setPadding(0, dp(10), 0, dp(4));
            earlierTurns.addView(previousQuestion, new LayoutParams(-1, -2));
            TextView previousAnswer = label(HeimdallUi.TYPE_BODY);
            previousAnswer.setGravity(Gravity.TOP | Gravity.START);
            previousAnswer.setText(turn.answer.isEmpty() ? turn.status : turn.verified
                    ? turn.answer : turn.status + "\n" + turn.answer);
            previousAnswer.setPadding(0, 0, 0, dp(10));
            earlierTurns.addView(previousAnswer, new LayoutParams(-1, -2));
        }
        earlierTurns.setVisibility(earlierTurns.getChildCount() == 0 ? GONE : VISIBLE);
    }

    private void scrollToCurrent() {
        body.post(() -> {
            if (!released) body.scrollTo(0, earlierTurns.getBottom());
        });
    }

    static List<GuideAskSearch.Source> uniqueSources(List<GuideAskSearch.Source> sources) {
        List<GuideAskSearch.Source> unique = new ArrayList<>();
        for (GuideAskSearch.Source source : sources) {
            boolean duplicate = unique.stream().anyMatch(existing -> source.guide == existing.guide
                    && source.anchor == existing.anchor && source.url.equals(existing.url)
                    && source.fingerprint.equals(existing.fingerprint)
                    && source.excerpt.equals(existing.excerpt));
            if (!duplicate) unique.add(source);
        }
        return unique;
    }

    private void openSources() {
        if (answerSources.size() == 1 && answerSources.get(0).guide != null) {
            openSource(answerSources.get(0));
            return;
        }
        if (sourceList.getVisibility() == VISIBLE) {
            sourceList.setVisibility(GONE);
            return;
        }
        sourceList.removeAllViews();
        for (int i = 0; i < answerSources.size(); i++) {
            GuideAskSearch.Source source = answerSources.get(i);
            String host = android.net.Uri.parse(source.url).getHost();
            String label = getContext().getString(host == null ? R.string.guide_ask_library_source
                    : R.string.guide_ask_web_source, i + 1, host);
            Button open = HeimdallUi.baseButton(getContext(), label, () -> openSource(source));
            open.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            LayoutParams params = new LayoutParams(-1, dp(44));
            params.topMargin = dp(4);
            sourceList.addView(open, params);
            TextView excerpt = label(HeimdallUi.TYPE_BODY);
            excerpt.setText(source.excerpt);
            excerpt.setPadding(0, dp(6), 0, dp(10));
            sourceList.addView(excerpt, new LayoutParams(-1, -2));
        }
        sourceList.setVisibility(VISIBLE);
    }

    private void openSource(GuideAskSearch.Source source) {
        listener.afterTextInput(() -> {
            if (isUsable()) listener.onSource(source);
        });
    }

    private void clearResult() {
        archivedScene = "";
        saveResult.setVisibility(GONE);
        scenePreview.setVisibility(GONE);
        clarifications.setVisibility(GONE);
        clarifications.removeAllViews();
        answerText.setVisibility(GONE);
        answerIdentity.setVisibility(GONE);
        followUp.setVisibility(GONE);
        verifyAnswer.setVisibility(GONE);
        askedQuestion.setVisibility(GONE);
        sourceAccess.setVisibility(GONE);
        sourceList.setVisibility(GONE);
        sourceList.removeAllViews();
        answerSources = Collections.emptyList();
        setStatus(0);
    }

    private void showSaveResult() {
        saveResult.setText(R.string.guide_ask_save_result);
        saveResult.setEnabled(true);
        saveResult.setVisibility(VISIBLE);
    }

    private void saveResult() {
        if (!isUsable() || asking || capturing || (displayedTurn == null && trace == null)) return;
        GuideAskSession.Turn turn = displayedTurn;
        String prompt = turn != null ? turn.prompt : pendingQuestion.isEmpty()
                ? getContext().getString(R.string.guide_ask_next_step) : pendingQuestion;
        if (turn == null && pendingQuestion.isEmpty() && !archivedScene.isEmpty()) {
            prompt += "\n" + archivedScene;
        }
        String answer = turn == null ? "" : turn.answer;
        int generation = requestId;
        saveResult.setEnabled(false);
        GuideAskArchive.save(getContext(), turn == null ? trace.startedAt : turn.time,
                confirmedGame, prompt, answer, answerSources, saved -> {
            if (turn != null) turn.saved = saved;
            if (requestId != generation || released || saveResult.getVisibility() != VISIBLE) return;
            saveResult.setText(saved ? R.string.guide_ask_saved : R.string.guide_ask_save_failed);
            saveResult.setEnabled(!saved);
        });
    }

    private void setStatus(int message) {
        status.setVisibility(message == 0 ? GONE : VISIBLE);
        if (message != 0) status.setText(message);
    }

    private void updateGameLabel() {
        chosenGame.setText(!confirmedGame.isEmpty() ? confirmedGame.replaceFirst(
                "(?i)\\.(?:gba|gbc?|nds|sfc|smc|nes|zip|7z|chd|iso)$", "")
                : foregroundGame != null ? foregroundGame.confirmed ? foregroundGame.title
                : getContext().getString(R.string.guide_ask_detected_app, foregroundGame.title)
                : getContext().getString(R.string.guide_ask_game_hint));
    }

    private void updateControls() {
        boolean idle = !asking && !capturing;
        updateGameLabel();
        changeGame.setVisibility(idle && !selectingGame ? VISIBLE : GONE);
        gameEditor.setVisibility(selectingGame && idle ? VISIBLE : GONE);
        boolean showBindings = selectingGame && idle && boundChoices.getChildCount() > 0;
        boundToggle.setVisibility(showBindings ? VISIBLE : GONE);
        boundToggle.setSelected(boundExpanded);
        boundChoices.setVisibility(showBindings && boundExpanded ? VISIBLE : GONE);
        int footer = selectingGame && idle ? GONE : VISIBLE;
        questionRow.setVisibility(footer);
        footerDivider.setVisibility(compactInput != null ? GONE : footer);
        question.setEnabled(idle && !selectingGame);
        capture.setEnabled(idle && !selectingGame);
        newTopic.setVisibility(!idle || selectingGame || session.latest() != null ? VISIBLE : GONE);
        welcome.setVisibility(idle && !selectingGame && session.latest() == null
                && status.getVisibility() == GONE && scenePreview.getVisibility() == GONE
                && askedQuestion.getVisibility() == GONE ? VISIBLE : GONE);
        updateSend();
    }

    private void updateSend() {
        boolean enabled = !asking && !capturing && !selectingGame
                && !question.getText().toString().trim().isEmpty();
        ask.setEnabled(enabled);
        ask.setAlpha(enabled ? 1f : 0.42f);
    }

    private boolean isUsable() {
        if (released) return false;
        if (listener.isCurrent()) return true;
        listener.onGameChanged();
        return false;
    }

    @Override protected void onDetachedFromWindow() {
        release();
        super.onDetachedFromWindow();
    }

    private void release() {
        if (released) return;
        session.draft = question.getText().toString();
        if (session.draft.isEmpty() && (asking || capturing || selectingGame)) {
            session.draft = pendingQuestion;
        }
        session.scrollY = body.getScrollY();
        released = true;
        requestId++;
        if (work != null) work.cancel(true);
        if (trace != null) trace.finish("cancelled");
        frame = "";
        capturedScene = null;
        ocr.close();
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private View divider() {
        View view = new View(getContext());
        view.setBackgroundColor(HeimdallUi.componentColors(getContext()).structuralDivider);
        return view;
    }

    private ImageButton iconButton(int icon, int description, Runnable action) {
        Context context = getContext();
        ImageButton button = new ImageButton(context);
        button.setImageResource(icon);
        button.setColorFilter(HeimdallUi.mutedTextColor(context));
        button.setContentDescription(context.getString(description));
        button.setTooltipText(context.getString(description));
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(11), dp(11), dp(11), dp(11));
        button.setBackground(HeimdallUi.fullscreenToolbarControl(context, HeimdallUi.RADIUS_BUTTON));
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private void styleField(EditText field, int hint, int maxLength) {
        field.setSingleLine(true);
        field.setHint(hint);
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxLength)});
        field.setTextSize(13);
        field.setTextColor(HeimdallUi.textColor(getContext()));
        field.setHintTextColor(HeimdallUi.mutedTextColor(getContext()));
        field.setBackground(HeimdallUi.fieldPanel(getContext(), 8));
        field.setPadding(dp(10), 0, dp(10), 0);
    }

    private Button button(int title, Runnable action) {
        return HeimdallUi.baseButton(getContext(), getContext().getString(title), action);
    }

    private TextView label(int size) {
        TextView view = new TextView(getContext());
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setTextSize(size);
        view.setTypeface(HeimdallUi.typeface(false));
        view.setTextColor(HeimdallUi.textColor(getContext()));
        return view;
    }

    private Locale uiLocale() {
        String selected = AppLanguageManager.currentLanguage(getContext());
        return selected.isEmpty() ? getResources().getConfiguration().getLocales().get(0)
                : Locale.forLanguageTag(selected);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
