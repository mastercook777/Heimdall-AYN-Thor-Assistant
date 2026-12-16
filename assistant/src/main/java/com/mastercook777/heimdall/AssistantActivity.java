package com.mastercook777.heimdall;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityOptions;
import android.content.ClipData;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.projection.MediaProjectionManager;
import android.media.projection.MediaProjectionConfig;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.graphics.pdf.PdfRenderer;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AssistantActivity extends Activity {
    private static final PathInterpolator UI_EASE_OUT =
            new PathInterpolator(0.2f, 0f, 0f, 1f);
    private static final long TOUCH_SURFACE_PRESS_IN_MS = 70L;
    private static final long TOUCH_SURFACE_PRESS_OUT_MS = 110L;
    private static final long PANEL_ENTER_MS = 160L;
    private static final long PANEL_EXIT_MS = 110L;
    private static final long CONTENT_TRANSITION_MS = 160L;
    private static final long FULL_KEYBOARD_ENTER_MS = 150L;
    private static final long FULL_KEYBOARD_EXIT_MS = 120L;
    private static final long STARTUP_READINESS_MIN_VISIBLE_MS = 550L;
    private static final long STARTUP_READINESS_MAX_VISIBLE_MS = 2_400L;
    private static final int CONTENT_ENTER_TRANSLATION_DP = 32;
    private static final long SETTINGS_DOCK_EXIT_MS = 120L;
    private static final long SETTINGS_DOCK_ENTER_MS = 140L;
    private static final long SETTINGS_PAGE_ENTER_MS = 160L;
    private static final long SETTINGS_PAGE_EXIT_MS = 110L;
    private static final int SETTINGS_PAGE_ENTER_TRANSLATION_DP = 32;
    private static final int SETTINGS_PAGE_EXIT_TRANSLATION_DP = 24;
    private static final int SETTINGS_TRANSITION_NONE = 0;
    private static final int SETTINGS_TRANSITION_ENTERING = 1;
    private static final int SETTINGS_TRANSITION_EXITING = 2;
    private static final int REQUEST_GUIDE_FILE = 2101;
    private static final int REQUEST_MAP_FILE = 2102;
    private static final int REQUEST_EXPORT_PROFILES = 2103;
    private static final int REQUEST_IMPORT_PROFILES = 2104;
    private static final int REQUEST_GUIDE_TEXT_FILE = 2105;
    private static final int REQUEST_PROFILE_ICON = 2106;
    private static final int REQUEST_MACRO_ICON = 2107;
    private static final int REQUEST_SCREEN_RECORDING = 2108;
    private static final int REQUEST_RECORD_AUDIO = 2109;
    private static final int REQUEST_MAGNIFIER_PROJECTION = 2110;
    private static final int REQUEST_CANVAS_IMAGE = 2111;
    private static final int REQUEST_DIAGNOSTIC_EXPORT = 2112;
    private static final int REQUEST_CANVAS_SLIDESHOW_IMAGE = 2113;
    private static final int MAGNIFIER_REGION_START_MAX_ATTEMPTS = 12;
    private static final long MAGNIFIER_REGION_START_RETRY_MS = 150L;
    private static final int BG = HeimdallUi.COLOR_BG;
    private static final int PANEL = HeimdallUi.COLOR_SURFACE;
    private static final int PANEL_ALT = HeimdallUi.COLOR_SURFACE_RAISED;
    private static final int PANEL_SOFT = HeimdallUi.COLOR_SURFACE_SOFT;
    private static final int PRIMARY = HeimdallUi.COLOR_ACCENT;
    private static final int PRIMARY_DARK = HeimdallUi.COLOR_ACCENT_DARK;
    private static final int TEXT = HeimdallUi.COLOR_TEXT;
    private static final int MUTED = HeimdallUi.COLOR_TEXT_MUTED;
    private static final int BORDER = HeimdallUi.COLOR_BORDER;
    private static final int DANGER = HeimdallUi.COLOR_DANGER;
    private static final int DANGER_BG = HeimdallUi.COLOR_DANGER_BG;
    private static final int SCREEN_MAIN = 0;
    private static final int SCREEN_MAP = 1;
    private static final int SCREEN_GUIDE = 2;
    private static final int SCREEN_SETTINGS = 3;
    private static final int MAP_VIEW_LOCAL = 0;
    private static final int MAP_VIEW_INTERACTIVE = 1;
    private static final int SETTINGS_LAYOUT = 0;
    private static final int SETTINGS_TOUCHPAD = 1;
    private static final int SETTINGS_MACRO = 2;
    private static final int SETTINGS_INPUT = 3;
    private static final int SETTINGS_PROFILE = 4;
    private static final int SETTINGS_MAGNIFIER = 5;
    private static final int SETTINGS_APPEARANCE = 6;
    private static final int SETTINGS_DIAGNOSTICS = 7;
    private static final int SETTINGS_GETTING_STARTED = 8;
    private static final int SETTINGS_TRANSLATION = 9;
    private static final int SETTINGS_ABOUT = 10;
    private static final String STATE_ACTIVE_SCREEN = "heimdall.active_screen";
    private static final String STATE_GALLERY_CATEGORY = "heimdall.gallery_category";
    private static final String STATE_GALLERY_MAP_MODE = "heimdall.gallery_map_mode";
    private static final String STATE_SETTINGS_SECTION = "heimdall.settings_section";
    private static final String STATE_SETTINGS_SCROLL_Y = "heimdall.settings_scroll_y";
    private static final String STATE_LAYOUT_DRAFT = "heimdall.layout_draft";
    private static final String STATE_TOUCHPAD_DRAFT = "heimdall.touchpad_draft";
    private static final String STATE_MACRO_MAPPING_PROTECTION_DRAFT =
            "heimdall.macro_mapping_protection_draft";
    private static final String STATE_MACRO_SETTINGS_DRAFT = "heimdall.macro_settings_draft";
    private static final String STATE_PORTAL_SETTINGS = "heimdall.portal_settings";
    private static final String STATE_PORTAL_CONNECTION = "heimdall.portal_connection";
    private static final String STATE_MAGNIFIER_DRAFT = "heimdall.magnifier_draft";
    private static final String STATE_MAGNIFIER_DIRTY_MASK = "heimdall.magnifier_dirty_mask";
    private static final String STATE_TRANSLATION_DRAFT = "heimdall.translation_draft";
    private static final String STATE_THEME_DRAFT = "heimdall.theme_draft";
    private static final String STATE_APPEARANCE_TAB = "heimdall.appearance_tab";
    private static final String STATE_COMPATIBILITY_DRAFT = "heimdall.compatibility_draft";
    private static final String STATE_AUTO_SWITCH_DRAFT = "heimdall.auto_switch_draft";
    private static final String STATE_LIGHTING_DRAFT = "heimdall.lighting_draft";
    private static final String STATE_LIGHTING_BRIGHTNESS_DRAFT = "heimdall.lighting_brightness_draft";
    private static final String STATE_TOUCHPAD_ADVANCED = "heimdall.touchpad_advanced";
    private static final String STATE_INPUT_DIAGNOSTICS = "heimdall.input_diagnostics";
    private static final String STATE_PROFILE_DETAILS = "heimdall.profile_details";
    private static final String STATE_PROFILE_INPUTS_PRESENT = "heimdall.profile_inputs_present";
    private static final String STATE_PROFILE_NAME_DRAFT = "heimdall.profile_name_draft";
    private static final String STATE_PROFILE_PACKAGE_DRAFT = "heimdall.profile_package_draft";
    private static final String STATE_PROFILE_CONTEXT_BINDING_DRAFT =
            "heimdall.profile_context_binding_draft";
    private static final String STATE_PROFILE_DEFAULT_DRAFT = "heimdall.profile_default_draft";
    private static final String STATE_DESKTOP_PROFILE_DRAFT = "heimdall.desktop_profile_draft";
    private List<GameProfile> profiles;
    private GameProfile selectedProfile;
    private int selectedProfileIndex;
    private int activeScreen = SCREEN_MAIN;
    private int activeSettingsSection = SETTINGS_TOUCHPAD;
    private WidgetLayout draftWidgetLayout;
    private ScrollView settingsContentScroll;
    private LinearLayout settingsContentContainer;
    private int settingsContentScrollY;
    private ProfileIconView profileIconView;
    private TextView profileTitle;
    private final SystemStatusController systemStatusController =
            new SystemStatusController(this);
    private TextView statusText;
    private final List<MacroGridBinding> macroGrids = new ArrayList<>();
    private MacroSettingsDraft settingsMacroDraft;
    private MacroModuleSettingsView macroSettingsView;
    private final List<View> transientAnimatedViews = new ArrayList<>();
    private final List<View> closingAnimatedPanels = new ArrayList<>();
    private final List<PanelOverlay> panelOverlays = new ArrayList<>();
    private final List<DockNavButton> dockNavButtons = new ArrayList<>();
    private TextInputViewport overlayHost;
    private TextInputViewport contentHost;
    private TextInputViewport activeTextInputViewport;
    private LinearLayout playRoot;
    private View playHeader;
    private boolean compactNativeInput;
    private GuideAskPanel compactGuideInputPanel;
    private DockNavBar dockNavBar;
    private LinearLayout bottomDock;
    private View currentContentPage;
    private int contentTransitionGeneration;
    private int settingsTransitionGeneration;
    private int settingsTransitionState = SETTINGS_TRANSITION_NONE;
    private boolean closeSettingsAfterEnter;
    private AlertDialog widgetGridDialog;
    private LinearLayout profileList;
    private TouchPadView touchPadView;
    private VirtualMouseDispatcher virtualMouseDispatcher;
    private int virtualMouseSessionGeneration;
    private boolean virtualMouseReportErrors;
    private boolean virtualMouseErrorShown;
    private KeyboardInputSession keyboardInputSession;
    private boolean keyboardInputErrorShown;
    private boolean keyboardPadEditorActive;
    private FullVirtualKeyboardView fullVirtualKeyboardView;
    private boolean fullVirtualKeyboardClosing;
    private StartupReadinessCoordinator startupReadinessCoordinator;
    private StartupReadinessView startupReadinessView;
    private long startupReadinessShownAt;
    private FirstSetupView firstSetupView;
    private int targetDisplayId = Display.DEFAULT_DISPLAY;
    private int targetDisplayWidth;
    private int targetDisplayHeight;
    private int targetDisplayDensityDpi;
    private TouchpadSettings touchpadSettings;
    private String settingsTouchpadMode;
    private TouchpadSettings settingsTouchpadDraft;
    private boolean virtualMouseEntryHintPending;
    private static final int PROFILE_OVERVIEW = 0;
    private static final int PROFILE_EDIT = 1;
    private static final int PROFILE_BINDING = 2;
    private static final int PROFILE_DATA = 3;
    private int settingsProfileView = PROFILE_OVERVIEW;
    private int settingsNavScrollY;
    private EditText settingsProfileNameInput;
    private String settingsProfilePackageDraft;
    private TextView settingsProfileAppStatus;
    private GameContextBinding settingsGameContextBindingDraft;
    private TextView settingsDetectedGameStatus;
    private Button settingsBindPlatformButton;
    private SettingsSwitch settingsProfileDefaultInput;
    private SettingsSwitch settingsDesktopProfileInput;
    private PortalSettingsDraft portalSettingsDraft;
    private PortalSettingsView portalSettingsView;
    private boolean returnToPortalFromConnection;
    private WidgetLayout.Item translationEditorDraft;
    private TranslationProviderConfig settingsTranslationProviderDraft;
    private GuideAiSettings settingsGuideAiDraft;
    private boolean settingsGuideAiSelected = true;
    private boolean settingsAiEditorVisible;
    private boolean guideAiTestRunning;
    private Runnable translationEditorRefresh;
    private boolean translationRegionQuickEntry;
    private String settingsThemeDraft;
    private int settingsAppearanceTab = -1;
    private AppearanceSettingsView settingsAppearanceView;
    private Boolean settingsPerformanceCompatibilityDraft;
    private Boolean settingsAutoSwitchDraft;
    private Boolean settingsJoystickLightingDraft;
    private Integer settingsJoystickBrightnessDraft;
    private boolean showTouchpadAdvancedSettings;
    private boolean showInputDiagnostics;
    private boolean showProfileDetectionDetails;
    private final TouchpadSettingsController touchpadSettingsController =
            new TouchpadSettingsController(this, new TouchpadSettingsController.Host() {
                @Override
                public TouchpadSettings draft() {
                    return ensureSettingsTouchpadDraft();
                }

                @Override
                public TouchpadSettings saved() {
                    return selectedProfile.safeTouchpadSettings();
                }

                @Override
                public String mode() {
                    return settingsTouchpadMode;
                }

                @Override
                public void setMode(String mode) {
                    settingsTouchpadMode = mode;
                }

                @Override
                public boolean advancedVisible() {
                    return showTouchpadAdvancedSettings;
                }

                @Override
                public void setAdvancedVisible(boolean visible) {
                    showTouchpadAdvancedSettings = visible;
                }

                @Override
                public boolean modeAvailable(String mode) {
                    return touchpadModeAvailable(mode);
                }

                @Override
                public boolean relativeMouseBackendAvailable() {
                    return AssistantActivity.this.relativeMouseBackendAvailable();
                }

                @Override
                public void refresh() {
                    refreshSettingsContent();
                }

                @Override
                public void showError(String message) {
                    showErrorAction(message);
                }
            });
    private TextView pendingGuideFileSummary;
    private String[] pendingGuideFileUriDraft;
    private EditText pendingGuideFileTitleInput;
    private GuideFileTitleState pendingGuideFileTitleState;
    private List<GameProfile> pendingProfileExportProfiles;
    private ProfileBundleStore.PreparedImport pendingProfileImport;
    private ProfileBundleStore.Request pendingProfileBundleRequest;
    private CommunityProfileRepository.Request pendingCommunityProfileDownload;
    private CommunityProfileRepository.Request pendingCommunityProfileSummary;
    private CommunityProfileGalleryView communityProfileGalleryView;
    private PanelOverlay communityProfileGalleryOverlay;
    private File pendingCommunityProfileFile;
    private boolean communityProfileFlowActive;
    private boolean communityProfileSummaryLoaded;
    private int communityProfileSummaryCount = -1;
    private LinearLayout settingsCommunityProfileEntry;
    private TextView settingsCommunityProfileCount;
    private int pendingProfileIconIndex = -1;
    private String[] pendingMacroIconKey;
    private ImageView pendingMacroIconPreview;
    private Macro pendingMacroIconMacro;
    private boolean editingInteractiveMapInline;
    private int activeMapViewerMode = MAP_VIEW_LOCAL;
    private static final int GALLERY_MAPS = 0;
    private static final int GALLERY_SCREENSHOTS = 1;
    private static final int GALLERY_OTHER = 2;
    private int activeGalleryCategory = GALLERY_MAPS;
    private int galleryLoadGeneration;
    private WebView activeMapWebView;
    private InteractiveMapLoadIndicator activeMapLoadIndicator;
    private boolean activeMapWebError;
    private Bitmap activeLocalMapBitmap;
    private int activeLocalMapIndex;
    private boolean mapViewerFullscreen;
    private String mapWebCurrentUrl;
    private final ThorPerformanceCompatibility thorPerformanceCompatibility =
            new ThorPerformanceCompatibility();
    private final HeimdallStabilityDiagnostics stabilityDiagnostics =
            new HeimdallStabilityDiagnostics(thorPerformanceCompatibility);
    private final ThorGameFocusProtection thorGameFocusProtection =
            new ThorGameFocusProtection();
    private final ThorTextInputFocusLease thorTextInputFocusLease =
            new ThorTextInputFocusLease();
    private ViewTreeObserver.OnGlobalFocusChangeListener textInputFocusListener;
    private ViewTreeObserver.OnGlobalLayoutListener imeVisibilityListener;
    private boolean textInputFocused;
    private boolean imeVisibleForPerformanceCompatibility;
    private View fullscreenMapControls;
    private View fullscreenMapReveal;
    private boolean fullscreenMapControlsPersistent;
    private View fullscreenGuideControls;
    private View fullscreenGuideReveal;
    private MapMarker editingMapMarkerInline;
    private boolean creatingMapMarkerInline;
    private GuideEntry editingGuideInline;
    private String editingGuideTypeInline;
    private GuideEntry viewingGuideInline;
    private GuideTextReaderView activeGuideReaderView;
    private GuideEntry activeGuideReaderEntry;
    private String activeGuideReaderFingerprint = "";
    private GuideTextDocument cachedGuideTextDocument;
    private GuideEntry cachedGuideTextEntry;
    private int guideTextLoadGeneration;
    private int guideTextImportGeneration;
    private boolean guideReaderFullscreen;
    private EditText pendingGuideTextInput;
    private List<MacroStep> activeDraftSteps;
    private LinearLayout activeStepsList;
    private Macro activeEditingMacro;
    private boolean captureInProgress;
    private GamepadRecordingSession activeGamepadRecordingSession;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable quickMediaPositionTick = this::refreshQuickMediaSurfaces;
    private final Runnable hideStartupReadiness = () -> dismissStartupReadiness(true);
    private final ShizukuNativeController.PermissionResultListener
            shizukuPermissionResultListener = granted ->
                    uiHandler.post(() -> handleShizukuPermissionResult(granted));
    private final Runnable shizukuServiceStateListener =
            () -> uiHandler.post(this::refreshConnectionCapabilitySurfaces);
    private final Runnable thorDirectStateListener =
            () -> uiHandler.post(() -> {
                updateProfileAwarenessRegistration();
                refreshConnectionCapabilitySurfaces();
                if (this.guideConversationPanel != null && ThorDirectController.isReady(this)) {
                    this.guideConversationPanel.refreshGameTitle();
                }
            });
    private final InputBridge.Callback inputStatusCallback = new InputBridge.Callback() {
        @Override
        public void onStatus(String message) {
            showAction(message);
        }

        @Override
        public void onError(String message) {
            showErrorAction(message);
        }
    };
    private ShizukuGameContextController gameContextController;
    private final ManualProfileSelectionGuard manualProfileSelectionGuard =
            new ManualProfileSelectionGuard();
    private final DesktopProfilePolicy desktopProfilePolicy = new DesktopProfilePolicy();
    private final ForegroundAppTracker.Listener foregroundAppListener = ignored ->
            uiHandler.post(() -> {
                refreshQuickMediaSurfaces();
                if (!isProfileAwarenessRunning()) return;
                ForegroundAppTracker.Snapshot current = ForegroundAppTracker.latest();
                refreshGameContext(current);
                maybeAutoSwitchProfile(current);
                syncGuideForeground(current);
            });
    private boolean profileAwarenessActive;
    private String lastProfileAutoSwitchDiagnostic = "";
    private boolean activityStarted;
    private boolean activityResumed;
    private ScreenPowerObserver screenPowerObserver;
    private final UpperDisplayStartedLifecycleHandoff upperDisplayStartedHandoff =
            new UpperDisplayStartedLifecycleHandoff();
    private final Runnable profileAwarenessTicker = new Runnable() {
        @Override
        public void run() {
            if (!profileAwarenessActive || !ScreenPowerObserver.isInteractive(AssistantActivity.this)) {
                return;
            }
            long started = DebugPerformanceDiagnostics.beginTask("App-aware upper-window scan");
            if (ForegroundAppTracker.isEnabled(AssistantActivity.this)) {
                ThorAccessibilityService service = ThorAccessibilityService.getInstance();
                if (service != null) {
                    service.refreshForegroundApp();
                }
                ForegroundAppTracker.Snapshot foreground = ForegroundAppTracker.latest();
                refreshGameContext(foreground);
                maybeAutoSwitchProfile(foreground);
            }
            DebugPerformanceDiagnostics.endTask("App-aware upper-window scan", started);
            uiHandler.postDelayed(this, 1200L);
        }
    };
    private final List<QuickActionButtonView> quickScreenshotButtons = new ArrayList<>();
    private final List<QuickActionButtonView> quickRecordButtons = new ArrayList<>();
    private final List<QuickMediaSurface> quickMediaSurfaces = new ArrayList<>();
    private final List<QuickLinkedBrightnessController> quickBrightnessRows = new ArrayList<>();
    private final Map<String, View> quickActionViews = new HashMap<>();
    private WidgetHostLayout mainWidgetHost;
    private QuickMediaController quickMediaController;
    private static final int MEDIA_PERMISSION_RETURN_NONE = 0;
    private static final int MEDIA_PERMISSION_RETURN_ACCESS = 1;
    private int pendingMediaPermissionReturn = MEDIA_PERMISSION_RETURN_NONE;
    private final List<UpperScreenMagnifierView> magnifierViews = new ArrayList<>();
    private final Map<String, Float> magnifierRenderedAspectRatios = new HashMap<>();
    private final List<CanvasWidgetView> canvasViews = new ArrayList<>();
    private final List<TranslationWidgetView> translationViews = new ArrayList<>();
    private final List<HardwareMonitorWidgetView> hardwareMonitorViews = new ArrayList<>();
    private final Set<String> pausedTranslationSessions = new HashSet<>();
    private final Map<String, TranslationRuntimeController.Snapshot>
            translationRuntimeStates = new HashMap<>();
    private final Set<String> translationRuntimeResetSessions = new HashSet<>();
    private String pendingRecordingProfileName;
    private WidgetLayout.Item pendingMagnifierProjectionItem;
    private WidgetLayout.Item pendingMagnifierRegionAfterProjectionItem;
    private float pendingMagnifierRegionAfterProjectionAspectRatio;
    private boolean pendingMagnifierRegionAfterProjectionUsesSettingsDraft;
    private int pendingMagnifierRegionStartAttempts;
    private WidgetLayout.Item pendingMagnifierRegionItem;
    private GameProfile pendingMagnifierRegionProfile;
    private boolean magnifierRegionCaptureInProgress;
    private boolean pendingMagnifierRegionUsesDraft;
    private boolean pendingMagnifierRegionUsesSettingsDraft;
    private boolean magnifierWasFrozenBeforeRegionCapture;
    private boolean translationRegionCaptureInProgress;
    private GameProfile pendingCanvasImportProfile;
    private WidgetLayout.Item pendingCanvasImportItem;
    private int pendingCanvasImportFrameWidth = 1;
    private int pendingCanvasImportFrameHeight = 1;
    private CanvasAssetStore.Request pendingCanvasImportRequest;
    private CanvasSlideshowEditor activeCanvasSlideshowEditor;
    private CanvasSlideshowEditor pendingSlideshowDeviceEditor;
    private GameProfile slideshowProfile;
    private WidgetLayout.Item slideshowItem;
    private int slideshowFrameWidth = 1;
    private int slideshowFrameHeight = 1;
    private CanvasAssetStore.Request pendingSlideshowImportRequest;
    private int slideshowImportGeneration;
    private boolean canvasOverlayActive;
    private CanvasCompositionEditor activeCanvasCompositionEditor;
    private FullscreenImageViewer activeCanvasFullscreenViewer;
    private final Runnable hideFullscreenMapControls = new Runnable() {
        @Override
        public void run() {
            setFullscreenMapControlsVisible(false);
        }
    };
    private final Runnable hideFullscreenGuideControls = new Runnable() {
        @Override
        public void run() {
            setFullscreenGuideControlsVisible(false);
        }
    };
    private final BroadcastReceiver captureReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (CoordinateCaptureActivity.ACTION_REGION_PREVIEW.equals(intent.getAction())) {
                if (isTranslationRegionIntent(intent)) return;
                handleMagnifierRegionPreview(intent);
                return;
            }
            if (CoordinateCaptureActivity.ACTION_REGION_CANCELLED.equals(intent.getAction())) {
                if (isTranslationRegionIntent(intent)) {
                    cancelTranslationRegionCapture();
                    return;
                }
                cancelMagnifierRegionCapture();
                return;
            }
            if (CoordinateCaptureActivity.ACTION_REGION_CAPTURED.equals(intent.getAction())) {
                if (isTranslationRegionIntent(intent)) {
                    handleTranslationRegionCaptured(intent);
                    return;
                }
                handleMagnifierRegionCaptured(intent);
                return;
            }
            if (!CoordinateCaptureActivity.ACTION_CAPTURED.equals(intent.getAction())) {
                return;
            }
            if (activeDraftSteps == null && activeEditingMacro == null) {
                showAction(uiString(R.string.action_capture_editor_closed));
                return;
            }
            String step = intent.getStringExtra(CoordinateCaptureActivity.EXTRA_STEP);
            if (step != null && step.length() > 0) {
                MacroStep parsedStep = MacroStep.parse(step);
                if (activeDraftSteps == null) {
                    activeDraftSteps = new ArrayList<>();
                    if (activeEditingMacro != null) {
                        activeDraftSteps.addAll(activeEditingMacro.steps);
                    }
                }
                activeDraftSteps.add(parsedStep);
                if (activeStepsList != null) {
                    renderStepList(activeDraftSteps, activeStepsList);
                }
                if (activeEditingMacro != null) {
                    activeEditingMacro.steps.clear();
                    activeEditingMacro.steps.addAll(activeDraftSteps);
                    ProfileStore.saveProfiles(AssistantActivity.this, profiles);
                    renderSelectedProfile();
                }
                captureInProgress = false;
                if (activeStepsList == null) {
                    activeDraftSteps = null;
                    activeEditingMacro = null;
                }
                showAction(uiString(R.string.action_capture_step_added, step));
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Establish the final lower-window focus policy before Activity restoration or
        // decor attachment can make this task a key-focus candidate.
        thorGameFocusProtection.apply(this, true);
        super.onCreate(savedInstanceState);
        LanguagePacks.syncActiveLocale(this);
        DebugPerformanceDiagnostics.initialize(this);
        screenPowerObserver = new ScreenPowerObserver(this, this::onScreenPowerChanged);
        quickMediaController = new QuickMediaController(this, this::refreshQuickMediaSurfaces);
        gameContextController = new ShizukuGameContextController(this, snapshot -> {
            updateSettingsDetectedGameStatus(snapshot);
            maybeAutoSwitchProfile(ForegroundAppTracker.latest());
            resetGuideConversationIfGameChanged(snapshot);
        });
        ShizukuNativeController.addPermissionResultListener(
                shizukuPermissionResultListener);
        ShizukuNativeController.addServiceStateListener(
                shizukuServiceStateListener);
        ThorDirectController.addStateListener(thorDirectStateListener);
        ThorDirectController.autoStart(this);
        HeimdallStabilityDiagnostics.reportPreviousExit(this);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        recordFocusBoundary("create-protected");
        Intent launchIntent = getIntent();
        recordFocusBoundary("create-intent-flags-"
                + Integer.toHexString(launchIntent == null ? 0 : launchIntent.getFlags()));
        enterImmersiveMode();

        boolean hadStoredProfiles = ProfileStore.hasStoredProfiles(this);
        profiles = ProfileStore.loadProfiles(this);
        FirstSetupState.initialize(this, hadStoredProfiles);
        selectedProfileIndex = ProfileStore.loadSelectedIndex(this, profiles.size());
        selectedProfile = profiles.get(selectedProfileIndex);
        applySelectedProfileTheme();
        touchpadSettings = selectedProfile.safeTouchpadSettings();
        restoreUiInstanceState(savedInstanceState);
        registerCaptureReceiver();
        updateTargetDisplayInfo();
        setContentView(createLayout());
        getWindow().getDecorView().post(() -> recordFocusBoundary("content-attached"));
        restoreVisibleProfileDraft(savedInstanceState);
        renderProfiles();
        renderSelectedProfile();
        startStartupReadiness();
        if (isVisibleRuntimeAllowed()) systemStatusController.start();
        DebugPerformanceDiagnostics.attachRootObservers(this);
        installTextInputCompatibilityObservers();
        getWindow().getDecorView().post(this::updateStartedRuntime);
        if (activeScreen == SCREEN_SETTINGS && settingsContentScroll != null) {
            int restoreY = Math.max(0, settingsContentScrollY);
            settingsContentScroll.post(() -> settingsContentScroll.scrollTo(0, restoreY));
        }
        updateGameFocusProtection();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (activeScreen == SCREEN_SETTINGS && activeSettingsSection == SETTINGS_TOUCHPAD
                && settingsTouchpadDraft != null) {
            applySettingsTouchpadInputs();
        }
        if (settingsContentScroll != null) {
            settingsContentScrollY = settingsContentScroll.getScrollY();
        }
        outState.putInt(STATE_ACTIVE_SCREEN, activeScreen);
        outState.putInt(STATE_GALLERY_CATEGORY, activeGalleryCategory);
        outState.putInt(STATE_GALLERY_MAP_MODE, activeMapViewerMode);
        outState.putInt(STATE_SETTINGS_SECTION, activeSettingsSection);
        outState.putInt(STATE_SETTINGS_SCROLL_Y, settingsContentScrollY);
        putJsonState(outState, STATE_LAYOUT_DRAFT, widgetLayoutDraftForInstanceState());
        putJsonState(outState, STATE_TOUCHPAD_DRAFT, settingsTouchpadDraft);
        if (isShowingMacroSettings(selectedProfile) && settingsMacroDraft != null) {
            outState.putBundle(STATE_MACRO_SETTINGS_DRAFT, settingsMacroDraft.instanceState());
        }
        if (activeScreen == SCREEN_SETTINGS && portalSettingsDraft != null) {
            try {
                outState.putBundle(STATE_PORTAL_SETTINGS, portalSettingsDraft.saveState());
                outState.putBoolean(STATE_PORTAL_CONNECTION, returnToPortalFromConnection);
            } catch (JSONException ignored) {
                // The in-memory drafts remain available to the current Activity.
            }
        }
        putJsonState(outState, STATE_TRANSLATION_DRAFT, translationEditorDraft);
        if (settingsThemeDraft != null) {
            outState.putString(STATE_THEME_DRAFT, settingsThemeDraft);
            outState.putInt(STATE_APPEARANCE_TAB, settingsAppearanceTab);
        }
        if (settingsPerformanceCompatibilityDraft != null) {
            outState.putBoolean(STATE_COMPATIBILITY_DRAFT,
                    settingsPerformanceCompatibilityDraft);
        }
        if (settingsAutoSwitchDraft != null) {
            outState.putBoolean(STATE_AUTO_SWITCH_DRAFT, settingsAutoSwitchDraft);
        }
        if (settingsJoystickLightingDraft != null) {
            outState.putBoolean(STATE_LIGHTING_DRAFT, settingsJoystickLightingDraft);
        }
        if (settingsJoystickBrightnessDraft != null) {
            outState.putInt(STATE_LIGHTING_BRIGHTNESS_DRAFT, settingsJoystickBrightnessDraft);
        }
        outState.putBoolean(STATE_TOUCHPAD_ADVANCED, showTouchpadAdvancedSettings);
        outState.putBoolean(STATE_INPUT_DIAGNOSTICS, showInputDiagnostics);
        outState.putBoolean(STATE_PROFILE_DETAILS, showProfileDetectionDetails);
        if (settingsProfileNameInput != null && settingsProfilePackageDraft != null
                && settingsProfileDefaultInput != null) {
            outState.putBoolean(STATE_PROFILE_INPUTS_PRESENT, true);
            outState.putString(STATE_PROFILE_NAME_DRAFT,
                    settingsProfileNameInput.getText().toString());
            outState.putString(STATE_PROFILE_PACKAGE_DRAFT,
                    settingsProfilePackageDraft);
            if (settingsGameContextBindingDraft != null) {
                try {
                    outState.putString(STATE_PROFILE_CONTEXT_BINDING_DRAFT,
                            settingsGameContextBindingDraft.toJson().toString());
                } catch (JSONException ignored) {
                    // Profile persistence is unaffected by malformed transient state.
                }
            }
            outState.putBoolean(STATE_PROFILE_DEFAULT_DRAFT,
                    settingsProfileDefaultInput.isChecked());
            if (settingsDesktopProfileInput != null) {
                outState.putBoolean(STATE_DESKTOP_PROFILE_DRAFT,
                        settingsDesktopProfileInput.isChecked());
            }
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        int flags = intent == null ? 0 : intent.getFlags();
        recordFocusBoundary("new-intent-flags-" + Integer.toHexString(flags));
    }

    private void restoreUiInstanceState(Bundle state) {
        if (state == null) {
            return;
        }
        activeScreen = state.getInt(STATE_ACTIVE_SCREEN, SCREEN_MAIN);
        activeGalleryCategory = Math.max(GALLERY_MAPS, Math.min(GALLERY_OTHER,
                state.getInt(STATE_GALLERY_CATEGORY, GALLERY_MAPS)));
        activeMapViewerMode = state.getInt(STATE_GALLERY_MAP_MODE, MAP_VIEW_LOCAL)
                == MAP_VIEW_INTERACTIVE ? MAP_VIEW_INTERACTIVE : MAP_VIEW_LOCAL;
        activeSettingsSection = state.getInt(STATE_SETTINGS_SECTION, SETTINGS_TOUCHPAD);
        settingsContentScrollY = state.getInt(STATE_SETTINGS_SCROLL_Y, 0);
        try {
            String layoutJson = state.getString(STATE_LAYOUT_DRAFT);
            if (layoutJson != null) {
                draftWidgetLayout = WidgetLayout.fromJson(new JSONObject(layoutJson));
            }
            String touchpadJson = state.getString(STATE_TOUCHPAD_DRAFT);
            if (touchpadJson != null) {
                settingsTouchpadDraft = TouchpadSettings.fromJson(
                        new JSONObject(touchpadJson), selectedProfile.safeTouchpadSettings());
                settingsTouchpadMode = settingsTouchpadDraft.mode;
            }
            if (activeScreen == SCREEN_SETTINGS) {
                portalSettingsDraft = PortalSettingsDraft.restore(selectedProfile,
                        state.getBundle(STATE_PORTAL_SETTINGS));
                returnToPortalFromConnection = portalSettingsDraft != null
                        && activeSettingsSection == SETTINGS_INPUT
                        && state.getBoolean(STATE_PORTAL_CONNECTION);
                String magnifierJson = state.getString(STATE_MAGNIFIER_DRAFT);
                if (activeSettingsSection == SETTINGS_MAGNIFIER
                        && portalSettingsDraft == null && magnifierJson != null) {
                    PortalSettingsDraft draft = ensurePortalSettingsDraft();
                    WidgetLayout.Item item = WidgetLayout.Item.fromJson(new JSONObject(magnifierJson));
                    draft.restoreEdit(item, state.getInt(STATE_MAGNIFIER_DIRTY_MASK));
                    draft.select(draft.find(item.itemId));
                }
            }
            String translationJson = state.getString(STATE_TRANSLATION_DRAFT);
            if (translationJson != null) {
                translationEditorDraft = WidgetLayout.Item.fromJson(
                        new JSONObject(translationJson));
            }
            String bindingJson = state.getString(STATE_PROFILE_CONTEXT_BINDING_DRAFT);
            if (bindingJson != null) {
                settingsGameContextBindingDraft = GameContextBinding.fromJson(
                        new JSONObject(bindingJson));
            }
        } catch (JSONException ignored) {
            // A malformed transient bundle must never overwrite persisted Profile data.
        }
        settingsThemeDraft = state.getString(STATE_THEME_DRAFT);
        settingsAppearanceTab = state.getInt(STATE_APPEARANCE_TAB, -1);
        if (settingsAppearanceTab > AppearanceSettingsView.LANGUAGE) settingsAppearanceTab = -1;
        settingsMacroDraft = MacroSettingsDraft.restore(selectedProfile,
                state.getBundle(STATE_MACRO_SETTINGS_DRAFT));
        if (settingsMacroDraft == null && isShowingMacroSettings(selectedProfile)
                && state.containsKey(STATE_MACRO_MAPPING_PROTECTION_DRAFT)) {
            settingsMacroDraft = new MacroSettingsDraft(selectedProfile);
            settingsMacroDraft.protectMapping = state.getBoolean(STATE_MACRO_MAPPING_PROTECTION_DRAFT);
        }
        if (state.containsKey(STATE_COMPATIBILITY_DRAFT)) {
            settingsPerformanceCompatibilityDraft =
                    state.getBoolean(STATE_COMPATIBILITY_DRAFT);
        }
        if (state.containsKey(STATE_AUTO_SWITCH_DRAFT)) {
            settingsAutoSwitchDraft = state.getBoolean(STATE_AUTO_SWITCH_DRAFT);
        }
        if (state.containsKey(STATE_LIGHTING_DRAFT)) {
            settingsJoystickLightingDraft = state.getBoolean(STATE_LIGHTING_DRAFT);
        }
        if (state.containsKey(STATE_LIGHTING_BRIGHTNESS_DRAFT)) {
            settingsJoystickBrightnessDraft = state.getInt(STATE_LIGHTING_BRIGHTNESS_DRAFT);
        }
        showTouchpadAdvancedSettings = state.getBoolean(STATE_TOUCHPAD_ADVANCED, false);
        showInputDiagnostics = state.getBoolean(STATE_INPUT_DIAGNOSTICS, false);
        showProfileDetectionDetails = state.getBoolean(STATE_PROFILE_DETAILS, false);
    }

    private void restoreVisibleProfileDraft(Bundle state) {
        if (state == null || !state.getBoolean(STATE_PROFILE_INPUTS_PRESENT, false)
                || settingsProfileNameInput == null
                || settingsProfileDefaultInput == null) {
            return;
        }
        settingsProfileNameInput.setText(state.getString(STATE_PROFILE_NAME_DRAFT, ""));
        setProfilePackageDraft(state.getString(STATE_PROFILE_PACKAGE_DRAFT, ""));
        settingsProfileDefaultInput.setChecked(
                state.getBoolean(STATE_PROFILE_DEFAULT_DRAFT, false));
        if (settingsDesktopProfileInput != null
                && state.containsKey(STATE_DESKTOP_PROFILE_DRAFT)) {
            settingsDesktopProfileInput.setChecked(
                    state.getBoolean(STATE_DESKTOP_PROFILE_DRAFT, false));
        }
    }

    private void putJsonState(Bundle state, String key, WidgetLayout value) {
        if (value == null) {
            return;
        }
        try {
            state.putString(key, value.toJson().toString());
        } catch (JSONException ignored) {
            // Transient state is best-effort; persisted Profile data remains untouched.
        }
    }

    private void putJsonState(Bundle state, String key, TouchpadSettings value) {
        if (value == null) {
            return;
        }
        try {
            state.putString(key, value.toJson().toString());
        } catch (JSONException ignored) {
            // Transient state is best-effort; persisted Profile data remains untouched.
        }
    }

    private void putJsonState(Bundle state, String key, WidgetLayout.Item value) {
        if (value == null) {
            return;
        }
        try {
            state.putString(key, value.toJson().toString());
        } catch (JSONException ignored) {
            // Transient state is best-effort; persisted Profile data remains untouched.
        }
    }

    @Override
    protected void onDestroy() {
        if (screenPowerObserver != null) screenPowerObserver.close();
        uiHandler.removeCallbacks(hideStartupReadiness);
        StartupReadinessCoordinator readinessCoordinator = startupReadinessCoordinator;
        startupReadinessCoordinator = null;
        if (readinessCoordinator != null) readinessCoordinator.close();
        dismissStartupReadiness(false);
        dismissFirstSetup(false);
        guideTextImportGeneration++;
        pendingGuideTextInput = null;
        flushGuideReadingPosition();
        dismissFullVirtualKeyboard(false);
        parkVirtualMouseDispatcher();
        parkKeyboardInputSession();
        for (View view : new ArrayList<>(transientAnimatedViews)) {
            view.animate().cancel();
        }
        transientAnimatedViews.clear();
        closingAnimatedPanels.clear();
        endGamepadRecordingSession(activeGamepadRecordingSession);
        releaseMagnifierViews();
        releaseTranslationViews();
        releaseCanvasViews();
        releaseHardwareMonitorViews();
        cancelPendingCanvasImport();
        cancelPendingSlideshowImport();
        pendingSlideshowDeviceEditor = null;
        if (activeCanvasSlideshowEditor != null) {
            activeCanvasSlideshowEditor.release();
            activeCanvasSlideshowEditor = null;
        }
        cancelCommunityProfileSummary();
        cancelCommunityProfileFlow();
        cancelPendingProfileBundleWork();
        stopMagnifierProjection();
        releaseMapWebView();
        releaseLocalMapBitmap();
        uiHandler.removeCallbacks(hideFullscreenMapControls);
        uiHandler.removeCallbacks(hideFullscreenGuideControls);
        systemStatusController.stop();
        unregisterReceiver(captureReceiver);
        ThorAccessibilityService.setDiagnosticScanningSuspended(false);
        thorTextInputFocusLease.cancel();
        removeTextInputCompatibilityObservers();
        stabilityDiagnostics.stop();
        thorPerformanceCompatibility.release();
        DebugPerformanceDiagnostics.shutdown();
        if (gameContextController != null) gameContextController.close();
        ShizukuNativeController.removePermissionResultListener(
                shizukuPermissionResultListener);
        ShizukuNativeController.removeServiceStateListener(
                shizukuServiceStateListener);
        ThorDirectController.removeStateListener(thorDirectStateListener);
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        activityStarted = true;
        recordFocusBoundary("start");
        screenPowerObserver.refresh();
        updateStartedRuntime();
        if (DebugPerformanceDiagnostics.isStaticUi()) {
            ThorAccessibilityService.setDiagnosticScanningSuspended(true);
            return;
        }
        ThorAccessibilityService.setDiagnosticScanningSuspended(false);
        updateProfileAwarenessRegistration();
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        if (!quickMediaSurfaces.isEmpty()) quickMediaController.start();
        if (pendingMediaPermissionReturn != MEDIA_PERMISSION_RETURN_NONE) {
            int returnStep = pendingMediaPermissionReturn;
            pendingMediaPermissionReturn = MEDIA_PERMISSION_RETURN_NONE;
            uiHandler.post(() -> {
                if (!activityResumed || quickMediaSurfaces.isEmpty()
                        || quickMediaController.snapshot().accessGranted) return;
                showQuickMediaPermissionDialog(returnStep);
            });
        }
        screenPowerObserver.refresh();
        updateGameFocusProtection(true);
        recordFocusBoundary("resume-protected");
        requestUpperDisplayFocusHandoffForStartedLifecycle();
        if (!DebugPerformanceDiagnostics.isStaticUi()) {
            resumeMagnifierViews();
            resumeTranslationViews();
            resumeHardwareMonitorViews();
        }
        updateCanvasPlayback();
        if (activeMapWebView != null && isVisibleRuntimeAllowed()) {
            activeMapWebView.onResume();
        }
        if (touchPadView != null) {
            touchPadView.requestAdvancedInputPreparation();
        }
        if (profileAwarenessActive && ForegroundAppTracker.latest() == null) {
            uiHandler.post(() -> {
                if (!activityResumed || !isProfileAwarenessRunning()
                        || ForegroundAppTracker.latest() != null) return;
                ThorAccessibilityService service = ThorAccessibilityService.getInstance();
                if (service != null) service.refreshForegroundApp();
            });
        }
        uiHandler.post(this::refreshConnectionCapabilitySurfaces);
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        uiHandler.removeCallbacks(quickMediaPositionTick);
        quickMediaController.stop();
        recordFocusBoundary("pause");
        saveGuideReadingPosition();
        dismissFullVirtualKeyboard(false);
        if (!magnifierRegionCaptureInProgress) {
            pauseMagnifierViews();
        }
        pauseTranslationViews();
        pauseCanvasPlayback();
        pauseHardwareMonitorViews();
        resetRightStickIfNeeded();
        parkVirtualMouseDispatcher();
        parkKeyboardInputSession();
        InputBridge.cancelPortalTouch(this);
        InputBridge.cancelShizukuTouchpadDrag(this);
        if (activeMapWebView != null) {
            activeMapWebView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onStop() {
        InputBridge.stopActiveMacroLoop();
        activityStarted = false;
        upperDisplayStartedHandoff.rearmAfterStop();
        recordFocusBoundary("stop-handoff-generation-"
                + upperDisplayStartedHandoff.generation());
        stabilityDiagnostics.stop();
        thorPerformanceCompatibility.release();
        profileAwarenessActive = false;
        uiHandler.removeCallbacks(profileAwarenessTicker);
        DebugPerformanceDiagnostics.unregisterRepeatingTask(
                "App-aware upper-window scan");
        ForegroundAppTracker.clearListener(foregroundAppListener);
        if (gameContextController != null) gameContextController.suspend();
        systemStatusController.stop();
        DebugPerformanceDiagnostics.pauseReporting();
        if (!ScreenPowerObserver.isInteractive(this) && gameContextController != null) {
            gameContextController.suspendForStandby();
        }
        super.onStop();
    }

    private boolean isProfileAwarenessRunning() {
        return profileAwarenessActive && ScreenPowerObserver.isInteractive(this);
    }

    private boolean isVisibleRuntimeAllowed() {
        return screenPowerObserver == null || screenPowerObserver.isVisibleRuntimeAllowed();
    }

    private void updateStartedRuntime() {
        if (activityStarted && isVisibleRuntimeAllowed() && !isFinishing() && !isDestroyed()) {
            stabilityDiagnostics.start(this);
            DebugPerformanceDiagnostics.resumeReporting();
            if (!DebugPerformanceDiagnostics.isStaticUi()) systemStatusController.start();
            getWindow().getDecorView().post(() -> {
                if (activityStarted && isVisibleRuntimeAllowed() && !isFinishing() && !isDestroyed()) {
                    thorPerformanceCompatibility.apply(this,
                            DebugPerformanceDiagnostics.isCompositionProbe());
                }
            });
        } else {
            stabilityDiagnostics.stop();
            systemStatusController.stop();
            DebugPerformanceDiagnostics.pauseReporting();
            thorPerformanceCompatibility.release();
        }
    }

    private void onScreenPowerChanged(boolean interactive, boolean displayOn) {
        updateStartedRuntime();
        if (activityStarted) updateProfileAwarenessRegistration();
        else if (!interactive && gameContextController != null) gameContextController.suspendForStandby();
        if (!isVisibleRuntimeAllowed()) {
            pauseMagnifierViews();
            pauseTranslationViews();
            pauseCanvasPlayback();
            pauseHardwareMonitorViews();
            resetRightStickIfNeeded();
            parkVirtualMouseDispatcher();
            parkKeyboardInputSession();
            InputBridge.cancelPortalTouch(this);
            InputBridge.cancelShizukuTouchpadDrag(this);
            if (activeMapWebView != null) activeMapWebView.onPause();
        } else if (activityResumed) {
            if (!DebugPerformanceDiagnostics.isStaticUi()) {
                resumeMagnifierViews();
                resumeTranslationViews();
                resumeHardwareMonitorViews();
            }
            updateCanvasPlayback();
            if (activeMapWebView != null) activeMapWebView.onResume();
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        stabilityDiagnostics.onTrimMemory(this, level);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        stabilityDiagnostics.onLowMemory(this);
    }

    private void installTextInputCompatibilityObservers() {
        View decor = getWindow().getDecorView();
        if (decor == null || textInputFocusListener != null || imeVisibilityListener != null) {
            return;
        }
        textInputFocusListener = (oldFocus, newFocus) -> {
            boolean focused = newFocus instanceof EditText
                    || thorTextInputFocusLease.isHoldingWindowFocus();
            if (textInputFocused != focused) {
                textInputFocused = focused;
                updatePerformanceCompatibilityTextInputPause();
            }
        };
        imeVisibilityListener = () -> {
            boolean visible = isImeVisible(decor);
            updateTextInputViewport(decor, visible);
            if (imeVisibleForPerformanceCompatibility != visible) {
                boolean wasVisible = imeVisibleForPerformanceCompatibility;
                imeVisibleForPerformanceCompatibility = visible;
                updatePerformanceCompatibilityTextInputPause();
                if (wasVisible && !visible) {
                    releaseTextInputFocusThen(null);
                }
            }
        };
        ViewTreeObserver observer = decor.getViewTreeObserver();
        observer.addOnGlobalFocusChangeListener(textInputFocusListener);
        observer.addOnGlobalLayoutListener(imeVisibilityListener);
    }

    private boolean isImeVisible(View decor) {
        boolean visibleFromInsets = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsets insets = decor.getRootWindowInsets();
            visibleFromInsets = insets != null
                    && insets.isVisible(WindowInsets.Type.ime());
        }

        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        int rootHeight = decor.getRootView() == null ? 0 : decor.getRootView().getHeight();
        int hiddenHeight = rootHeight <= 0 ? 0 : rootHeight - visibleFrame.bottom;
        boolean visibleFromFrame = rootHeight > 0 && hiddenHeight > rootHeight * 0.18f;
        return visibleFromInsets || visibleFromFrame;
    }

    private void updateTextInputViewport(View decor, boolean imeVisible) {
        EditText input = thorTextInputFocusLease.activeEditor();
        TextInputViewport target = null;
        GuideAskPanel guidePanel = null;
        if (imeVisible && input != null) {
            ViewParent ancestor = input.getParent();
            while (ancestor != null) {
                if (ancestor instanceof GuideAskPanel) guidePanel = (GuideAskPanel) ancestor;
                if (ancestor instanceof TextInputViewport) {
                    target = (TextInputViewport) ancestor;
                    break;
                }
                ancestor = ancestor.getParent();
            }
        }
        int keyboardTop = target == null ? Integer.MAX_VALUE : keyboardTopOnScreen(decor);
        boolean compact = false;
        boolean compactGuide = false;
        if (target != null && target == contentHost && overlayHost != null) {
            int[] hostLocation = new int[2];
            overlayHost.getLocationOnScreen(hostLocation);
            int available = keyboardTop - hostLocation[1];
            compact = available < dp(220);
            compactGuide = available < dp(160);
            if (compact) target = overlayHost;
        }
        setCompactNativeInput(compact);
        GuideAskPanel nextCompactGuide = compactGuide ? guidePanel : null;
        if (compactGuideInputPanel != nextCompactGuide && compactGuideInputPanel != null) {
            compactGuideInputPanel.setCompactInput(null);
        }
        compactGuideInputPanel = nextCompactGuide;
        if (compactGuideInputPanel != null) compactGuideInputPanel.setCompactInput(input);
        if (activeTextInputViewport != target && activeTextInputViewport != null) {
            activeTextInputViewport.updateKeyboardOverlap(0, null);
        }
        activeTextInputViewport = target;
        if (target == null || target.getHeight() == 0) {
            return;
        }
        int[] location = new int[2];
        target.getLocationOnScreen(location);
        int overlap = target.getHeight() + location[1] - keyboardTop;
        target.updateKeyboardOverlap(Math.max(0, Math.min(overlap, target.getHeight())), input);
    }

    private int keyboardTopOnScreen(View decor) {
        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        int keyboardTop = visibleFrame.isEmpty() ? Integer.MAX_VALUE : visibleFrame.bottom;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsets insets = decor.getRootWindowInsets();
            int keyboardHeight = insets == null ? 0 : insets.getInsets(WindowInsets.Type.ime()).bottom;
            if (keyboardHeight > 0) {
                int windowBottom = getWindowManager().getCurrentWindowMetrics().getBounds().bottom;
                keyboardTop = Math.min(keyboardTop, windowBottom - keyboardHeight);
            }
        }
        return keyboardTop;
    }

    private void setCompactNativeInput(boolean compact) {
        if (compactNativeInput == compact || playRoot == null || contentHost == null
                || playHeader == null || bottomDock == null) return;
        compactNativeInput = compact;
        playHeader.setVisibility(compact ? View.GONE : View.VISIBLE);
        bottomDock.setVisibility(compact ? View.GONE : View.VISIBLE);
        int vertical = compact ? 0 : dp(6);
        playRoot.setPadding(dp(6), vertical, dp(6), vertical);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) contentHost.getLayoutParams();
        params.bottomMargin = vertical;
        contentHost.setLayoutParams(params);
    }

    private void removeTextInputCompatibilityObservers() {
        View decor = getWindow().getDecorView();
        if (decor != null) {
            ViewTreeObserver observer = decor.getViewTreeObserver();
            if (observer.isAlive()) {
                if (textInputFocusListener != null) {
                    observer.removeOnGlobalFocusChangeListener(textInputFocusListener);
                }
                if (imeVisibilityListener != null) {
                    observer.removeOnGlobalLayoutListener(imeVisibilityListener);
                }
            }
        }
        textInputFocusListener = null;
        imeVisibilityListener = null;
        textInputFocused = false;
        imeVisibleForPerformanceCompatibility = false;
    }

    private void updatePerformanceCompatibilityTextInputPause() {
        boolean paused = textInputFocused || imeVisibleForPerformanceCompatibility;
        thorPerformanceCompatibility.setPausedForTextInput(this, paused);
    }

    private void updateGameFocusProtection() {
        updateGameFocusProtection(false);
    }

    private void updateGameFocusProtection(boolean force) {
        boolean protectGameFocus = !isWindowFocusRequired();
        if (force) {
            thorGameFocusProtection.reapply(this, protectGameFocus);
        } else {
            thorGameFocusProtection.apply(this, protectGameFocus);
        }
    }

    private boolean isWindowFocusRequired() {
        return thorTextInputFocusLease.isHoldingWindowFocus();
    }

    private void bindTextInputFocus(EditText input) {
        if (input == null) {
            return;
        }
        styleTextCursor(input);
        input.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                requestTextInputFocus((EditText) view);
            }
            return false;
        });
    }

    private void bindTapToEditTextInputFocus(EditText input) {
        if (input == null) {
            return;
        }
        styleTextCursor(input);
        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        input.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private boolean trackingGesture;
            private boolean dragging;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                EditText editText = (EditText) view;
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (isWindowFocusRequired()) {
                            requestTextInputFocus(editText);
                            trackingGesture = false;
                            return false;
                        }
                        downX = event.getX();
                        downY = event.getY();
                        dragging = false;
                        trackingGesture = true;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (trackingGesture && !dragging) {
                            float deltaX = event.getX() - downX;
                            float deltaY = event.getY() - downY;
                            dragging = deltaX * deltaX + deltaY * deltaY
                                    > touchSlop * touchSlop;
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                        if (trackingGesture && !dragging) {
                            requestTextInputFocus(editText);
                        }
                        trackingGesture = false;
                        break;
                    case MotionEvent.ACTION_CANCEL:
                        trackingGesture = false;
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    private void styleTextCursor(EditText input) {
        input.setShowSoftInputOnFocus(false);
        input.setCursorVisible(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && input.getTextCursorDrawable() != null) {
            Drawable cursor = input.getTextCursorDrawable().mutate();
            cursor.setTint(HeimdallUi.textColor(input.getContext()));
            input.setTextCursorDrawable(cursor);
        }
    }

    private void requestTextInputFocus(View input) {
        thorTextInputFocusLease.acquire(this, thorGameFocusProtection, input);
        recordFocusBoundary("text-lease-acquire");
        if (thorTextInputFocusLease.isHoldingWindowFocus() && !textInputFocused) {
            textInputFocused = true;
            updatePerformanceCompatibilityTextInputPause();
        }
    }

    private boolean releaseTextInputFocusThen(Runnable afterRelease) {
        return thorTextInputFocusLease.release(
                this,
                thorGameFocusProtection,
                () -> {
                    updateTextInputViewport(getWindow().getDecorView(), false);
                    textInputFocused = false;
                    updatePerformanceCompatibilityTextInputPause();
                    recordFocusBoundary("text-lease-released");
                    requestDeterministicUpperDisplayHandoff("text-lease-released");
                },
                afterRelease);
    }

    private void runAfterTextInputFocusRelease(Runnable action) {
        if (!releaseTextInputFocusThen(action) && action != null) {
            action.run();
        }
    }

    private void requestDeterministicUpperDisplayHandoff(String reason) {
        UpperDisplaySingleTouchHandoff.Result result =
                UpperDisplaySingleTouchHandoff.attempt(this);
        recordFocusBoundary("deterministic-handoff-" + reason + "-"
                + result.name().toLowerCase(Locale.US));
    }

    private void requestUpperDisplayFocusHandoffForStartedLifecycle() {
        if (!activityStarted
                || !isVisibleRuntimeAllowed()
                || !activityResumed
                || DebugPerformanceDiagnostics.isStaticUi()
                || isFinishing()
                || isDestroyed()) {
            return;
        }
        int generation = upperDisplayStartedHandoff.claim();
        if (generation == UpperDisplayStartedLifecycleHandoff.NO_CLAIM) {
            return;
        }
        recordFocusBoundary("explicit-handoff-claimed-generation-" + generation);
        getWindow().getDecorView().post(() -> {
            if (!upperDisplayStartedHandoff.isCurrent(generation)
                    || !activityStarted
                    || !activityResumed
                    || isFinishing()
                    || isDestroyed()) {
                HeimdallStabilityDiagnostics.recordFocusDiagnostic(this,
                        "explicit-handoff stale generation=" + generation);
                return;
            }
            boolean launched = UpperDisplayFocusHandoffActivity.launch(this);
            recordFocusBoundary("explicit-handoff-generation-" + generation + "-"
                    + (launched ? "launched" : "failed"));
        });
    }

    private void updateProfileAwarenessRegistration() {
        uiHandler.removeCallbacks(profileAwarenessTicker);
        DebugPerformanceDiagnostics.unregisterRepeatingTask(
                "App-aware upper-window scan");
        ForegroundAppTracker.clearListener(foregroundAppListener);
        profileAwarenessActive = activityStarted
                && ScreenPowerObserver.isInteractive(this)
                && !DebugPerformanceDiagnostics.isStaticUi()
                && ForegroundAppTracker.isEnabled(this);
        if (gameContextController != null) {
            if (!ScreenPowerObserver.isInteractive(this)) gameContextController.suspendForStandby();
            else gameContextController.setEnabled(profileAwarenessActive
                    && gameContextRouteAvailable());
        }
        if (!profileAwarenessActive) {
            return;
        }
        ForegroundAppTracker.setListener(foregroundAppListener);
        ThorAccessibilityService service = ThorAccessibilityService.getInstance();
        if (service != null) {
            service.refreshForegroundApp();
        }
        ForegroundAppTracker.Snapshot foreground = ForegroundAppTracker.latest();
        if (gameContextRouteAvailable()) refreshGameContext(foreground);
        maybeAutoSwitchProfile(foreground);
        DebugPerformanceDiagnostics.registerRepeatingTask(
                "App-aware upper-window scan", 1200L);
        uiHandler.postDelayed(profileAwarenessTicker, 1200L);
    }

    private void refreshGameContext(ForegroundAppTracker.Snapshot foreground) {
        boolean observingGuide = activeScreen == SCREEN_GUIDE
                && !guideLibraryVisible && viewingGuideInline == null && editingGuideTypeInline == null;
        if (gameContextController != null && !(observingGuide
                && (foreground == null || foreground.displayId != Display.DEFAULT_DISPLAY))) {
            gameContextController.refresh(foreground);
        }
    }

    private boolean gameContextRouteAvailable() {
        if (ThorDirectController.isThorDevice()) return ThorDirectController.isReady(this);
        return InputBridge.advancedControlsEnabled(this)
                && ShizukuNativeController.isPermissionGranted();
    }

    private int gameContextConnectionRequiredMessage() {
        return ThorDirectController.isThorDevice()
                ? R.string.profile_game_detection_requires_thor_direct
                : R.string.profile_game_detection_requires_shizuku;
    }

    private static boolean isDeterministicLowerFocusActivityResult(int requestCode) {
        switch (requestCode) {
            case REQUEST_GUIDE_FILE:
            case REQUEST_MAP_FILE:
            case REQUEST_EXPORT_PROFILES:
            case REQUEST_IMPORT_PROFILES:
            case REQUEST_GUIDE_TEXT_FILE:
            case REQUEST_PROFILE_ICON:
            case REQUEST_MACRO_ICON:
            case REQUEST_SCREEN_RECORDING:
            case REQUEST_MAGNIFIER_PROJECTION:
            case REQUEST_CANVAS_IMAGE:
            case REQUEST_CANVAS_SLIDESHOW_IMAGE:
            case REQUEST_DIAGNOSTIC_EXPORT:
                return true;
            default:
                return false;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        recordFocusBoundary("activity-result-" + requestCode);
        updateGameFocusProtection(true);
        if (isDeterministicLowerFocusActivityResult(requestCode)) {
            requestDeterministicUpperDisplayHandoff("activity-result-" + requestCode);
        }
        if (requestCode == REQUEST_MAGNIFIER_PROJECTION) {
            if (resultCode == RESULT_OK && data != null && pendingMagnifierProjectionItem != null) {
                startApprovedMagnifierProjection(resultCode, data, pendingMagnifierProjectionItem);
            } else {
                clearPendingMagnifierRegionAfterProjection();
                showAction(uiString(R.string.action_magnifier_permission_cancelled));
            }
            pendingMagnifierProjectionItem = null;
            return;
        }
        if (requestCode == REQUEST_SCREEN_RECORDING) {
            if (resultCode == RESULT_OK && data != null) {
                startApprovedScreenRecording(resultCode, data);
            } else {
                pendingRecordingProfileName = null;
                showAction(uiString(R.string.action_recording_permission_cancelled));
                updateQuickRecordButtons();
            }
            return;
        }
        if (requestCode == REQUEST_EXPORT_PROFILES) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                writeProfileExport(data.getData());
            } else {
                pendingProfileExportProfiles = null;
            }
            return;
        }
        if (requestCode == REQUEST_DIAGNOSTIC_EXPORT) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                writeDiagnosticReport(data.getData());
            }
            return;
        }
        if (requestCode == REQUEST_IMPORT_PROFILES) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                readProfileImport(data.getData());
            }
            return;
        }
        if (requestCode == REQUEST_PROFILE_ICON) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null
                    && pendingProfileIconIndex >= 0 && pendingProfileIconIndex < profiles.size()) {
                Uri uri = data.getData();
                try {
                    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }
                profiles.get(pendingProfileIconIndex).iconUri = uri.toString();
                ProfileStore.saveProfiles(this, profiles);
                rebuildContent();
                showAction(uiString(R.string.action_profile_icon_updated));
            }
            pendingProfileIconIndex = -1;
            return;
        }
        if (requestCode == REQUEST_MACRO_ICON) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null
                    && pendingMacroIconKey != null && pendingMacroIconPreview != null) {
                try {
                    MacroIconRepository.MacroIconOption imported =
                            MacroIconRepository.importUserIcon(this, data.getData());
                    pendingMacroIconKey[0] = imported.key;
                    updateMacroIconPreview(pendingMacroIconPreview, pendingMacroIconMacro,
                            pendingMacroIconKey[0]);
                showAction(uiString(R.string.action_macro_icon_imported));
                } catch (Exception ignored) {
                showErrorAction(uiString(R.string.error_macro_icon_import));
                }
            }
            pendingMacroIconKey = null;
            pendingMacroIconPreview = null;
            pendingMacroIconMacro = null;
            return;
        }
        if (requestCode == REQUEST_CANVAS_IMAGE) {
            GameProfile targetProfile = pendingCanvasImportProfile;
            WidgetLayout.Item targetItem = pendingCanvasImportItem;
            int targetFrameWidth = pendingCanvasImportFrameWidth;
            int targetFrameHeight = pendingCanvasImportFrameHeight;
            pendingCanvasImportProfile = null;
            pendingCanvasImportItem = null;
            pendingCanvasImportFrameWidth = 1;
            pendingCanvasImportFrameHeight = 1;
            if (resultCode == RESULT_OK && data != null && data.getData() != null
                    && isCanvasTargetValid(targetProfile, targetItem)) {
                importCanvasImage(targetProfile, targetItem, data.getData(),
                        targetFrameWidth, targetFrameHeight);
            }
            return;
        }
        if (requestCode == REQUEST_CANVAS_SLIDESHOW_IMAGE) {
            CanvasSlideshowEditor requestedEditor = pendingSlideshowDeviceEditor;
            pendingSlideshowDeviceEditor = null;
            if (resultCode == RESULT_OK && data != null
                    && requestedEditor != null
                    && requestedEditor == activeCanvasSlideshowEditor) {
                List<Uri> images = new ArrayList<>();
                ClipData clip = data.getClipData();
                if (clip != null) {
                    for (int i = 0; i < clip.getItemCount(); i++) {
                        Uri uri = clip.getItemAt(i).getUri();
                        if (uri != null) images.add(uri);
                    }
                } else if (data.getData() != null) {
                    images.add(data.getData());
                }
                importSlideshowImages(images, 0, requestedEditor);
            }
            return;
        }
        if (requestCode == REQUEST_GUIDE_FILE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri uri = data.getData();
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }
                String displayName = documentDisplayName(uri);
                if (pendingGuideFileUriDraft != null) {
                    pendingGuideFileUriDraft[0] = uri.toString();
                }
                if (pendingGuideFileSummary != null) {
                    pendingGuideFileSummary.setText(nonEmpty(displayName,
                            uiString(R.string.guide_default_file)));
                }
                if (pendingGuideFileTitleInput != null
                        && pendingGuideFileTitleState != null
                        && !pendingGuideFileTitleState.userEdited) {
                    String automaticTitle = nonEmpty(stripFileExtension(displayName),
                            uiString(R.string.guide_default_file));
                    pendingGuideFileTitleState.applyingAutomaticTitle = true;
                    pendingGuideFileTitleInput.setText(automaticTitle);
                    pendingGuideFileTitleInput.setSelection(
                            pendingGuideFileTitleInput.getText().length());
                    pendingGuideFileTitleState.applyingAutomaticTitle = false;
                }
                showAction(uiString(R.string.action_guide_file_selected));
            }
            clearPendingGuideFileSelection();
            return;
        }
        if (requestCode == REQUEST_GUIDE_TEXT_FILE) {
            EditText targetInput = pendingGuideTextInput;
            pendingGuideTextInput = null;
            int importGeneration = guideTextImportGeneration;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri uri = data.getData();
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }
                if (targetInput != null) {
                    GuideTextLoader.loadUri(this, uri, result -> {
                        if (importGeneration != guideTextImportGeneration
                                || !targetInput.isAttachedToWindow()) {
                            return;
                        }
                        if (result.document != null && result.document.text.length() > 0) {
                            String imported = result.document.text;
                            targetInput.setText(imported);
                            targetInput.setSelection(imported.length());
                            showAction(uiString(R.string.action_note_file_imported));
                        } else {
                            int message = result.failure == GuideTextLoader.Failure.TOO_LARGE
                                    ? R.string.guide_text_too_large
                                    : R.string.error_note_file_read;
                            showErrorAction(uiString(message));
                        }
                    });
                }
            }
            return;
        }
        if (requestCode == REQUEST_MAP_FILE && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }
            String title = documentDisplayName(uri);
            selectedProfile.safeMaps().add(new MapEntry(
                    nonEmpty(stripFileExtension(title),
                            uiString(R.string.map_untitled)), uri.toString()));
            activeLocalMapIndex = selectedProfile.safeMaps().size() - 1;
            selectedProfile.syncLegacyMapFields();
            activeMapViewerMode = MAP_VIEW_LOCAL;
            ProfileStore.saveProfiles(this, profiles);
                showAction(uiString(R.string.action_map_added));
            if (activeScreen == SCREEN_MAP) {
                rebuildContent();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_RECORD_AUDIO) {
            return;
        }
        updateGameFocusProtection(true);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (!launchScreenRecordingConsent()) {
                requestDeterministicUpperDisplayHandoff(
                        "record-audio-permission-finished");
            }
        } else {
            pendingRecordingProfileName = null;
            showErrorAction(uiString(R.string.permission_record_audio_required));
            requestDeterministicUpperDisplayHandoff("record-audio-permission-finished");
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        thorTextInputFocusLease.onWindowFocusChanged(hasFocus);
        recordFocusBoundary(hasFocus ? "window-focus-gained" : "window-focus-lost");
        if (hasFocus) {
            enterImmersiveMode();
            if (!DebugPerformanceDiagnostics.isStaticUi()) {
                updateBridgeStatus();
                systemStatusController.update();
                if (activeScreen == SCREEN_SETTINGS
                        && activeSettingsSection == SETTINGS_INPUT
                        && settingsContentContainer != null) {
                    uiHandler.post(this::refreshSettingsContent);
                }
            }
        } else {
            resetRightStickIfNeeded();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (DebugPerformanceDiagnostics.isStaticUi()) {
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (fullVirtualKeyboardView != null) {
            dismissFullVirtualKeyboard(true);
            return;
        }
        if (dismissTopPanelOverlay()) {
            return;
        }
        if (guideReaderFullscreen) {
            closeGuideFullscreen();
            return;
        }
        if (releaseInteractiveMapTextInputThen(null)) {
            return;
        }
        if (mapViewerFullscreen) {
            closeMapFullscreen();
            return;
        }
        if (activeScreen == SCREEN_MAP && activeGalleryCategory == GALLERY_MAPS
                && activeMapViewerMode == MAP_VIEW_INTERACTIVE
                && activeMapWebView != null && activeMapWebView.canGoBack()) {
            activeMapWebView.goBack();
            return;
        }
        if (activeScreen == SCREEN_MAP && activeGalleryCategory == GALLERY_MAPS
                && activeMapViewerMode == MAP_VIEW_INTERACTIVE) {
            openGalleryMapLibrary();
            return;
        }        if (activeScreen == SCREEN_SETTINGS) {
            closeSettingsPanel();
            return;
        }
        if (activeScreen == SCREEN_GUIDE
                && (viewingGuideInline != null || editingGuideTypeInline != null)) {
            if (viewingGuideInline != null) {
                closeGuideReader();
                return;
            }
            editingGuideInline = null;
            editingGuideTypeInline = null;
            showGuidePanel();
            return;
        }
        if (activeScreen == SCREEN_GUIDE && guideLibraryVisible) {
            showGuideLibrary(false);
            return;
        }
        if (activeScreen != SCREEN_MAIN) {
            activeScreen = SCREEN_MAIN;
            rebuildContent();
            return;
        }
        // Heimdall is an always-open lower-screen assistant. Android Back may close
        // in-app layers, but it must never finish the base Activity; Settings owns Exit.
    }

    private void resetRightStickIfNeeded() {
        if (touchPadView != null) {
            String mode = TouchpadSettings.normalizeMode(touchpadSettings.mode);
            if (!TouchpadSettings.MODE_RIGHT_STICK.equals(mode)
                    && !TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)
                    && !TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)) {
                return;
            }
            touchPadView.recenterFromActivity();
        }
    }

    private VirtualMouseDispatcher ensureVirtualMouseDispatcher(boolean reportErrors) {
        if (reportErrors) {
            virtualMouseReportErrors = true;
        }
        if (virtualMouseDispatcher == null) {
            virtualMouseErrorShown = false;
            final int generation = ++virtualMouseSessionGeneration;
            virtualMouseDispatcher = new VirtualMouseDispatcher(
                    this, () -> handleVirtualMouseUnavailable(generation));
            virtualMouseDispatcher.start();
        }
        return virtualMouseDispatcher;
    }

    private void handleVirtualMouseUnavailable(int generation) {
        if (generation != virtualMouseSessionGeneration) {
            return;
        }
        boolean reportError = virtualMouseReportErrors;
        closeVirtualMouseDispatcher();
        if (touchPadView != null) {
            touchPadView.clearVirtualMouseGesture();
        }
        if (reportError && !virtualMouseErrorShown) {
            virtualMouseErrorShown = true;
            showErrorAction(uiString(R.string.virtual_mouse_unavailable));
        }
    }

    private void closeVirtualMouseDispatcher() {
        VirtualMouseDispatcher dispatcher = virtualMouseDispatcher;
        virtualMouseDispatcher = null;
        virtualMouseReportErrors = false;
        virtualMouseSessionGeneration++;
        if (dispatcher != null) {
            dispatcher.close();
        } else {
            VirtualMouseDispatcher.destroyParkedDevice(this);
        }
    }

    private void parkVirtualMouseDispatcher() {
        VirtualMouseDispatcher dispatcher = virtualMouseDispatcher;
        virtualMouseDispatcher = null;
        virtualMouseReportErrors = false;
        virtualMouseSessionGeneration++;
        if (dispatcher != null) {
            dispatcher.park();
        }
    }

    private void closeVirtualMouseDispatcherIfUnused() {
        if (!TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(
                TouchpadSettings.normalizeMode(touchpadSettings.mode))) {
            closeVirtualMouseDispatcher();
        }
    }

    private KeyboardInputSession ensureKeyboardInputSession() {
        if (keyboardInputSession == null) {
            keyboardInputErrorShown = false;
            keyboardInputSession = new KeyboardInputSession(this,
                    new KeyboardInputSession.Listener() {
                @Override
                public void onReady() {
                    if (fullVirtualKeyboardView != null) {
                        fullVirtualKeyboardView.setReady();
                    }
                }

                @Override
                public void onUnavailable() {
                    keyboardInputSession = null;
                    if (fullVirtualKeyboardView != null) {
                        fullVirtualKeyboardView.setUnavailable();
                    }
                    if (!keyboardInputErrorShown) {
                        keyboardInputErrorShown = true;
                        showErrorAction(uiString(R.string.virtual_keyboard_unavailable));
                    }
                }
            });
        }
        return keyboardInputSession;
    }

    private void parkKeyboardInputSession() {
        KeyboardInputSession session = keyboardInputSession;
        keyboardInputSession = null;
        if (session != null) {
            session.park();
        }
    }

    private void startStartupReadiness() {
        if (DebugPerformanceDiagnostics.isStaticUi() || startupReadinessCoordinator != null) {
            return;
        }
        startupReadinessShownAt = SystemClock.uptimeMillis();
        startupReadinessView = new StartupReadinessView(this);
        startupReadinessView.render(new StartupReadinessCoordinator.Snapshot(
                StartupReadinessCoordinator.Status.CHECKING,
                StartupReadinessCoordinator.Status.CHECKING,
                StartupReadinessCoordinator.Status.CHECKING,
                false));
        attachStartupReadiness();
        recordFocusBoundary("readiness-shown");

        startupReadinessCoordinator = new StartupReadinessCoordinator(this,
                this::onStartupReadinessSnapshot);
        startupReadinessCoordinator.start();
        uiHandler.removeCallbacks(hideStartupReadiness);
        uiHandler.postDelayed(hideStartupReadiness, STARTUP_READINESS_MAX_VISIBLE_MS);
    }

    private void onStartupReadinessSnapshot(StartupReadinessCoordinator.Snapshot snapshot) {
        StartupReadinessView view = startupReadinessView;
        if (view != null) view.render(snapshot);
        if (!snapshot.terminal) return;

        applyStartupCapabilityDefaults(snapshot);

        StartupReadinessCoordinator coordinator = startupReadinessCoordinator;
        startupReadinessCoordinator = null;
        if (coordinator != null) coordinator.close();
        if (view == null) return;

        long elapsed = SystemClock.uptimeMillis() - startupReadinessShownAt;
        long remaining = Math.max(0L, STARTUP_READINESS_MIN_VISIBLE_MS - elapsed);
        uiHandler.removeCallbacks(hideStartupReadiness);
        uiHandler.postDelayed(hideStartupReadiness, remaining);
    }

    private void applyStartupCapabilityDefaults(StartupReadinessCoordinator.Snapshot snapshot) {
        boolean explicitlyConfigured =
                ForegroundAppTracker.hasExplicitEnabledPreference(this);
        boolean accessibilityReady =
                snapshot.accessibility == StartupReadinessCoordinator.Status.READY;
        boolean shizukuReady = snapshot.shizuku == StartupReadinessCoordinator.Status.READY;
        boolean shouldAutoEnable = ForegroundAppTracker.shouldAutoEnable(
                explicitlyConfigured, accessibilityReady,
                shizukuReady || ThorDirectController.isReady(this));
        boolean autoEnabled = shouldAutoEnable && ForegroundAppTracker.enableIfUnset(this);
        HeimdallStabilityDiagnostics.recordGameContextDiagnostic(this,
                "startup-capabilities accessibility=" + snapshot.accessibility
                        + " shizuku=" + snapshot.shizuku
                        + " appAwarenessExplicit=" + explicitlyConfigured
                        + " appAwarenessAutoEnabled=" + autoEnabled
                        + " inputBackend=" + InputBridge.selectedBackendId(this));
        if (autoEnabled) {
            updateProfileAwarenessRegistration();
        }
    }

    private void attachStartupReadiness() {
        StartupReadinessView view = startupReadinessView;
        if (view == null || overlayHost == null || view.getParent() == overlayHost) return;
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        overlayHost.addView(view, new FrameLayout.LayoutParams(-1, -1));
        view.bringToFront();
    }

    private void dismissStartupReadiness(boolean animate) {
        uiHandler.removeCallbacks(hideStartupReadiness);
        StartupReadinessView view = startupReadinessView;
        startupReadinessView = null;
        if (view == null) return;
        recordFocusBoundary("readiness-dismissed");
        view.animate().cancel();
        if (!animate || !shouldAnimateUi() || view.getParent() == null) {
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            if (animate) maybeShowFirstSetupAfterStartup();
            return;
        }
        view.animate().alpha(0f).setDuration(PANEL_EXIT_MS).withEndAction(() -> {
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            maybeShowFirstSetupAfterStartup();
        }).start();
    }

    private void maybeShowFirstSetupAfterStartup() {
        if (isFinishing() || isDestroyed() || DebugPerformanceDiagnostics.isStaticUi()) return;
        int phase = FirstSetupState.phase(this);
        if (phase == FirstSetupState.PHASE_RESOLVED || firstSetupView != null) return;

        firstSetupView = new FirstSetupView(this, new FirstSetupView.Listener() {
            @Override
            public void onGetStarted() {
                FirstSetupState.markChecklistStarted(AssistantActivity.this);
                FirstSetupView view = firstSetupView;
                if (view != null) {
                    view.showChecklist();
                    refreshFirstSetupView();
                }
            }

            @Override
            public void onFinishSetup() {
                FirstSetupState.markResolved(AssistantActivity.this);
                dismissFirstSetup(true);
            }

            @Override
            public void onCreateProfile() {
                addBlankProfile();
                refreshFirstSetupView();
            }

            @Override
            public void onImportProfile() {
                showProfileImportDialog(null);
            }

            @Override
            public void onOpenBasicTouch() {
                InputBridge.openAccessibilitySettings(AssistantActivity.this);
            }

            @Override
            public void onOpenAdvancedControls() {
                openAdvancedControlsFromFirstSetup();
            }
        });
        if (phase == FirstSetupState.PHASE_CHECKLIST) {
            firstSetupView.showChecklist();
            refreshFirstSetupView();
        } else {
            firstSetupView.showWelcome();
        }
        attachFirstSetup();
    }

    private void attachFirstSetup() {
        FirstSetupView view = firstSetupView;
        if (view == null || overlayHost == null || view.getParent() == overlayHost) return;
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        overlayHost.addView(view, new FrameLayout.LayoutParams(-1, -1));
        view.bringToFront();
    }

    private void dismissFirstSetup(boolean animate) {
        FirstSetupView view = firstSetupView;
        firstSetupView = null;
        if (view == null) return;
        view.animate().cancel();
        if (!animate || !shouldAnimateUi() || view.getParent() == null) {
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            return;
        }
        view.animate().alpha(0f).setDuration(PANEL_EXIT_MS).withEndAction(() -> {
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
        }).start();
    }

    private void refreshFirstSetupView() {
        FirstSetupView view = firstSetupView;
        if (view == null) return;
        view.refresh(FirstSetupState.isProfileCreated(this),
                ThorAccessibilityService.isReady(),
                InputBridge.advancedControlsReady(this),
                ThorDirectController.state(this));
    }

    private void refreshFirstSetupSurfaces() {
        refreshFirstSetupView();
        if (activeScreen == SCREEN_SETTINGS
                && activeSettingsSection == SETTINGS_GETTING_STARTED
                && settingsContentContainer != null) {
            refreshSettingsContent();
        }
    }

    private void handleShizukuPermissionResult(boolean granted) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (granted) {
            if (!InputBridge.enableAdvancedControls(this)) {
                showErrorAction(uiString(R.string.connection_advanced_enable_failed));
                refreshConnectionCapabilitySurfaces();
                return;
            }
            ShizukuNativeController.requestServiceBinding(this);
            showAction(uiString(R.string.connection_shizuku_authorized));
        } else {
            showErrorAction(uiString(R.string.connection_shizuku_denied));
        }
        updateProfileAwarenessRegistration();
        refreshConnectionCapabilitySurfaces();
    }

    private void refreshConnectionCapabilitySurfaces() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        updateBridgeStatus();
        for (QuickLinkedBrightnessController row : quickBrightnessRows) row.refresh();
        refreshFirstSetupSurfaces();
        if (activeScreen == SCREEN_SETTINGS && activeSettingsSection == SETTINGS_INPUT
                && settingsContentContainer != null) {
            refreshSettingsContent();
        }
        refreshPortalSettings();
    }

    private void openAdvancedControlsFromFirstSetup() {
        if (!InputBridge.advancedControlsReady(this)
                && ThorDirectController.state(this) == ThorDirectController.State.DISABLED) {
            ThorDirectController.enable(this);
            refreshFirstSetupSurfaces();
            return;
        }
        FirstSetupState.markResolved(this);
        dismissFirstSetup(false);
        activeSettingsSection = SETTINGS_INPUT;
        showInputDiagnostics = false;
        settingsContentScrollY = 0;
        activeScreen = SCREEN_SETTINGS;
        rebuildContent();
    }

    private void recordFocusBoundary(String event) {
        ThorFocusDiagnostics.record(
                this,
                event,
                thorTextInputFocusLease.isHoldingWindowFocus(),
                startupReadinessView != null);
    }

    private void parkKeyboardInputSessionIfUnused() {
        if (selectedProfile == null) {
            parkKeyboardInputSession();
            return;
        }
        for (WidgetLayout.Item item : selectedProfile.safeWidgetLayout().items) {
            if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(item.type)) {
                return;
            }
        }
        // The uinput device follows the Shizuku UserService lifetime. Profile and page changes
        // release held keys but do not hot-unplug the already enumerated keyboard.
        parkKeyboardInputSession();
    }

    private void openFullVirtualKeyboard() {
        if (fullVirtualKeyboardView != null || fullVirtualKeyboardClosing
                || overlayHost == null) {
            return;
        }
        parkKeyboardInputSession();
        FullVirtualKeyboardView view = new FullVirtualKeyboardView(this,
                new FullVirtualKeyboardView.Listener() {
                    @Override
                    public void onPrepareInput() {
                        ensureKeyboardInputSession().prepare();
                    }

                    @Override
                    public void onKeyDown(Object token, int linuxKeyCode) {
                        ensureKeyboardInputSession().holdKey(token, linuxKeyCode);
                    }

                    @Override
                    public void onKeyUp(Object token) {
                        if (keyboardInputSession != null) {
                            keyboardInputSession.release(token);
                        }
                    }

                    @Override
                    public void onReleaseAll() {
                        if (keyboardInputSession != null) {
                            keyboardInputSession.releaseAll();
                        }
                    }

                    @Override
                    public void onMenuRequested() {
                        showInformationPanel(uiString(R.string.full_keyboard_menu_title),
                                uiString(R.string.full_keyboard_menu_message));
                    }

                    @Override
                    public void onClose() {
                        dismissFullVirtualKeyboard(true);
                    }
                });
        fullVirtualKeyboardView = view;
        setHeaderProfileInteractionEnabled(false);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1);
        params.setMargins(dp(6), dp(HeimdallUi.HEIGHT_HEADER + 12), dp(6), dp(6));
        overlayHost.addView(view, params);
        applySystemGestureExclusion(view);
        updateGameFocusProtection();
        if (shouldAnimateUi()) {
            view.setVisibility(View.INVISIBLE);
            view.post(() -> {
                if (fullVirtualKeyboardView != view || view.getParent() == null) return;
                view.setVisibility(View.VISIBLE);
                view.setTranslationY(Math.max(view.getHeight(), dp(240)));
                trackAnimatedView(view);
                view.animate().translationY(0f)
                        .setDuration(FULL_KEYBOARD_ENTER_MS)
                        .setInterpolator(UI_EASE_OUT)
                        .withEndAction(() -> finishAnimatedView(view))
                        .start();
            });
        }
        view.prepare();
    }

    private void dismissFullVirtualKeyboard(boolean animate) {
        FullVirtualKeyboardView view = fullVirtualKeyboardView;
        if (view == null) return;
        view.releaseForDismiss();
        parkKeyboardInputSession();
        setHeaderProfileInteractionEnabled(true);
        view.animate().cancel();
        finishAnimatedView(view);
        if (!animate || !shouldAnimateUi() || view.getParent() == null) {
            removeFullVirtualKeyboard(view);
            return;
        }
        if (fullVirtualKeyboardClosing) return;
        fullVirtualKeyboardClosing = true;
        trackAnimatedView(view);
        view.animate().translationY(Math.max(view.getHeight(), dp(240)))
                .setDuration(FULL_KEYBOARD_EXIT_MS)
                .setInterpolator(UI_EASE_OUT)
                .withEndAction(() -> removeFullVirtualKeyboard(view))
                .start();
    }

    private void removeFullVirtualKeyboard(FullVirtualKeyboardView view) {
        view.animate().cancel();
        finishAnimatedView(view);
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        if (fullVirtualKeyboardView == view) {
            fullVirtualKeyboardView = null;
        }
        fullVirtualKeyboardClosing = false;
        updateGameFocusProtection();
    }

    private void setHeaderProfileInteractionEnabled(boolean enabled) {
        if (profileIconView != null) {
            profileIconView.setClickable(enabled);
        }
        if (profileTitle != null) {
            profileTitle.setClickable(enabled);
        }
    }

    private void registerCaptureReceiver() {
        IntentFilter filter = new IntentFilter(CoordinateCaptureActivity.ACTION_CAPTURED);
        filter.addAction(CoordinateCaptureActivity.ACTION_REGION_CAPTURED);
        filter.addAction(CoordinateCaptureActivity.ACTION_REGION_PREVIEW);
        filter.addAction(CoordinateCaptureActivity.ACTION_REGION_CANCELLED);
        registerReceiver(captureReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    private void enterImmersiveMode() {
        Window window = getWindow();
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        int systemBackground = HeimdallUi.background(this);
        window.setStatusBarColor(systemBackground);
        window.setNavigationBarColor(systemBackground);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private View createLayout() {
        TextInputViewport host = new TextInputViewport(this);
        host.setOnApplyWindowInsetsListener((view, insets) -> {
            if (thorTextInputFocusLease.activeEditor() != null || activeTextInputViewport != null) {
                view.requestLayout();
            }
            return view.onApplyWindowInsets(insets);
        });
        overlayHost = host;
        contentHost = null;
        playRoot = null;
        playHeader = null;
        compactNativeInput = false;
        currentContentPage = null;
        dockNavBar = null;
        bottomDock = null;
        dockNavButtons.clear();
        applySystemGestureExclusion(host);
        if (mapViewerFullscreen && activeScreen == SCREEN_MAP) {
            host.addView(createFullscreenMapLayout(), new FrameLayout.LayoutParams(-1, -1));
            return host;
        }
        if (guideReaderFullscreen && activeScreen == SCREEN_GUIDE
                && isInlineTextGuide(viewingGuideInline)) {
            host.addView(createFullscreenGuideLayout(), new FrameLayout.LayoutParams(-1, -1));
            return host;
        }
        LinearLayout root = new TrackedLinearLayout("Root background");
        playRoot = root;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(HeimdallUi.background(this));
        root.setPadding(dp(6), dp(6), dp(6), dp(6));
        applySystemGestureExclusion(root);

        LinearLayout header = new TrackedLinearLayout("Header");
        playHeader = header;
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        HeimdallUi.applyHeaderPanel(this, header);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, dp(HeimdallUi.HEIGHT_HEADER));
        headerParams.setMargins(0, 0, 0, dp(6));
        root.addView(header, headerParams);

        LinearLayout profileContext = new LinearLayout(this);
        profileContext.setOrientation(LinearLayout.HORIZONTAL);
        profileContext.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        header.addView(profileContext, new LinearLayout.LayoutParams(0, -1, 1));

        profileIconView = new ProfileIconView(this);
        profileIconView.setElevation(HeimdallUi.isFreyaFamily(this) ? 0f : dp(3));
        profileIconView.setOnClickListener(v -> showProfileQuickPicker());
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(36), dp(36));
        iconParams.setMargins(0, 0, dp(10), 0);
        profileContext.addView(profileIconView, iconParams);

        profileTitle = text("", 15, PRIMARY, true);
        profileTitle.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        profileTitle.setSingleLine(true);
        profileTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        profileTitle.setOnClickListener(v -> showProfileQuickPicker());
        profileContext.addView(profileTitle, new LinearLayout.LayoutParams(0, -1, 1));

        ImageView headerBrandMark = new ImageView(this);
        headerBrandMark.setImageResource(
                HeimdallUi.themeDefinition(this).materials.headerBrandMarkRes);
        headerBrandMark.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        headerBrandMark.setClickable(false);
        headerBrandMark.setFocusable(false);
        headerBrandMark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams brandMarkParams = new LinearLayout.LayoutParams(dp(20), dp(20));
        brandMarkParams.setMargins(dp(8), 0, dp(8), 0);
        header.addView(headerBrandMark, brandMarkParams);

        LinearLayout systemStatus = new LinearLayout(this);
        systemStatus.setOrientation(LinearLayout.HORIZONTAL);
        systemStatus.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        header.addView(systemStatus, new LinearLayout.LayoutParams(0, -1, 1));

        TextView systemTimeText = text("", 13, TEXT, true);
        systemTimeText.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        systemStatus.addView(systemTimeText, new LinearLayout.LayoutParams(-2, -1));

        ImageView systemNetworkIcon = new ImageView(this);
        systemNetworkIcon.setImageResource(R.drawable.ic_status_wifi);
        systemNetworkIcon.setColorFilter(HeimdallUi.textColor(this));
        LinearLayout.LayoutParams networkParams = new LinearLayout.LayoutParams(dp(18), dp(18));
        networkParams.setMargins(dp(10), 0, dp(6), 0);
        systemStatus.addView(systemNetworkIcon, networkParams);

        SystemStatusController.BatteryStatusView systemBatteryIcon =
                systemStatusController.createBatteryView();
        LinearLayout.LayoutParams batteryIconParams = new LinearLayout.LayoutParams(dp(20), dp(20));
        batteryIconParams.setMargins(dp(2), 0, dp(4), 0);
        systemStatus.addView(systemBatteryIcon, batteryIconParams);

        TextView systemBatteryText = text("", 13, TEXT, true);
        systemBatteryText.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        systemStatus.addView(systemBatteryText, new LinearLayout.LayoutParams(-2, -1));
        systemStatusController.bind(systemTimeText, systemNetworkIcon,
                systemBatteryIcon, systemBatteryText);

        contentHost = new TextInputViewport(this);
        currentContentPage = createContentPage(activeScreen);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1);
        contentParams.setMargins(0, 0, 0, dp(6));
        contentHost.addView(currentContentPage, new FrameLayout.LayoutParams(-1, -1));
        root.addView(contentHost, contentParams);

        bottomDock = new TrackedLinearLayout("Bottom Dock");
        bottomDock.setOrientation(LinearLayout.HORIZONTAL);
        HeimdallUi.applyBottomDockPanel(this, bottomDock);
        root.addView(bottomDock, new LinearLayout.LayoutParams(-1, dp(HeimdallUi.HEIGHT_DOCK)));

        if (activeScreen == SCREEN_MAIN && hasUnsavedWidgetLayout()) {
            populateWidgetLayoutDraftDock(bottomDock);
        } else {
            dockNavBar = new DockNavBar(this, dockIndexForScreen(activeScreen));
            bottomDock.addView(dockNavBar, new LinearLayout.LayoutParams(0, -1, 3));

            LinearLayout bottomBar = new LinearLayout(this);
            bottomBar.setOrientation(LinearLayout.HORIZONTAL);
            dockNavBar.addView(bottomBar, new FrameLayout.LayoutParams(-1, -1));

            addDockItem(bottomBar, navIconButton(uiString(R.string.nav_home),
                    R.drawable.ic_overview, SCREEN_MAIN,
                    () -> switchPlayScreen(SCREEN_MAIN)));
            addDockItem(bottomBar, navIconButton(uiString(R.string.nav_map),
                    R.drawable.ic_map, SCREEN_MAP, this::showMapPanel));
            addDockItem(bottomBar, navIconButton(uiString(R.string.nav_guide),
                    R.drawable.ic_guide, SCREEN_GUIDE, this::showGuidePanel));

            FrameLayout settingsSlot = new FrameLayout(this);
            bottomDock.addView(settingsSlot, new LinearLayout.LayoutParams(0, -1, 1));
            Button settingsButton = navIconButton("", R.drawable.ic_settings, SCREEN_SETTINGS,
                    this::showSettingsPanel);
            settingsButton.setContentDescription(uiString(R.string.nav_settings));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                settingsButton.setTooltipText(uiString(R.string.nav_settings));
            }
            settingsSlot.addView(settingsButton, new FrameLayout.LayoutParams(-1, -1));

            View settingsDivider = new View(this);
            settingsDivider.setBackgroundColor(
                    HeimdallUi.componentColors(this).dockSettingsDivider);
            FrameLayout.LayoutParams dividerParams = new FrameLayout.LayoutParams(dp(1), -1);
            dividerParams.gravity = Gravity.LEFT;
            dividerParams.setMargins(0, dp(10), 0, dp(10));
            settingsSlot.addView(settingsDivider, dividerParams);
            updateDockNavSelection(false);
        }
        if (activeScreen == SCREEN_SETTINGS) {
            bottomDock.setVisibility(View.GONE);
        }

        applyFlatUiPolicy(root);
        host.addView(root, new FrameLayout.LayoutParams(-1, -1));
        return host;
    }

    private void addDockItem(LinearLayout bottomBar, Button button) {
        bottomBar.addView(button, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private View createContentPage(int screen) {
        FrameLayout page = new FrameLayout(this);
        page.setTag(Integer.valueOf(screen));
        page.addView(createMainContent(), new FrameLayout.LayoutParams(-1, -1));
        return page;
    }

    private View createMainContent() {
        mainWidgetHost = null;
        releaseMagnifierViews();
        releaseTranslationViews();
        releaseCanvasViews();
        releaseHardwareMonitorViews();
        if (activeScreen != SCREEN_MAIN) {
            parkKeyboardInputSession();
            quickMediaSurfaces.clear();
            quickBrightnessRows.clear();
            quickActionViews.clear();
            uiHandler.removeCallbacks(quickMediaPositionTick);
            quickMediaController.stop();
        }
        if (activeScreen == SCREEN_SETTINGS) {
            macroGrids.clear();
            touchPadView = null;
            statusText = null;
            return createSettingsHomePanel();
        }
        if (activeScreen == SCREEN_MAP) {
            macroGrids.clear();
            touchPadView = null;
            statusText = null;
            return createMapPage();
        }
        if (activeScreen == SCREEN_GUIDE) {
            macroGrids.clear();
            touchPadView = null;
            statusText = null;
            return createGuidePage();
        }
        WidgetHostLayout widgetGrid = new WidgetHostLayout(this, currentWidgetLayout());
        mainWidgetHost = widgetGrid;
        addWidgetsToGrid(widgetGrid, currentWidgetLayout());
        if (touchPadView == null) {
            closeVirtualMouseDispatcher();
        }
        return hasUnsavedWidgetLayout()
                ? createWidgetLayoutDraftPreview(widgetGrid)
                : widgetGrid;
    }

    private View createWidgetLayoutDraftPreview(WidgetHostLayout widgetGrid) {
        FrameLayout preview = new FrameLayout(this);
        preview.addView(widgetGrid, new FrameLayout.LayoutParams(-1, -1));
        widgetGrid.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        widgetGrid.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);

        View interactionShield = new View(this);
        interactionShield.setClickable(true);
        interactionShield.setFocusable(false);
        interactionShield.setBackgroundColor(
                HeimdallUi.componentColors(this).gridDraftShield);
        interactionShield.setContentDescription(
                uiString(R.string.grid_draft_preview_accessibility));
        interactionShield.setOnClickListener(v ->
                showAction(uiString(R.string.grid_draft_controls_paused)));
        preview.addView(interactionShield, new FrameLayout.LayoutParams(-1, -1));
        return preview;
    }

    private void populateWidgetLayoutDraftDock(LinearLayout dock) {
        HeimdallUi.applySemanticPanel(this, dock, HeimdallUi.SEMANTIC_WARNING);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(8), dp(4), dp(8), dp(4));

        LinearLayout status = new LinearLayout(this);
        status.setOrientation(LinearLayout.VERTICAL);
        status.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        status.setPadding(dp(6), 0, dp(8), 0);
        int warningColor = HeimdallUi.componentColors(this).gridDraftWarning;
        TextView title = text(uiString(R.string.grid_draft_title),
                HeimdallUi.TYPE_LABEL, warningColor, true);
        title.setSingleLine(true);
        status.addView(title, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView subtitle = text(uiString(R.string.grid_draft_subtitle),
                HeimdallUi.TYPE_META, MUTED, false);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        status.addView(subtitle, new LinearLayout.LayoutParams(-1, 0, 1));
        dock.addView(status, new LinearLayout.LayoutParams(0, -1, 1.45f));

        addWidgetLayoutDraftAction(dock, R.string.grid_draft_continue_editing,
                R.drawable.ic_edit, false, false, this::showWidgetGridEditor);
        addWidgetLayoutDraftAction(dock, R.string.grid_draft_discard,
                R.drawable.ic_trash, false, true, this::discardWidgetLayoutDraft);
        addWidgetLayoutDraftAction(dock, R.string.grid_draft_save,
                R.drawable.ic_check, true, false, this::saveWidgetLayoutDraft);
    }

    private void addWidgetLayoutDraftAction(LinearLayout dock, int labelRes, int iconRes,
            boolean primary, boolean destructive, Runnable action) {
        Button button = actionButton(uiString(labelRes), action);
        button.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        button.setGravity(Gravity.CENTER);
        if (primary) {
            HeimdallUi.applyPrimaryActionButton(this, button);
        }
        int color = destructive
                ? HeimdallUi.semanticColor(this, HeimdallUi.SEMANTIC_ERROR)
                : HeimdallUi.textColor(this);
        button.setTextColor(color);
        setLeftIcon(button, iconRes, color, dp(16));
        button.setCompoundDrawablePadding(dp(5));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 0.62f);
        params.setMargins(dp(2), 0, dp(2), 0);
        dock.addView(button, params);
    }

    private void discardWidgetLayoutDraft() {
        draftWidgetLayout = null;
        rebuildContent();
        showAction(uiString(R.string.grid_draft_discarded));
    }

    private void saveWidgetLayoutDraft() {
        if (commitWidgetLayoutDraft(this::showErrorAction)) {
            rebuildContent();
            showAction(uiString(R.string.grid_layout_saved));
        }
    }

    private boolean commitWidgetLayoutDraft(java.util.function.Consumer<String> showError) {
        if (!hasUnsavedWidgetLayout()) return false;
        draftWidgetLayout.sanitize();
        for (WidgetLayout.Item item : draftWidgetLayout.items) {
            if (!WidgetLayout.TYPE_QUICK_ACTIONS.equals(item.type)
                    || !item.safeQuickActions().mediaControls
                    || quickActionsFitGridItem(item)) continue;
            int[] minimum = quickActionsSuggestedGrid(item, item.safeQuickActions());
            showError.accept(minimum == null
                    ? uiString(R.string.quick_actions_resize_required)
                    : uiString(R.string.quick_actions_resize_to, minimum[0], minimum[1]));
            return false;
        }
        selectedProfile.widgetLayout = draftWidgetLayout.copy();
        selectedProfile.setMacroCount(Math.max(selectedProfile.macroCount,
                requiredMacroCountFromWidgets()));
        draftWidgetLayout = null;
        ProfileStore.saveProfiles(this, profiles);
        parkKeyboardInputSessionIfUnused();
        return true;
    }

    private WidgetLayout currentWidgetLayout() {
        if (draftWidgetLayout != null) {
            draftWidgetLayout.sanitize();
            return draftWidgetLayout;
        }
        return selectedProfile.safeWidgetLayout();
    }

    private WidgetLayout editableWidgetLayout() {
        if (draftWidgetLayout == null) {
            draftWidgetLayout = selectedProfile.safeWidgetLayout().copy();
        }
        draftWidgetLayout.sanitize();
        return draftWidgetLayout;
    }

    private void addWidgetsToGrid(WidgetHostLayout grid, WidgetLayout layout) {
        macroGrids.clear();
        quickScreenshotButtons.clear();
        quickRecordButtons.clear();
        quickMediaSurfaces.clear();
        quickBrightnessRows.clear();
        uiHandler.removeCallbacks(quickMediaPositionTick);
        quickActionViews.clear();
        touchPadView = null;
        statusText = null;
        UpperScreenProjectionService.setPortalViewCount(
                layout.findItems(WidgetLayout.TYPE_MAGNIFIER).size());
        for (WidgetLayout.Item item : layout.items) {
            View widget = createWidget(item);
            if (widget == null) {
                continue;
            }
            grid.addWidget(widget, item);
        }
        if (!quickMediaSurfaces.isEmpty() && activityResumed) {
            quickMediaController.start();
        } else {
            quickMediaController.stop();
        }
        if (magnifierViews.isEmpty() && UpperScreenProjectionService.isRunning()) {
            stopMagnifierProjection();
        }
    }

    private View createWidget(WidgetLayout.Item item) {
        String type = item.type;
        if (WidgetLayout.TYPE_MACRO_GROUP.equals(type)) {
            return createMacroWidget(item);
        }
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(type)) {
            return createKeyboardPadWidget(item);
        }
        if (WidgetLayout.TYPE_TOUCHPAD.equals(type)) {
            FrameLayout touchPadHost = new FrameLayout(this);
            touchPadView = new TouchPadView(this);
            touchPadHost.addView(touchPadView,
                    new FrameLayout.LayoutParams(-1, -1));
            touchPadHost.addView(touchPadView.virtualMouseFeedbackView(),
                    new FrameLayout.LayoutParams(-1, -1));
            return touchPadHost;
        }
        if (WidgetLayout.TYPE_STATUS.equals(type)) {
            return createStatusWidget();
        }
        if (WidgetLayout.TYPE_CANVAS.equals(type)) {
            CanvasWidgetView view = new CanvasWidgetView(this, item,
                    !hasUnsavedWidgetLayout(), new CanvasWidgetView.Listener() {
                        @Override
                        public void onChooseImage(WidgetLayout.Item requestedItem,
                                int frameWidth, int frameHeight) {
                            chooseCanvasImage(requestedItem, frameWidth, frameHeight);
                        }

                        @Override
                        public void onFullscreen(WidgetLayout.Item requestedItem,
                                int slideIndex, int frameWidth, int frameHeight) {
                            showCanvasFullscreen(requestedItem, slideIndex,
                                    frameWidth, frameHeight);
                        }

                        @Override
                        public void onOptions(WidgetLayout.Item requestedItem,
                                int frameWidth, int frameHeight) {
                            showCanvasOptions(requestedItem, frameWidth, frameHeight);
                        }

                        @Override
                        public void onDraftInteractionBlocked() {
                            showErrorAction(uiString(R.string.canvas_save_layout_first));
                        }
                    });
            view.setPlaybackAllowed(activityResumed && isVisibleRuntimeAllowed() && activeScreen == SCREEN_MAIN
                    && !canvasOverlayActive);
            canvasViews.add(view);
            return view;
        }
        if (WidgetLayout.TYPE_QUICK_ACTIONS.equals(type)) {
            return createQuickActionsWidget(item);
        }
        if (WidgetLayout.TYPE_MAGNIFIER.equals(type)) {
            UpperScreenMagnifierView view = new UpperScreenMagnifierView(this, item,
                    new UpperScreenMagnifierView.ActionListener() {
                        @Override
                        public void onProjectionRequested(WidgetLayout.Item requestedItem) {
                            requestMagnifierProjection(requestedItem);
                        }

                        @Override
                        public void onRegionRequested(WidgetLayout.Item requestedItem,
                                float targetAspectRatio) {
                            startMagnifierRegionCapture(
                                    requestedItem, targetAspectRatio, false);
                        }

                        @Override
                        public void onStopRequested() {
                            if (!UpperScreenProjectionService.isActiveOrStarting()) {
                                return;
                            }
                            stopMagnifierProjection();
                            showAction(uiString(R.string.action_magnifier_stopped));
                        }

                        @Override
                        public void onInteractivePreparationRequested() {
                            InputBridge.preparePortalInteractive(AssistantActivity.this);
                        }

                        @Override
                        public boolean isInteractiveReady() {
                            return InputBridge.portalInteractiveReady(AssistantActivity.this);
                        }

                        @Override
                        public boolean onInteractiveTouchStart(float sourceX, float sourceY,
                                int sourceWidth, int sourceHeight) {
                            return InputBridge.startPortalTouch(AssistantActivity.this,
                                    sourceWidth, sourceHeight, sourceX, sourceY,
                                    inputStatusCallback);
                        }

                        @Override
                        public boolean onInteractiveTouchMove(float sourceX, float sourceY) {
                            return InputBridge.movePortalTouch(
                                    AssistantActivity.this, sourceX, sourceY);
                        }

                        @Override
                        public boolean onInteractiveTouchEnd(float sourceX, float sourceY) {
                            return InputBridge.endPortalTouch(
                                    AssistantActivity.this, sourceX, sourceY);
                        }

                        @Override
                        public void onInteractiveTouchCancel() {
                            InputBridge.cancelPortalTouch(AssistantActivity.this);
                        }

                        @Override
                        public void onInteractiveUnavailable() {
                            showErrorAction(uiString(
                                    R.string.portal_interactive_unavailable));
                        }
                    });
            magnifierViews.add(view);
            if (profileAwarenessActive) {
                view.resume();
            }
            return view;
        }
        if (WidgetLayout.TYPE_TRANSLATION.equals(type)) {
            GameProfile translationProfile = selectedProfile;
            String translationSessionKey = translationSessionKey(translationProfile, item);
            TranslationWidgetView view = new TranslationWidgetView(this, translationProfile, item,
                    pausedTranslationSessions.contains(translationSessionKey),
                    translationRuntimeStates.get(translationSessionKey),
                    new TranslationWidgetView.Listener() {
                        @Override
                        public void onEditRequested(WidgetLayout.Item requestedItem) {
                            showTranslationEditor(requestedItem);
                        }

                        @Override
                        public void onRegionRequested(WidgetLayout.Item requestedItem) {
                            startQuickTranslationRegionCapture(requestedItem);
                        }

                        @Override
                        public void onRunningChanged(WidgetLayout.Item requestedItem,
                                boolean running) {
                            String key = translationSessionKey(translationProfile, requestedItem);
                            if (running) {
                                pausedTranslationSessions.remove(key);
                            } else {
                                pausedTranslationSessions.add(key);
                            }
                        }

                        @Override
                        public void onRuntimeSnapshot(WidgetLayout.Item requestedItem,
                                TranslationRuntimeController.Snapshot snapshot) {
                            String key = translationSessionKey(translationProfile, requestedItem);
                            if (translationRuntimeResetSessions.remove(key)
                                    || snapshot == null || snapshot.isEmpty()) {
                                translationRuntimeStates.remove(key);
                            } else {
                                translationRuntimeStates.put(key, snapshot);
                            }
                        }
                    });
            translationViews.add(view);
            if (activityResumed && isVisibleRuntimeAllowed() && activeScreen == SCREEN_MAIN && !hasUnsavedWidgetLayout()) {
                view.resume();
            }
            return view;
        }
        if (WidgetLayout.TYPE_HARDWARE_MONITOR.equals(type)) {
            HardwareMonitorWidgetView view = new HardwareMonitorWidgetView(this);
            hardwareMonitorViews.add(view);
            if (activityResumed && isVisibleRuntimeAllowed() && activeScreen == SCREEN_MAIN && !hasUnsavedWidgetLayout()) {
                view.resume();
            }
            return view;
        }
        return null;
    }

    private static String translationSessionKey(GameProfile profile, WidgetLayout.Item item) {
        String profileId = profile == null ? "" : profile.safeProfileId();
        String itemId = item == null || item.itemId == null ? "" : item.itemId;
        return profileId + ":" + itemId;
    }

    private View createMacroWidget(WidgetLayout.Item item) {
        LinearLayout macroGrid;
        macroGrid = new TrackedLinearLayout("Macro module");
        macroGrid.setOrientation(LinearLayout.VERTICAL);
        macroGrids.add(new MacroGridBinding(macroGrid, item));
        return macroGrid;
    }

    private View createKeyboardPadWidget(WidgetLayout.Item item) {
        boolean interactionEnabled = !hasUnsavedWidgetLayout();
        return new KeyboardPadView(this, item.safeKeyboardPad(), false,
                interactionEnabled, new KeyboardPadView.Listener() {
                    @Override
                    public void onPress(KeyboardPad.Key key) {
                        ensureKeyboardInputSession().press(key.binding);
                    }

                    @Override
                    public void onHoldStart(Object token, KeyboardPad.Key key) {
                        ensureKeyboardInputSession().hold(token, key.binding);
                    }

                    @Override
                    public void onHoldEnd(Object token) {
                        if (keyboardInputSession != null) {
                            keyboardInputSession.release(token);
                        }
                    }

                    @Override
                    public void onHeimdallAction(String actionId) {
                        executeHeimdallAction(actionId);
                    }

                    @Override
                    public void onEditRequested() {
                        parkKeyboardInputSession();
                        showKeyboardPadEditor(item);
                    }

                    @Override
                    public void onKeyEditRequested(KeyboardPad.Key key) {
                        // Runtime key surfaces never open per-key editing.
                    }

                    @Override
                    public void onInteractionBlocked() {
                        showErrorAction(uiString(R.string.keyboard_pad_save_layout_first));
                    }
                });
    }

    private View createStatusWidget() {
        statusText = new TrackedTextView("Status module");
        statusText.setTextSize(HeimdallUi.TYPE_HELP);
        statusText.setTextColor(HeimdallUi.mutedTextColor(this));
        statusText.setGravity(Gravity.CENTER_VERTICAL);
        statusText.setPadding(dp(HeimdallUi.SPACE_3), dp(6), dp(HeimdallUi.SPACE_3), dp(6));
        statusText.setMaxLines(3);
        HeimdallUi.applyInfoPill(this, statusText);
        return statusText;
    }

    private View createQuickActionsWidget(WidgetLayout.Item item) {
        LinearLayout root = new TrackedLinearLayout("Quick Actions");
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        HeimdallUi.applyQuickActionPanel(this, root);
        QuickActionsConfig config = item.safeQuickActions();
        boolean fourColumnLayout = item.w == 4;
        if (config.mediaControls && QuickActionsConfig.MEDIA_FULL.equals(config.mediaMode)) {
            root.setGravity(Gravity.TOP);
        }
        ((TrackedLinearLayout) root).setDelayedEditAction(
                () -> showQuickActionsEditor(item));
        quickActionViews.put(item.itemId, root);

        ViewGroup actions = null;
        if (!config.actions.isEmpty()) {
            if (config.actions.size() <= 3) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                actions = row;
            } else {
                actions = new QuickActionGridView(this);
            }
            root.addView(actions, config.mediaControls || config.linkedBrightness
                    ? new LinearLayout.LayoutParams(-1, dp(44))
                    : new LinearLayout.LayoutParams(-1, 0, 1));
        }
        int renderedActions = 0;
        for (String actionId : config.actions) {
            String normalized = HeimdallActionCatalog.normalizeQuickAction(actionId);
            if (HeimdallActionCatalog.ACTION_NONE.equals(normalized)) continue;
            if (renderedActions > 0 && actions instanceof LinearLayout) {
                View actionDivider = new View(this);
                actionDivider.setBackgroundColor(HeimdallUi.quickActionDivider(this));
                LinearLayout.LayoutParams actionDividerParams =
                        new LinearLayout.LayoutParams(dp(1), -1);
                actionDividerParams.setMargins(0, dp(7), 0, dp(7));
                ((LinearLayout) actions).addView(actionDivider, actionDividerParams);
            }
            HeimdallActionCatalog.Entry entry =
                    HeimdallActionCatalog.findQuickAction(normalized);
            int icon = entry.iconRes;
            String description = uiString(entry.labelRes);
            int visualState = QuickActionButtonView.STATE_IDLE;
            if (HeimdallActionCatalog.ACTION_SCREEN_RECORDING.equals(normalized)) {
                boolean projectionBusy = ScreenRecordingService.isRecording()
                        || UpperScreenProjectionService.isActiveOrStarting();
                icon = projectionBusy ? R.drawable.ic_stop : R.drawable.ic_video;
                description = quickRecordActionDescription();
                visualState = quickRecordVisualState();
            }
            QuickActionButtonView button = addQuickActionButton(actions, icon,
                    description, visualState, () -> executeHeimdallAction(normalized));
            button.setScaleType(ImageView.ScaleType.CENTER);
            button.setDelayedEditAction(() -> showQuickActionsEditor(item));
            if (HeimdallActionCatalog.ACTION_SCREENSHOT.equals(normalized)) {
                quickScreenshotButtons.add(button);
            } else if (HeimdallActionCatalog.ACTION_SCREEN_RECORDING.equals(normalized)) {
                quickRecordButtons.add(button);
            }
            renderedActions++;
        }

        if (config.mediaControls) {
            if (renderedActions > 0) addQuickActionSectionDivider(root);
            addQuickMediaSection(root, item, config);
        }

        if (config.linkedBrightness) {
            if (renderedActions > 0 || config.mediaControls) {
                addQuickActionSectionDivider(root,
                        config.mediaControls ? fourColumnLayout ? 2 : 4 : 0);
            }
            addQuickBrightnessSection(root, item);
        }

        if (config.mediaVolume) {
            if (renderedActions > 0 || config.mediaControls || config.linkedBrightness) {
                addQuickActionSectionDivider(root,
                        config.mediaControls && !config.linkedBrightness ? 6
                                : config.linkedBrightness ? fourColumnLayout ? 2 : 4 : 0);
            } else {
                root.setGravity(Gravity.CENTER_VERTICAL);
            }

            LinearLayout volumeRow = new LinearLayout(this);
            volumeRow.setOrientation(LinearLayout.HORIZONTAL);
            volumeRow.setGravity(Gravity.CENTER_VERTICAL);
            volumeRow.setPadding(dp(9), 0, dp(9), 0);
            LinearLayout.LayoutParams volumeParams = new LinearLayout.LayoutParams(-1, dp(38));
            root.addView(volumeRow, volumeParams);

            ImageButton volumeIcon = new ImageButton(this);
            volumeIcon.setColorFilter(HeimdallUi.componentColors(this).quickVolumeIcon);
            volumeIcon.setBackgroundColor(Color.TRANSPARENT);
            volumeIcon.setScaleType(ImageView.ScaleType.CENTER);
            volumeRow.addView(volumeIcon, new LinearLayout.LayoutParams(dp(38), dp(38)));

            AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            QuickVolumeSeekBar volume = new QuickVolumeSeekBar(this);
            int max = audio == null ? 15
                    : Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            int current = audio == null ? 0
                    : audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            volume.setMax(max);
            volume.setProgress(current);
            updateQuickVolumeIcon(volumeIcon, audio, current);
            volumeIcon.setOnClickListener(view -> {
                if (audio == null) return;
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        audio.isStreamMute(AudioManager.STREAM_MUSIC)
                                ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE, 0);
                volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
                updateQuickVolumeIcon(volumeIcon, audio, volume.getProgress());
            });
            volume.setContentDescription(uiString(R.string.quick_action_adjust_media_volume));
            volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser && audio != null) {
                        if (progress > 0 && audio.isStreamMute(AudioManager.STREAM_MUSIC)) {
                            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                                    AudioManager.ADJUST_UNMUTE, 0);
                        }
                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
                    }
                    updateQuickVolumeIcon(volumeIcon, audio, progress);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
            LinearLayout.LayoutParams sliderParams =
                    new LinearLayout.LayoutParams(0, dp(38), 1);
            sliderParams.setMargins(dp(1), 0, 0, 0);
            volumeRow.addView(volume, sliderParams);
        }
        if (renderedActions == 0 && !config.mediaControls && !config.mediaVolume
                && !config.linkedBrightness) {
            QuickActionButtonView empty = new QuickActionButtonView(this);
            empty.setActionIcon(R.drawable.ic_add);
            empty.setContentDescription(uiString(R.string.quick_actions_empty));
            empty.setVisualState(QuickActionButtonView.STATE_IDLE);
            empty.setOnClickListener(view -> showQuickActionsEditor(item));
            empty.setDelayedEditAction(() -> showQuickActionsEditor(item));
            root.addView(empty, new LinearLayout.LayoutParams(-1, -1));
        }
        if ((config.mediaControls || config.linkedBrightness) && actions != null) {
            ViewGroup actionSection = actions;
            root.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                int rows = config.actions.size() <= 3 ? 1
                        : QuickActionGridView.requiredRows(this,
                                right - left - root.getPaddingLeft() - root.getPaddingRight(),
                                config.actions.size());
                int desired = rows * dp(44);
                LinearLayout.LayoutParams params =
                        (LinearLayout.LayoutParams) actionSection.getLayoutParams();
                if (params.height != desired) {
                    params.height = desired;
                    actionSection.setLayoutParams(params);
                }
            });
        }
        return root;
    }

    private void addQuickActionSectionDivider(LinearLayout root) {
        addQuickActionSectionDivider(root, 0);
    }

    private void addQuickActionSectionDivider(LinearLayout root, int verticalGapDp) {
        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.quickActionDivider(this));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(1));
        params.setMargins(dp(7), dp(verticalGapDp), dp(7), dp(verticalGapDp));
        root.addView(divider, params);
    }

    private void updateQuickVolumeIcon(ImageButton icon, AudioManager audio, int level) {
        boolean muted = audio != null && audio.isStreamMute(AudioManager.STREAM_MUSIC);
        icon.setImageResource(muted ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
        icon.setContentDescription(uiString(muted
                ? R.string.quick_action_unmute_media : R.string.quick_action_mute_media));
        icon.setAlpha(muted ? 0.8f : 0.55f + 0.45f * level
                / (float) Math.max(1, audio == null ? 15
                        : audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)));
    }

    private void addQuickBrightnessSection(LinearLayout root, WidgetLayout.Item item) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(9), 0, dp(9), 0);
        root.addView(row, new LinearLayout.LayoutParams(-1, dp(38)));
        ImageButton icon = new ImageButton(this);
        icon.setImageResource(R.drawable.ic_brightness_linked);
        icon.setColorFilter(HeimdallUi.componentColors(this).quickVolumeIcon);
        icon.setBackgroundColor(Color.TRANSPARENT);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setContentDescription(uiString(R.string.quick_actions_linked_brightness));
        row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        QuickVolumeSeekBar slider = new QuickVolumeSeekBar(this);
        slider.setContentDescription(uiString(R.string.quick_actions_linked_brightness));
        LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(0, dp(38), 1);
        sliderParams.setMargins(dp(1), 0, 0, 0);
        row.addView(slider, sliderParams);
        QuickLinkedBrightnessController controller = new QuickLinkedBrightnessController(
                this, slider, icon, () -> showErrorAction(uiString(
                        !ThorDirectController.isReady(this)
                                ? R.string.quick_actions_brightness_unavailable
                                : Settings.System.getInt(getContentResolver(),
                                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                                        Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
                                        != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                                ? R.string.quick_actions_brightness_auto
                                : R.string.quick_actions_brightness_failed)));
        quickBrightnessRows.add(controller);
    }

    private void addQuickMediaSection(LinearLayout root, WidgetLayout.Item item,
            QuickActionsConfig config) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setOnClickListener(view -> showQuickMediaPermissionEntry());
        boolean full = QuickActionsConfig.MEDIA_FULL.equals(config.mediaMode);
        root.addView(section, full
                ? new LinearLayout.LayoutParams(-1, 0, 1)
                : new LinearLayout.LayoutParams(-1, dp(66)));

        TextView source = text("", HeimdallUi.TYPE_META, MUTED, false);
        UiText.setText(source, R.string.quick_media_no_session);
        source.setGravity(Gravity.CENTER);
        source.setSingleLine(true);
        source.setEllipsize(TextUtils.TruncateAt.END);
        source.setPadding(dp(6), 0, dp(6), 0);
        section.addView(source, new LinearLayout.LayoutParams(-1, dp(22)));
        if (full && config.linkedBrightness) source.setVisibility(View.GONE);

        TextView title = null;
        TextView subtitle = null;
        ImageView artwork = null;
        LinearLayout info = null;
        SeekBar progress = null;
        if (full) {
            info = new LinearLayout(this);
            info.setOrientation(LinearLayout.HORIZONTAL);
            info.setGravity(Gravity.CENTER);
            section.addView(info, new LinearLayout.LayoutParams(-1, 0, 1));
            artwork = new ImageView(this);
            artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
            artwork.setVisibility(View.GONE);
            LinearLayout.LayoutParams artParams =
                    new LinearLayout.LayoutParams(dp(68), dp(68));
            artParams.setMargins(dp(8), 0, dp(10), 0);
            info.addView(artwork, artParams);
            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setGravity(Gravity.CENTER_VERTICAL);
            info.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            title = text("", HeimdallUi.TYPE_LABEL, TEXT, true);
            title.setGravity(Gravity.CENTER);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(title, new LinearLayout.LayoutParams(-1, -2));
            subtitle = text("", HeimdallUi.TYPE_META, MUTED, false);
            subtitle.setGravity(Gravity.CENTER);
            subtitle.setSingleLine(true);
            subtitle.setEllipsize(TextUtils.TruncateAt.END);
            subtitle.setVisibility(View.GONE);
            labels.addView(subtitle, new LinearLayout.LayoutParams(-1, -2));
            progress = new QuickVolumeSeekBar(this);
            progress.setContentDescription(uiString(R.string.quick_media_progress));
            SeekBar progressControl = progress;
            progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int value,
                        boolean fromUser) { }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {
                    for (QuickMediaSurface surface : quickMediaSurfaces) {
                        if (surface.progress == progressControl) {
                            surface.seeking = true;
                            MediaController target = quickMediaController.snapshot().selected;
                            surface.seekingToken = target == null
                                    ? null : target.getSessionToken();
                        }
                    }
                }
                @Override public void onStopTrackingTouch(SeekBar seekBar) {
                    for (QuickMediaSurface surface : quickMediaSurfaces) {
                        if (surface.progress == progressControl) {
                            MediaController target = quickMediaController.snapshot().selected;
                            if (target != null && surface.seekingToken != null
                                    && surface.seekingToken.equals(target.getSessionToken())) {
                                quickMediaController.seekTo(seekBar.getProgress() * 1000L);
                            }
                            surface.seeking = false;
                            surface.seekingToken = null;
                        }
                    }
                    refreshQuickMediaSurfaces();
                }
            });
            section.addView(progress, new LinearLayout.LayoutParams(-1, dp(32)));
        }

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        section.addView(buttons, new LinearLayout.LayoutParams(-1, dp(44)));
        QuickActionButtonView previous = addQuickActionButton(buttons,
                R.drawable.ic_macro_previous, uiString(R.string.quick_media_previous),
                QuickActionButtonView.STATE_IDLE,
                () -> performQuickMediaAction(QuickMediaController.Action.PREVIOUS));
        QuickActionButtonView playPause = addQuickActionButton(buttons,
                R.drawable.ic_media_play, uiString(R.string.quick_media_play),
                QuickActionButtonView.STATE_IDLE,
                () -> performQuickMediaAction(QuickMediaController.Action.PLAY_PAUSE));
        QuickActionButtonView next = addQuickActionButton(buttons,
                R.drawable.ic_macro_next, uiString(R.string.quick_media_next),
                QuickActionButtonView.STATE_IDLE,
                () -> performQuickMediaAction(QuickMediaController.Action.NEXT));
        View switchDivider = new View(this);
        switchDivider.setBackgroundColor(HeimdallUi.quickActionDivider(this));
        LinearLayout.LayoutParams switchDividerParams =
                new LinearLayout.LayoutParams(dp(1), -1);
        switchDividerParams.setMargins(0, dp(7), 0, dp(7));
        buttons.addView(switchDivider, switchDividerParams);
        QuickActionButtonView switchPlayer = new QuickActionButtonView(this);
        switchPlayer.setActionIcon(R.drawable.ic_media_switch);
        switchPlayer.setVisualState(QuickActionButtonView.STATE_IDLE);
        switchPlayer.setPadding(dp(10), dp(10), dp(10), dp(10));
        switchPlayer.setContentDescription(uiString(R.string.quick_media_switch_player));
        switchPlayer.setOnClickListener(view -> showQuickMediaSourcePicker());
        switchPlayer.setDelayedEditAction(() -> showQuickActionsEditor(item));
        buttons.addView(switchPlayer, new LinearLayout.LayoutParams(dp(44), -1));
        previous.setDelayedEditAction(() -> showQuickActionsEditor(item));
        playPause.setDelayedEditAction(() -> showQuickActionsEditor(item));
        next.setDelayedEditAction(() -> showQuickActionsEditor(item));
        QuickMediaSurface surface = new QuickMediaSurface(section, source, title, subtitle,
                artwork, info, progress,
                previous, playPause, next, switchPlayer);
        quickMediaSurfaces.add(surface);
        if (info != null) {
            info.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                if ((bottom - top >= dp(76)) != (oldBottom - oldTop >= dp(76))
                        || (right - left >= dp(220)) != (oldRight - oldLeft >= dp(220))) {
                    refreshQuickMediaSurfaces();
                }
            });
        }
        refreshQuickMediaSurfaces();
    }

    private void refreshQuickMediaSurfaces() {
        if (quickMediaController == null || quickMediaSurfaces.isEmpty()) return;
        QuickMediaController.Snapshot snapshot = quickMediaController.snapshot();
        MediaController selected = snapshot.selected;
        for (QuickMediaSurface surface : quickMediaSurfaces) {
            surface.section.setClickable(!snapshot.accessGranted);
            surface.section.setContentDescription(snapshot.accessGranted
                    ? null : uiString(R.string.quick_media_permission));
            surface.source.setTextColor(snapshot.accessGranted
                    ? HeimdallUi.resolveColor(this, MUTED) : HeimdallUi.accent(this));
            if (!snapshot.accessGranted) {
                UiText.setText(surface.source, R.string.quick_media_permission);
            } else if (snapshot.sessions.isEmpty()) {
                surface.source.setText(uiString(R.string.quick_media_current_source,
                        uiString(R.string.quick_media_no_session)));
            } else if (snapshot.ambiguous()) {
                surface.source.setText(uiString(R.string.quick_media_current_source,
                        uiString(R.string.quick_media_choose_player)));
            } else {
                surface.source.setText(uiString(R.string.quick_media_current_source,
                        quickMediaController.sourceName(selected)));
            }
            setQuickMediaButtonAvailable(surface.switchPlayer,
                    !snapshot.accessGranted || !snapshot.sessions.isEmpty());
            if (surface.title != null) {
                String mediaTitle = QuickMediaController.title(selected);
                if (mediaTitle.isEmpty() && surface.source.getVisibility() == View.GONE) {
                    mediaTitle = !snapshot.accessGranted
                            ? uiString(R.string.quick_media_permission)
                            : snapshot.sessions.isEmpty()
                            ? uiString(R.string.quick_media_no_session)
                            : uiString(R.string.quick_media_choose_player);
                }
                surface.title.setText(mediaTitle);
                surface.title.setVisibility(mediaTitle.isEmpty() ? View.GONE : View.VISIBLE);
                surface.title.setTextColor(!snapshot.accessGranted
                        && surface.source.getVisibility() == View.GONE
                        ? HeimdallUi.accent(this) : HeimdallUi.resolveColor(this, TEXT));
                boolean expanded = surface.info.getHeight() >= dp(76);
                surface.title.setSingleLine(!expanded);
                surface.title.setMaxLines(expanded ? 2 : 1);
                String mediaSubtitle = QuickMediaController.subtitle(selected);
                surface.subtitle.setText(mediaSubtitle);
                surface.subtitle.setVisibility(expanded && !mediaSubtitle.isEmpty()
                        ? View.VISIBLE : View.GONE);
                if (expanded && surface.info.getWidth() >= dp(220)
                        && selected != null) {
                    Bitmap art = QuickMediaController.artwork(selected);
                    MediaSession.Token token = selected.getSessionToken();
                    if (surface.artworkToken == null
                            || !surface.artworkToken.equals(token)
                            || surface.artworkBitmap != art) {
                        if (art != null) {
                            surface.artwork.setImageBitmap(art);
                        } else {
                            surface.artwork.setImageDrawable(
                                    quickMediaController.sourceIcon(selected));
                        }
                        surface.artworkToken = token;
                        surface.artworkBitmap = art;
                    }
                    surface.artwork.setVisibility(View.VISIBLE);
                } else {
                    if (surface.artworkToken != null) {
                        surface.artwork.setImageDrawable(null);
                        surface.artworkToken = null;
                        surface.artworkBitmap = null;
                    }
                    surface.artwork.setVisibility(View.GONE);
                }
            }
            if (surface.progress != null) {
                long duration = QuickMediaController.duration(selected);
                surface.progress.setVisibility(duration > 0 ? View.VISIBLE : View.GONE);
                if (duration > 0) {
                    surface.progress.setMax((int) Math.min(Integer.MAX_VALUE,
                            Math.max(1, duration / 1000L)));
                    if (!surface.seeking) {
                        surface.progress.setProgress((int) Math.min(Integer.MAX_VALUE,
                                QuickMediaController.position(selected) / 1000L));
                    }
                    boolean canSeek = QuickMediaController.supportsSeek(selected);
                    surface.progress.setEnabled(canSeek);
                    surface.progress.setAlpha(canSeek ? 1f : 0.65f);
                }
            }
            boolean playing = QuickMediaController.isPlaying(
                    selected == null ? null : selected.getPlaybackState());
            surface.playPause.setActionIcon(playing
                    ? R.drawable.ic_macro_pause : R.drawable.ic_media_play);
            surface.playPause.setContentDescription(uiString(playing
                    ? R.string.quick_media_pause : R.string.quick_media_play));
            setQuickMediaButtonAvailable(surface.previous,
                    QuickMediaController.supports(selected, QuickMediaController.Action.PREVIOUS));
            setQuickMediaButtonAvailable(surface.playPause,
                    QuickMediaController.supports(selected, QuickMediaController.Action.PLAY_PAUSE));
            setQuickMediaButtonAvailable(surface.next,
                    QuickMediaController.supports(selected, QuickMediaController.Action.NEXT));
        }
        uiHandler.removeCallbacks(quickMediaPositionTick);
        if (activityResumed && selected != null
                && QuickMediaController.isPlaying(selected.getPlaybackState())) {
            for (QuickMediaSurface surface : quickMediaSurfaces) {
                if (surface.progress != null && surface.progress.getVisibility() == View.VISIBLE) {
                    uiHandler.postDelayed(quickMediaPositionTick, 1000L);
                    break;
                }
            }
        }
    }

    private void setQuickMediaButtonAvailable(QuickActionButtonView button, boolean available) {
        button.setEnabled(available);
        button.setAlpha(available ? 1f : 0.4f);
    }

    private void performQuickMediaAction(QuickMediaController.Action action) {
        if (quickMediaController == null) return;
        if (!quickMediaController.perform(action)) {
            refreshQuickMediaSurfaces();
        }
    }

    private void showQuickMediaSourcePicker() {
        if (quickMediaController == null) return;
        QuickMediaController.Snapshot snapshot = quickMediaController.snapshot();
        if (!snapshot.accessGranted) {
            showQuickMediaPermissionEntry();
            return;
        }
        if (snapshot.sessions.isEmpty()) {
            showErrorAction(uiString(R.string.quick_media_no_session));
            return;
        }
        final PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(12), dp(8), dp(12), dp(10));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY,
                        HeimdallUi.RADIUS_PANEL, 2));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));
        header.addView(text(uiString(R.string.quick_media_choose_player),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        TextView help = text(uiString(R.string.quick_media_picker_help),
                HeimdallUi.TYPE_META, MUTED, false);
        help.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(help, new LinearLayout.LayoutParams(-1, dp(36)));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        int listHeight = Math.min(dp(330), snapshot.sessions.size() * dp(88));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, listHeight));
        for (MediaController controller : snapshot.sessions) {
            MediaSession.Token token = controller.getSessionToken();
            boolean selected = snapshot.selected != null
                    && token.equals(snapshot.selected.getSessionToken());
            String sourceName = quickMediaController.sourceName(controller);
            String mediaTitle = QuickMediaController.title(controller);
            boolean canOpen = quickMediaController.launchIntent(controller) != null;
            boolean canPlayPause = QuickMediaController.supports(controller,
                    QuickMediaController.Action.PLAY_PAUSE);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(5), dp(10), dp(5));
            row.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_CARD,
                            selected, false)
                    : HeimdallUi.glassSurface(this,
                            selected ? ThemeGlassColors.SELECTED_CONTROL
                                    : ThemeGlassColors.LIST_CONTROL,
                            HeimdallUi.RADIUS_CARD, 1));
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(quickMediaController.sourceIcon(controller));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            row.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));
            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(dp(10), 0, dp(4), 0);
            row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            TextView name = text(sourceName, HeimdallUi.TYPE_LABEL, TEXT, true);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(name);
            TextView detail = text(mediaTitle.isEmpty()
                    ? uiString(canOpen ? R.string.quick_media_open_upper
                            : R.string.quick_media_control_only)
                    : mediaTitle, HeimdallUi.TYPE_META, MUTED, false);
            detail.setSingleLine(true);
            detail.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(detail);
            if (!canPlayPause) {
                TextView unavailable = text(uiString(R.string.quick_media_play_unavailable),
                        HeimdallUi.TYPE_META, MUTED, false);
                unavailable.setSingleLine(true);
                unavailable.setEllipsize(TextUtils.TruncateAt.END);
                labels.addView(unavailable);
            }
            ImageView open = new ImageView(this);
            open.setImageResource(canOpen
                    ? R.drawable.ic_open_external : R.drawable.ic_media_switch);
            open.setColorFilter(HeimdallUi.resolveColor(this, MUTED));
            row.addView(open, new LinearLayout.LayoutParams(dp(22), dp(22)));
            row.setContentDescription(uiString(canOpen
                    ? R.string.quick_media_switch_to_upper
                    : R.string.quick_media_switch_control_only, sourceName));
            row.setOnClickListener(view -> {
                if (holder[0] != null) {
                    dismissPanelAnimated(holder[0], () -> switchToQuickMediaSession(token));
                } else {
                    switchToQuickMediaSession(token);
                }
            });
            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(-1, dp(80));
            rowParams.setMargins(0, dp(4), 0, dp(4));
            list.addView(row, rowParams);
        }
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(520), metrics.widthPixels - dp(56)),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void showQuickMediaPermissionEntry() {
        int returnStep = pendingMediaPermissionReturn;
        pendingMediaPermissionReturn = MEDIA_PERMISSION_RETURN_NONE;
        showQuickMediaPermissionDialog(returnStep);
    }

    private void showQuickMediaPermissionDialog(int returnStep) {
        if (returnStep == MEDIA_PERMISSION_RETURN_ACCESS) {
            showSettingsDecisionPanel(uiString(R.string.quick_media_restricted_title),
                    uiString(R.string.quick_media_restricted_step),
                    null, null,
                    uiString(R.string.quick_media_retry_access),
                    this::openQuickMediaAccessSettings);
        } else {
            showSettingsDecisionPanel(uiString(R.string.quick_media_permission_title),
                    uiString(R.string.quick_media_permission_explain),
                    null, null,
                    uiString(R.string.quick_media_open_settings),
                    this::openQuickMediaAccessSettings);
        }
    }

    private void openQuickMediaAccessSettings() {
        Intent detail = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        new ComponentName(this, QuickMediaSessionListenerService.class)
                                .flattenToString());
        pendingMediaPermissionReturn = MEDIA_PERMISSION_RETURN_ACCESS;
        try {
            startActivity(detail);
        } catch (ActivityNotFoundException | SecurityException ignored) {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                pendingMediaPermissionReturn = MEDIA_PERMISSION_RETURN_NONE;
                showErrorAction(uiString(R.string.quick_media_settings_unavailable));
            }
        }
    }

    private void switchToQuickMediaSession(MediaSession.Token token) {
        if (quickMediaController == null) return;
        MediaController target = null;
        for (MediaController session : quickMediaController.snapshot().sessions) {
            if (token.equals(session.getSessionToken())) {
                target = session;
                break;
            }
        }
        if (target == null) {
            showErrorAction(uiString(R.string.quick_media_session_ended));
            return;
        }
        Intent launch = quickMediaController.launchIntent(target);
        if (launch != null) {
            DisplayManager displays = (DisplayManager) getSystemService(DISPLAY_SERVICE);
            Display upper = displays == null ? null
                    : displays.getDisplay(Display.DEFAULT_DISPLAY);
            if (upper == null || !upper.isValid()) {
                showErrorAction(uiString(R.string.error_upper_screen_not_found));
                return;
            }
            ActivityOptions options = ActivityOptions.makeBasic();
            options.setLaunchDisplayId(upper.getDisplayId());
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            try {
                startActivity(launch, options.toBundle());
            } catch (RuntimeException error) {
                showErrorAction(uiString(R.string.quick_media_open_failed));
                return;
            }
        } else {
            showAction(uiString(R.string.quick_media_control_only));
        }
        quickMediaController.select(target);
    }

    private static final class QuickMediaSurface {
        final LinearLayout section;
        final TextView source;
        final TextView title;
        final TextView subtitle;
        final ImageView artwork;
        final LinearLayout info;
        final SeekBar progress;
        final QuickActionButtonView previous;
        final QuickActionButtonView playPause;
        final QuickActionButtonView next;
        final QuickActionButtonView switchPlayer;

        boolean seeking;
        MediaSession.Token seekingToken;
        MediaSession.Token artworkToken;
        Bitmap artworkBitmap;

        QuickMediaSurface(LinearLayout section, TextView source, TextView title, TextView subtitle,
                ImageView artwork, LinearLayout info, SeekBar progress,
                QuickActionButtonView previous,
                QuickActionButtonView playPause, QuickActionButtonView next,
                QuickActionButtonView switchPlayer) {
            this.section = section;
            this.source = source;
            this.title = title;
            this.subtitle = subtitle;
            this.artwork = artwork;
            this.info = info;
            this.progress = progress;
            this.previous = previous;
            this.playPause = playPause;
            this.next = next;
            this.switchPlayer = switchPlayer;
        }
    }

    private void executeHeimdallAction(String actionId) {
        String normalized = HeimdallActionCatalog.normalizeQuickAction(actionId);
        if (HeimdallActionCatalog.ACTION_SCREENSHOT.equals(normalized)) {
            captureUpperScreen();
        } else if (HeimdallActionCatalog.ACTION_SCREEN_RECORDING.equals(normalized)) {
            toggleUpperScreenRecording();
        } else if (HeimdallActionCatalog.ACTION_OPEN_VIRTUAL_KEYBOARD.equals(normalized)) {
            openFullVirtualKeyboard();
        }
    }

    private void showQuickActionsEditor(WidgetLayout.Item item) {
        if (item == null || hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.quick_actions_save_layout_first));
            return;
        }
        WidgetLayout.Item profileItem = resolveProfileWidgetItem(
                item, WidgetLayout.TYPE_QUICK_ACTIONS);
        if (profileItem == null) {
            showErrorAction(uiString(R.string.quick_actions_save_layout_first));
            return;
        }
        QuickActionsConfig draft = item.safeQuickActions().copy();
        final PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(12), dp(8), dp(12), dp(8));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 14, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(44)));
        header.addView(text(uiString(R.string.quick_actions_editor_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        TextView help = text(uiString(R.string.quick_actions_editor_help),
                HeimdallUi.TYPE_META, MUTED, false);
        help.setGravity(Gravity.CENTER_VERTICAL);
        help.setSingleLine(true);
        shell.addView(help, new LinearLayout.LayoutParams(-1, dp(28)));

        TextView sizeHint = text("", HeimdallUi.TYPE_META, MUTED, false);
        sizeHint.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(sizeHint, new LinearLayout.LayoutParams(-1, dp(42)));
        Runnable refreshSizeHint = () -> {
            int[] minimum = quickActionsSuggestedGrid(item, draft);
            sizeHint.setText(minimum == null
                    ? uiString(R.string.quick_actions_resize_required)
                    : uiString(R.string.quick_actions_grid_hint,
                            minimum[0], minimum[1], item.w, item.h));
        };

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(controls, new ScrollView.LayoutParams(-1, -2));
        int availableScrollHeight = Math.max(dp(128), metrics.heightPixels - dp(200));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1,
                Math.min(dp(330), availableScrollHeight)));

        TextView buttonLabel = text(uiString(R.string.quick_actions_buttons),
                HeimdallUi.TYPE_LABEL, TEXT, true);
        controls.addView(buttonLabel, new LinearLayout.LayoutParams(-1, dp(28)));
        LinearLayout buttonRows = new LinearLayout(this);
        buttonRows.setOrientation(LinearLayout.VERTICAL);
        controls.addView(buttonRows, new LinearLayout.LayoutParams(-1, -2));
        final Button[] addButtonHolder = new Button[1];
        final Runnable[] refreshButtonRows = new Runnable[1];
        refreshButtonRows[0] = () -> {
            populateQuickActionEditorRows(buttonRows, draft, refreshButtonRows[0]);
            if (addButtonHolder[0] != null) {
                addButtonHolder[0].setEnabled(
                        draft.actions.size() < QuickActionsConfig.MAX_ACTIONS);
            }
            refreshSizeHint.run();
        };
        refreshButtonRows[0].run();
        Button addButton = editorButton(uiString(R.string.quick_actions_add_button),
                () -> showQuickActionPicker(draft, draft.actions.size(), refreshButtonRows[0]));
        addButtonHolder[0] = addButton;
        addButton.setEnabled(draft.actions.size() < QuickActionsConfig.MAX_ACTIONS);
        LinearLayout addButtonRow = new LinearLayout(this);
        addButtonRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams addButtonRowParams =
                new LinearLayout.LayoutParams(-1, dp(44));
        addButtonRowParams.setMargins(0, dp(4), 0, dp(6));
        controls.addView(addButtonRow, addButtonRowParams);
        addButtonRow.addView(new View(this), new LinearLayout.LayoutParams(dp(26), 1));
        addButtonRow.addView(addButton, new LinearLayout.LayoutParams(0, -1, 2));
        addButtonRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        addButtonRow.addView(new View(this), new LinearLayout.LayoutParams(dp(122), 1));

        View capabilityDivider = new View(this);
        capabilityDivider.setBackgroundColor(
                HeimdallUi.componentColors(this).structuralDivider);
        LinearLayout.LayoutParams capabilityDividerParams =
                new LinearLayout.LayoutParams(-1, dp(1));
        capabilityDividerParams.setMargins(dp(8), 0, dp(8), dp(4));
        controls.addView(capabilityDivider, capabilityDividerParams);

        SettingsSwitch mediaControls = new SettingsSwitch(this);
        UiText.setText(mediaControls, R.string.quick_actions_media_enabled);
        mediaControls.setChecked(draft.mediaControls);
        controls.addView(mediaControls, new LinearLayout.LayoutParams(-1, -2));
        Button mediaMode = editorButton(uiString(R.string.quick_actions_media_mode,
                uiString(QuickActionsConfig.MEDIA_FULL.equals(draft.mediaMode)
                ? R.string.quick_actions_media_full : R.string.quick_actions_media_compact)),
                () -> {});
        mediaMode.setEnabled(draft.mediaControls);
        mediaControls.setOnCheckedChangeListener((buttonView, checked) -> {
            draft.mediaControls = checked;
            mediaMode.setEnabled(checked);
            refreshSizeHint.run();
        });
        mediaMode.setOnClickListener(view -> {
            draft.mediaMode = QuickActionsConfig.MEDIA_FULL.equals(draft.mediaMode)
                    ? QuickActionsConfig.MEDIA_COMPACT : QuickActionsConfig.MEDIA_FULL;
            mediaMode.setText(uiString(R.string.quick_actions_media_mode,
                    uiString(QuickActionsConfig.MEDIA_FULL.equals(draft.mediaMode)
                    ? R.string.quick_actions_media_full : R.string.quick_actions_media_compact)));
            refreshSizeHint.run();
        });
        controls.addView(mediaMode, new LinearLayout.LayoutParams(-1, dp(42)));

        SettingsSwitch mediaVolume = new SettingsSwitch(this);
        UiText.setText(mediaVolume, R.string.quick_actions_media_volume_enabled);
        mediaVolume.setChecked(draft.mediaVolume);
        mediaVolume.setOnCheckedChangeListener((buttonView, checked) -> {
            draft.mediaVolume = checked;
            refreshSizeHint.run();
        });
        controls.addView(mediaVolume, new LinearLayout.LayoutParams(-1, -2));

        SettingsSwitch linkedBrightness = new SettingsSwitch(this);
        UiText.setText(linkedBrightness, R.string.quick_actions_linked_brightness_enabled);
        linkedBrightness.setChecked(draft.linkedBrightness);
        linkedBrightness.setEnabled(ThorDirectController.isSupported());
        linkedBrightness.setOnCheckedChangeListener((buttonView, checked) -> {
            draft.linkedBrightness = checked;
            refreshSizeHint.run();
        });
        controls.addView(linkedBrightness, new LinearLayout.LayoutParams(-1, -2));

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(
                HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(50)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        }));
        Button save = editorButton(uiString(R.string.common_save), () -> {
            draft.mediaVolume = mediaVolume.isChecked();
            draft.mediaControls = mediaControls.isChecked();
            draft.linkedBrightness = linkedBrightness.isChecked();
            QuickActionsConfig saved = draft.copy();
            if (!quickActionsFitCurrentWidget(item, saved)) {
                int[] minimum = quickActionsSuggestedGrid(item, saved);
                showErrorAction(minimum == null
                        ? uiString(R.string.quick_actions_resize_required)
                        : uiString(R.string.quick_actions_resize_to,
                                minimum[0], minimum[1]));
                return;
            }
            boolean newlyEnabledMedia = saved.mediaControls
                    && !item.safeQuickActions().mediaControls;
            boolean newlyEnabledBrightness = saved.linkedBrightness
                    && !item.safeQuickActions().linkedBrightness;
            profileItem.quickActions = saved.copy();
            item.quickActions = saved.copy();
            mirrorQuickActionsIntoEquivalentDraft(profileItem, saved);
            ProfileStore.saveProfiles(this, profiles);
            showAction(uiString(R.string.quick_actions_saved));
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0], () -> {
                    rebuildContent();
                    if (newlyEnabledMedia
                            && !quickMediaController.snapshot().accessGranted) {
                        showQuickMediaSourcePicker();
                    }
                    if (newlyEnabledBrightness && !ThorDirectController.isReady(this)) {
                        showErrorAction(uiString(R.string.quick_actions_brightness_unavailable));
                    }
                });
            } else {
                rebuildContent();
                if (newlyEnabledMedia && !quickMediaController.snapshot().accessGranted) {
                    showQuickMediaSourcePicker();
                }
                if (newlyEnabledBrightness && !ThorDirectController.isReady(this)) {
                    showErrorAction(uiString(R.string.quick_actions_brightness_unavailable));
                }
            }
        });
        HeimdallUi.applyPrimaryActionButton(this, save);
        actions.addView(save);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(560), metrics.widthPixels - dp(56)),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void populateQuickActionEditorRows(LinearLayout rows, QuickActionsConfig draft,
            Runnable refresh) {
        rows.removeAllViews();
        for (int index = 0; index < draft.actions.size(); index++) {
            final int actionIndex = index;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(44));
            rowParams.setMargins(0, dp(2), 0, dp(2));
            rows.addView(row, rowParams);

            TextView number = text(Integer.toString(index + 1),
                    HeimdallUi.TYPE_META, MUTED, false);
            number.setGravity(Gravity.CENTER);
            row.addView(number, new LinearLayout.LayoutParams(dp(26), -1));
            HeimdallActionCatalog.Entry entry =
                    HeimdallActionCatalog.findQuickAction(draft.actionAt(index));
            Button action = editorButton(uiString(entry.labelRes),
                    () -> showQuickActionPicker(draft, actionIndex, refresh));
            action.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
            HeimdallUi.applyChoiceButton(this, action, true);
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, -1, 2);
            row.addView(action, actionParams);
            // Keep the picker and reorder controls visually distinct on Thor's wide screen.
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

            Button up = editorButton("\u2191", () -> {
                draft.moveAction(actionIndex, actionIndex - 1);
                refresh.run();
            });
            up.setContentDescription(uiString(R.string.quick_actions_move_up));
            up.setEnabled(index > 0);
            row.addView(up, new LinearLayout.LayoutParams(dp(38), -1));
            Button down = editorButton("\u2193", () -> {
                draft.moveAction(actionIndex, actionIndex + 1);
                refresh.run();
            });
            down.setContentDescription(uiString(R.string.quick_actions_move_down));
            down.setEnabled(index < draft.actions.size() - 1);
            LinearLayout.LayoutParams downParams =
                    new LinearLayout.LayoutParams(dp(38), -1);
            downParams.setMargins(dp(4), 0, 0, 0);
            row.addView(down, downParams);
            Button remove = editorButton("\u00d7", () -> {
                draft.removeActionAt(actionIndex);
                refresh.run();
            });
            remove.setContentDescription(uiString(R.string.quick_actions_remove_button));
            LinearLayout.LayoutParams removeParams =
                    new LinearLayout.LayoutParams(dp(38), -1);
            removeParams.setMargins(dp(4), 0, 0, 0);
            row.addView(remove, removeParams);
        }
    }

    private boolean quickActionsFitCurrentWidget(WidgetLayout.Item item,
            QuickActionsConfig config) {
        View widget = quickActionViews.get(item.itemId);
        if (widget == null || widget.getWidth() <= 0 || widget.getHeight() <= 0) {
            return false;
        }
        return quickActionsFitSize(config, widget.getWidth(), widget.getHeight(), item.w);
    }

    private boolean quickActionsFitSize(QuickActionsConfig config,
            int width, int height, int gridColumns) {
        int count = config.actions.size();
        int usableWidth = Math.max(1, width - dp(HeimdallUi.SPACE_1 * 2));
        boolean fourColumnLayout = gridColumns == 4;
        int required = dp(HeimdallUi.SPACE_1 * 2);
        int sections = 0;
        if (count > 0) {
            if (usableWidth < dp(48) * Math.min(count, 3)) return false;
            int rows = count <= 3 ? 1
                    : QuickActionGridView.requiredRows(this, usableWidth, count);
            required += rows * dp(config.mediaControls || config.linkedBrightness ? 44
                    : count <= 3 ? 40 : 48);
            sections++;
        }
        if (config.mediaControls) {
            if (usableWidth < dp(fourColumnLayout ? 153 : 180)) return false;
            required += dp(QuickActionsConfig.MEDIA_FULL.equals(config.mediaMode)
                    ? config.linkedBrightness ? fourColumnLayout ? 96 : 100 : 122 : 66);
            sections++;
        }
        if (config.linkedBrightness) {
            if (usableWidth < dp(fourColumnLayout ? 153 : 180)) return false;
            required += dp(38);
            sections++;
        }
        if (config.mediaVolume) {
            required += dp(38);
            sections++;
        }
        required += Math.max(0, sections - 1) * dp(1);
        if (config.mediaControls && config.mediaVolume) required += dp(12);
        if (config.linkedBrightness && config.mediaControls)
            required += dp(fourColumnLayout ? 4 : 8);
        if (config.linkedBrightness && config.mediaVolume)
            required += dp(fourColumnLayout ? 4 : 8);
        if (config.linkedBrightness && config.mediaControls && config.mediaVolume)
            required -= dp(12);
        return required <= height;
    }

    private int[] quickActionsSuggestedGrid(WidgetLayout.Item item,
            QuickActionsConfig config) {
        WidgetHostLayout host = quickActionsHost(item);
        if (host == null) return null;
        WidgetLayout layout = selectedProfile == null ? null : selectedProfile.safeWidgetLayout();
        if (layout == null || host.getWidth() <= 0 || host.getHeight() <= 0) return null;
        float cellWidth = host.getWidth() / (float) Math.max(1, layout.columns);
        float cellHeight = host.getHeight() / (float) Math.max(1, layout.rows);
        int gap = dp(6);
        int[] best = null;
        int bestArea = Integer.MAX_VALUE;
        for (int columns = 1; columns <= layout.columns; columns++) {
            int width = Math.max(1, Math.round(columns * cellWidth) - gap * 2);
            for (int rows = 1; rows <= layout.rows; rows++) {
                int height = Math.max(1, Math.round(rows * cellHeight) - gap * 2);
                if (quickActionsFitSize(config, width, height, columns)) {
                    int area = columns * rows;
                    if (area < bestArea || (area == bestArea && best != null
                            && Math.abs(columns - item.w) < Math.abs(best[0] - item.w))) {
                        best = new int[]{columns, rows};
                        bestArea = area;
                    }
                    break;
                }
            }
        }
        return best;
    }

    private boolean quickActionsFitGridItem(WidgetLayout.Item item) {
        WidgetHostLayout host = quickActionsHost(item);
        WidgetLayout layout = currentWidgetLayout();
        if (host == null || host.getWidth() <= 0 || host.getHeight() <= 0) return false;
        float cellWidth = host.getWidth() / (float) Math.max(1, layout.columns);
        float cellHeight = host.getHeight() / (float) Math.max(1, layout.rows);
        int gap = dp(6);
        return quickActionsFitSize(item.safeQuickActions(),
                Math.max(1, Math.round(item.w * cellWidth) - gap * 2),
                Math.max(1, Math.round(item.h * cellHeight) - gap * 2), item.w);
    }

    private WidgetHostLayout quickActionsHost(WidgetLayout.Item item) {
        View widget = quickActionViews.get(item.itemId);
        return widget != null && widget.getParent() instanceof WidgetHostLayout
                ? (WidgetHostLayout) widget.getParent() : mainWidgetHost;
    }

    private void showQuickActionPicker(QuickActionsConfig draft, int slot,
            Runnable onSelection) {
        final PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(12), dp(10), dp(12), dp(10));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 12, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.PICKER, 12, 1));
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(44)));
        header.addView(text(uiString(R.string.quick_actions_picker_title),
                HeimdallUi.TYPE_PAGE_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        shell.addView(list, new LinearLayout.LayoutParams(-1, -2));
        for (HeimdallActionCatalog.Entry entry : HeimdallActionCatalog.quickActionEntries()) {
            Button choice = editorButton(uiString(entry.labelRes), () -> {
                draft.setActionAt(slot, entry.id);
                onSelection.run();
                if (holder[0] != null) dismissPanelAnimated(holder[0]);
            });
            HeimdallUi.applyChoiceButton(this, choice,
                    entry.id.equals(draft.actionAt(slot)));
            LinearLayout.LayoutParams choiceParams =
                    new LinearLayout.LayoutParams(-1, dp(44));
            choiceParams.setMargins(0, dp(2), 0, dp(2));
            list.addView(choice, choiceParams);
        }
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(500), metrics.widthPixels - dp(72)),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void captureUpperScreen() {
        resetQuickScreenshotFeedback();
        updateTargetDisplayInfo();
        final String profileName = selectedProfile == null ? "Profile" : selectedProfile.name;
        final String profileId = selectedProfile == null ? "" : selectedProfile.safeProfileId();
        final long capturedAt = System.currentTimeMillis();
        ThorAccessibilityService.captureDisplay(this, targetDisplayId,
                new ThorAccessibilityService.ScreenshotCallback() {
                    @Override
                    public void onCaptured(Bitmap bitmap) {
                        new Thread(() -> saveScreenshot(bitmap, profileName, profileId, capturedAt),
                                "heimdall-screenshot-save").start();
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> {
                            showQuickScreenshotResult(false);
                            showErrorAction(message);
                        });
                    }
                });
    }

    private void saveScreenshot(Bitmap bitmap, String profileName, String profileId,
            long capturedAt) {
        Uri uri = null;
        boolean saved = false;
        boolean indexed = false;
        try {
            uri = CaptureStorage.createImage(getContentResolver(), profileName);
            if (uri != null) {
                try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                    saved = output != null && bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
                }
            }
            if (saved) {
                CaptureStorage.publish(getContentResolver(), uri);
                try (GalleryScreenshotStore store = new GalleryScreenshotStore(this)) {
                    indexed = store.add(profileId, uri, capturedAt);
                } catch (Exception ignored) {
                    // The image remains safely published even when the local index fails.
                }
            } else {
                CaptureStorage.discard(getContentResolver(), uri);
            }
        } catch (Throwable ignored) {
            saved = false;
            CaptureStorage.discard(getContentResolver(), uri);
        } finally {
            bitmap.recycle();
        }
        final boolean result = saved;
        final boolean galleryIndexed = indexed;
        runOnUiThread(() -> {
            showQuickScreenshotResult(result);
            if (result) {
                if (galleryIndexed) {
                    showAction(uiString(R.string.screenshot_saved));
                } else {
                    showErrorAction(uiString(R.string.gallery_screenshot_unindexed));
                }
            } else {
                showErrorAction(uiString(R.string.screenshot_save_failed));
            }
        });
    }

    private void resetQuickScreenshotFeedback() {
        for (QuickActionButtonView button : quickScreenshotButtons) {
            button.clearTransientResult();
        }
    }

    private void showQuickScreenshotResult(boolean success) {
        for (QuickActionButtonView button : quickScreenshotButtons) {
            button.showTransientResult(success);
        }
    }

    private void toggleUpperScreenRecording() {
        if (ScreenRecordingService.isRecording()) {
            Intent stop = new Intent(this, ScreenRecordingService.class);
            stop.setAction(ScreenRecordingService.ACTION_STOP);
            startService(stop);
            uiHandler.postDelayed(() -> {
                updateQuickRecordButtons();
                String message = nonEmpty(ScreenRecordingService.lastStatus(),
                        uiString(R.string.recording_stopped));
                if (ScreenRecordingService.lastStatusIsError()) {
                    showErrorAction(message);
                } else {
                    showAction(message);
                }
            }, 500);
            return;
        }
        if (UpperScreenProjectionService.isActiveOrStarting()) {
            stopMagnifierProjection();
            pauseMagnifierViews();
            return;
        }
        updateTargetDisplayInfo();
        if (targetDisplayId != Display.DEFAULT_DISPLAY) {
            showErrorAction(uiString(R.string.error_projection_route_unconfirmed));
            return;
        }
        pendingRecordingProfileName = selectedProfile == null ? "Profile" : selectedProfile.name;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
            return;
        }
        launchScreenRecordingConsent();
    }

    private boolean launchScreenRecordingConsent() {
        MediaProjectionManager manager =
                (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (manager == null) {
            showErrorAction(uiString(R.string.error_recording_unsupported));
            pendingRecordingProfileName = null;
            return false;
        }
        Intent consent;
        if (Build.VERSION.SDK_INT >= 34) {
            consent = manager.createScreenCaptureIntent(
                    MediaProjectionConfig.createConfigForDefaultDisplay());
        } else {
            consent = manager.createScreenCaptureIntent();
        }
        try {
            startActivityForResult(consent, REQUEST_SCREEN_RECORDING);
            return true;
        } catch (RuntimeException error) {
            pendingRecordingProfileName = null;
            showErrorAction(uiString(R.string.error_recording_unsupported));
            return false;
        }
    }

    private void startApprovedScreenRecording(int resultCode, Intent resultData) {
        // The consent UI may change display focus. Resolve the default upper display again
        // so the encoder surface always matches the display MediaProjection will capture.
        updateTargetDisplayInfo();
        Intent start = new Intent(this, ScreenRecordingService.class);
        start.setAction(ScreenRecordingService.ACTION_START);
        start.putExtra(ScreenRecordingService.EXTRA_RESULT_CODE, resultCode);
        start.putExtra(ScreenRecordingService.EXTRA_RESULT_DATA, resultData);
        start.putExtra(ScreenRecordingService.EXTRA_PROFILE_NAME,
                nonEmpty(pendingRecordingProfileName, "Profile"));
        start.putExtra(ScreenRecordingService.EXTRA_WIDTH, targetDisplayWidth);
        start.putExtra(ScreenRecordingService.EXTRA_HEIGHT, targetDisplayHeight);
        start.putExtra(ScreenRecordingService.EXTRA_DENSITY, targetDisplayDensityDpi);
        pendingRecordingProfileName = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(start);
        } else {
            startService(start);
        }
        uiHandler.postDelayed(() -> {
            updateQuickRecordButtons();
            showAction(nonEmpty(ScreenRecordingService.lastStatus(),
                    ScreenRecordingService.isRecording()
                            ? uiString(R.string.recording_upper_screen)
                            : uiString(R.string.recording_start_failed)));
        }, 700);
    }

    private void updateQuickRecordButtons() {
        boolean recording = ScreenRecordingService.isRecording();
        boolean magnifierActive = UpperScreenProjectionService.isActiveOrStarting();
        boolean projectionBusy = recording || magnifierActive;
        for (QuickActionButtonView button : quickRecordButtons) {
            button.setActionIcon(projectionBusy ? R.drawable.ic_stop : R.drawable.ic_video);
            button.setVisualState(quickRecordVisualState());
            button.setContentDescription(quickRecordActionDescription());
        }
        refreshPortalSettings();
    }

    private String quickRecordActionDescription() {
        if (ScreenRecordingService.isRecording()) {
            return uiString(R.string.recording_stop_upper_screen);
        }
        if (UpperScreenProjectionService.isActiveOrStarting()) {
            return uiString(R.string.magnifier_stop_upper_screen);
        }
        return uiString(R.string.recording_start_upper_screen);
    }

    private int quickRecordVisualState() {
        if (ScreenRecordingService.isRecording()) {
            return QuickActionButtonView.STATE_RECORDING_STOP;
        }
        if (UpperScreenProjectionService.isActiveOrStarting()) {
            return QuickActionButtonView.STATE_MAGNIFIER_STOP;
        }
        return QuickActionButtonView.STATE_IDLE;
    }

    private void requestMagnifierProjection(WidgetLayout.Item item) {
        if (ScreenRecordingService.isRecording()) {
            clearPendingMagnifierRegionAfterProjection();
            showErrorAction(uiString(R.string.error_recording_magnifier_conflict));
            return;
        }
        updateTargetDisplayInfo();
        if (targetDisplayId != Display.DEFAULT_DISPLAY) {
            clearPendingMagnifierRegionAfterProjection();
            showErrorAction(uiString(R.string.error_magnifier_default_display_only));
            return;
        }
        if (!UpperScreenProjectionService.isMultiPortalMode()) {
            UpperScreenProjectionService.setRegion(item.magnifierLeft, item.magnifierTop,
                    item.magnifierRight, item.magnifierBottom);
            UpperScreenProjectionService.setTuning(
                    WidgetLayout.magnifierTargetAspectRatio(item),
                    item.magnifierFps, item.magnifierZoom);
        }
        if (UpperScreenProjectionService.isActiveOrStarting()) {
            resumeMagnifierViews();
            schedulePendingMagnifierRegionAfterProjection();
            return;
        }
        MediaProjectionManager manager =
                (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (manager == null) {
            clearPendingMagnifierRegionAfterProjection();
            showErrorAction(uiString(R.string.error_magnifier_unsupported));
            return;
        }
        pendingMagnifierProjectionItem = item;
        Intent consent;
        if (Build.VERSION.SDK_INT >= 34) {
            consent = manager.createScreenCaptureIntent(
                    MediaProjectionConfig.createConfigForDefaultDisplay());
        } else {
            consent = manager.createScreenCaptureIntent();
        }
        startActivityForResult(consent, REQUEST_MAGNIFIER_PROJECTION);
    }

    private void startApprovedMagnifierProjection(int resultCode, Intent resultData,
            WidgetLayout.Item item) {
        updateTargetDisplayInfo();
        if (!UpperScreenProjectionService.isMultiPortalMode()) {
            UpperScreenProjectionService.setRegion(item.magnifierLeft, item.magnifierTop,
                    item.magnifierRight, item.magnifierBottom);
            UpperScreenProjectionService.setTuning(
                    WidgetLayout.magnifierTargetAspectRatio(item),
                    item.magnifierFps, item.magnifierZoom);
        }
        Intent start = new Intent(this, UpperScreenProjectionService.class);
        start.setAction(UpperScreenProjectionService.ACTION_START);
        start.putExtra(UpperScreenProjectionService.EXTRA_RESULT_CODE, resultCode);
        start.putExtra(UpperScreenProjectionService.EXTRA_RESULT_DATA, resultData);
        start.putExtra(UpperScreenProjectionService.EXTRA_WIDTH, targetDisplayWidth);
        start.putExtra(UpperScreenProjectionService.EXTRA_HEIGHT, targetDisplayHeight);
        start.putExtra(UpperScreenProjectionService.EXTRA_DENSITY, targetDisplayDensityDpi);
        UpperScreenProjectionService.markStarting();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(start);
            } else {
                startService(start);
            }
        } catch (Throwable ignored) {
            UpperScreenProjectionService.cancelStarting();
            clearPendingMagnifierRegionAfterProjection();
            showErrorAction(uiString(R.string.error_magnifier_start));
            return;
        }
        updateQuickRecordButtons();
        uiHandler.postDelayed(() -> {
            resumeMagnifierViews();
            updateQuickRecordButtons();
            continuePendingMagnifierRegionAfterProjection();
        }, 500L);
    }

    private void stopMagnifierProjection() {
        InputBridge.cancelPortalTouch(this);
        if (!UpperScreenProjectionService.isActiveOrStarting()) {
            return;
        }
        Intent stop = new Intent(this, UpperScreenProjectionService.class);
        stop.setAction(UpperScreenProjectionService.ACTION_STOP);
        startService(stop);
        uiHandler.postDelayed(this::updateQuickRecordButtons, 350L);
    }

    private void startMagnifierRegionCapture(WidgetLayout.Item item, float targetAspectRatio,
            boolean settingsDraftOrigin) {
        WidgetLayout.Item savedItem = item;
        if (settingsDraftOrigin) {
            PortalSettingsDraft.Entry entry = isShowingPortalSettings() && item != null
                    ? portalSettingsDraft.find(item.itemId) : null;
            // A delayed permission callback must still belong to the original draft.
            if (entry == null || entry.item != item) return;
            savedItem = portalSettingsDraft.savedItem(selectedProfile, entry);
            if (savedItem == null || magnifierRegionCaptureInProgress) return;
        }
        if (!UpperScreenProjectionService.isRunning()) {
            pendingMagnifierRegionAfterProjectionItem = item;
            pendingMagnifierRegionAfterProjectionAspectRatio =
                    Math.max(0.2f, Math.min(5f, targetAspectRatio));
            pendingMagnifierRegionAfterProjectionUsesSettingsDraft = settingsDraftOrigin;
            pendingMagnifierRegionStartAttempts = 0;
            requestMagnifierProjection(savedItem);
            refreshPortalSettings();
            return;
        }
        pendingMagnifierRegionItem = item;
        pendingMagnifierRegionProfile = selectedProfile;
        pendingMagnifierRegionUsesDraft = !settingsDraftOrigin && draftWidgetLayout != null
                && draftWidgetLayout.items.contains(item);
        pendingMagnifierRegionUsesSettingsDraft = settingsDraftOrigin;
        magnifierWasFrozenBeforeRegionCapture = UpperScreenProjectionService.isPortalFrozen(
                item.itemId);
        magnifierRegionCaptureInProgress = true;
        captureInProgress = true;
        Intent intent = CoordinateCaptureActivity.createIntent(
                this, CoordinateCaptureActivity.MODE_REGION);
        intent.putExtra(CoordinateCaptureActivity.EXTRA_TARGET_ASPECT,
                Math.max(0.2f, Math.min(5f, targetAspectRatio)));
        intent.putExtra(CoordinateCaptureActivity.EXTRA_REGION_SHAPE,
                WidgetLayout.normalizeMagnifierShape(item.magnifierShape));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        Display targetDisplay = findCaptureDisplay();
        if (targetDisplay == null) {
            magnifierRegionCaptureInProgress = false;
            captureInProgress = false;
            pendingMagnifierRegionItem = null;
            pendingMagnifierRegionProfile = null;
            pendingMagnifierRegionUsesDraft = false;
            pendingMagnifierRegionUsesSettingsDraft = false;
            magnifierWasFrozenBeforeRegionCapture = false;
            showErrorAction(uiString(R.string.error_upper_screen_not_found));
            return;
        }
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchDisplayId(targetDisplay.getDisplayId());
        if (UpperScreenProjectionService.isMultiPortalMode()) {
            UpperScreenProjectionService.setPortalFrozen(item.itemId, true);
        } else {
            UpperScreenProjectionService.setTuning(
                    Math.max(0.2f, Math.min(5f, targetAspectRatio)), item.magnifierFps, 1f);
            UpperScreenProjectionService.setFrozen(true);
        }
        try {
            startActivity(intent, options.toBundle());
            refreshPortalSettings();
        } catch (Throwable t) {
            cancelMagnifierRegionCapture();
            String reason = t.getClass().getSimpleName();
            String detail = t.getMessage();
            if (detail != null && !detail.trim().isEmpty()) {
                detail = detail.trim();
                reason += ": " + detail.substring(0, Math.min(80, detail.length()));
            }
            showErrorAction(uiString(R.string.error_upper_screen_region_start, reason));
        }
    }

    private void schedulePendingMagnifierRegionAfterProjection() {
        if (pendingMagnifierRegionAfterProjectionItem == null) {
            return;
        }
        uiHandler.postDelayed(this::continuePendingMagnifierRegionAfterProjection,
                MAGNIFIER_REGION_START_RETRY_MS);
    }

    private void continuePendingMagnifierRegionAfterProjection() {
        WidgetLayout.Item item = pendingMagnifierRegionAfterProjectionItem;
        if (item == null) {
            return;
        }
        if (!UpperScreenProjectionService.isRunning()) {
            pendingMagnifierRegionStartAttempts++;
            if (pendingMagnifierRegionStartAttempts < MAGNIFIER_REGION_START_MAX_ATTEMPTS
                    && UpperScreenProjectionService.isActiveOrStarting()) {
                uiHandler.postDelayed(this::continuePendingMagnifierRegionAfterProjection,
                        MAGNIFIER_REGION_START_RETRY_MS);
                return;
            }
            clearPendingMagnifierRegionAfterProjection();
            showErrorAction(uiString(R.string.error_magnifier_start));
            return;
        }
        float targetAspectRatio = pendingMagnifierRegionAfterProjectionAspectRatio;
        boolean settingsDraftOrigin =
                pendingMagnifierRegionAfterProjectionUsesSettingsDraft;
        clearPendingMagnifierRegionAfterProjection();
        startMagnifierRegionCapture(item, targetAspectRatio, settingsDraftOrigin);
    }

    private void clearPendingMagnifierRegionAfterProjection() {
        pendingMagnifierRegionAfterProjectionItem = null;
        pendingMagnifierRegionAfterProjectionAspectRatio = 0f;
        boolean wasSettingsDraft = pendingMagnifierRegionAfterProjectionUsesSettingsDraft;
        pendingMagnifierRegionAfterProjectionUsesSettingsDraft = false;
        pendingMagnifierRegionStartAttempts = 0;
        if (wasSettingsDraft) refreshPortalSettings();
    }

    private void handleMagnifierRegionPreview(Intent intent) {
        WidgetLayout.Item item = pendingMagnifierRegionItem;
        if (item == null || pendingMagnifierRegionProfile == null) {
            return;
        }
        float left = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_LEFT, item.magnifierLeft);
        float top = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_TOP, item.magnifierTop);
        float right = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_RIGHT, item.magnifierRight);
        float bottom = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_BOTTOM, item.magnifierBottom);
        float aspect = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_TARGET_ASPECT,
                WidgetLayout.magnifierTargetAspectRatio(item));
        if (UpperScreenProjectionService.isMultiPortalMode()) {
            WidgetLayout.Item preview = item.copy();
            preview.magnifierLeft = left;
            preview.magnifierTop = top;
            preview.magnifierRight = right;
            preview.magnifierBottom = bottom;
            preview.magnifierAspectRatio = aspect;
            preview.magnifierZoom = 1f;
            UpperScreenProjectionService.updatePortalSpec(item.itemId, preview);
        } else {
            UpperScreenProjectionService.setRegion(left, top, right, bottom);
            UpperScreenProjectionService.setTuning(aspect, item.magnifierFps, 1f);
        }
    }

    private void cancelMagnifierRegionCapture() {
        WidgetLayout.Item item = pendingMagnifierRegionItem;
        if (pendingMagnifierRegionUsesSettingsDraft) item = savedPortalForRegionCapture();
        applyMagnifierRegionRuntime(item);
        finishMagnifierRegionCapture();
    }

    private WidgetLayout.Item savedPortalForRegionCapture() {
        WidgetLayout.Item item = pendingMagnifierRegionItem;
        if (item == null || pendingMagnifierRegionProfile != selectedProfile) return null;
        WidgetLayout.Item saved = selectedProfile.safeWidgetLayout().findItemById(item.itemId);
        return saved != null && WidgetLayout.TYPE_MAGNIFIER.equals(saved.type) ? saved : null;
    }

    private void applyMagnifierRegionRuntime(WidgetLayout.Item item) {
        if (item == null) return;
        if (UpperScreenProjectionService.isMultiPortalMode()) {
            UpperScreenProjectionService.updatePortalSpec(item.itemId, item);
        } else {
            UpperScreenProjectionService.setRegion(item.magnifierLeft, item.magnifierTop,
                    item.magnifierRight, item.magnifierBottom);
            UpperScreenProjectionService.setTuning(
                    WidgetLayout.magnifierTargetAspectRatio(item),
                    item.magnifierFps, item.magnifierZoom);
        }
    }

    private void handleMagnifierRegionCaptured(Intent intent) {
        WidgetLayout.Item item = pendingMagnifierRegionItem;
        GameProfile profile = pendingMagnifierRegionProfile;
        if (item == null || profile == null) {
            return;
        }
        commitMagnifierRegion(
                intent.getFloatExtra(CoordinateCaptureActivity.EXTRA_REGION_LEFT,
                        item.magnifierLeft),
                intent.getFloatExtra(CoordinateCaptureActivity.EXTRA_REGION_TOP,
                        item.magnifierTop),
                intent.getFloatExtra(CoordinateCaptureActivity.EXTRA_REGION_RIGHT,
                        item.magnifierRight),
                intent.getFloatExtra(CoordinateCaptureActivity.EXTRA_REGION_BOTTOM,
                        item.magnifierBottom),
                intent.getFloatExtra(CoordinateCaptureActivity.EXTRA_TARGET_ASPECT,
                        WidgetLayout.magnifierTargetAspectRatio(item)));
    }

    private void commitMagnifierRegion(float left, float top, float right, float bottom,
            float aspectRatio) {
        WidgetLayout.Item item = pendingMagnifierRegionItem;
        GameProfile profile = pendingMagnifierRegionProfile;
        if (item == null || profile == null) {
            return;
        }
        boolean settingsDraftCapture = pendingMagnifierRegionUsesSettingsDraft;
        PortalSettingsDraft.Entry entry = settingsDraftCapture && isShowingPortalSettings()
                ? portalSettingsDraft.find(item.itemId) : null;
        if (settingsDraftCapture && (entry == null || entry.item != item || profile != selectedProfile)) {
            cancelMagnifierRegionCapture();
            return;
        }
        item.magnifierLeft = left;
        item.magnifierTop = top;
        item.magnifierRight = right;
        item.magnifierBottom = bottom;
        item.magnifierAspectRatio = aspectRatio;
        if (settingsDraftCapture) {
            item.magnifierLeft = Math.max(0f, Math.min(0.98f, item.magnifierLeft));
            item.magnifierTop = Math.max(0f, Math.min(0.98f, item.magnifierTop));
            item.magnifierRight = Math.max(item.magnifierLeft + 0.02f,
                    Math.min(1f, item.magnifierRight));
            item.magnifierBottom = Math.max(item.magnifierTop + 0.02f,
                    Math.min(1f, item.magnifierBottom));
            item.magnifierAspectRatio = Math.max(0.2f,
                    Math.min(5f, item.magnifierAspectRatio));
            entry.touched |= PortalSettingsDraft.REGION;
        } else if (pendingMagnifierRegionUsesDraft) {
            draftWidgetLayout.sanitize();
        } else {
            profile.safeWidgetLayout().sanitize();
            ProfileStore.saveProfiles(this, profiles);
        }
        applyMagnifierRegionRuntime(settingsDraftCapture ? savedPortalForRegionCapture() : item);
        finishMagnifierRegionCapture();
        if (!settingsDraftCapture) rebuildContent();
    }

    private void finishMagnifierRegionCapture() {
        WidgetLayout.Item item = pendingMagnifierRegionItem;
        if (UpperScreenProjectionService.isMultiPortalMode() && item != null) {
            UpperScreenProjectionService.setPortalFrozen(
                    item.itemId, magnifierWasFrozenBeforeRegionCapture);
        } else {
            UpperScreenProjectionService.setFrozen(magnifierWasFrozenBeforeRegionCapture);
        }
        magnifierWasFrozenBeforeRegionCapture = false;
        magnifierRegionCaptureInProgress = false;
        pendingMagnifierRegionItem = null;
        pendingMagnifierRegionProfile = null;
        pendingMagnifierRegionUsesDraft = false;
        pendingMagnifierRegionUsesSettingsDraft = false;
        captureInProgress = false;
        resumeMagnifierViews();
        refreshPortalSettings();
    }

    private boolean isTranslationRegionIntent(Intent intent) {
        return CoordinateCaptureActivity.REGION_PURPOSE_TRANSLATION.equals(
                intent.getStringExtra(CoordinateCaptureActivity.EXTRA_REGION_PURPOSE));
    }

    private void startTranslationRegionCapture() {
        startTranslationRegionCapture(false);
    }

    private void startQuickTranslationRegionCapture(WidgetLayout.Item item) {
        WidgetLayout.Item profileItem = resolveTranslationProfileItem(item);
        if (profileItem == null) {
            showErrorAction(uiString(R.string.translation_widget_unavailable));
            return;
        }
        translationEditorDraft = profileItem.copy();
        startTranslationRegionCapture(true);
    }

    private void startTranslationRegionCapture(boolean quickEntry) {
        WidgetLayout.Item draft = translationEditorDraft;
        if (draft == null || captureInProgress) return;
        Display targetDisplay = findCaptureDisplay();
        if (targetDisplay == null) {
            showErrorAction(uiString(R.string.error_upper_screen_not_found));
            return;
        }
        translationRegionQuickEntry = quickEntry;
        translationRegionCaptureInProgress = true;
        captureInProgress = true;
        Intent intent = CoordinateCaptureActivity.createIntent(
                this, CoordinateCaptureActivity.MODE_REGION);
        intent.putExtra(CoordinateCaptureActivity.EXTRA_REGION_PURPOSE,
                CoordinateCaptureActivity.REGION_PURPOSE_TRANSLATION);
        intent.putExtra(CoordinateCaptureActivity.EXTRA_REGION_COMMIT_DIRECT, quickEntry);
        intent.putExtra(CoordinateCaptureActivity.EXTRA_LOCK_ASPECT, false);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchDisplayId(targetDisplay.getDisplayId());
        try {
            startActivity(intent, options.toBundle());
        } catch (Throwable error) {
            cancelTranslationRegionCapture();
            showErrorAction(uiString(R.string.error_translation_region_start));
        }
    }

    private void handleTranslationRegionCaptured(Intent intent) {
        WidgetLayout.Item draft = translationEditorDraft;
        if (draft == null) {
            finishTranslationRegionCapture();
            return;
        }
        TranslationConfig config = draft.safeTranslation();
        config.regionLeft = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_LEFT, config.regionLeft);
        config.regionTop = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_TOP, config.regionTop);
        config.regionRight = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_RIGHT, config.regionRight);
        config.regionBottom = intent.getFloatExtra(
                CoordinateCaptureActivity.EXTRA_REGION_BOTTOM, config.regionBottom);
        config.sanitize();
        boolean quickEntry = translationRegionQuickEntry;
        if (quickEntry) {
            WidgetLayout.Item profileItem = resolveTranslationProfileItem(draft);
            if (profileItem == null) {
                translationEditorDraft = null;
                finishTranslationRegionCapture();
                showErrorAction(uiString(R.string.translation_widget_unavailable));
                return;
            }
            TranslationConfig saved = config.copy();
            profileItem.translationConfig = saved.copy();
            mirrorTranslationIntoDraft(profileItem, saved);
            invalidateTranslationRuntime(profileItem);
            ProfileStore.saveProfiles(this, profiles);
            translationEditorDraft = null;
            finishTranslationRegionCapture();
            rebuildContent();
            showAction(uiString(R.string.translation_region_saved));
            return;
        }
        finishTranslationRegionCapture();
        if (translationEditorRefresh != null) {
            translationEditorRefresh.run();
        }
        showAction(uiString(R.string.translation_region_draft_updated));
    }

    private void cancelTranslationRegionCapture() {
        boolean quickEntry = translationRegionQuickEntry;
        finishTranslationRegionCapture();
        if (quickEntry) translationEditorDraft = null;
    }

    private void finishTranslationRegionCapture() {
        translationRegionCaptureInProgress = false;
        captureInProgress = false;
        translationRegionQuickEntry = false;
    }

    private void resumeMagnifierViews() {
        if (!isVisibleRuntimeAllowed()) return;
        for (UpperScreenMagnifierView view : magnifierViews) {
            view.resume();
        }
    }

    private void pauseMagnifierViews() {
        for (UpperScreenMagnifierView view : magnifierViews) {
            view.pause();
        }
    }

    private void releaseMagnifierViews() {
        for (UpperScreenMagnifierView view : magnifierViews) {
            String itemId = view.itemId();
            float aspectRatio = view.renderedContentAspectRatio();
            if (!itemId.isEmpty() && Float.isFinite(aspectRatio) && aspectRatio > 0f) {
                magnifierRenderedAspectRatios.put(itemId, aspectRatio);
            }
            view.release();
        }
        magnifierViews.clear();
    }

    private float magnifierRegionSelectionAspectRatio(WidgetLayout.Item item) {
        Float renderedAspectRatio = item == null || item.itemId == null
                ? null : magnifierRenderedAspectRatios.get(item.itemId);
        return WidgetLayout.magnifierRegionSelectionAspectRatio(item,
                renderedAspectRatio == null ? 0f : renderedAspectRatio);
    }

    private void resumeTranslationViews() {
        if (!isVisibleRuntimeAllowed()) return;
        for (TranslationWidgetView view : translationViews) view.resume();
    }

    private void pauseTranslationViews() {
        for (TranslationWidgetView view : translationViews) view.pause();
    }

    private void releaseTranslationViews() {
        for (TranslationWidgetView view : translationViews) view.release();
        translationViews.clear();
    }

    private void resumeHardwareMonitorViews() {
        if (!activityResumed || !isVisibleRuntimeAllowed()
                || activeScreen != SCREEN_MAIN || hasUnsavedWidgetLayout()) return;
        for (HardwareMonitorWidgetView view : hardwareMonitorViews) view.resume();
    }

    private void pauseHardwareMonitorViews() {
        for (HardwareMonitorWidgetView view : hardwareMonitorViews) view.pause();
    }

    private void releaseHardwareMonitorViews() {
        for (HardwareMonitorWidgetView view : hardwareMonitorViews) view.release();
        hardwareMonitorViews.clear();
    }

    private void releaseCanvasViews() {
        for (CanvasWidgetView view : canvasViews) {
            view.release();
        }
        canvasViews.clear();
    }

    private void pauseCanvasPlayback() {
        for (CanvasWidgetView view : canvasViews) {
            view.setPlaybackAllowed(false);
        }
        if (activeCanvasCompositionEditor != null) {
            activeCanvasCompositionEditor.setPlaybackAllowed(false);
        }
        if (activeCanvasFullscreenViewer != null) {
            activeCanvasFullscreenViewer.setPlaybackAllowed(false);
        }
    }

    private void updateCanvasPlayback() {
        boolean runtimeAllowed = activityResumed && isVisibleRuntimeAllowed() && activeScreen == SCREEN_MAIN
                && !canvasOverlayActive && panelOverlays.isEmpty();
        for (CanvasWidgetView view : canvasViews) {
            view.setPlaybackAllowed(runtimeAllowed);
        }
        if (activeCanvasCompositionEditor != null) {
            activeCanvasCompositionEditor.setPlaybackAllowed(
                    activityResumed && isVisibleRuntimeAllowed() && canvasOverlayActive);
        }
        if (activeCanvasFullscreenViewer != null) {
            activeCanvasFullscreenViewer.setPlaybackAllowed(
                    activityResumed && isVisibleRuntimeAllowed() && canvasOverlayActive);
        }
    }

    private void chooseCanvasImage(WidgetLayout.Item item, int frameWidth, int frameHeight) {
        if (hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.canvas_save_layout_first));
            return;
        }
        WidgetLayout.Item targetItem = resolveCanvasProfileItem(item);
        if (targetItem == null) {
            showErrorAction(uiString(R.string.canvas_unavailable));
            return;
        }
        GameProfile profile = selectedProfile;
        showSettingsDecisionPanel(uiString(R.string.gallery_canvas_source_title),
                uiString(R.string.gallery_canvas_source_message),
                uiString(R.string.gallery_canvas_device_files), () ->
                        openCanvasDevicePicker(profile, targetItem, frameWidth, frameHeight),
                uiString(R.string.gallery_canvas_picker_title), () ->
                        showCanvasGalleryPicker(profile, targetItem,
                                Math.max(1, frameWidth), Math.max(1, frameHeight)));
    }

    private void openCanvasDevicePicker(GameProfile profile, WidgetLayout.Item targetItem,
            int frameWidth, int frameHeight) {
        if (!isCanvasTargetValid(profile, targetItem) || selectedProfile != profile) return;
        cancelPendingCanvasImport();
        pendingCanvasImportProfile = profile;
        pendingCanvasImportItem = targetItem;
        pendingCanvasImportFrameWidth = Math.max(1, frameWidth);
        pendingCanvasImportFrameHeight = Math.max(1, frameHeight);
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"image/jpeg", "image/png", "image/webp", "image/gif",
                        "video/mp4"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_CANVAS_IMAGE);
        } catch (Exception ex) {
            cancelPendingCanvasImport();
            showErrorAction(uiString(R.string.error_open_image_picker));
        }
    }

    private void showCanvasGalleryPicker(GameProfile profile, WidgetLayout.Item targetItem,
            int frameWidth, int frameHeight) {
        if (!isCanvasTargetValid(profile, targetItem) || selectedProfile != profile) return;
        List<GalleryMediaGrid.Item> mapImages = new ArrayList<>();
        int index = 0;
        for (MapEntry map : profile.safeMaps()) {
            if (isImageDocument(map.uri, map.title)) {
                mapImages.add(galleryMapItem(map, index));
            }
            index++;
        }
        List<GalleryMediaGrid.Item> otherImages = new ArrayList<>();
        for (GalleryMediaGrid.Item item : galleryOtherItems(profile)) {
            if (item.uri != null) otherImages.add(item);
        }
        final PanelOverlay[] overlay = new PanelOverlay[1];
        GalleryCanvasPicker picker = new GalleryCanvasPicker(this, profile.safeProfileId(),
                mapImages, otherImages, new GalleryCanvasPicker.Listener() {
                    @Override public void onSelected(GalleryMediaGrid.Item source) {
                        if (overlay[0] != null) {
                            dismissPanelAnimated(overlay[0], () ->
                                    applyGalleryCanvasSource(profile, targetItem, source,
                                            frameWidth, frameHeight));
                        }
                    }
                    @Override public void onClose() {
                        if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
                    }
                });
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        params.setMargins(dp(10), dp(10), dp(10), dp(10));
        overlay[0] = showPanelOverlay(picker, params, picker::release);
    }

    private boolean slideshowTargetValid(CanvasSlideshowEditor editor) {
        return editor != null && editor == activeCanvasSlideshowEditor
                && slideshowProfile == selectedProfile
                && isCanvasTargetValid(slideshowProfile, slideshowItem)
                && !hasUnsavedWidgetLayout();
    }

    private void showCanvasSlideshowEditor(GameProfile profile, WidgetLayout.Item item,
            int frameWidth, int frameHeight) {
        if (!isCanvasTargetValid(profile, item) || selectedProfile != profile
                || hasUnsavedWidgetLayout() || item.canvasConfig == null) return;
        if (item.canvasConfig.animated || item.canvasConfig.video) {
            showErrorAction(uiString(R.string.canvas_slideshow_static_only));
            return;
        }
        final PanelOverlay[] overlay = new PanelOverlay[1];
        final CanvasSlideshowEditor[] holder = new CanvasSlideshowEditor[1];
        CanvasSlideshowEditor editor = new CanvasSlideshowEditor(this, item.canvasConfig,
                frameWidth, frameHeight,
                new CanvasSlideshowEditor.Listener() {
                    @Override public void onAddDevice() {
                        openSlideshowDevicePicker(holder[0]);
                    }
                    @Override public void onAddGallery() {
                        showSlideshowGalleryPicker(holder[0]);
                    }
                    @Override public void onEdit(int index, CanvasConfig config) {
                        showSlideshowCompositionEditor(holder[0], index, config);
                    }
                    @Override public void onSave(CanvasConfig config) {
                        if (!slideshowTargetValid(holder[0]) || overlay[0] == null) return;
                        dismissPanelAnimated(overlay[0], () -> {
                            if (!isCanvasTargetValid(profile, item)
                                    || selectedProfile != profile) return;
                            item.canvasConfig = config.copy();
                            ProfileStore.saveProfiles(AssistantActivity.this, profiles);
                            rebuildContent();
                            showAction(uiString(R.string.canvas_slideshow_saved));
                        });
                    }
                    @Override public void onCancel() {
                        if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
                    }
                });
        holder[0] = editor;
        activeCanvasSlideshowEditor = editor;
        slideshowProfile = profile;
        slideshowItem = item;
        slideshowFrameWidth = Math.max(1, frameWidth);
        slideshowFrameHeight = Math.max(1, frameHeight);
        canvasOverlayActive = true;
        updateCanvasPlayback();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1,
                Gravity.CENTER);
        params.setMargins(dp(8), dp(8), dp(8), dp(8));
        overlay[0] = showPanelOverlay(editor, params, () -> {
            if (activeCanvasSlideshowEditor == editor) {
                cancelPendingSlideshowImport();
                pendingSlideshowDeviceEditor = null;
                activeCanvasSlideshowEditor = null;
                slideshowProfile = null;
                slideshowItem = null;
                canvasOverlayActive = false;
                updateCanvasPlayback();
            }
            editor.release();
        });
    }

    private void openSlideshowDevicePicker(CanvasSlideshowEditor editor) {
        if (!slideshowTargetValid(editor)) return;
        if (editor.isFull()) {
            showErrorAction(uiString(R.string.canvas_slideshow_limit));
            return;
        }
        cancelPendingSlideshowImport();
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"image/jpeg", "image/png", "image/webp"});
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            pendingSlideshowDeviceEditor = editor;
            startActivityForResult(intent, REQUEST_CANVAS_SLIDESHOW_IMAGE);
        } catch (Exception ex) {
            pendingSlideshowDeviceEditor = null;
            showErrorAction(uiString(R.string.error_open_image_picker));
        }
    }

    private void showSlideshowGalleryPicker(CanvasSlideshowEditor editor) {
        if (!slideshowTargetValid(editor)) return;
        if (editor.isFull()) {
            showErrorAction(uiString(R.string.canvas_slideshow_limit));
            return;
        }
        cancelPendingSlideshowImport();
        GameProfile profile = slideshowProfile;
        List<GalleryMediaGrid.Item> maps = new ArrayList<>();
        int index = 0;
        for (MapEntry map : profile.safeMaps()) {
            if (isImageDocument(map.uri, map.title)) {
                maps.add(galleryMapItem(map, index));
            }
            index++;
        }
        List<GalleryMediaGrid.Item> other = new ArrayList<>();
        for (GalleryMediaGrid.Item source : galleryOtherItems(profile)) {
            if (source.uri != null) other.add(source);
        }
        final PanelOverlay[] overlay = new PanelOverlay[1];
        GalleryCanvasPicker picker = new GalleryCanvasPicker(this, profile.safeProfileId(),
                maps, other, new GalleryCanvasPicker.Listener() {
                    @Override public void onSelected(GalleryMediaGrid.Item source) {
                        if (overlay[0] != null) {
                            dismissPanelAnimated(overlay[0], () ->
                                    addSlideshowGallerySource(editor, source));
                        }
                    }
                    @Override public void onClose() {
                        if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
                    }
                });
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1,
                Gravity.CENTER);
        params.setMargins(dp(10), dp(10), dp(10), dp(10));
        overlay[0] = showPanelOverlay(picker, params, picker::release);
    }

    private void addSlideshowGallerySource(CanvasSlideshowEditor editor,
            GalleryMediaGrid.Item source) {
        if (!slideshowTargetValid(editor) || source == null) return;
        if (source.canvas != null) {
            if (source.canvas.animated || source.canvas.video) {
                showErrorAction(uiString(R.string.canvas_slideshow_static_only));
            } else if (CanvasAssetStore.resolve(this, source.canvas.assetId) == null) {
                showErrorAction(uiString(R.string.gallery_image_unavailable));
            } else if (!editor.add(source.canvas.assetId)) {
                showErrorAction(uiString(R.string.canvas_slideshow_limit));
            }
        } else if (source.uri != null) {
            importSlideshowImages(Collections.singletonList(source.uri), 0, editor);
        }
    }

    private void importSlideshowImages(List<Uri> images, int index,
            CanvasSlideshowEditor editor) {
        if (index == 0) cancelPendingSlideshowImport();
        if (!slideshowTargetValid(editor) || images == null || index >= images.size()) return;
        if (editor.isFull()) {
            showErrorAction(uiString(R.string.canvas_slideshow_limit));
            return;
        }
        int generation = slideshowImportGeneration;
        pendingSlideshowImportRequest = CanvasAssetStore.importAsync(this, images.get(index),
                new CanvasAssetStore.ImportCallback() {
                    @Override public void onImported(CanvasAssetStore.ImportedAsset asset) {
                        pendingSlideshowImportRequest = null;
                        if (!slideshowTargetValid(editor)
                                || generation != slideshowImportGeneration) return;
                        if (asset.animated || asset.video) {
                            showErrorAction(uiString(R.string.canvas_slideshow_static_only));
                        } else if (!editor.add(asset.assetId)) {
                            showErrorAction(uiString(R.string.canvas_slideshow_limit));
                        }
                        importSlideshowImages(images, index + 1, editor);
                    }
                    @Override public void onError(CanvasAssetStore.ImportError error) {
                        pendingSlideshowImportRequest = null;
                        if (!slideshowTargetValid(editor)
                                || generation != slideshowImportGeneration) return;
                        showErrorAction(uiString(canvasImportErrorString(error)));
                        importSlideshowImages(images, index + 1, editor);
                    }
                });
    }

    private void cancelPendingSlideshowImport() {
        slideshowImportGeneration++;
        if (pendingSlideshowImportRequest != null) {
            pendingSlideshowImportRequest.cancel();
            pendingSlideshowImportRequest = null;
        }
    }

    private void showSlideshowCompositionEditor(CanvasSlideshowEditor editor, int index,
            CanvasConfig config) {
        if (!slideshowTargetValid(editor)) return;
        final PanelOverlay[] overlay = new PanelOverlay[1];
        CanvasCompositionEditor composition = new CanvasCompositionEditor(this, config,
                false, slideshowFrameWidth, slideshowFrameHeight,
                new CanvasCompositionEditor.Listener() {
                    @Override public void onDone(CanvasConfig result) {
                        if (overlay[0] != null) {
                            dismissPanelAnimated(overlay[0], () -> {
                                if (slideshowTargetValid(editor)) {
                                    editor.updateComposition(index, result);
                                }
                            });
                        }
                    }
                    @Override public void onCancel() {
                        if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
                    }
                });
        activeCanvasCompositionEditor = composition;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1,
                Gravity.CENTER);
        params.setMargins(dp(8), dp(8), dp(8), dp(8));
        overlay[0] = showPanelOverlay(composition, params, () -> {
            if (activeCanvasCompositionEditor == composition) {
                activeCanvasCompositionEditor = null;
            }
            composition.release();
            updateCanvasPlayback();
        });
    }
    private void importCanvasImage(GameProfile profile, WidgetLayout.Item item, Uri uri,
            int frameWidth, int frameHeight) {
        importCanvasImage(profile, item, uri, frameWidth, frameHeight, false);
    }

    private void importCanvasImage(GameProfile profile, WidgetLayout.Item item, Uri uri,
            int frameWidth, int frameHeight, boolean returnHomeAfterSave) {
        if (!isCanvasTargetValid(profile, item) || profile != selectedProfile) {
            return;
        }
        showAction(uiString(R.string.canvas_importing));
        pendingCanvasImportRequest = CanvasAssetStore.importAsync(this, uri,
                new CanvasAssetStore.ImportCallback() {
                    @Override
                    public void onImported(CanvasAssetStore.ImportedAsset importedAsset) {
                        pendingCanvasImportRequest = null;
                        if (!isCanvasTargetValid(profile, item)
                                || selectedProfile != profile || isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (!CanvasAnimationPolicy.canAssign(profile.safeWidgetLayout(), item,
                                importedAsset.animated)) {
                            showErrorAction(uiString(R.string.canvas_animated_profile_limit));
                            return;
                        }
                        CanvasConfig draft = new CanvasConfig();
                        draft.assetId = importedAsset.assetId;
                        draft.animated = importedAsset.animated;
                        draft.video = importedAsset.video;
                        if (item.canvasConfig != null) {
                            draft.shape = item.canvasConfig.shape;
                        }
                        showCanvasCompositionEditor(profile, item, draft, true,
                                frameWidth, frameHeight, returnHomeAfterSave);
                    }

                    @Override
                    public void onError(CanvasAssetStore.ImportError error) {
                        pendingCanvasImportRequest = null;
                        if (selectedProfile == profile && !isFinishing() && !isDestroyed()) {
                            showErrorAction(uiString(canvasImportErrorString(error)));
                        }
                    }
                });
    }

    private int canvasImportErrorString(CanvasAssetStore.ImportError error) {
        if (error == CanvasAssetStore.ImportError.TOO_LARGE) {
            return R.string.canvas_import_too_large;
        }
        if (error == CanvasAssetStore.ImportError.APNG_UNSUPPORTED) {
            return R.string.canvas_apng_unsupported;
        }
        if (error == CanvasAssetStore.ImportError.PLATFORM_UNSUPPORTED) {
            return R.string.canvas_animation_platform_unsupported;
        }
        if (error == CanvasAssetStore.ImportError.UNSUPPORTED) {
            return R.string.canvas_format_unsupported;
        }
        if (error == CanvasAssetStore.ImportError.DECODE) {
            return R.string.canvas_decode_error;
        }
        return R.string.canvas_import_failed;
    }

    private void showCanvasCompositionEditor(GameProfile profile, WidgetLayout.Item item,
            CanvasConfig config, boolean initialFill, int frameWidth, int frameHeight) {
        showCanvasCompositionEditor(profile, item, config, initialFill,
                frameWidth, frameHeight, false);
    }

    private void showCanvasCompositionEditor(GameProfile profile, WidgetLayout.Item item,
            CanvasConfig config, boolean initialFill, int frameWidth, int frameHeight,
            boolean returnHomeAfterSave) {
        if (!isCanvasTargetValid(profile, item) || selectedProfile != profile
                || config == null || !config.hasAsset()) {
            showErrorAction(uiString(R.string.canvas_unavailable));
            return;
        }
        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        final CanvasCompositionEditor[] editorHolder = new CanvasCompositionEditor[1];
        CanvasCompositionEditor editor = new CanvasCompositionEditor(this, config, initialFill,
                frameWidth, frameHeight,
                new CanvasCompositionEditor.Listener() {
                    @Override
                    public void onDone(CanvasConfig result) {
                        if (overlayHolder[0] == null) {
                            return;
                        }
                        dismissPanelAnimated(overlayHolder[0], () -> {
                            if (!isCanvasTargetValid(profile, item)
                                    || selectedProfile != profile) {
                                return;
                            }
                            item.canvasConfig = result.copy();
                            ProfileStore.saveProfiles(AssistantActivity.this, profiles);
                            if (returnHomeAfterSave) {
                                refreshCurrentPlayContent(SCREEN_MAIN);
                            } else {
                                rebuildContent();
                            }
                            showAction(uiString(initialFill
                                    ? R.string.canvas_saved_first_hint
                                    : R.string.canvas_composition_saved));
                        });
                    }

                    @Override
                    public void onCancel() {
                        if (overlayHolder[0] != null) {
                            dismissPanelAnimated(overlayHolder[0]);
                        }
                    }
                });
        editorHolder[0] = editor;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        params.setMargins(dp(8), dp(8), dp(8), dp(8));
        canvasOverlayActive = true;
        activeCanvasCompositionEditor = editor;
        updateCanvasPlayback();
        overlayHolder[0] = showPanelOverlay(editor, params, () -> {
            canvasOverlayActive = false;
            if (activeCanvasCompositionEditor == editorHolder[0]) {
                activeCanvasCompositionEditor = null;
            }
            if (editorHolder[0] != null) {
                editorHolder[0].release();
            }
            updateCanvasPlayback();
        });
        if (overlayHolder[0] == null) {
            canvasOverlayActive = false;
            activeCanvasCompositionEditor = null;
            editor.release();
            updateCanvasPlayback();
        }
    }

    private void showCanvasFullscreen(WidgetLayout.Item item, int frameWidth, int frameHeight) {
        int slideIndex = 0;
        for (CanvasWidgetView view : canvasViews) {
            if (item != null && item.itemId != null
                    && item.itemId.equals(view.itemId())) {
                slideIndex = view.currentSlideIndex();
                break;
            }
        }
        showCanvasFullscreen(item, slideIndex, frameWidth, frameHeight);
    }

    private void showCanvasFullscreen(WidgetLayout.Item item, int slideIndex,
            int frameWidth, int frameHeight) {
        if (hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.canvas_save_layout_first));
            return;
        }
        WidgetLayout.Item targetItem = resolveCanvasProfileItem(item);
        if (targetItem == null || targetItem.canvasConfig == null
                || !targetItem.canvasConfig.hasAsset()) {
            showErrorAction(uiString(R.string.canvas_unavailable));
            return;
        }
        GameProfile profile = selectedProfile;
        CanvasConfig config = targetItem.canvasConfig.copy();
        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        final FullscreenImageViewer[] viewerHolder = new FullscreenImageViewer[1];
        FullscreenImageViewer viewer = new FullscreenImageViewer(this, config, slideIndex,
                new FullscreenImageViewer.Listener() {
                    @Override
                    public void onClose() {
                        if (overlayHolder[0] != null) {
                            dismissPanelAnimated(overlayHolder[0]);
                        }
                    }

                    @Override
                    public void onEditComposition() {
                        if (overlayHolder[0] != null) {
                            dismissPanelAnimated(overlayHolder[0], () -> {
                                if (config.isSlideshow()) {
                                    showCanvasSlideshowEditor(profile, targetItem,
                                            frameWidth, frameHeight);
                                } else {
                                    showCanvasCompositionEditor(profile, targetItem,
                                            targetItem.canvasConfig, false,
                                            frameWidth, frameHeight);
                                }
                            });
                        }
                    }
                });
        viewerHolder[0] = viewer;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        canvasOverlayActive = true;
        activeCanvasFullscreenViewer = viewer;
        updateCanvasPlayback();
        overlayHolder[0] = showPanelOverlay(viewer, params, () -> {
            canvasOverlayActive = false;
            if (activeCanvasFullscreenViewer == viewerHolder[0]) {
                activeCanvasFullscreenViewer = null;
            }
            if (viewerHolder[0] != null) {
                viewerHolder[0].release();
            }
            updateCanvasPlayback();
        });
        if (overlayHolder[0] == null) {
            canvasOverlayActive = false;
            activeCanvasFullscreenViewer = null;
            viewer.release();
            updateCanvasPlayback();
        }
    }

    private void showCanvasOptions(WidgetLayout.Item item, int frameWidth, int frameHeight) {
        if (hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.canvas_save_layout_first));
            return;
        }
        WidgetLayout.Item targetItem = resolveCanvasProfileItem(item);
        if (targetItem == null || targetItem.canvasConfig == null) {
            return;
        }
        GameProfile profile = selectedProfile;
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(12), dp(14), dp(12));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY,
                        HeimdallUi.RADIUS_PANEL, 2));
        TextView title = text(uiString(R.string.canvas_options),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(38)));

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        boolean hasAsset = targetItem.canvasConfig.hasAsset();
        boolean circular = targetItem.canvasConfig.isCircular();
        boolean slideshow = targetItem.canvasConfig.isSlideshow();
        shell.addView(canvasOptionButton(R.string.canvas_slideshow_manage, () ->
                dismissCanvasOptionThen(overlayHolder[0], () ->
                        showCanvasSlideshowEditor(profile, targetItem,
                                frameWidth, frameHeight))));
        if (slideshow) {
            shell.addView(canvasOptionButton(targetItem.canvasConfig.autoRotate
                    ? R.string.canvas_slideshow_pause : R.string.canvas_slideshow_start,
                    () -> dismissCanvasOptionThen(overlayHolder[0], () ->
                            setCanvasSlideshowPlaying(profile, targetItem,
                                    !targetItem.canvasConfig.autoRotate))));
        }
        if (hasAsset) shell.addView(canvasOptionButton(circular
                ? R.string.canvas_use_rectangle
                : R.string.canvas_use_circle, () ->
                dismissCanvasOptionThen(overlayHolder[0], () ->
                        setCanvasShape(profile, targetItem, !circular))));
        if (hasAsset && !slideshow) {
            shell.addView(canvasOptionButton(R.string.canvas_edit_composition, () ->
                    dismissCanvasOptionThen(overlayHolder[0], () ->
                            showCanvasCompositionEditor(profile, targetItem,
                                    targetItem.canvasConfig, false,
                                    frameWidth, frameHeight))));
        }
        if (hasAsset) shell.addView(canvasOptionButton(slideshow
                ? R.string.canvas_slideshow_replace_with_one
                : R.string.canvas_replace_image, () ->
                dismissCanvasOptionThen(overlayHolder[0], () -> chooseCanvasImage(targetItem,
                        frameWidth, frameHeight))));
        if (hasAsset) shell.addView(canvasOptionButton(R.string.canvas_view_fullscreen, () ->
                dismissCanvasOptionThen(overlayHolder[0], () -> showCanvasFullscreen(targetItem,
                        frameWidth, frameHeight))));
        if (hasAsset) shell.addView(canvasOptionButton(R.string.canvas_remove_image, () ->
                dismissCanvasOptionThen(overlayHolder[0], () -> confirmRemoveCanvasImage(
                        profile, targetItem))));
        shell.addView(canvasOptionButton(R.string.common_close, () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(520), -2, Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        canvasOverlayActive = true;
        updateCanvasPlayback();
        overlayHolder[0] = showPanelOverlay(shell, params,
                () -> {
                    canvasOverlayActive = false;
                    updateCanvasPlayback();
                });
        if (overlayHolder[0] == null) {
            canvasOverlayActive = false;
            updateCanvasPlayback();
        }
    }

    private Button canvasOptionButton(int labelRes, Runnable action) {
        return canvasOptionButton(uiString(labelRes), action);
    }

    private Button canvasOptionButton(String label, Runnable action) {
        Button button = editorButton(label, action);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(46));
        params.setMargins(0, dp(3), 0, dp(3));
        button.setLayoutParams(params);
        return button;
    }

    private void dismissCanvasOptionThen(PanelOverlay overlay, Runnable action) {
        if (overlay != null) {
            dismissPanelAnimated(overlay, action);
        } else {
            action.run();
        }
    }

    private void setCanvasShape(GameProfile profile, WidgetLayout.Item item, boolean circular) {
        if (!isCanvasTargetValid(profile, item) || selectedProfile != profile
                || item.canvasConfig == null) {
            return;
        }
        item.canvasConfig.shape = circular
                ? CanvasConfig.SHAPE_CIRCLE : CanvasConfig.SHAPE_RECTANGLE;
        item.canvasConfig.normalize();
        ProfileStore.saveProfiles(this, profiles);
        rebuildContent();
        showAction(uiString(circular
                ? R.string.canvas_circle_enabled : R.string.canvas_rectangle_enabled));
    }

    private void setCanvasSlideshowPlaying(GameProfile profile, WidgetLayout.Item item,
            boolean playing) {
        if (!isCanvasTargetValid(profile, item) || selectedProfile != profile
                || item.canvasConfig == null || !item.canvasConfig.isSlideshow()) return;
        item.canvasConfig.autoRotate = playing;
        ProfileStore.saveProfiles(this, profiles);
        rebuildContent();
        showAction(uiString(playing ? R.string.canvas_slideshow_started
                : R.string.canvas_slideshow_paused));
    }

    private void confirmRemoveCanvasImage(GameProfile profile, WidgetLayout.Item item) {
        canvasOverlayActive = true;
        updateCanvasPlayback();
        PanelOverlay overlay = showSettingsDecisionPanel(uiString(R.string.canvas_remove_image),
                uiString(R.string.canvas_remove_confirm), null, null,
                uiString(R.string.canvas_remove_image), () -> {
                    if (!isCanvasTargetValid(profile, item) || selectedProfile != profile) {
                        return;
                    }
                    CanvasConfig cleared = new CanvasConfig();
                    if (item.canvasConfig != null) {
                        cleared.shape = item.canvasConfig.shape;
                    }
                    item.canvasConfig = cleared;
                    ProfileStore.saveProfiles(this, profiles);
                    rebuildContent();
                    showAction(uiString(R.string.canvas_image_removed));
                }, () -> {
                    canvasOverlayActive = false;
                    updateCanvasPlayback();
                });
        if (overlay == null) {
            canvasOverlayActive = false;
            updateCanvasPlayback();
        }
    }

    private boolean isCanvasTargetValid(GameProfile profile, WidgetLayout.Item item) {
        return profile != null && item != null
                && WidgetLayout.TYPE_CANVAS.equals(item.type)
                && profiles != null && profiles.contains(profile)
                && profile.safeWidgetLayout().items.contains(item);
    }

    private WidgetLayout.Item resolveCanvasProfileItem(WidgetLayout.Item requestedItem) {
        if (selectedProfile == null || requestedItem == null || hasUnsavedWidgetLayout()) {
            return null;
        }
        WidgetLayout profileLayout = selectedProfile.safeWidgetLayout();
        WidgetLayout.Item profileItem = profileLayout.items.contains(requestedItem)
                ? requestedItem : null;
        boolean requestedFromEquivalentDraft = draftWidgetLayout != null
                && draftWidgetLayout.items.contains(requestedItem);
        if (profileItem == null && requestedFromEquivalentDraft) {
            WidgetLayout.Item candidate = profileLayout.findItemById(requestedItem.itemId);
            if (candidate != null && WidgetLayout.TYPE_CANVAS.equals(candidate.type)) {
                profileItem = candidate;
            }
        }
        if (profileItem == null || !WidgetLayout.TYPE_CANVAS.equals(profileItem.type)) {
            return null;
        }
        if (requestedFromEquivalentDraft) {
            draftWidgetLayout = null;
        }
        return profileItem;
    }

    /**
     * Resolves an Item rendered from an equivalent Grid draft back to the saved Profile Item.
     * Component editors may persist their own nested data, but never commit draft Grid geometry.
     */
    private WidgetLayout.Item resolveProfileWidgetItem(
            WidgetLayout.Item requestedItem, String expectedType) {
        if (selectedProfile == null || requestedItem == null
                || !expectedType.equals(requestedItem.type)
                || hasUnsavedWidgetLayout()) {
            return null;
        }
        WidgetLayout profileLayout = selectedProfile.safeWidgetLayout();
        if (profileLayout.items.contains(requestedItem)) {
            return requestedItem;
        }
        if (draftWidgetLayout == null || !draftWidgetLayout.items.contains(requestedItem)) {
            return null;
        }
        WidgetLayout.Item candidate = profileLayout.findItemById(requestedItem.itemId);
        return candidate != null && expectedType.equals(candidate.type) ? candidate : null;
    }

    private WidgetLayout.Item equivalentDraftWidgetItem(
            WidgetLayout.Item profileItem, String expectedType) {
        if (selectedProfile == null || profileItem == null || draftWidgetLayout == null) {
            return null;
        }
        WidgetLayout.Item candidate = draftWidgetLayout.findItemById(profileItem.itemId);
        return candidate != null && expectedType.equals(candidate.type) ? candidate : null;
    }

    private void mirrorQuickActionsIntoEquivalentDraft(
            WidgetLayout.Item profileItem, QuickActionsConfig saved) {
        WidgetLayout.Item draftItem = equivalentDraftWidgetItem(
                profileItem, WidgetLayout.TYPE_QUICK_ACTIONS);
        if (draftItem != null) {
            draftItem.quickActions = saved.copy();
        }
    }

    private void mirrorKeyboardPadIntoEquivalentDraft(
            WidgetLayout.Item profileItem, KeyboardPad saved) {
        WidgetLayout.Item draftItem = equivalentDraftWidgetItem(
                profileItem, WidgetLayout.TYPE_KEYBOARD_PAD);
        if (draftItem != null) {
            draftItem.keyboardPad = saved.copy();
        }
    }

    private WidgetLayout.Item resolveTranslationProfileItem(
            WidgetLayout.Item requestedItem) {
        if (selectedProfile == null || requestedItem == null
                || !WidgetLayout.TYPE_TRANSLATION.equals(requestedItem.type)) {
            return null;
        }
        WidgetLayout profileLayout = selectedProfile.safeWidgetLayout();
        if (profileLayout.items.contains(requestedItem)) {
            return requestedItem;
        }
        WidgetLayout.Item candidate = profileLayout.findItemById(requestedItem.itemId);
        return candidate != null && WidgetLayout.TYPE_TRANSLATION.equals(candidate.type)
                ? candidate : null;
    }

    private void mirrorTranslationIntoDraft(
            WidgetLayout.Item profileItem, TranslationConfig saved) {
        WidgetLayout.Item draftItem = equivalentDraftWidgetItem(
                profileItem, WidgetLayout.TYPE_TRANSLATION);
        if (draftItem != null) {
            draftItem.translationConfig = saved.copy();
        }
    }

    private void invalidateTranslationRuntime(WidgetLayout.Item profileItem) {
        String runtimeKey = translationSessionKey(selectedProfile, profileItem);
        translationRuntimeStates.remove(runtimeKey);
        translationRuntimeResetSessions.add(runtimeKey);
    }

    private void cancelPendingCanvasImport() {
        if (pendingCanvasImportRequest != null) {
            pendingCanvasImportRequest.cancel();
            pendingCanvasImportRequest = null;
        }
        pendingCanvasImportProfile = null;
        pendingCanvasImportItem = null;
        pendingCanvasImportFrameWidth = 1;
        pendingCanvasImportFrameHeight = 1;
    }

    private QuickActionButtonView addQuickActionButton(ViewGroup row, int icon,
                                                       String description, int visualState,
                                                       Runnable action) {
        QuickActionButtonView button = new QuickActionButtonView(this);
        button.setActionIcon(icon);
        button.setContentDescription(description);
        button.setVisualState(visualState);
        button.setOnClickListener(v -> action.run());
        if (row instanceof LinearLayout) {
            row.addView(button, new LinearLayout.LayoutParams(0, -1, 1));
        } else {
            row.addView(button, new ViewGroup.LayoutParams(-1, -1));
        }
        return button;
    }

    private void applySystemGestureExclusion(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return;
        }
        view.post(() -> {
            int width = view.getWidth();
            int height = view.getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            view.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, width, height)));
        });
        view.addOnLayoutChangeListener((changedView, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;
            if (width > 0 && height > 0) {
                changedView.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, width, height)));
            }
        });
    }

    private void renderProfiles() {
        if (profileList == null) {
            return;
        }
        profileList.removeAllViews();
        for (GameProfile profile : profiles) {
            int index = profiles.indexOf(profile);
            Button button = new Button(this);
            button.setText(profile.name);
            button.setTextColor(HeimdallUi.textColor(this));
            button.setTextSize(12);
            button.setAllCaps(false);
            if (profile == selectedProfile) {
                HeimdallUi.applySelectedButton(this, button);
            } else {
                HeimdallUi.applySecondaryButton(this, button);
            }
            button.setOnClickListener(v -> {
                selectProfile(index);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(142), dp(46));
            params.setMargins(0, dp(4), dp(6), dp(4));
            profileList.addView(button, params);
        }
    }

    private void selectProfile(int index) {
        selectProfile(index, true);
    }

    private void selectProfile(int index, boolean userInitiated) {
        if (index < 0 || index >= profiles.size()) {
            return;
        }
        InputBridge.stopActiveMacroLoop();
        InputBridge.cancelPortalTouch(this);
        if (userInitiated) {
            manualProfileSelectionGuard.record(
                    ForegroundAppTracker.latest(), GameContextTracker.latest());
            desktopProfilePolicy.recordManualSelection(ForegroundAppTracker.latest(),
                    GameContextTracker.latest(),
                    ForegroundAppTracker.isUpperLauncherVisible());
        }
        flushGuideReadingPosition();
        invalidateGuideTextCache();
        draftWidgetLayout = null;
        settingsTouchpadDraft = null;
        clearPortalSettings();
        translationEditorDraft = null;
        settingsTranslationProviderDraft = null;
        settingsGuideAiDraft = null;
        settingsProfileView = PROFILE_OVERVIEW;
        settingsGameContextBindingDraft = null;
        settingsProfilePackageDraft = null;
        clearAppearanceDrafts();
        settingsMacroDraft = null;
        macroSettingsView = null;
        guideAskSession = new GuideAskSession();
        guideLibraryVisible = false;
        lastGuideRead = null;
        guideArchiveTabVisible = false;
        pendingGuideAskSource = null;
        viewingGuideInline = null;
        editingGuideInline = null;
        editingGuideTypeInline = null;
        editingInteractiveMapInline = false;
        editingMapMarkerInline = null;
        creatingMapMarkerInline = false;
        parkKeyboardInputSession();
        mapViewerFullscreen = false;
        guideReaderFullscreen = false;
        mapWebCurrentUrl = null;
        activeLocalMapIndex = 0;
        selectedProfileIndex = index;
        selectedProfile = profiles.get(index);
        applySelectedProfileTheme();
        touchpadSettings = selectedProfile.safeTouchpadSettings();
        closeVirtualMouseDispatcherIfUnused();
        ProfileStore.saveSelectedIndex(this, selectedProfileIndex);
        rebuildContent();
    }

    private void applySelectedProfileTheme() {
        if (selectedProfile == null) {
            HeimdallUi.clearActiveProfileTheme();
            ThemeJoystickLighting.syncIfEnabled(this);
            return;
        }
        HeimdallUi.setActiveProfileTheme(selectedProfile.normalizedThemeId());
        ThemeJoystickLighting.syncIfEnabled(this);
    }

    private void maybeAutoSwitchProfile(ForegroundAppTracker.Snapshot snapshot) {
        String blocker = profileAutoSwitchBlocker(snapshot);
        if (blocker.length() > 0) {
            recordProfileAutoSwitchDiagnostic("blocked reason=" + blocker
                    + " foreground=" + (snapshot == null ? "" : snapshot.packageName)
                    + " display=" + (snapshot == null ? Display.INVALID_DISPLAY
                            : snapshot.displayId));
            return;
        }
        GameContextSnapshot gameContext = GameContextTracker.latest();
        if (manualProfileSelectionGuard.shouldSuppress(snapshot, gameContext)) {
            recordProfileAutoSwitchDiagnostic("suppressed reason=manual-selection"
                    + " foreground=" + snapshot.packageName
                    + " contextState=" + gameContext.state
                    + " contextKind=" + gameContext.kind);
            return;
        }
        int desktopIndex = DesktopProfilePolicy.findDesktopIndex(profiles,
                ProfileStore.loadDesktopProfileId(this));
        if (desktopIndex >= 0 && desktopProfilePolicy.suppressesAutomaticSwitch(
                snapshot, gameContext, ForegroundAppTracker.isUpperLauncherVisible())) {
            recordProfileAutoSwitchDiagnostic("suppressed reason=manual-desktop-selection");
            return;
        }
        int match = ProfileAutoSwitchResolver.resolve(profiles, selectedProfileIndex,
                snapshot, gameContext);
        boolean confirmedUnbound = DesktopProfilePolicy.isConfirmedUnbound(
                profiles, snapshot, gameContext,
                ForegroundAppTracker.isUpperLauncherVisible());
        if (desktopIndex >= 0 && confirmedUnbound) {
            match = desktopIndex;
        }
        String foregroundName = snapshot == null ? "launcher" : snapshot.packageName;
        recordProfileAutoSwitchDiagnostic("decision current=" + selectedProfileIndex
                + " match=" + match
                + " foreground=" + foregroundName
                + " contextState=" + gameContext.state
                + " contextKind=" + gameContext.kind
                + " desktopFallback=" + confirmedUnbound
                + " platform=" + gameContext.hasPlatformIdentity()
                + " " + ProfileAutoSwitchResolver.diagnosticSummary(
                        profiles, selectedProfileIndex, snapshot, gameContext));
        if (match != ProfileAutoSwitchResolver.NO_MATCH && match != selectedProfileIndex) {
            int previous = selectedProfileIndex;
            selectProfile(match, false);
            recordProfileAutoSwitchDiagnostic("applied from=" + previous + " to=" + match
                    + " foreground=" + foregroundName
                    + " contextKind=" + gameContext.kind);
        }
    }

    private String profileAutoSwitchBlocker(ForegroundAppTracker.Snapshot snapshot) {
        if (!ForegroundAppTracker.isEnabled(this)) return "disabled";
        if (snapshot == null && !ForegroundAppTracker.isUpperLauncherVisible()) {
            return "missing-foreground";
        }
        if (snapshot != null && !snapshot.isUpperOrUnknownDisplay()) {
            return "non-upper-foreground";
        }
        if (activeScreen == SCREEN_SETTINGS) return "settings";
        if (hasUnsavedWidgetLayout()) return "unsaved-layout";
        if (activeDraftSteps != null) return "macro-editor";
        if (captureInProgress) return "capture";
        if (magnifierRegionCaptureInProgress) return "magnifier-capture";
        if (canvasOverlayActive) return "canvas-overlay";
        if (keyboardPadEditorActive) return "keypad-editor";
        if (fullVirtualKeyboardView != null) return "full-keyboard";
        if (pendingCanvasImportProfile != null || pendingCanvasImportRequest != null) {
            return "canvas-import";
        }
        if (widgetGridDialog != null && widgetGridDialog.isShowing()) return "grid-editor";
        return "";
    }

    private void recordProfileAutoSwitchDiagnostic(String message) {
        if (message == null || message.equals(lastProfileAutoSwitchDiagnostic)) {
            return;
        }
        lastProfileAutoSwitchDiagnostic = message;
        HeimdallStabilityDiagnostics.recordGameContextDiagnostic(
                this, "auto-switch " + message);
    }

    private boolean hasUnsavedWidgetLayout() {
        if (draftWidgetLayout == null || selectedProfile == null) {
            return false;
        }
        WidgetLayout savedLayout = selectedProfile.safeWidgetLayout();
        if (draftWidgetLayout.adoptItemIdsFromEquivalent(savedLayout)) {
            return false;
        }
        return true;
    }

    private WidgetLayout widgetLayoutDraftForInstanceState() {
        if (draftWidgetLayout == null || selectedProfile == null) {
            return draftWidgetLayout;
        }
        return draftWidgetLayout.hasSameContent(selectedProfile.safeWidgetLayout())
                ? null : draftWidgetLayout;
    }

    private void renderSelectedProfile() {
        if (profileTitle != null) {
        setTextIfChanged(profileTitle,
                uiString(R.string.profile_title_dropdown, selectedProfile.name));
        }
        if (profileIconView != null) {
            profileIconView.setProfile(selectedProfile);
        }
        updateBridgeStatus();
        if (macroGrids.isEmpty()) {
            return;
        }
        for (MacroGridBinding binding : macroGrids) {
            binding.grid.removeAllViews();
        }

        selectedProfile.setMacroCount(selectedProfile.macroCount);
        selectedProfile.normalizeLayout();
        boolean preview = hasUnsavedWidgetLayout();
        for (MacroGridBinding binding : macroGrids) {
            renderMacroBinding(binding, preview);
        }
    }

    private void renderMacroBinding(MacroGridBinding binding, boolean preview) {
        WidgetLayout.Item item = binding.item;
        if (!preview) ensureMacroCapacity(item.macroStart + item.macroCount);
        int total = preview ? item.macroCount
                : Math.max(1, Math.min(item.macroCount, selectedProfile.macros.size() - item.macroStart));
        int columns = Math.min(item.macroColumns, Math.max(1, total));
        int rowsNeeded = (int) Math.ceil(total / (float) columns);
        int rows = item.macroRows <= 0 ? rowsNeeded : Math.max(rowsNeeded, item.macroRows);
        for (int row = 0; row < rows; row++) {
                LinearLayout rowLine = new LinearLayout(this);
                rowLine.setOrientation(LinearLayout.HORIZONTAL);
            binding.grid.addView(rowLine, new LinearLayout.LayoutParams(-1, 0, 1));
            populateMacroRow(rowLine, item, row, rows, columns, total);
        }
    }

    private void populateMacroRow(LinearLayout line, WidgetLayout.Item item, int row, int rows, int columns, int total) {
        for (int col = 0; col < columns; col++) {
            int macroIndex = macroIndexForCell(item, row, col, rows, columns);
            if (macroIndex >= 0 && macroIndex < total) {
                addMacroButtonToLine(line, item.macroStart + macroIndex,
                        item.macroIconOnly);
            } else {
                line.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1));
            }
        }
    }

    int macroIndexForCell(WidgetLayout.Item item, int row, int col, int rows, int columns) {
        if (item.macroRightHandPriority) {
            return (columns - 1 - col) * rows + row;
        }
        return row * columns + col;
    }

    private void addMacroButtonToLine(LinearLayout line, int macroIndex, boolean iconOnly) {
        Macro macro = macroIndex < selectedProfile.macros.size() ? selectedProfile.macros.get(macroIndex)
                : new Macro("Macro " + (macroIndex + 1), ProfileStore.steps("wait:80ms"));
        Button button = macroButton(macro, macroIndex, iconOnly);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(5), dp(5), dp(5), dp(5));
        line.addView(button, params);
    }

    private void ensureMacroCapacity(int count) {
        int before = selectedProfile.macroCount;
        int required = Math.max(count, requiredMacroCountFromWidgets());
        selectedProfile.setMacroCount(required);
        if (selectedProfile.macroCount != before && draftWidgetLayout == null) {
            ProfileStore.saveProfiles(this, profiles);
        }
    }

    private int requiredMacroCountFromWidgets() {
        int required = 1;
        WidgetLayout layout = currentWidgetLayout();
        for (WidgetLayout.Item item : layout.items) {
            if (WidgetLayout.TYPE_MACRO_GROUP.equals(item.type)) {
                required = Math.max(required, item.macroStart + item.macroCount);
            }
        }
        return required;
    }

    private Button macroButton(Macro macro, int index, boolean iconOnly) {
        MacroButtonView button = new MacroButtonView(this);
        button.setMacroLabel(macro.label);
        button.setMacroLoopRunning(InputBridge.isMacroLoopRunning(macro));
        button.setMacroLabelVisible(!iconOnly);
        button.setText("");
        button.setAllCaps(false);
        int macroPriority = macroPriorityFor(macro, index);
        MacroIconRepository.MacroIconOption icon = MacroIconRepository.resolve(this, macro);
        styleMacroButton(button, macroPriority, false, index, icon);
        button.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                styleMacroButton(button, macroPriority, false, index, icon));
        button.setOnClickListener(v -> {
            button.cancelPendingMacroLongPress();
            runMacro(macro, button);
        });
        button.setMacroLongPressAction(() -> showMacroEditor(macro));
        return button;
    }

    private void styleMacroButton(Button button, int priority, boolean focused, int index,
                                  MacroIconRepository.MacroIconOption icon) {
        HeimdallUi.applyMacroButton(this, button, priority, focused, index);
        ThemeComponentColors colors = HeimdallUi.componentColors(this);
        int color = focused ? colors.macroIconFocused
                : (priority == HeimdallUi.MACRO_UTILITY
                        ? colors.macroIconUtility : colors.macroIconDefault);
        installMacroIcon(button, icon, color, priority);
    }

    private void installMacroIcon(Button button, MacroIconRepository.MacroIconOption icon, int color, int priority) {
        int height = button.getHeight();
        int width = button.getWidth();
        float ratio = priority == HeimdallUi.MACRO_UTILITY
                ? HeimdallUi.MACRO_ICON_SHARE_UTILITY
                : HeimdallUi.MACRO_ICON_SHARE_STANDARD;
        int baseSize = height > 0 && width > 0
                ? Math.max(dp(HeimdallUi.MACRO_ICON_MIN),
                        Math.min(dp(HeimdallUi.MACRO_ICON_MAX),
                                Math.round(Math.min(width, height) * ratio)))
                : dp(HeimdallUi.MACRO_ICON_MIN);
        int size = Math.round(baseSize * HeimdallUi.MACRO_ICON_SIZE_SCALE);
        if (button instanceof MacroButtonView) {
            ((MacroButtonView) button).setMacroIcon(icon, color, size);
            return;
        }
        setTopIcon(button, icon, color, size, dp(5));
    }

    private int macroPriorityFor(Macro macro, int index) {
        String role = macro == null ? Macro.ROLE_SECONDARY : macro.normalizedRole();
        if (Macro.ROLE_PRIMARY.equals(role)) {
            return HeimdallUi.MACRO_PRIMARY;
        }
        if (Macro.ROLE_UTILITY.equals(role)) {
            return HeimdallUi.MACRO_UTILITY;
        }
        return HeimdallUi.MACRO_SECONDARY;
    }

    private void runMacro(Macro macro, MacroButtonView button) {
        InputBridge.Callback callback = new InputBridge.Callback() {
            @Override public void onStatus(String message) {
                inputStatusCallback.onStatus(message);
            }
            @Override public void onError(String message) {
                inputStatusCallback.onError(message);
            }
            @Override public void onMacroFinished(boolean cancelled) {
                runOnUiThread(() -> button.setMacroLoopRunning(false));
            }
        };
        InputBridge.MacroDispatchResult result = InputBridge.dispatch(
                this, macro, isEnhancedTouchModeActive(),
                shouldProtectThorMappingFromControllerMacros(), callback);
        if (result == InputBridge.MacroDispatchResult.STARTED && macro.isLoopEnabled()) {
            button.setMacroLoopRunning(true);
        }
        int statusRes;
        switch (result) {
            case STARTED:
                statusRes = R.string.status_macro_running;
                break;
            case CANCEL_REQUESTED:
                statusRes = R.string.status_macro_cancel_requested;
                break;
            case CANCEL_PENDING:
                statusRes = R.string.status_macro_cancel_pending;
                break;
            case IGNORED_REPEAT:
                statusRes = R.string.status_macro_repeat_ignored;
                break;
            case BUSY:
                statusRes = R.string.status_macro_busy;
                break;
            default:
                return;
        }
        if (statusText != null) {
            statusText.setText(uiString(statusRes, macro.label));
        }
    }

    private boolean isEnhancedTouchModeActive() {
        return selectedProfile != null
                && selectedProfile.touchpadSettings != null
                && TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(
                        selectedProfile.touchpadSettings.mode);
    }

    private boolean shouldProtectThorMappingFromControllerMacros() {
        return isEnhancedTouchModeActive()
                && selectedProfile.protectThorMappingDuringEnhancedTouch;
    }

    private void updateBridgeStatus() {
        if (statusText == null || selectedProfile == null) {
            return;
        }
        setTextIfChanged(statusText, uiString(R.string.main_status_summary,
                InputBridge.isReady(this) ? uiString(R.string.common_ready)
                        : uiString(R.string.input_not_enabled),
                displayGameName(), selectedProfile.mapMarkers.size(),
                selectedProfile.guides.size()));
    }

    private String displayGameName() {
        String value = selectedProfile == null || selectedProfile.name == null ? "" : selectedProfile.name.trim();
        return value.length() == 0 ? uiString(R.string.common_unnamed_profile) : value;
    }

    private void showMacroPicker() {
        showMacroPicker(null, true);
    }

    private void showMacroPicker(WidgetLayout.Item group, boolean allMacros) {
        selectedProfile.setMacroCount(selectedProfile.macroCount);
        int count = Math.min(selectedProfile.macroCount, selectedProfile.macros.size());
        int first = group == null || allMacros ? 0 : Math.min(count, group.macroStart);
        int end = group == null || allMacros ? count : Math.min(count, first + group.macroCount);
        GameProfile pickerProfile = selectedProfile;
        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(6), dp(16), dp(4));
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(66)));

        TextView title = text(uiString(R.string.macro_picker_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(-1, dp(30)));
        TextView subtitle = text(uiString(R.string.macro_picker_subtitle,
                        nonEmpty(selectedProfile.name,
                                uiString(R.string.common_profile_fallback)),
                        uiQuantity(R.plurals.macro_count,
                                end - first, end - first)),
                11, MUTED, false);
        header.addView(subtitle, new LinearLayout.LayoutParams(-1, dp(22)));

        if (group != null) {
            LinearLayout filters = settingsActionRow(shell);
            addMacroPickerFilter(filters, R.string.macro_settings_picker_module, !allMacros, () ->
                    dismissPanelAnimated(overlayHolder[0], () -> {
                        if (isShowingMacroSettings(pickerProfile)) showMacroPicker(group, false);
                    }));
            addMacroPickerFilter(filters, R.string.macro_settings_picker_all, allMacros, () ->
                    dismissPanelAnimated(overlayHolder[0], () -> {
                        if (isShowingMacroSettings(pickerProfile)) showMacroPicker(group, true);
                    }));
        }

        View headerDivider = new View(this);
        headerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(headerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setScrollbarFadingEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(8), dp(12), dp(8));
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));


        for (int rowStart = first; rowStart < end; rowStart += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            list.addView(row, new LinearLayout.LayoutParams(-1, dp(74)));
            for (int column = 0; column < 2; column++) {
                int index = rowStart + column;
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(0, dp(66), 1);
                cardParams.setMargins(column == 0 ? 0 : dp(4), dp(4),
                        column == 0 ? dp(4) : 0, dp(4));
                if (index >= end) {
                    row.addView(new View(this), cardParams);
                    continue;
                }
                Macro macro = selectedProfile.macros.get(index);
                View card = macroEditorPickerCard(macro, index, () -> {
                    Runnable openEditor = () -> showMacroEditor(macro);
                    if (overlayHolder[0] != null) {
                        dismissPanelAnimated(overlayHolder[0], openEditor);
                    } else {
                        openEditor.run();
                    }
                }, () -> {
                    Runnable openClonePicker = () -> showMacroCloneTargetPicker(macro, index);
                    if (overlayHolder[0] != null) {
                        dismissPanelAnimated(overlayHolder[0], openClonePicker);
                    } else {
                        openClonePicker.run();
                    }
                });
                row.addView(card, cardParams);
            }
        }

        if (first == end) {
            TextView empty = text(uiString(R.string.macro_picker_empty),
                    13, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            list.addView(empty, new LinearLayout.LayoutParams(-1, dp(72)));
        }

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(dp(12), dp(4), dp(12), dp(4));
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));
        actions.addView(editorButton(uiString(R.string.common_close), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(760), settingsOverlayHeight(760), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlayHolder[0] = showPanelOverlay(shell, params, null);
    }

    private View macroEditorPickerCard(Macro macro, int index,
            Runnable editAction, Runnable cloneAction) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(8), dp(5), dp(10), dp(5));
        card.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_CARD, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.CONTROL,
                        HeimdallUi.RADIUS_CARD, 1));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(view -> editAction.run());

        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setPadding(dp(7), dp(7), dp(7), dp(7));
        updateMacroIconPreview(icon, macro, macro.iconKey);
        card.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams labelsParams = new LinearLayout.LayoutParams(0, -1, 1);
        labelsParams.setMargins(dp(7), 0, dp(6), 0);
        card.addView(labels, labelsParams);

        String label = nonEmpty(macro.label, uiString(R.string.common_macro_fallback));
        TextView name = text(label, 13, TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(name, new LinearLayout.LayoutParams(-1, dp(28)));

        int stepCount = macro.steps == null ? 0 : macro.steps.size();
        String role = macro.normalizedRole();
        String roleLabel = Macro.ROLE_PRIMARY.equals(role)
                ? uiString(R.string.macro_role_high)
                : (Macro.ROLE_UTILITY.equals(role)
                        ? uiString(R.string.macro_role_low)
                        : uiString(R.string.macro_role_medium));
        TextView meta = text(uiString(R.string.macro_picker_card_meta, index + 1,
                        uiQuantity(R.plurals.step_count,
                                stepCount, stepCount), roleLabel),
                10, MUTED, false);
        meta.setSingleLine(true);
        meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labels.addView(meta, new LinearLayout.LayoutParams(-1, dp(22)));

        LinearLayout cardActions = new LinearLayout(this);
        cardActions.setOrientation(LinearLayout.HORIZONTAL);
        cardActions.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(cardActions, new LinearLayout.LayoutParams(dp(104), -1));

        ImageButton edit = iconButton(R.drawable.ic_edit,
                uiString(R.string.macro_picker_edit_short), false, editAction);
        LinearLayout.LayoutParams editParams =
                new LinearLayout.LayoutParams(dp(48), dp(48));
        editParams.setMargins(0, 0, dp(4), 0);
        cardActions.addView(edit, editParams);

        ImageButton clone = iconButton(R.drawable.ic_copy,
                uiString(R.string.macro_picker_clone), false, cloneAction);
        LinearLayout.LayoutParams cloneParams =
                new LinearLayout.LayoutParams(dp(48), dp(48));
        cardActions.addView(clone, cloneParams);
        card.setContentDescription(uiString(R.string.macro_edit_content_description,
                label, uiQuantity(R.plurals.step_count,
                        stepCount, stepCount), roleLabel));
        return card;
    }

    private void showMacroCloneTargetPicker(Macro source, int sourceIndex) {
        if (selectedProfile == null || source == null
                || sourceIndex < 0 || sourceIndex >= selectedProfile.macros.size()
                || selectedProfile.macros.get(sourceIndex) != source) {
            showErrorAction(uiString(R.string.macro_clone_source_unavailable));
            return;
        }
        selectedProfile.setMacroCount(selectedProfile.macroCount);
        int count = Math.min(selectedProfile.macroCount, selectedProfile.macros.size());

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(6), dp(16), dp(4));
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(72)));
        header.addView(text(uiString(R.string.macro_clone_target_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(-1, dp(30)));
        header.addView(text(uiString(R.string.macro_clone_target_subtitle,
                        sourceIndex + 1,
                        nonEmpty(source.label, uiString(R.string.common_macro_fallback))),
                11, MUTED, false), new LinearLayout.LayoutParams(-1, dp(24)));

        View headerDivider = new View(this);
        headerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(headerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setScrollbarFadingEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(8), dp(12), dp(8));
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        final PanelOverlay[] holder = new PanelOverlay[1];
        int targetCount = 0;
        for (int targetIndex = 0; targetIndex < count; targetIndex++) {
            if (targetIndex == sourceIndex) {
                continue;
            }
            targetCount++;
            Macro target = selectedProfile.macros.get(targetIndex);
            int destination = targetIndex;
            String targetLabel = nonEmpty(target.label,
                    uiString(R.string.common_macro_fallback));
            Button targetButton = settingsMenuButton(
                    uiString(R.string.macro_clone_target_button,
                            destination + 1, targetLabel),
                    uiQuantity(R.plurals.step_count,
                            target.steps.size(), target.steps.size()),
                    () -> confirmMacroClone(source, sourceIndex,
                            target, destination, holder));
            LinearLayout.LayoutParams targetParams =
                    new LinearLayout.LayoutParams(-1, dp(62));
            targetParams.setMargins(0, 0, 0, dp(5));
            list.addView(targetButton, targetParams);
        }
        if (targetCount == 0) {
            TextView empty = text(uiString(R.string.macro_clone_no_target),
                    13, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            list.addView(empty, new LinearLayout.LayoutParams(-1, dp(82)));
        }

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(dp(12), dp(4), dp(12), dp(4));
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0]);
            }
        }));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(680), settingsOverlayHeight(700), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void confirmMacroClone(Macro source, int sourceIndex,
            Macro target, int targetIndex, PanelOverlay[] targetPickerHolder) {
        String sourceLabel = nonEmpty(source.label, uiString(R.string.common_macro_fallback));
        String targetLabel = nonEmpty(target.label, uiString(R.string.common_macro_fallback));
        showSettingsDecisionPanel(uiString(R.string.macro_clone_confirm_title),
                uiString(R.string.macro_clone_confirm_message,
                        sourceIndex + 1, sourceLabel, targetIndex + 1, targetLabel),
                null, null,
                uiString(R.string.macro_clone_confirm_action), () -> {
                    Runnable clone = () -> cloneMacroOver(
                            source, sourceIndex, target, targetIndex);
                    if (targetPickerHolder != null && targetPickerHolder[0] != null) {
                        dismissPanelAnimated(targetPickerHolder[0], clone);
                    } else {
                        clone.run();
                    }
                });
    }

    private void cloneMacroOver(Macro source, int sourceIndex,
            Macro target, int targetIndex) {
        if (InputBridge.hasActiveMacroDispatch()) {
            showErrorAction(uiString(R.string.macro_clone_active_blocked));
            return;
        }
        if (selectedProfile == null || source == null || target == null
                || sourceIndex < 0 || sourceIndex >= selectedProfile.macros.size()
                || targetIndex < 0 || targetIndex >= selectedProfile.macros.size()
                || selectedProfile.macros.get(sourceIndex) != source
                || selectedProfile.macros.get(targetIndex) != target
                || source == target) {
            showErrorAction(uiString(R.string.macro_clone_source_unavailable));
            return;
        }
        target.overwriteFrom(source);
        ProfileStore.saveProfiles(this, profiles);
        renderSelectedProfile();
        showAction(uiString(R.string.macro_clone_complete,
                sourceIndex + 1, targetIndex + 1));
        showMacroPicker();
    }

    private void showProfileQuickPicker() {
        if (hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.grid_draft_resolve_before_profile_switch));
            return;
        }
        final PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(10), dp(14), dp(10));
        panel.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.surfacePanel(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        TextView title = text(uiString(R.string.profile_quick_switch_title),
                HeimdallUi.TYPE_PAGE_TITLE, TEXT, true);
        panel.addView(title, new LinearLayout.LayoutParams(-1, dp(32)));

        LinearLayout current = new LinearLayout(this);
        current.setOrientation(LinearLayout.HORIZONTAL);
        current.setGravity(Gravity.CENTER_VERTICAL);
        current.setPadding(dp(8), dp(4), dp(6), dp(4));
        current.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncControl(this, HeimdallUi.RADIUS_CARD, false, false)
                : HeimdallUi.insetPanel(this, HeimdallUi.RADIUS_CARD));
        LinearLayout.LayoutParams currentParams = new LinearLayout.LayoutParams(-1, dp(48));
        currentParams.setMargins(0, 0, 0, dp(6));
        panel.addView(current, currentParams);

        ProfileIconView currentIcon = new ProfileIconView(this);
        currentIcon.setProfile(selectedProfile);
        current.addView(currentIcon, new LinearLayout.LayoutParams(dp(34), dp(34)));

        TextView currentText = text(uiString(R.string.profile_current_name,
                        nonEmpty(selectedProfile.name,
                                uiString(R.string.common_profile_fallback))),
                12, TEXT, true);
        currentText.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        currentText.setSingleLine(true);
        currentText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams currentTextParams = new LinearLayout.LayoutParams(0, -1, 1);
        currentTextParams.setMargins(dp(8), 0, dp(4), 0);
        current.addView(currentText, currentTextParams);

        Button changeIcon = compactButton(uiString(R.string.profile_change_icon), () -> {
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0], this::chooseProfileIcon);
            } else {
                chooseProfileIcon();
            }
        });
        changeIcon.setSingleLine(true);
        changeIcon.setTextSize(10);
        LinearLayout.LayoutParams changeIconParams = new LinearLayout.LayoutParams(dp(84), dp(40));
        changeIconParams.setMargins(dp(3), 0, dp(3), 0);
        current.addView(changeIcon, changeIconParams);

        Button resetIcon = compactButton(uiString(R.string.profile_default_icon), () -> {
            Runnable reset = () -> {
                selectedProfile.iconUri = "";
                ProfileStore.saveProfiles(this, profiles);
                rebuildContent();
            };
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0], reset);
            } else {
                reset.run();
            }
        });
        resetIcon.setEnabled(selectedProfile.iconUri != null && selectedProfile.iconUri.trim().length() > 0);
        resetIcon.setAlpha(resetIcon.isEnabled() ? 1f : 0.45f);
        resetIcon.setSingleLine(true);
        resetIcon.setTextSize(10);
        LinearLayout.LayoutParams resetIconParams = new LinearLayout.LayoutParams(dp(84), dp(40));
        resetIconParams.setMargins(dp(3), 0, 0, 0);
        current.addView(resetIcon, resetIconParams);

        int desktopIndex = DesktopProfilePolicy.findDesktopIndex(profiles,
                ProfileStore.loadDesktopProfileId(this));
        if (desktopIndex >= 0 && desktopIndex != selectedProfileIndex) {
            LinearLayout desktopShortcut = new LinearLayout(this);
            desktopShortcut.setOrientation(LinearLayout.HORIZONTAL);
            desktopShortcut.setGravity(Gravity.CENTER_VERTICAL);
            desktopShortcut.setPadding(dp(12), 0, dp(12), 0);
            desktopShortcut.setClickable(true);
            desktopShortcut.setFocusable(true);
            desktopShortcut.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_CARD, false, false)
                    : HeimdallUi.glassSurface(this, ThemeGlassColors.LIST_CONTROL,
                            HeimdallUi.RADIUS_CARD, 1));
            ImageView desktopIcon = new ImageView(this);
            desktopIcon.setImageResource(R.drawable.ic_desktop_mode);
            desktopIcon.setColorFilter(HeimdallUi.accent(this));
            desktopShortcut.addView(desktopIcon,
                    new LinearLayout.LayoutParams(dp(26), dp(26)));
            TextView desktopLabel = text(uiString(R.string.profile_return_to_desktop,
                    profiles.get(desktopIndex).name), 13, TEXT, true);
            desktopLabel.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
            desktopLabel.setSingleLine(true);
            desktopLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -1, 1);
            labelParams.setMargins(dp(10), 0, 0, 0);
            desktopShortcut.addView(desktopLabel, labelParams);
            desktopShortcut.setContentDescription(desktopLabel.getText());
            desktopShortcut.setOnClickListener(view -> {
                Runnable switchProfile = () -> selectProfile(desktopIndex);
                if (holder[0] != null) dismissPanelAnimated(holder[0], switchProfile);
                else switchProfile.run();
            });
            LinearLayout.LayoutParams desktopParams =
                    new LinearLayout.LayoutParams(-1, dp(48));
            desktopParams.setMargins(0, 0, 0, dp(6));
            panel.addView(desktopShortcut, desktopParams);
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        for (int i = 0; i < profiles.size(); i++) {
            final int index = i;
            GameProfile profile = profiles.get(i);
            boolean selected = i == selectedProfileIndex;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(4), dp(8), dp(4));
            row.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_CARD, selected, false)
                    : HeimdallUi.glassSurface(this, selected
                                    ? ThemeGlassColors.PROFILE_LIST_SELECTED
                                    : ThemeGlassColors.LIST_CONTROL,
                            HeimdallUi.RADIUS_CARD, 1));
            row.setOnClickListener(view -> {
                if (holder[0] != null) {
                    dismissPanelAnimated(holder[0], () -> {
                        selectProfile(index);
                        showAction(uiString(R.string.profile_switched, selectedProfile.name));
                    });
                } else {
                    selectProfile(index);
                    showAction(uiString(R.string.profile_switched, selectedProfile.name));
                }
            });
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(52));
            rowParams.setMargins(0, 0, 0, dp(4));
            list.addView(row, rowParams);

            ProfileIconView icon = new ProfileIconView(this);
            icon.setProfile(profile);
            row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(36)));

            TextView detail = text(nonEmpty(profile.name, "Profile"),
                    13, selected ? TEXT : MUTED, selected);
            detail.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
            detail.setSingleLine(true);
            detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(0, -1, 1);
            detailParams.setMargins(dp(9), 0, dp(8), 0);
            row.addView(detail, detailParams);

            if (selected) {
                TextView currentBadge = text(uiString(R.string.common_current), 10,
                        HeimdallUi.accent(this), true);
                currentBadge.setGravity(Gravity.CENTER);
                row.addView(currentBadge, new LinearLayout.LayoutParams(dp(42), -1));
            }
        }

        Button close = editorButton(uiString(R.string.common_close), () -> {
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0]);
            }
        });
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(-1, dp(42));
        closeParams.setMargins(0, dp(4), 0, 0);
        panel.addView(close, closeParams);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(650), settingsOverlayHeight(760), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        holder[0] = showPanelOverlay(panel, params, null);
    }

    private void chooseProfileIcon() {
        if (releaseTextInputFocusThen(this::chooseProfileIcon)) {
            return;
        }
        pendingProfileIconIndex = selectedProfileIndex;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_PROFILE_ICON);
        } catch (Exception ex) {
            pendingProfileIconIndex = -1;
            showErrorAction(uiString(R.string.error_open_image_picker));
        }
    }

    private void showSettingsPanel() {
        if (activeScreen == SCREEN_SETTINGS || settingsTransitionState != SETTINGS_TRANSITION_NONE) {
            return;
        }
        flushGuideReadingPosition();
        if (guideReaderFullscreen) {
            leaveGuideFullscreenState();
        }
        cancelContentTransitions();
        clearPanelOverlays();
        settingsContentScrollY = 0;
        if (!shouldAnimateUi() || contentHost == null || currentContentPage == null
                || bottomDock == null || bottomDock.getHeight() <= 0) {
            activeScreen = SCREEN_SETTINGS;
            rebuildContent();
            return;
        }

        int generation = ++settingsTransitionGeneration;
        settingsTransitionState = SETTINGS_TRANSITION_ENTERING;
        closeSettingsAfterEnter = false;
        setDockNavButtonsEnabled(false);
        activeScreen = SCREEN_SETTINGS;
        updateGameFocusProtection();

        View dock = bottomDock;
        dock.animate().cancel();
        dock.setVisibility(View.VISIBLE);
        dock.setTranslationY(0f);
        trackAnimatedView(dock);
        dock.animate()
                .translationY(dock.getHeight() + dp(8))
                .setDuration(SETTINGS_DOCK_EXIT_MS)
                .setInterpolator(UI_EASE_OUT)
                .withEndAction(() -> installSettingsPageAfterDockExit(generation, dock))
                .start();
    }

    private void installSettingsPageAfterDockExit(int generation, View dock) {
        finishAnimatedView(dock);
        if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_ENTERING)
                || contentHost == null || currentContentPage == null || bottomDock != dock) {
            return;
        }

        removeStaleContentPages();
        View outgoingPage = currentContentPage;
        int outgoingScreen = contentPageScreen(outgoingPage, SCREEN_MAIN);

        settingsContentScroll = null;
        settingsContentContainer = null;
        View incomingPage = createContentPage(SCREEN_SETTINGS);
        applyFlatUiPolicy(incomingPage);
        incomingPage.setVisibility(View.INVISIBLE);
        incomingPage.setTranslationY(dp(SETTINGS_PAGE_ENTER_TRANSLATION_DP));
        contentHost.addView(incomingPage, new FrameLayout.LayoutParams(-1, -1));
        currentContentPage = incomingPage;

        bottomDock.setVisibility(View.GONE);
        bottomDock.setTranslationY(0f);
        contentHost.requestLayout();
        ViewTreeObserver observer = contentHost.getViewTreeObserver();
        observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (contentHost != null && contentHost.getViewTreeObserver().isAlive()) {
                    contentHost.getViewTreeObserver().removeOnPreDrawListener(this);
                }
                if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_ENTERING)
                        || incomingPage.getParent() != contentHost) {
                    return true;
                }

                outgoingPage.setVisibility(View.INVISIBLE);
                removeContentPage(outgoingPage);
                cleanupContentPage(outgoingScreen);
                incomingPage.setVisibility(View.VISIBLE);
                incomingPage.setAlpha(1f);
                trackAnimatedView(incomingPage);
                incomingPage.postOnAnimation(() -> {
                    if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_ENTERING)
                            || incomingPage.getParent() != contentHost) {
                        finishAnimatedView(incomingPage);
                        return;
                    }
                    incomingPage.animate().cancel();
                    incomingPage.animate()
                            .translationY(0f)
                            .setDuration(SETTINGS_PAGE_ENTER_MS)
                            .setInterpolator(UI_EASE_OUT)
                            .withEndAction(() -> finishSettingsPageEnter(generation, incomingPage))
                            .start();
                });
                return true;
            }
        });
    }

    private void finishSettingsPageEnter(int generation, View incomingPage) {
        finishAnimatedView(incomingPage);
        if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_ENTERING)) {
            return;
        }
        incomingPage.setTranslationY(0f);
        settingsTransitionState = SETTINGS_TRANSITION_NONE;
        setDockNavButtonsEnabled(true);
        if (closeSettingsAfterEnter) {
            closeSettingsAfterEnter = false;
            closeSettingsPanel();
        }
    }

    private void closeSettingsPanel() {
        if (releaseTextInputFocusThen(this::closeSettingsPanel)) {
            return;
        }
        if (settingsTransitionState == SETTINGS_TRANSITION_ENTERING) {
            closeSettingsAfterEnter = true;
            return;
        }
        if (settingsTransitionState == SETTINGS_TRANSITION_EXITING) {
            return;
        }
        if (activeScreen != SCREEN_SETTINGS) {
            return;
        }
        if (pendingMagnifierRegionUsesSettingsDraft) return;
        if (returnToPortalFromConnection && activeSettingsSection == SETTINGS_INPUT) {
            openSettingsSection(SETTINGS_MAGNIFIER);
            return;
        }
        if (confirmDiscardMacroSettings(this::closeSettingsPanel)
                || confirmDiscardAppearanceSettings(this::closeSettingsPanel)
                || confirmDiscardPortalSettings(this::closeSettingsPanel)) return;
        clearPortalSettings();
        clearAppearanceDrafts();
        showInputDiagnostics = false;
        settingsMacroDraft = null;
        macroSettingsView = null;
        clearAppSwitchDrafts();
        if (activeSettingsSection == SETTINGS_PROFILE) {
            settingsProfilePackageDraft = null;
            settingsProfileAppStatus = null;
            settingsProfileView = PROFILE_OVERVIEW;
        }
        settingsAiEditorVisible = false;
        if (!shouldAnimateUi() || contentHost == null || currentContentPage == null
                || bottomDock == null) {
            activeScreen = SCREEN_MAIN;
            rebuildContent();
            maybeShowVirtualMouseEntryHint();
            uiHandler.post(() -> maybeAutoSwitchProfile(ForegroundAppTracker.latest()));
            return;
        }

        int generation = ++settingsTransitionGeneration;
        settingsTransitionState = SETTINGS_TRANSITION_EXITING;
        setDockNavButtonsEnabled(false);
        View outgoingPage = currentContentPage;
        outgoingPage.animate().cancel();
        trackAnimatedView(outgoingPage);
        outgoingPage.animate()
                .translationY(dp(SETTINGS_PAGE_EXIT_TRANSLATION_DP))
                .setDuration(SETTINGS_PAGE_EXIT_MS)
                .setInterpolator(UI_EASE_OUT)
                .withEndAction(() -> installMainPageAfterSettingsExit(generation, outgoingPage))
                .start();
    }

    private void installMainPageAfterSettingsExit(int generation, View outgoingPage) {
        finishAnimatedView(outgoingPage);
        if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_EXITING)
                || contentHost == null || currentContentPage != outgoingPage || bottomDock == null) {
            return;
        }

        activeScreen = SCREEN_MAIN;
        settingsContentScroll = null;
        settingsContentContainer = null;
        View incomingPage = createContentPage(SCREEN_MAIN);
        applyFlatUiPolicy(incomingPage);
        incomingPage.setVisibility(View.INVISIBLE);
        contentHost.addView(incomingPage, new FrameLayout.LayoutParams(-1, -1));
        currentContentPage = incomingPage;
        renderSelectedProfile();
        updateDockNavSelection(false);

        bottomDock.animate().cancel();
        bottomDock.setTranslationY(dp(HeimdallUi.HEIGHT_DOCK + 8));
        bottomDock.setVisibility(View.VISIBLE);
        contentHost.requestLayout();
        ViewTreeObserver observer = contentHost.getViewTreeObserver();
        observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (contentHost != null && contentHost.getViewTreeObserver().isAlive()) {
                    contentHost.getViewTreeObserver().removeOnPreDrawListener(this);
                }
                if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_EXITING)
                        || incomingPage.getParent() != contentHost) {
                    return true;
                }

                outgoingPage.setVisibility(View.INVISIBLE);
                removeContentPage(outgoingPage);
                incomingPage.setVisibility(View.VISIBLE);
                incomingPage.setAlpha(1f);
                View dock = bottomDock;
                trackAnimatedView(dock);
                dock.postOnAnimation(() -> {
                    if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_EXITING)
                            || dock != bottomDock || dock.getParent() == null) {
                        finishAnimatedView(dock);
                        return;
                    }
                    dock.animate().cancel();
                    dock.animate()
                            .translationY(0f)
                            .setDuration(SETTINGS_DOCK_ENTER_MS)
                            .setInterpolator(UI_EASE_OUT)
                            .withEndAction(() -> finishSettingsPageExit(generation, dock))
                            .start();
                });
                return true;
            }
        });
    }

    private void finishSettingsPageExit(int generation, View dock) {
        finishAnimatedView(dock);
        if (!isSettingsTransitionCurrent(generation, SETTINGS_TRANSITION_EXITING)) {
            return;
        }
        dock.setTranslationY(0f);
        settingsTransitionState = SETTINGS_TRANSITION_NONE;
        updateGameFocusProtection();
        setDockNavButtonsEnabled(true);
        maybeShowVirtualMouseEntryHint();
        uiHandler.post(() -> maybeAutoSwitchProfile(ForegroundAppTracker.latest()));
    }

    private void maybeShowVirtualMouseEntryHint() {
        if (!virtualMouseEntryHintPending || activeScreen != SCREEN_MAIN
                || !TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(
                        TouchpadSettings.normalizeMode(touchpadSettings.mode))) {
            return;
        }
        virtualMouseEntryHintPending = false;
        int message = touchpadSettings.virtualMouseGesturesEnabled
                ? R.string.virtual_mouse_entry_hint
                : R.string.virtual_mouse_movement_only_entry_hint;
        Toast.makeText(this, uiString(message),
                Toast.LENGTH_LONG).show();
    }

    private boolean isSettingsTransitionCurrent(int generation, int state) {
        return generation == settingsTransitionGeneration && settingsTransitionState == state;
    }

    private void setDockNavButtonsEnabled(boolean enabled) {
        for (DockNavButton button : dockNavButtons) {
            button.setEnabled(enabled);
        }
    }

    private void openSettingsSection(int section) {
        openSettingsSection(section, false);
    }

    private void openSettingsSection(int section, boolean portalConnection) {
        if (activeSettingsSection != section && pendingMagnifierRegionUsesSettingsDraft) return;
        if (activeSettingsSection != section
                && section != SETTINGS_MAGNIFIER && !portalConnection
                && confirmDiscardPortalSettings(() -> openSettingsSection(section))) return;
        if (activeSettingsSection != section
                && (confirmDiscardMacroSettings(() -> openSettingsSection(section))
                    || confirmDiscardAppearanceSettings(() -> openSettingsSection(section)))) return;
        if (activeSettingsSection != section && activeSettingsSection == SETTINGS_APPEARANCE) {
            clearAppearanceDrafts();
        }
        activeScreen = SCREEN_SETTINGS;
        updateGameFocusProtection();
        if (activeSettingsSection != section) {
            settingsContentScroll = null;
            settingsContentScrollY = 0;
            showInputDiagnostics = false;
            clearAppSwitchDrafts();
        }
        if (activeSettingsSection != section && activeSettingsSection == SETTINGS_TOUCHPAD) {
            settingsTouchpadDraft = null;
        }
        if (activeSettingsSection != section) {
            if (section != SETTINGS_MAGNIFIER && !portalConnection) clearPortalSettings();
            returnToPortalFromConnection = portalConnection;
        }
        if (activeSettingsSection != section && activeSettingsSection == SETTINGS_TRANSLATION) {
            settingsTranslationProviderDraft = null;
            settingsGuideAiDraft = null;
            settingsAiEditorVisible = false;
        }
        if (activeSettingsSection != section && activeSettingsSection == SETTINGS_MACRO) {
            settingsMacroDraft = null;
            macroSettingsView = null;
        }
        if (activeSettingsSection != section && activeSettingsSection == SETTINGS_PROFILE) {
            settingsProfilePackageDraft = null;
            settingsProfileAppStatus = null;
            settingsProfileView = PROFILE_OVERVIEW;
        }
        activeSettingsSection = section;
        if (section == SETTINGS_TOUCHPAD) {
            ensureSettingsTouchpadDraft();
        }
        if (section == SETTINGS_TRANSLATION) {
            ensureSettingsTranslationProviderDraft();
        }
        rebuildContent();
    }

    private void clearAppSwitchDrafts() {
        settingsAutoSwitchDraft = null;
        settingsJoystickLightingDraft = null;
        settingsJoystickBrightnessDraft = null;
    }

    private View createSettingsHomePanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(6), dp(6), dp(6), dp(6));
        panel.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.surfacePanel(this, HeimdallUi.RADIUS_PANEL));

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.HORIZONTAL);
        panel.addView(shell, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setPadding(0, 0, dp(8), 0);
        shell.addView(rail, new LinearLayout.LayoutParams(dp(148), -1));

        ScrollView navScroll = new ScrollView(this);
        navScroll.setVerticalScrollBarEnabled(false);
        rail.addView(navScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.VERTICAL);
        navScroll.addView(nav, new ScrollView.LayoutParams(-1, -2));

        addSettingsNavGroup(nav, R.string.settings_group_current_profile);
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_profile_center),
                R.drawable.ic_profile, SETTINGS_PROFILE));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_main),
                R.drawable.ic_overview, SETTINGS_LAYOUT));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_controls),
                R.drawable.ic_touchpad, SETTINGS_TOUCHPAD));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_macros),
                R.drawable.ic_macro, SETTINGS_MACRO));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_magnifier),
                R.drawable.ic_fullscreen, SETTINGS_MAGNIFIER));

        addSettingsNavGroup(nav, R.string.settings_group_app);
        nav.addView(settingsCategoryButton(uiString(R.string.ai_service_title),
                R.drawable.ic_guide, SETTINGS_TRANSLATION));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_appearance),
                R.drawable.ic_settings, SETTINGS_APPEARANCE));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_connection),
                R.drawable.ic_bridge, SETTINGS_INPUT));

        addSettingsNavGroup(nav, R.string.settings_group_help);
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_getting_started),
                R.drawable.ic_heimdall_header_mark_blue, SETTINGS_GETTING_STARTED));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_diagnostics),
                R.drawable.ic_guide, SETTINGS_DIAGNOSTICS));
        nav.addView(settingsCategoryButton(uiString(R.string.settings_category_about),
                R.drawable.ic_heimdall_header_mark_blue, SETTINGS_ABOUT));
        int navScrollY = settingsNavScrollY;
        navScroll.post(() -> navScroll.scrollTo(0, navScrollY));
        navScroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> settingsNavScrollY = y);

        LinearLayout exitSection = new LinearLayout(this);
        exitSection.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams exitSectionParams = new LinearLayout.LayoutParams(
                -1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER + 6));
        rail.addView(exitSection, exitSectionParams);

        View exitDivider = new View(this);
        exitDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        LinearLayout.LayoutParams exitDividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        exitDividerParams.setMargins(dp(10), 0, dp(10), 0);
        exitSection.addView(exitDivider, exitDividerParams);

        Button exitAction = settingsExitAction();
        LinearLayout.LayoutParams exitActionParams = new LinearLayout.LayoutParams(
                -1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER));
        exitActionParams.setMargins(0, dp(5), 0, 0);
        exitSection.addView(exitAction, exitActionParams);

        LinearLayout rightColumn = new LinearLayout(this);
        rightColumn.setOrientation(LinearLayout.VERTICAL);
        shell.addView(rightColumn, new LinearLayout.LayoutParams(0, -1, 1));

        if (activeSettingsSection == SETTINGS_LAYOUT) {
            GameProfile profile = selectedProfile;
            settingsContentContainer = null;
            settingsContentScroll = null;
            rightColumn.addView(new HomeLayoutSettingsView(this,
                    nonEmpty(profile.name, uiString(R.string.common_profile_fallback)),
                    profile.safeWidgetLayout().copy(), hasUnsavedWidgetLayout(),
                    this::closeSettingsPanel, () -> openHomeLayoutEditor(profile, null),
                    layout -> useHomeLayoutScheme(profile, layout)),
                    new LinearLayout.LayoutParams(-1, -1));
            return panel;
        }
        if (activeSettingsSection == SETTINGS_MACRO) {
            GameProfile profile = selectedProfile;
            if (settingsMacroDraft == null || !settingsMacroDraft.belongsTo(profile)) {
                settingsMacroDraft = new MacroSettingsDraft(profile);
            }
            settingsContentContainer = null;
            settingsContentScroll = null;
            macroSettingsView = new MacroModuleSettingsView(this, profile, settingsMacroDraft,
                    this::closeSettingsPanel, () -> openLayoutFromMacroSettings(profile),
                    () -> showMacroSettingsProtection(profile),
                    itemId -> openMacroSettingsPicker(profile, itemId),
                    () -> saveMacroSettings(profile));
            rightColumn.addView(macroSettingsView, new LinearLayout.LayoutParams(-1, -1));
            return panel;
        }

        if (activeSettingsSection == SETTINGS_APPEARANCE) {
            settingsContentContainer = null;
            settingsContentScroll = null;
            settingsAppearanceView = new AppearanceSettingsView(this, tab -> {
                if (settingsAppearanceTab == tab) return;
                settingsAppearanceTab = tab;
                renderAppearanceSettings();
            }, () -> showThemeEditor(null), this::closeSettingsPanel,
                    this::resetActiveSettingsSection, this::saveActiveSettingsSection);
            rightColumn.addView(settingsAppearanceView, new LinearLayout.LayoutParams(-1, -1));
            renderAppearanceSettings();
            return panel;
        }
        settingsAppearanceView = null;

        if (activeSettingsSection == SETTINGS_MAGNIFIER) {
            settingsContentContainer = null;
            settingsContentScroll = null;
            portalSettingsView = new PortalSettingsView(this, selectedProfile,
                    ensurePortalSettingsDraft(), this::closeSettingsPanel, this::openLayoutFromPortalSettings,
                    () -> openSettingsSection(SETTINGS_INPUT, true),
                    item -> startMagnifierRegionCapture(item, magnifierRegionSelectionAspectRatio(item), true),
                    this::stopMagnifierProjection, this::savePortalSettings);
            rightColumn.addView(portalSettingsView, new LinearLayout.LayoutParams(-1, -1));
            refreshPortalSettings();
            return panel;
        }
        portalSettingsView = null;

        FrameLayout contentFrame = new FrameLayout(this);
        contentFrame.setBackground(HeimdallUi.settingsContentPanel(this, 12));
        rightColumn.addView(contentFrame, new LinearLayout.LayoutParams(-1, 0, 1));

        ScrollView contentScroll = new ScrollView(this);
        settingsContentScroll = contentScroll;
        contentScroll.setFillViewport(true);
        contentScroll.setClipToPadding(true);
        contentScroll.setBackgroundColor(Color.TRANSPARENT);
        boolean tuningControls = activeSettingsSection == SETTINGS_TOUCHPAD;
        if (tuningControls) {
            touchpadSettingsController.attachPanel(contentFrame, contentScroll,
                    nonEmpty(selectedProfile.name, uiString(R.string.common_profile_fallback)));
        } else {
            int contentFrameInset = HeimdallUi.isFreyaFamily(this) ? dp(2) : dp(1);
            FrameLayout.LayoutParams contentScrollParams = new FrameLayout.LayoutParams(-1, -1);
            contentScrollParams.setMargins(contentFrameInset, contentFrameInset,
                    contentFrameInset, contentFrameInset);
            contentFrame.addView(contentScroll, contentScrollParams);
        }

        LinearLayout content = new LinearLayout(this);
        settingsContentContainer = content;
        content.setOrientation(LinearLayout.VERTICAL);
        if (tuningControls) {
            content.setPadding(dp(10), 0, dp(3), dp(6));
        } else {
            content.setPadding(dp(16), dp(12), dp(16), dp(12));
        }
        contentScroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        populateSettingsContent(content);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                -1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER));
        footerParams.setMargins(0, dp(6), 0, 0);
        rightColumn.addView(footer, footerParams);

        Button back = settingsFooterButton(uiString(R.string.common_back),
                this::closeSettingsPanel, false, true);
        if (activeSettingsSection == SETTINGS_INPUT) {
            footer.setGravity(Gravity.END);
            LinearLayout.LayoutParams backParams = (LinearLayout.LayoutParams) back.getLayoutParams();
            backParams.width = dp(78);
            backParams.weight = 0f;
            footer.addView(back);
            return panel;
        }
        footer.addView(back);
        boolean canReset = activeSettingsSection != SETTINGS_PROFILE
                && activeSettingsSection != SETTINGS_DIAGNOSTICS
                && activeSettingsSection != SETTINGS_INPUT
                && activeSettingsSection != SETTINGS_GETTING_STARTED
                && activeSettingsSection != SETTINGS_ABOUT;
        String resetLabel = !canReset
                ? uiString(R.string.settings_no_reset)
                : uiString(R.string.settings_restore_defaults);
        if (activeSettingsSection != SETTINGS_PROFILE
                && activeSettingsSection != SETTINGS_TRANSLATION) {
            footer.addView(settingsFooterButton(resetLabel,
                    () -> runAfterTextInputFocusRelease(this::resetActiveSettingsSection),
                    false, canReset));
        }
        boolean canSave = activeSettingsSection != SETTINGS_INPUT
                && activeSettingsSection != SETTINGS_DIAGNOSTICS
                && activeSettingsSection != SETTINGS_GETTING_STARTED
                && activeSettingsSection != SETTINGS_ABOUT;
        String saveLabel = canSave ? uiString(R.string.common_save)
                : uiString(activeSettingsSection == SETTINGS_DIAGNOSTICS
                        || activeSettingsSection == SETTINGS_INPUT
                        || activeSettingsSection == SETTINGS_GETTING_STARTED
                        || activeSettingsSection == SETTINGS_ABOUT
                        ? R.string.settings_no_save
                        : R.string.settings_selection_applies_immediately);
        Button save = settingsFooterButton(saveLabel,
                () -> runAfterTextInputFocusRelease(this::saveActiveSettingsSection),
                canSave, canSave);
        footer.addView(save);
        if (tuningControls) touchpadSettingsController.bindSaveAction(save);

        return panel;
    }

    private void exitHeimdall() {
        if (pendingMagnifierRegionUsesSettingsDraft
                || confirmDiscardPortalSettings(this::exitHeimdall)) return;
        resetRightStickIfNeeded();
        finishAndRemoveTask();
    }

    private Button settingsExitAction() {
        Button button = actionButton(uiString(R.string.common_exit_heimdall),
                () -> runAfterTextInputFocusRelease(this::exitHeimdall));
        HeimdallUi.applySecondaryButton(this, button);
        button.setTextColor(HeimdallUi.mutedTextColor(this));
        button.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        button.setSingleLine(true);
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        button.setPadding(dp(14), 0, dp(8), 0);
        button.setCompoundDrawablePadding(dp(11));

        setLeftIcon(button, R.drawable.ic_power, HeimdallUi.exitActionIconTint(this), dp(20));
        return button;
    }

    private void addSettingsNavGroup(LinearLayout nav, int labelRes) {
        TextView label = LibraryPageUi.label(this, uiString(labelRes), HeimdallUi.TYPE_META, true);
        label.setTextColor(HeimdallUi.mutedTextColor(this));
        label.setPadding(dp(8), dp(3), dp(3), 0);
        nav.addView(label, new LinearLayout.LayoutParams(-1, -2));
    }

    private View settingsCategoryButton(String title, int iconRes, int section) {
        boolean selected = activeSettingsSection == section;
        FrameLayout shell = new FrameLayout(this);
        shell.setClickable(true);
        shell.setFocusable(true);
        shell.setSelected(selected);
        shell.setContentDescription(title);
        shell.setOnClickListener(v -> openSettingsSection(section));
        if (selected) {
            shell.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_BUTTON, false, false)
                    : HeimdallUi.glassSurface(this,
                            ThemeGlassColors.SETTINGS_SECTION_SELECTED,
                            HeimdallUi.RADIUS_BUTTON, 1));
        } else {
            shell.setBackgroundColor(Color.TRANSPARENT);
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), 0, dp(4), 0);
        shell.addView(row, new FrameLayout.LayoutParams(-1, -1));

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(selected ? HeimdallUi.accent(this) : HeimdallUi.mutedTextColor(this));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        row.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));

        TextView label = text(title, 13, selected ? TEXT : MUTED, selected);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -1, 1);
        labelParams.setMarginStart(dp(7));
        row.addView(label, labelParams);

        if (selected) {
            View marker = new View(this);
            marker.setBackgroundColor(HeimdallUi.accent(this));
            FrameLayout.LayoutParams markerParams = new FrameLayout.LayoutParams(dp(3), dp(28));
            markerParams.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
            shell.addView(marker, markerParams);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(34));
        params.setMargins(0, dp(1), 0, dp(1));
        shell.setLayoutParams(params);
        return shell;
    }

    private Button settingsFooterButton(String label, Runnable action,
                                        boolean primary, boolean enabled) {
        Button button = editorButton(label, action);
        if (primary) {
            HeimdallUi.applyPrimaryActionButton(this, button);
        }
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(4), dp(3), dp(4), dp(3));
        button.setLayoutParams(params);
        return button;
    }

    private void populateSettingsContent(LinearLayout content) {
        settingsDetectedGameStatus = null;
        settingsBindPlatformButton = null;
        settingsCommunityProfileEntry = null;
        settingsCommunityProfileCount = null;
        if (activeSettingsSection == SETTINGS_PROFILE) {
            populateProfileSettingsContent(content);
            return;
        }
        if (activeSettingsSection == SETTINGS_TRANSLATION) {
            populateAiServiceSettings(content);
            return;
        }
        if (activeSettingsSection == SETTINGS_TOUCHPAD) {
            populateTouchpadSettingsContent(content);
            return;
        }
        if (activeSettingsSection == SETTINGS_INPUT) {
            populateInputSettingsContent(content);
            return;
        }
        TextView title = text(settingsSectionTitle(), 16, TEXT, true);
        title.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        content.addView(title, new LinearLayout.LayoutParams(-1, dp(32)));

        TextView summary = text(settingsSectionSummary(), 11, MUTED, false);
        summary.setGravity(Gravity.TOP | Gravity.LEFT);
        summary.setMinHeight(dp(34));
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(-1, -2);
        summaryParams.setMargins(0, 0, 0, dp(6));
        content.addView(summary, summaryParams);

        if (activeSettingsSection == SETTINGS_GETTING_STARTED) {
            populateGettingStartedSettingsContent(content);
        } else if (activeSettingsSection == SETTINGS_DIAGNOSTICS) {
            populateDiagnosticsSettingsContent(content);
        } else if (activeSettingsSection == SETTINGS_ABOUT) {
            populateAboutSettingsContent(content);
        }
    }

    private void populateAboutSettingsContent(LinearLayout content) {
        TextView description = text(uiString(R.string.about_description),
                HeimdallUi.TYPE_BODY, TEXT, false);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.setMargins(0, dp(8), 0, dp(4));
        content.addView(description, descriptionParams);
        TextView author = text(uiString(R.string.about_author),
                HeimdallUi.TYPE_LABEL, MUTED, true);
        LinearLayout.LayoutParams authorParams = new LinearLayout.LayoutParams(-1, -2);
        authorParams.setMargins(0, 0, 0, dp(20));
        content.addView(author, authorParams);
        addAlphaUpdateControls(content);

        TextView supportTitle = text(uiString(R.string.about_support_title),
                HeimdallUi.TYPE_SECTION_TITLE, TEXT, true);
        content.addView(supportTitle, new LinearLayout.LayoutParams(-1, dp(32)));
        TextView supportDescription = text(uiString(R.string.about_support_description),
                HeimdallUi.TYPE_BODY, MUTED, false);
        content.addView(supportDescription, new LinearLayout.LayoutParams(-1, -2));
        Button afdianButton = editorButton(uiString(R.string.about_open_afdian), () -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://afdian.com/a/heimdall")));
            } catch (Exception ignored) {
                showErrorAction(uiString(R.string.about_open_failed));
            }
        });
        HeimdallUi.applyPrimaryActionButton(this, afdianButton);
        LinearLayout.LayoutParams afdianParams = new LinearLayout.LayoutParams(-1, dp(48));
        afdianParams.setMargins(0, dp(12), 0, dp(24));
        content.addView(afdianButton, afdianParams);

        TextView namesTitle = text(uiString(R.string.about_supporters_title),
                HeimdallUi.TYPE_SECTION_TITLE, TEXT, true);
        content.addView(namesTitle, new LinearLayout.LayoutParams(-1, dp(32)));
        TextView namesView = text("", HeimdallUi.TYPE_BODY, TEXT, false);
        content.addView(namesView, new LinearLayout.LayoutParams(-1, -2));
        TextView refreshView = text(uiString(R.string.about_supporters_refreshing),
                HeimdallUi.TYPE_META, MUTED, false);
        LinearLayout.LayoutParams refreshParams = new LinearLayout.LayoutParams(-1, -2);
        refreshParams.setMargins(0, dp(10), 0, 0);
        content.addView(refreshView, refreshParams);
        showSponsorNames(namesView, SponsorListRepository.cached(this));
        SponsorListRepository.refresh(this, (names, updated) -> {
            if (activeSettingsSection != SETTINGS_ABOUT
                    || settingsContentContainer != content) return;
            showSponsorNames(namesView, names);
            refreshView.setText(updated
                    ? R.string.about_supporters_updated
                    : R.string.about_supporters_offline);
        });
    }

    private void addAlphaUpdateControls(LinearLayout content) {
        TextView version = text(uiString(R.string.update_installed_version, BuildConfig.VERSION_NAME),
                HeimdallUi.TYPE_LABEL, TEXT, true);
        content.addView(version, new LinearLayout.LayoutParams(-1, -2));
        if (!AlphaUpdates.enabled(this)) {
            addSettingsHelp(content, uiString(R.string.update_public_only));
            return;
        }
        TextView status = text(uiString(R.string.update_checking), HeimdallUi.TYPE_META, MUTED, false);
        content.addView(status, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout links = new LinearLayout(this);
        links.setOrientation(LinearLayout.VERTICAL);
        content.addView(links, new LinearLayout.LayoutParams(-1, -2));
        Button check = editorButton(uiString(R.string.update_check), () -> {});
        check.setOnClickListener(view -> {
            check.setEnabled(false);
            status.setText(uiString(R.string.update_checking));
            links.removeAllViews();
            checkAlphaUpdate(content, status, links, check, true);
        });
        content.addView(check, new LinearLayout.LayoutParams(-1, dp(48)));
        check.setEnabled(false);
        checkAlphaUpdate(content, status, links, check, false);
    }

    private void checkAlphaUpdate(LinearLayout content, TextView status, LinearLayout links,
            Button check, boolean force) {
        AlphaUpdates.check(this, force, release -> {
            if (activeSettingsSection != SETTINGS_ABOUT || settingsContentContainer != content
                    || isFinishing() || isDestroyed()) return;
            check.setEnabled(true);
            if (release == null) {
                status.setText(uiString(R.string.update_unavailable));
                return;
            }
            if (!release.newerThan(BuildConfig.VERSION_CODE)) {
                status.setText(uiString(R.string.update_current));
                return;
            }
            status.setText(uiString(R.string.update_available, release.versionName,
                    android.text.format.Formatter.formatShortFileSize(this, release.size)));
            Locale locale = getResources().getConfiguration().getLocales().get(0);
            TextView notes = text(release.notesFor(locale), HeimdallUi.TYPE_BODY, TEXT, false);
            links.addView(notes, new LinearLayout.LayoutParams(-1, -2));
            Button cnb = editorButton(uiString(R.string.update_download_cnb),
                    () -> openUpdateDownload(release.cnbUrl()));
            Button github = editorButton(uiString(R.string.update_download_github),
                    () -> openUpdateDownload(release.githubUrl()));
            links.addView(cnb, new LinearLayout.LayoutParams(-1, dp(48)));
            links.addView(github, new LinearLayout.LayoutParams(-1, dp(48)));
        });
    }

    private void openUpdateDownload(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            showErrorAction(uiString(R.string.about_open_failed));
        }
    }

    private void showSponsorNames(TextView view, List<String> names) {
        if (names.isEmpty()) {
            UiText.setText(view, R.string.about_supporters_empty);
            return;
        }
        StringBuilder text = new StringBuilder();
        for (String name : names) {
            if (text.length() > 0) text.append('\n');
            text.append(name);
        }
        view.setText(text);
    }

    private void populateGettingStartedSettingsContent(LinearLayout content) {
        FirstSetupChecklistView checklist = new FirstSetupChecklistView(this,
                new FirstSetupChecklistView.Listener() {
                    @Override
                    public void onCreateProfile() {
                        addBlankProfile();
                        refreshSettingsContent();
                    }

                    @Override
                    public void onImportProfile() {
                        showProfileImportDialog(null);
                    }

                    @Override
                    public void onOpenBasicTouch() {
                        InputBridge.openAccessibilitySettings(AssistantActivity.this);
                    }

                    @Override
                    public void onOpenAdvancedControls() {
                        if (!InputBridge.advancedControlsReady(AssistantActivity.this)
                                && ThorDirectController.state(AssistantActivity.this)
                                        == ThorDirectController.State.DISABLED) {
                            ThorDirectController.enable(AssistantActivity.this);
                            refreshSettingsContent();
                        } else {
                            openSettingsSection(SETTINGS_INPUT);
                        }
                    }
                });
        checklist.refresh(FirstSetupState.isProfileCreated(this),
                ThorAccessibilityService.isReady(),
                InputBridge.advancedControlsReady(this),
                ThorDirectController.state(this));
        content.addView(checklist, new LinearLayout.LayoutParams(-1, -2));
    }

    private void renderAppearanceSettings() {
        if (settingsAppearanceView == null) return;
        if (settingsThemeDraft == null) {
            settingsThemeDraft = HeimdallUi.theme(this);
            settingsAppearanceTab = -1;
        }
        if (settingsAppearanceTab < 0) {
            settingsAppearanceTab = CustomThemeStore.isLocalId(settingsThemeDraft)
                    ? AppearanceSettingsView.MY_THEMES : AppearanceSettingsView.BUILT_IN;
        }
        String draft = HeimdallUi.effectiveThemeId(this, settingsThemeDraft);
        settingsAppearanceView.render(settingsAppearanceTab, HeimdallUi.theme(this), draft,
                CustomThemeStore.list(this), theme -> {
                    if (theme.equals(settingsThemeDraft)) return;
                    settingsThemeDraft = theme;
                    renderAppearanceSettings();
                }, this::showThemeEditor, this::confirmDeleteCustomTheme,
                settingsAppearanceTab == AppearanceSettingsView.LANGUAGE
                        ? this::populateAppearanceLanguageSettings : this::populateAppearanceGlobalSettings);
        updateAppearanceSaveState();
    }

    private boolean hasAppearanceThemeChange() {
        return settingsThemeDraft != null && !HeimdallUi.theme(this).equals(
                HeimdallUi.effectiveThemeId(this, settingsThemeDraft));
    }

    private boolean hasAppearanceChanges() {
        return hasAppearanceThemeChange()
                || (settingsPerformanceCompatibilityDraft != null
                    && settingsPerformanceCompatibilityDraft != ThorPerformanceCompatibility.isEnabled(this))
                || (settingsJoystickLightingDraft != null
                    && settingsJoystickLightingDraft != ThemeJoystickLighting.isEnabled(this))
                || (settingsJoystickBrightnessDraft != null
                    && settingsJoystickBrightnessDraft != ThemeJoystickLighting.getBrightnessPercent(this));
    }

    private void updateAppearanceSaveState() {
        if (settingsAppearanceView != null) settingsAppearanceView.setDirty(hasAppearanceChanges());
    }

    private void clearAppearanceDrafts() {
        settingsThemeDraft = null;
        settingsPerformanceCompatibilityDraft = null;
        settingsJoystickLightingDraft = null;
        settingsJoystickBrightnessDraft = null;
        settingsAppearanceTab = -1;
        settingsAppearanceView = null;
    }

    private boolean confirmDiscardAppearanceSettings(Runnable afterDiscard) {
        if (activeScreen != SCREEN_SETTINGS || activeSettingsSection != SETTINGS_APPEARANCE
                || !hasAppearanceChanges()) return false;
        showSettingsDecisionPanel(uiString(R.string.appearance_discard_title),
                uiString(R.string.appearance_discard_hint), null, null,
                uiString(R.string.appearance_discard_action), () -> {
                    clearAppearanceDrafts();
                    afterDiscard.run();
                });
        return true;
    }

    private void populateAppearanceGlobalSettings(LinearLayout content) {
        SettingsSwitch compatibility = new SettingsSwitch(this);
        compatibility.setText(uiString(R.string.appearance_compatibility));
        compatibility.setMinHeight(dp(44));
        compatibility.setEnabled(ThorPerformanceCompatibility.isSupported());
        compatibility.setChecked(settingsPerformanceCompatibilityDraft == null
                ? ThorPerformanceCompatibility.isEnabled(this) : settingsPerformanceCompatibilityDraft);
        compatibility.setOnCheckedChangeListener((button, checked) -> {
            settingsPerformanceCompatibilityDraft = checked;
            updateAppearanceSaveState();
        });
        content.addView(compatibility, new LinearLayout.LayoutParams(-1, -2));
        addAppearanceHelp(content, R.string.appearance_compatibility_help);
        content.addView(LibraryPageUi.divider(this));

        SettingsSwitch joystickLighting = new SettingsSwitch(this);
        joystickLighting.setText(uiString(R.string.settings_match_joystick_lighting));
        joystickLighting.setMinHeight(dp(44));
        joystickLighting.setChecked(settingsJoystickLightingDraft == null
                ? ThemeJoystickLighting.isEnabled(this) : settingsJoystickLightingDraft);
        content.addView(joystickLighting, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout brightnessLabelRow = new LinearLayout(this);
        brightnessLabelRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView brightnessTitle = text(uiString(R.string.settings_joystick_lighting_brightness), 12, MUTED, true);
        brightnessLabelRow.addView(brightnessTitle,
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView brightnessValue = text("", 12, MUTED, true);
        brightnessValue.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        brightnessLabelRow.addView(brightnessValue,
                new LinearLayout.LayoutParams(dp(72), -2));
        content.addView(brightnessLabelRow, new LinearLayout.LayoutParams(-1, dp(26)));

        SeekBar brightnessBar = new SeekBar(this);
        brightnessBar.setMax((ThemeJoystickLighting.MAX_BRIGHTNESS_PERCENT
                - ThemeJoystickLighting.MIN_BRIGHTNESS_PERCENT)
                / ThemeJoystickLighting.BRIGHTNESS_STEP_PERCENT);
        brightnessBar.setContentDescription(uiString(R.string.settings_joystick_lighting_brightness));
        int brightness = settingsJoystickBrightnessDraft == null
                ? ThemeJoystickLighting.getBrightnessPercent(this) : settingsJoystickBrightnessDraft;
        brightnessBar.setProgress((brightness - ThemeJoystickLighting.MIN_BRIGHTNESS_PERCENT)
                / ThemeJoystickLighting.BRIGHTNESS_STEP_PERCENT);
        styleSettingsSeekBar(brightnessBar);
        brightnessBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateJoystickBrightnessLabel(seekBar, brightnessValue);
                if (fromUser) {
                    settingsJoystickBrightnessDraft = joystickBrightnessPercent(seekBar);
                    updateAppearanceSaveState();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        updateJoystickBrightnessLabel(brightnessBar, brightnessValue);
        content.addView(brightnessBar, new LinearLayout.LayoutParams(-1, dp(42)));
        setJoystickBrightnessControlEnabled(brightnessBar, brightnessTitle,
                brightnessValue, joystickLighting.isChecked());
        joystickLighting.setOnCheckedChangeListener((button, checked) -> {
            settingsJoystickLightingDraft = checked;
            setJoystickBrightnessControlEnabled(
                    brightnessBar, brightnessTitle, brightnessValue, checked);
            updateAppearanceSaveState();
        });
    }

    private void addAppearanceHelp(LinearLayout content, int resource) {
        TextView help = text(uiString(resource), HeimdallUi.TYPE_META, MUTED, false);
        help.setPadding(0, 0, 0, dp(8));
        content.addView(help, new LinearLayout.LayoutParams(-1, -2));
    }

    private String appearanceLanguageLabel(String tag) {
        switch (tag) {
            case AppLanguageManager.LANGUAGE_SYSTEM:
                return uiString(R.string.language_system_default);
            case AppLanguageManager.LANGUAGE_ENGLISH:
                return uiString(R.string.language_english);
            case AppLanguageManager.LANGUAGE_SIMPLIFIED_CHINESE:
                return uiString(R.string.language_simplified_chinese);
            case AppLanguageManager.LANGUAGE_TRADITIONAL_CHINESE:
                return uiString(R.string.language_traditional_chinese);
            default:
                java.util.Locale locale = java.util.Locale.forLanguageTag(tag);
                return nonEmpty(locale.getDisplayName(locale), tag);
        }
    }

    private void populateAppearanceLanguageSettings(LinearLayout content) {
        TextView timing = text(uiString(R.string.appearance_language_applies), HeimdallUi.TYPE_META, MUTED, false);
        timing.setPadding(dp(5), 0, 0, dp(3));
        content.addView(timing, new LinearLayout.LayoutParams(-1, -2));
        String current = AppLanguageManager.currentLanguage(this);
        String[] tags = {AppLanguageManager.LANGUAGE_SYSTEM, AppLanguageManager.LANGUAGE_ENGLISH,
                AppLanguageManager.LANGUAGE_SIMPLIFIED_CHINESE, AppLanguageManager.LANGUAGE_TRADITIONAL_CHINESE};
        boolean listed = false;
        for (String tag : tags) {
            boolean active = tag.equals(current);
            addAppearanceLanguageChoice(content, tag, active);
            listed |= active;
        }
        if (!listed) addAppearanceLanguageChoice(content, current, true);
        addLanguagePackControls(content);
    }

    private void addAppearanceLanguageChoice(LinearLayout content, String tag, boolean active) {
        Button choice = LibraryPageUi.action(this, appearanceLanguageLabel(tag),
                () -> AppLanguageManager.setLanguage(this, tag));
        choice.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        choice.setPaddingRelative(dp(5), dp(3), dp(6), dp(3));
        choice.setMinHeight(dp(44));
        choice.setSingleLine(false);
        choice.setSelected(active);
        if (active) {
            choice.setTypeface(HeimdallUi.typeface(true));
            Drawable marker = getDrawable(R.drawable.ic_check).mutate();
            marker.setTint(HeimdallUi.accent(this));
            marker.setBounds(0, 0, dp(15), dp(15));
            choice.setCompoundDrawablesRelative(null, null, marker, null);
        }
        content.addView(choice, new LinearLayout.LayoutParams(-1, -2));
        content.addView(LibraryPageUi.divider(this));
    }

    private void showThemeEditor(CustomThemeStore.SavedTheme editing) {
        PanelOverlay[] holder = new PanelOverlay[1];
        String startingTheme = editing == null
                ? HeimdallUi.effectiveThemeId(this, settingsThemeDraft) : editing.id;
        ThemeEditorPanel panel = new ThemeEditorPanel(this, startingTheme, editing != null,
                () -> dismissPanelAnimated(holder[0]),
                recipe -> showCustomThemeSavePanel(recipe, editing, holder[0]));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        holder[0] = showPanelOverlay(panel, params, null);
    }

    private void showCustomThemeSavePanel(CustomThemeStore.Recipe recipe,
            CustomThemeStore.SavedTheme editing, PanelOverlay editor) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(16), dp(12), dp(16), dp(12));
        shell.setBackground(HeimdallUi.settingsContentPanel(this, HeimdallUi.RADIUS_PANEL));
        shell.addView(text(uiString(R.string.theme_preview_save_theme), 16, TEXT, true),
                new LinearLayout.LayoutParams(-1, dp(38)));
        EditText input = settingsEditText(editing == null ? "" : editing.name);
        input.setHint(uiString(R.string.theme_preview_name));
        input.setHintTextColor(HeimdallUi.mutedTextColor(this));
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setOnEditorActionListener((view, action, event) ->
                action == android.view.inputmethod.EditorInfo.IME_ACTION_DONE
                        && releaseTextInputFocusThen(null));
        input.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(CustomThemeStore.MAX_NAME_LENGTH)});
        shell.addView(input, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView help = text(uiString(editing == null ? R.string.theme_preview_save_hint
                : R.string.theme_preview_update_hint), 11, MUTED, false);
        help.setPadding(0, dp(8), 0, 0);
        shell.addView(help, new LinearLayout.LayoutParams(-1, -2));

        PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout actions = new LinearLayout(this);
        actions.setBaselineAligned(false);
        actions.addView(editorButton(uiString(R.string.common_cancel),
                () -> dismissPanelAnimated(holder[0])));
        Button save = editorButton(uiString(editing == null ? R.string.appearance_save_to_library
                : R.string.theme_preview_save_theme), () -> {});
        HeimdallUi.applyPrimaryActionButton(this, save);
        save.setOnClickListener(view -> {
            String name = input.getText().toString().trim();
            if (!CustomThemeStore.validName(name)) {
                input.setError(uiString(R.string.theme_preview_name_required));
                return;
            }
            save.setEnabled(false);
            CustomThemeStore.SavedTheme theme = editing == null ? CustomThemeStore.save(this, name, recipe)
                    : CustomThemeStore.update(this, editing.id, name, recipe);
            if (theme == null) {
                save.setEnabled(true);
                input.setError(uiString(R.string.theme_preview_save_failed));
                return;
            }
            dismissPanelAnimated(holder[0], () -> dismissPanelAnimated(editor, () -> {
                if (activeSettingsSection == SETTINGS_APPEARANCE) {
                    if (editing == null) {
                        settingsThemeDraft = theme.id;
                        settingsAppearanceTab = AppearanceSettingsView.MY_THEMES;
                    }
                    if (editing != null && theme.id.equals(HeimdallUi.theme(this))) {
                        applySelectedProfileTheme();
                        rebuildContent();
                    } else {
                        refreshSettingsContent();
                    }
                    if (editing == null && settingsAppearanceView != null) {
                        settingsAppearanceView.showThemeChoice(theme.id);
                    }
                }
                showDebugAction(uiString(editing == null ? R.string.theme_preview_saved
                        : R.string.theme_preview_updated));
            }));
        });
        actions.addView(save);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(56)));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(440), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        params.topMargin = dp(12);
        holder[0] = showPanelOverlay(shell, params, null);
        input.setSelection(input.length());
        requestPanelTextInput(holder[0], input);
    }

    private void confirmDeleteCustomTheme(CustomThemeStore.SavedTheme theme) {
        String base = uiString(ThemeRegistry.resolve(theme.recipe.baseId).definition.displayNameRes);
        showSettingsDecisionPanel(uiString(R.string.theme_preview_delete_title),
                uiString(R.string.theme_preview_delete_message, theme.name, base),
                null, null, uiString(R.string.common_delete), () -> {
                    boolean wasActive = theme.id.equals(HeimdallUi.theme(this));
                    if (!CustomThemeStore.delete(this, theme.id)) {
                        showDebugAction(uiString(R.string.theme_preview_delete_failed));
                        return;
                    }
                    if (theme.id.equals(settingsThemeDraft)) {
                        settingsThemeDraft = theme.recipe.baseId;
                    }
                    if (wasActive) {
                        applySelectedProfileTheme();
                        rebuildContent();
                    } else {
                        refreshSettingsContent();
                    }
                    showDebugAction(uiString(R.string.theme_preview_deleted));
                });
    }

    private String uiString(int resource, Object... args) {
        return UiText.string(this, resource, args);
    }

    private String uiQuantity(int resource, int count, Object... args) {
        return UiText.quantity(this, resource, count, args);
    }

    private void addLanguagePackControls(LinearLayout content) {
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        Button browse = editorButton(uiString(R.string.language_packs_open), () -> {
            if (!options.isEnabled()) return;
            options.setEnabled(false);
            options.removeAllViews();
            TextView status = text(uiString(R.string.language_packs_loading),
                    HeimdallUi.TYPE_META, MUTED, false);
            options.addView(status);
            LanguagePacks.browse(this, (entries, online) -> {
                if (!options.isAttachedToWindow() || isFinishing() || isDestroyed()) return;
                options.setEnabled(true);
                if (entries.isEmpty()) {
                    status.setText(uiString(online ? R.string.language_packs_empty
                            : R.string.language_packs_unavailable));
                    return;
                }
                status.setText(online ? "" : uiString(R.string.language_packs_offline));
                status.setVisibility(online ? View.GONE : View.VISIBLE);
                for (LanguagePack.Entry entry : entries) {
                    Button choice = editorButton(entry.label, () -> {
                        if (!options.isEnabled()) return;
                        options.setEnabled(false);
                        status.setVisibility(View.VISIBLE);
                        status.setText(uiString(R.string.language_pack_downloading, entry.label));
                        LanguagePacks.download(this, entry, installed -> {
                            if (!options.isAttachedToWindow() || isFinishing() || isDestroyed()) return;
                            options.setEnabled(true);
                            if (!installed) {
                                status.setText(uiString(R.string.language_pack_failed));
                            } else if (entry.tag.equals(AppLanguageManager.currentLanguage(this))) {
                                status.setText(uiString(R.string.language_pack_ready));
                            } else {
                                AppLanguageManager.setLanguage(this, entry.tag);
                            }
                        });
                    });
                    options.addView(choice, new LinearLayout.LayoutParams(-1, dp(48)));
                }
            });
        });
        content.addView(browse, new LinearLayout.LayoutParams(-1, dp(44)));
        content.addView(options, new LinearLayout.LayoutParams(-1, -2));
    }

    private void populateTouchpadSettingsContent(LinearLayout content) {
        touchpadSettingsController.populate(content);
    }

    private void populateInputSettingsContent(LinearLayout content) {
        boolean accessibilityReady = ThorAccessibilityService.isReady();
        InputBridge.AdvancedControlsState advancedState =
                InputBridge.advancedControlsState(this);
        boolean advancedReady = advancedState == InputBridge.AdvancedControlsState.READY;
        ThorDirectController.State directState = ThorDirectController.state(this);
        boolean directReady = directState == ThorDirectController.State.READY;
        boolean retryDirect = directState == ThorDirectController.State.UNAVAILABLE;

        ConnectionSettingsView connection = new ConnectionSettingsView(this);
        content.addView(connection, new LinearLayout.LayoutParams(-1, -2));
        connection.addSection(R.string.first_setup_advanced_controls_title,
                retryDirect && !advancedReady ? R.string.connection_advanced_unavailable_hint
                        : R.string.connection_advanced_feature_hint);
        connection.addRoute(R.string.connection_thor_direct, R.string.connection_thor_direct_hint,
                thorDirectStateLabel(directState),
                directReady ? HeimdallUi.SEMANTIC_SUCCESS
                        : retryDirect ? HeimdallUi.SEMANTIC_ERROR : HeimdallUi.SEMANTIC_NEUTRAL,
                thorDirectActionLabel(directState),
                directState != ThorDirectController.State.STARTING
                        && directState != ThorDirectController.State.UNSUPPORTED,
                retryDirect, () -> {
                    if (!directReady) {
                        handleThorDirectAction(directState);
                        return;
                    }
                    showSettingsDecisionPanel(uiString(R.string.connection_manage_direct),
                            uiString(R.string.connection_manage_direct_hint), null, null,
                            uiString(R.string.thor_direct_disable),
                            () -> handleThorDirectAction(directState));
                });
        connection.addRoute(R.string.connection_shizuku, ThorDirectController.isSupported()
                        ? R.string.connection_shizuku_route_hint
                        : R.string.connection_shizuku_device_hint,
                advancedControlsStateLabel(advancedState),
                advancedReady ? HeimdallUi.SEMANTIC_SUCCESS : HeimdallUi.SEMANTIC_NEUTRAL,
                advancedControlsActionLabel(advancedState),
                advancedState != InputBridge.AdvancedControlsState.PREPARING,
                false, () -> handleAdvancedControlsAction(advancedState));

        connection.addSection(R.string.connection_basic_touch, 0);
        connection.addRoute(R.string.connection_accessibility, R.string.connection_basic_touch_summary,
                accessibilityReady ? R.string.connection_state_ready
                        : R.string.connection_state_not_enabled,
                accessibilityReady ? HeimdallUi.SEMANTIC_SUCCESS : HeimdallUi.SEMANTIC_NEUTRAL,
                accessibilityReady ? R.string.connection_permission_settings : R.string.connection_enable,
                true, false, () -> {
                    showAction(uiString(accessibilityReady
                            ? R.string.connection_accessibility_manage
                            : R.string.connection_accessibility_enable));
                    InputBridge.openAccessibilitySettings(this);
                });

        connection.addDetailsToggle(showInputDiagnostics, () -> {
            showInputDiagnostics = !showInputDiagnostics;
            refreshSettingsContent();
        });
        if (showInputDiagnostics) populateInputTechnicalDetails(content, directReady);
    }

    private void populateInputTechnicalDetails(LinearLayout content, boolean directReady) {
        InputBackendDiagnostics.Snapshot diagnostics = InputBackendDiagnostics.inspect(this);
        NativeGamepadPath.Device nativeDevice = NativeGamepadPath.resolveDevice();
        boolean shizukuReady = ShizukuNativeController.isReady();
        boolean nativeReady = nativeDevice != null && (shizukuReady || directReady);

        addSettingsInfoCard(content, uiString(R.string.connection_current_route),
                uiString(R.string.connection_route_summary,
                        InputBridge.backendName(this),
                        directReady ? uiString(R.string.thor_direct_diagnostic_route)
                                : NativeGamepadPath.statusLabel(this, shizukuReady)),
                HeimdallUi.SEMANTIC_NEUTRAL);
        addSettingsInfoCard(content, uiString(R.string.connection_controller_device),
                NativeGamepadPath.debugLabel(this, shizukuReady)
                        + "\n" + (directReady
                                ? uiString(R.string.thor_direct_diagnostic_access)
                                : NativeGamepadPath.permissionHint(this, shizukuReady)),
                nativeReady ? HeimdallUi.SEMANTIC_NEUTRAL : HeimdallUi.SEMANTIC_WARNING);
        TextView diagnosticView = text(inputDiagnosticText(diagnostics), 11, TEXT, false);
        diagnosticView.setGravity(Gravity.TOP | Gravity.LEFT);
        diagnosticView.setPadding(dp(8), dp(6), dp(8), dp(6));
        diagnosticView.setBackground(HeimdallUi.insetPanel(this, 8));
        content.addView(diagnosticView, new LinearLayout.LayoutParams(-1, dp(124)));

        LinearLayout diagnosticRow = settingsActionRow(content);
        diagnosticRow.addView(editorButton(
                uiString(R.string.connection_refresh_details), () -> {
                    diagnosticView.setText(inputDiagnosticText(InputBackendDiagnostics.inspect(this)));
                    showDebugAction(uiString(R.string.connection_details_refreshed));
                }));
    }

    private int thorDirectStateLabel(ThorDirectController.State state) {
        switch (state) {
            case UNSUPPORTED: return R.string.connection_direct_unsupported;
            case STARTING: return R.string.thor_direct_state_starting;
            case READY: return R.string.connection_state_ready;
            case UNAVAILABLE: return R.string.thor_direct_unavailable;
            case DISABLED:
            default: return R.string.thor_direct_state_disabled;
        }
    }

    private int thorDirectActionLabel(ThorDirectController.State state) {
        switch (state) {
            case STARTING: return R.string.thor_direct_starting;
            case READY: return R.string.connection_manage_direct;
            case UNAVAILABLE: return R.string.connection_retry_direct;
            case UNSUPPORTED: return R.string.thor_direct_unavailable;
            case DISABLED:
            default: return R.string.thor_direct_enable;
        }
    }

    private void handleThorDirectAction(ThorDirectController.State state) {
        if (state == ThorDirectController.State.READY) {
            ThorDirectController.disable(this);
        } else if (state == ThorDirectController.State.DISABLED) {
            ThorDirectController.enable(this);
        } else if (state == ThorDirectController.State.UNAVAILABLE) {
            ThorDirectController.requestStart(this);
        }
        refreshConnectionCapabilitySurfaces();
    }

    private int advancedControlsStateLabel(InputBridge.AdvancedControlsState state) {
        switch (state) {
            case SHIZUKU_STOPPED:
                return R.string.connection_state_service_stopped;
            case AUTHORIZATION_REQUIRED:
                return R.string.connection_state_auth_pending;
            case AUTHORIZED:
                return R.string.connection_state_prepare_pending;
            case PREPARING:
                return R.string.connection_state_preparing;
            case READY:
            default:
                return R.string.connection_state_ready;
        }
    }

    private int advancedControlsActionLabel(InputBridge.AdvancedControlsState state) {
        switch (state) {
            case SHIZUKU_STOPPED:
                return R.string.connection_open_shizuku;
            case AUTHORIZATION_REQUIRED:
                return R.string.connection_authorize;
            case AUTHORIZED:
                return R.string.connection_prepare_advanced_controls;
            case PREPARING:
                return R.string.connection_preparing;
            case READY:
            default:
                return R.string.connection_shizuku_manage_permission;
        }
    }

    private void handleAdvancedControlsAction(InputBridge.AdvancedControlsState state) {
        switch (state) {
            case SHIZUKU_STOPPED:
                openShizukuManager(R.string.connection_shizuku_opened);
                return;
            case AUTHORIZATION_REQUIRED:
                if (ShizukuNativeController.requestPermission()) {
                    showAction(uiString(R.string.connection_shizuku_request_sent));
                } else {
                    openShizukuManager(R.string.connection_shizuku_open_for_permission);
                }
                refreshConnectionCapabilitySurfaces();
                return;
            case AUTHORIZED:
                if (!InputBridge.enableAdvancedControls(this)) {
                    showErrorAction(uiString(R.string.connection_advanced_enable_failed));
                    return;
                }
                if (ShizukuNativeController.requestServiceBinding(this)) {
                    showAction(uiString(ShizukuNativeController.isServiceBound()
                            ? R.string.connection_advanced_ready
                            : R.string.connection_advanced_preparing));
                } else {
                    showErrorAction(uiString(R.string.connection_advanced_prepare_failed));
                }
                refreshConnectionCapabilitySurfaces();
                return;
            case PREPARING:
                refreshConnectionCapabilitySurfaces();
                return;
            case READY:
            default:
                openShizukuManager(R.string.connection_shizuku_opened);
        }
    }

    private void openShizukuManager(int successMessageRes) {
        if (ShizukuNativeController.openManager(this)) {
            showAction(uiString(successMessageRes));
        } else {
            showErrorAction(uiString(R.string.connection_shizuku_app_missing));
        }
    }

    private void populateDiagnosticsSettingsContent(LinearLayout content) {
        addSettingsInfoCard(content, uiString(R.string.diagnostics_last_exit),
                HeimdallStabilityDiagnostics.previousExitSummary(this),
                HeimdallUi.SEMANTIC_NEUTRAL);
        addSettingsLabel(content, uiString(R.string.diagnostics_export_title));
        addSettingsHelp(content, uiString(R.string.diagnostics_export_help));
        addSettingsHelp(content, uiString(R.string.diagnostics_privacy_help));
        LinearLayout row = settingsActionRow(content);
        row.addView(editorButton(uiString(R.string.diagnostics_export_action),
                this::requestDiagnosticExport));
    }

    private void requestDiagnosticExport() {
        String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
                .format(new Date());
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, "heimdall-diagnostics-" + timestamp + ".txt");
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_DIAGNOSTIC_EXPORT);
        } catch (Exception error) {
            showErrorAction(uiString(R.string.diagnostics_export_picker_error));
        }
    }

    private void writeDiagnosticReport(Uri uri) {
        showAction(uiString(R.string.diagnostics_export_preparing));
        new Thread(() -> {
            boolean success = false;
            try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                if (output != null) {
                    output.write(stabilityDiagnostics.buildReport(this)
                            .getBytes(StandardCharsets.UTF_8));
                    output.flush();
                    success = true;
                }
            } catch (Exception error) {
                android.util.Log.w(HeimdallStabilityDiagnostics.TAG,
                        "diagnostic export failed", error);
            }
            boolean exported = success;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    if (exported) {
                        showAction(uiString(R.string.diagnostics_export_complete));
                    } else {
                        showErrorAction(uiString(R.string.diagnostics_export_error));
                    }
                }
            });
        }, "heimdall-diagnostic-export").start();
    }

    private void populateProfileSettingsContent(LinearLayout content) {
        if (settingsProfilePackageDraft == null) {
            settingsProfilePackageDraft = nonEmpty(selectedProfile.packageHint, "");
        }
        if (settingsGameContextBindingDraft == null) {
            settingsGameContextBindingDraft = selectedProfile.safeGameContextBinding().copy();
        }

        LinearLayout overview = addSettingsColumn(content);
        LinearLayout editor = addSettingsColumn(content);
        LinearLayout binding = addSettingsColumn(content);
        LinearLayout data = addSettingsColumn(content);
        LinearLayout[] views = {overview, editor, binding, data};
        TextView bindingSummary = LibraryPageUi.label(this, "", HeimdallUi.TYPE_HELP, false);
        bindingSummary.setTextColor(HeimdallUi.mutedTextColor(this));
        bindingSummary.setMaxLines(2);
        bindingSummary.setEllipsize(TextUtils.TruncateAt.END);

        java.util.function.IntConsumer open = index -> runAfterTextInputFocusRelease(() -> {
            settingsProfileView = index;
            renderProfileSettingsView(views, bindingSummary);
            if (settingsContentScroll != null) settingsContentScroll.scrollTo(0, 0);
        });
        addSettingsOverviewHeading(overview, uiString(R.string.settings_category_profile_center),
                uiString(R.string.profile_quick_switch_title), this::showProfileQuickPicker, false);
        addCurrentProfileSummary(overview, () -> open.accept(PROFILE_EDIT));
        addCommunityProfileSettingsEntry(overview);

        addSettingsSectionLabel(overview, R.string.settings_profile_binding_group);
        LinearLayout bindingRow = new LinearLayout(this);
        bindingRow.setGravity(Gravity.CENTER_VERTICAL);
        bindingRow.setMinimumHeight(dp(44));
        bindingSummary.setPadding(dp(3), 0, dp(6), 0);
        bindingRow.addView(bindingSummary, new LinearLayout.LayoutParams(0, -2, 1));
        Button bindingButton = LibraryPageUi.action(this,
                uiString(R.string.settings_profile_manage_binding), () -> open.accept(PROFILE_BINDING));
        bindingRow.addView(bindingButton, new LinearLayout.LayoutParams(-2, dp(42)));
        overview.addView(bindingRow, new LinearLayout.LayoutParams(-1, -2));
        overview.addView(LibraryPageUi.divider(this));
        SettingsSwitch autoSwitchInput = new SettingsSwitch(this);
        autoSwitchInput.setText(uiString(R.string.settings_profile_switch_summary));
        autoSwitchInput.setChecked(settingsAutoSwitchDraft == null
                ? ForegroundAppTracker.isEnabled(this) : settingsAutoSwitchDraft);
        autoSwitchInput.setOnCheckedChangeListener((button, checked) ->
                settingsAutoSwitchDraft = checked);
        overview.addView(autoSwitchInput, new LinearLayout.LayoutParams(-1, -2));
        addSettingsSectionLabel(overview, R.string.settings_profile_management);
        overview.addView(LibraryPageUi.row(this, R.drawable.ic_add,
                uiString(R.string.settings_profile_add_import), "",
                this::showProfileCreateImportActions, null));
        overview.addView(LibraryPageUi.divider(this));
        overview.addView(LibraryPageUi.row(this, R.drawable.ic_profile,
                uiString(R.string.settings_profile_data), "",
                () -> open.accept(PROFILE_DATA), null));

        addSettingsOverviewHeading(editor, uiString(R.string.settings_profile_edit),
                uiString(R.string.common_back), () -> open.accept(PROFILE_OVERVIEW), false);
        addProfileIdentityEditor(editor);
        addSettingsOverviewHeading(binding, uiString(R.string.settings_profile_manage_binding),
                uiString(R.string.common_back), () -> open.accept(PROFILE_OVERVIEW), false);
        addProfileBindingEditor(binding);
        addSettingsOverviewHeading(data, uiString(R.string.settings_profile_data),
                uiString(R.string.common_back), () -> open.accept(PROFILE_OVERVIEW), false);
        LinearLayout exportRow = settingsActionRow(data);
        exportRow.addView(editorButton(uiString(R.string.profile_export),
                this::showProfileExportDialog));
        addSettingsSectionLabel(data, R.string.profile_list);
        for (int i = 0; i < profiles.size(); i++) {
            data.addView(settingsProfileRow(profiles.get(i), i));
        }
        addProfileSnapshotSettings(data);
        renderProfileSettingsView(views, bindingSummary);
    }

    private void renderProfileSettingsView(LinearLayout[] views, TextView bindingSummary) {
        for (int i = 0; i < views.length; i++) {
            views[i].setVisibility(settingsProfileView == i ? View.VISIBLE : View.GONE);
        }
        GameContextBinding binding = settingsGameContextBindingDraft;
        bindingSummary.setText(binding.isBound()
                ? profileGameContextBindingSummary(binding) : profilePackageDraftLabel());
    }

    private void addCurrentProfileSummary(LinearLayout parent, Runnable edit) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ProfileIconView icon = new ProfileIconView(this);
        icon.setProfile(selectedProfile);
        row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1);
        copyParams.setMarginStart(dp(9));
        row.addView(copy, copyParams);
        TextView label = LibraryPageUi.label(this,
                uiString(R.string.settings_group_current_profile), HeimdallUi.TYPE_META, false);
        label.setTextColor(HeimdallUi.mutedTextColor(this));
        copy.addView(label);
        TextView name = LibraryPageUi.label(this, nonEmpty(selectedProfile.name,
                uiString(R.string.common_profile_fallback)), HeimdallUi.TYPE_EDITOR_TITLE, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(name);

        Button editButton = settingsOverviewAction(uiString(R.string.settings_profile_edit), edit, true);
        row.addView(editButton, new LinearLayout.LayoutParams(-2, dp(40)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(3), 0, dp(6));
        parent.addView(row, params);
    }

    private void showProfileCreateImportActions() {
        showLibraryActions(uiString(R.string.settings_profile_add_import),
                new int[] { R.string.profile_create, R.string.profile_import },
                () -> {
                    addBlankProfile();
                    rebuildContent();
                }, () -> showProfileImportDialog(null));
    }

    private void addProfileIdentityEditor(LinearLayout content) {
        addSettingsLabel(content, uiString(R.string.profile_name));

        settingsProfileNameInput = settingsEditText(selectedProfile.name);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, dp(42));
        nameParams.setMargins(0, 0, 0, dp(8));
        content.addView(settingsProfileNameInput, nameParams);

    }

    private void addProfileBindingEditor(LinearLayout content) {
        ThorAccessibilityService detectionService = ThorAccessibilityService.getInstance();
        if (detectionService != null && ForegroundAppTracker.isEnabled(this)) {
            detectionService.refreshForegroundApp();
        }
        ForegroundAppTracker.Snapshot observed = ForegroundAppTracker.latest();
        addSettingsInfoCard(content,
                uiString(R.string.profile_upper_screen_binding),
                profileDetectionSummary(observed),
                observed == null ? HeimdallUi.SEMANTIC_WARNING : HeimdallUi.SEMANTIC_SUCCESS);
        LinearLayout detectionActions = settingsActionRow(content);
        detectionActions.addView(editorButton(showProfileDetectionDetails
                ? uiString(R.string.profile_collapse_recognition_details)
                : uiString(R.string.profile_recognition_details),
                this::toggleProfileDetectionDetails));
        if (showProfileDetectionDetails) {
            addSettingsInfoCard(content,
                    uiString(R.string.profile_recognition_details),
                    profileDetectionText(observed), HeimdallUi.SEMANTIC_NEUTRAL);
        }

        settingsProfileAppStatus = addSettingsInfoCard(content,
                uiString(R.string.profile_associated_game),
                profilePackageDraftLabel(), HeimdallUi.SEMANTIC_NEUTRAL);

        LinearLayout recentAppRow = settingsActionRow(content);
        recentAppRow.addView(editorButton(uiString(R.string.profile_choose_recent_app), () ->
                showRecentAppPicker()));
        recentAppRow.addView(editorButton(uiString(R.string.profile_clear_app_binding), () ->
                setProfilePackageDraft("")));

        addSettingsLabel(content, uiString(R.string.profile_game_context));
        GameContextSnapshot detectedGame = GameContextTracker.latest();
        settingsDetectedGameStatus = addSettingsInfoCard(content,
                uiString(R.string.profile_current_game),
                profileCurrentGameSummary(detectedGame),
                HeimdallUi.SEMANTIC_NEUTRAL);
        TextView gameContextStatus = addSettingsInfoCard(content,
                uiString(R.string.profile_game_context_binding),
                profileGameContextBindingSummary(settingsGameContextBindingDraft),
                settingsGameContextBindingDraft.isBound()
                        ? HeimdallUi.SEMANTIC_SUCCESS : HeimdallUi.SEMANTIC_NEUTRAL);
        LinearLayout gameContextActions = settingsActionRow(content);
        final Button[] clearGameContext = new Button[1];
        gameContextActions.addView(editorButton(
                uiString(R.string.profile_bind_current_game), () -> {
            if (!ForegroundAppTracker.isEnabled(this)) {
                showErrorAction(uiString(
                        R.string.profile_game_detection_requires_app_awareness));
                return;
            }
            if (!gameContextRouteAvailable()) {
                showErrorAction(uiString(gameContextConnectionRequiredMessage()));
                return;
            }
            GameContextSnapshot current = GameContextTracker.latest();
            if (current.state != GameContextSnapshot.State.ACTIVE) {
                showErrorAction(uiString(R.string.profile_current_game_unavailable));
                return;
            }
            GameContextBinding binding = new GameContextBinding();
            binding.kind = current.kind;
            binding.identityKey = current.identityKey;
            binding.label = current.label;
            settingsGameContextBindingDraft = binding;
            setProfilePackageDraft(current.packageName);
            updateProfileGameContextStatus(gameContextStatus, binding);
            if (clearGameContext[0] != null) clearGameContext[0].setEnabled(true);
            showAction(uiString(R.string.profile_game_bound_draft, binding.label));
        }));
        settingsBindPlatformButton = editorButton(
                uiString(R.string.profile_bind_current_platform), () -> {
            if (!ForegroundAppTracker.isEnabled(this)) {
                showErrorAction(uiString(
                        R.string.profile_game_detection_requires_app_awareness));
                return;
            }
            if (!gameContextRouteAvailable()) {
                showErrorAction(uiString(gameContextConnectionRequiredMessage()));
                return;
            }
            GameContextSnapshot current = GameContextTracker.latest();
            if (!current.hasPlatformIdentity()) {
                showErrorAction(uiString(R.string.profile_current_platform_unavailable));
                return;
            }
            GameContextBinding binding = new GameContextBinding();
            binding.kind = current.platformKind;
            binding.identityKey = current.platformIdentityKey;
            binding.label = current.platformLabel;
            settingsGameContextBindingDraft = binding;
            setProfilePackageDraft(current.packageName);
            updateProfileGameContextStatus(gameContextStatus, binding);
            if (clearGameContext[0] != null) clearGameContext[0].setEnabled(true);
            showAction(uiString(R.string.profile_platform_bound_draft, binding.label));
        });
        settingsBindPlatformButton.setEnabled(detectedGame.hasPlatformIdentity());
        clearGameContext[0] = editorButton(
                uiString(R.string.profile_clear_game_binding), () -> {
            settingsGameContextBindingDraft = new GameContextBinding();
            updateProfileGameContextStatus(gameContextStatus,
                    settingsGameContextBindingDraft);
            clearGameContext[0].setEnabled(false);
            showAction(uiString(R.string.profile_game_binding_cleared_draft));
        });
        clearGameContext[0].setEnabled(settingsGameContextBindingDraft.isBound());
        gameContextActions.addView(clearGameContext[0]);
        LinearLayout platformContextActions = settingsActionRow(content);
        platformContextActions.addView(settingsBindPlatformButton);

        settingsProfileDefaultInput = new SettingsSwitch(this);
        settingsProfileDefaultInput.setText(uiString(R.string.profile_default_for_app));
        settingsProfileDefaultInput.setChecked(selectedProfile.defaultForPackage);
        content.addView(settingsProfileDefaultInput, new LinearLayout.LayoutParams(-1, -2));

        settingsDesktopProfileInput = new SettingsSwitch(this);
        UiText.setText(settingsDesktopProfileInput, R.string.profile_use_as_desktop);
        settingsDesktopProfileInput.setChecked(selectedProfile.safeProfileId().equals(
                ProfileStore.loadDesktopProfileId(this)));
        content.addView(settingsDesktopProfileInput, new LinearLayout.LayoutParams(-1, -2));
        addSettingsHelp(content, uiString(R.string.profile_desktop_help));

        addSettingsHelp(content, uiString(R.string.profile_binding_help));

    }

    private LinearLayout addSettingsColumn(LinearLayout parent) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        parent.addView(column, new LinearLayout.LayoutParams(-1, -2));
        return column;
    }

    private void addSettingsOverviewHeading(LinearLayout content, String title, String label,
            Runnable action, boolean primary) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = LibraryPageUi.label(this, title, HeimdallUi.TYPE_EDITOR_TITLE, true);
        row.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        if (action != null) {
            row.addView(settingsOverviewAction(label, action, primary),
                    new LinearLayout.LayoutParams(-2, dp(40)));
        } else if (label != null) {
            TextView subtitle = LibraryPageUi.label(this, label, HeimdallUi.TYPE_META, false);
            subtitle.setTextColor(HeimdallUi.mutedTextColor(this));
            row.addView(subtitle, new LinearLayout.LayoutParams(-2, -2));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(4));
        row.setMinimumHeight(dp(35));
        content.addView(row, params);
    }

    private Button settingsOverviewAction(String label, Runnable action, boolean primary) {
        Button button = LibraryPageUi.action(this, label, action);
        if (primary) HeimdallUi.applyPrimaryActionButton(this, button);
        return button;
    }

    private void addSettingsSectionLabel(LinearLayout content, int label) {
        TextView text = LibraryPageUi.label(this, uiString(label), HeimdallUi.TYPE_HELP, true);
        text.setTextColor(HeimdallUi.mutedTextColor(this));
        text.setPadding(dp(3), dp(7), 0, dp(3));
        content.addView(text, new LinearLayout.LayoutParams(-1, -2));
    }


    private void addCommunityProfileSettingsEntry(LinearLayout content) {
        LinearLayout entry = new LinearLayout(this);
        settingsCommunityProfileEntry = entry;
        entry.setOrientation(LinearLayout.HORIZONTAL);
        entry.setGravity(Gravity.CENTER_VERTICAL);
        entry.setPadding(dp(10), dp(8), dp(9), dp(8));
        entry.setMinimumHeight(dp(61));
        entry.setClickable(true);
        entry.setFocusable(true);
        entry.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_BUTTON, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.LIST_CONTROL,
                        HeimdallUi.RADIUS_BUTTON, 1));
        entry.setOnClickListener(view -> showCommunityProfiles());

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_community_profiles);
        icon.setColorFilter(HeimdallUi.accent(this));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        entry.addView(icon, new LinearLayout.LayoutParams(dp(27), dp(27)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1);
        copyParams.setMargins(dp(8), 0, dp(4), 0);
        entry.addView(copy, copyParams);

        String title = uiString(R.string.settings_profile_featured_title);
        String summary = uiString(R.string.settings_profile_featured_summary);
        TextView titleView = text(title, 14, TEXT, true);
        titleView.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        titleView.setSingleLine(true);
        copy.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

        TextView summaryView = text(summary, 11, MUTED, false);
        summaryView.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        summaryView.setSingleLine(false);
        summaryView.setMaxLines(2);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(-1, -2);
        summaryParams.setMargins(0, dp(2), 0, 0);
        copy.addView(summaryView, summaryParams);

        settingsCommunityProfileCount = text("", 11, MUTED, false);
        settingsCommunityProfileCount.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        settingsCommunityProfileCount.setSingleLine(true);
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(-1, -2);
        countParams.setMargins(0, dp(3), 0, 0);
        copy.addView(settingsCommunityProfileCount, countParams);

        TextView browse = LibraryPageUi.label(this, uiString(R.string.settings_profile_browse),
                HeimdallUi.TYPE_HELP, true);
        browse.setTextColor(HeimdallUi.accent(this));
        entry.addView(browse, new LinearLayout.LayoutParams(-2, -2));

        ImageView arrow = new ImageView(this);
        arrow.setImageResource(R.drawable.ic_chevron_forward);
        arrow.setColorFilter(HeimdallUi.mutedTextColor(this));
        arrow.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        entry.addView(arrow, new LinearLayout.LayoutParams(dp(13), dp(24)));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(2), 0, dp(5));
        content.addView(entry, params);
        renderCommunityProfileSummary();
        loadCommunityProfileSummaryIfNeeded();
    }

    private void loadCommunityProfileSummaryIfNeeded() {
        if (communityProfileSummaryLoaded || pendingCommunityProfileSummary != null) {
            return;
        }
        final CommunityProfileRepository.Request[] holder =
                new CommunityProfileRepository.Request[1];
        holder[0] = CommunityProfileRepository.loadCatalogAsync(this,
                BuildConfig.COMMUNITY_PROFILE_CATALOG_URL,
                new CommunityProfileRepository.CatalogCallback() {
                    @Override
                    public void onCatalog(CommunityProfileCatalog catalog,
                            boolean cached, long fetchedAt) {
                        if (pendingCommunityProfileSummary != holder[0]) {
                            return;
                        }
                        communityProfileSummaryCount = catalog.profiles.size();
                        if (!cached) {
                            communityProfileSummaryLoaded = true;
                            pendingCommunityProfileSummary = null;
                        }
                        renderCommunityProfileSummary();
                    }

                    @Override
                    public void onFailure(boolean cachedAvailable, String detail) {
                        if (pendingCommunityProfileSummary != holder[0]) {
                            return;
                        }
                        communityProfileSummaryLoaded = true;
                        pendingCommunityProfileSummary = null;
                        renderCommunityProfileSummary();
                    }
                });
        pendingCommunityProfileSummary = holder[0];
    }

    private void renderCommunityProfileSummary() {
        if (settingsCommunityProfileCount == null || settingsCommunityProfileEntry == null) {
            return;
        }
        String countText;
        if (communityProfileSummaryCount >= 0) {
            countText = uiQuantity(
                    R.plurals.community_profiles_featured_count,
                    communityProfileSummaryCount, communityProfileSummaryCount);
            settingsCommunityProfileCount.setTextColor(HeimdallUi.accent(this));
        } else if (communityProfileSummaryLoaded) {
            countText = uiString(R.string.community_profiles_count_unavailable);
            settingsCommunityProfileCount.setTextColor(HeimdallUi.mutedTextColor(this));
        } else {
            countText = uiString(R.string.community_profiles_count_loading);
            settingsCommunityProfileCount.setTextColor(HeimdallUi.mutedTextColor(this));
        }
        settingsCommunityProfileCount.setText(countText);
        settingsCommunityProfileEntry.setContentDescription(
                uiString(R.string.settings_profile_featured_title) + ". "
                        + uiString(R.string.settings_profile_featured_summary) + " "
                        + countText);
    }

    private void cancelCommunityProfileSummary() {
        if (pendingCommunityProfileSummary != null) {
            pendingCommunityProfileSummary.cancel();
            pendingCommunityProfileSummary = null;
        }
    }

    private void toggleProfileDetectionDetails() {
        String name = settingsProfileNameInput == null ? null
                : settingsProfileNameInput.getText().toString();
        Boolean defaultForPackage = settingsProfileDefaultInput == null ? null
                : settingsProfileDefaultInput.isChecked();
        Boolean desktopProfile = settingsDesktopProfileInput == null ? null
                : settingsDesktopProfileInput.isChecked();
        showProfileDetectionDetails = !showProfileDetectionDetails;
        refreshSettingsContent();
        if (name != null && settingsProfileNameInput != null) {
            settingsProfileNameInput.setText(name);
        }
        if (defaultForPackage != null && settingsProfileDefaultInput != null) {
            settingsProfileDefaultInput.setChecked(defaultForPackage);
        }
        if (desktopProfile != null && settingsDesktopProfileInput != null) {
            settingsDesktopProfileInput.setChecked(desktopProfile);
        }
    }

    private View settingsProfileRow(GameProfile profile, int index) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, 0);

        boolean selected = index == selectedProfileIndex;
        Button switchButton = actionButton((selected ? "\u25cf " : "\u25cb ")
                + nonEmpty(profile.name, "Profile"), () -> selectProfile(index));
        switchButton.setTextSize(13);
        switchButton.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        switchButton.setSingleLine(true);
        switchButton.setEllipsize(android.text.TextUtils.TruncateAt.END);
        switchButton.setPadding(dp(12), 0, dp(12), 0);
        switchButton.setTextColor(selected ? HeimdallUi.accent(this) : HeimdallUi.textColor(this));
        HeimdallUi.applyChoiceButton(this, switchButton, selected);
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        switchParams.setMargins(0, dp(5), dp(6), dp(5));
        row.addView(switchButton, switchParams);

        Button copyButton = compactButton(uiString(R.string.common_copy), () -> {
            addProfileFrom(profile);
            rebuildContent();
        });
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(dp(58), dp(48));
        copyParams.setMargins(0, dp(5), dp(4), dp(5));
        row.addView(copyButton, copyParams);

        Button deleteButton = compactButton(uiString(R.string.common_delete),
                () -> confirmDeleteProfile(index));
        deleteButton.setEnabled(profiles.size() > 1);
        deleteButton.setAlpha(deleteButton.isEnabled() ? 1f : 0.45f);
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(58), dp(48));
        deleteParams.setMargins(0, dp(5), 0, dp(5));
        row.addView(deleteButton, deleteParams);

        return row;
    }

    private void confirmDeleteProfile(int index) {
        if (profiles.size() <= 1) {
            showErrorAction(uiString(R.string.profile_keep_one));
            return;
        }
        if (index < 0 || index >= profiles.size()) {
            return;
        }
        String name = nonEmpty(profiles.get(index).name,
                uiString(R.string.common_profile_fallback));
        showSettingsDecisionPanel(uiString(R.string.profile_delete_title),
                uiString(R.string.profile_delete_message, name),
                null, null, uiString(R.string.common_delete), () -> {
                    deleteProfile(index);
                    refreshSettingsContent();
                });
    }

    private void addProfileSnapshotSettings(LinearLayout content) {
        List<ProfileSnapshotStore.SnapshotInfo> snapshots =
                ProfileSnapshotStore.listSnapshots(this);
        String body = uiString(R.string.profile_backup_summary,
                uiQuantity(R.plurals.restore_point_count,
                        snapshots.size(), snapshots.size()));
        addSettingsInfoCard(content, uiString(R.string.profile_backup_restore), body,
                snapshots.isEmpty() ? HeimdallUi.SEMANTIC_WARNING : HeimdallUi.SEMANTIC_SUCCESS);

        if (snapshots.isEmpty()) {
            addSettingsHelp(content, uiString(R.string.profile_no_restore_points));
            return;
        }
        for (ProfileSnapshotStore.SnapshotInfo snapshot : snapshots) {
            content.addView(settingsProfileSnapshotRow(snapshot));
        }
    }

    private View settingsProfileSnapshotRow(ProfileSnapshotStore.SnapshotInfo snapshot) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                .format(new Date(snapshot.createdAt));
        String subtitle = snapshot.readable
                ? uiQuantity(R.plurals.profile_count,
                        snapshot.profileCount, snapshot.profileCount)
                : uiString(R.string.profile_snapshot_raw_only);
        LinearLayout summary = new LinearLayout(this);
        summary.setOrientation(LinearLayout.VERTICAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(dp(12), 0, dp(12), 0);
        summary.setBackground(HeimdallUi.fieldPanel(this, 9));
        TextView summaryTitle = text(snapshotReasonLabel(snapshot.reason) + "  " + timestamp,
                12, TEXT, true);
        summary.addView(summaryTitle, new LinearLayout.LayoutParams(-1, dp(26)));
        TextView summarySubtitle = text(subtitle, 11, MUTED, false);
        summary.addView(summarySubtitle, new LinearLayout.LayoutParams(-1, dp(22)));
        summary.setAlpha(snapshot.readable ? 1f : 0.55f);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(0, dp(58), 1);
        summaryParams.setMargins(0, dp(5), dp(6), dp(5));
        row.addView(summary, summaryParams);

        Button restore = compactButton(uiString(R.string.common_restore),
                () -> confirmRestoreProfileSnapshot(snapshot));
        restore.setEnabled(snapshot.readable);
        restore.setAlpha(snapshot.readable ? 1f : 0.45f);
        LinearLayout.LayoutParams restoreParams = new LinearLayout.LayoutParams(dp(58), dp(48));
        restoreParams.setMargins(0, dp(10), 0, dp(10));
        row.addView(restore, restoreParams);
        return row;
    }

    private String snapshotReasonLabel(String reason) {
        if (ProfileSnapshotStore.REASON_DELETE.equals(reason)) {
            return uiString(R.string.profile_snapshot_before_delete);
        }
        if (ProfileSnapshotStore.REASON_REPLACE_ALL.equals(reason)) {
            return uiString(R.string.profile_snapshot_before_replace);
        }
        if (ProfileSnapshotStore.REASON_RESTORE.equals(reason)) {
            return uiString(R.string.profile_snapshot_before_restore);
        }
        if (ProfileSnapshotStore.REASON_SANITIZE.equals(reason)) {
            return uiString(R.string.profile_snapshot_before_repair);
        }
        return uiString(R.string.profile_snapshot_original_protection);
    }

    private void confirmRestoreProfileSnapshot(ProfileSnapshotStore.SnapshotInfo snapshot) {
        if (snapshot == null || !snapshot.readable) {
            showErrorAction(uiString(R.string.profile_snapshot_incomplete));
            return;
        }
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                .format(new Date(snapshot.createdAt));
        showSettingsDecisionPanel(uiString(R.string.profile_restore_title),
                uiString(R.string.profile_restore_message,
                        snapshotReasonLabel(snapshot.reason) + "  " + timestamp,
                        uiQuantity(R.plurals.profile_count,
                                snapshot.profileCount, snapshot.profileCount),
                        uiQuantity(R.plurals.profile_count,
                                profiles.size(), profiles.size())),
                null, null, uiString(R.string.common_restore),
                () -> restoreProfileSnapshot(snapshot));
    }

    private void restoreProfileSnapshot(ProfileSnapshotStore.SnapshotInfo snapshot) {
        List<GameProfile> restored;
        try {
            restored = ProfileSnapshotStore.readSnapshot(this, snapshot);
        } catch (Exception ex) {
            showErrorAction(uiString(R.string.profile_restore_read_failed));
            return;
        }
        if (!protectProfilesBefore(ProfileSnapshotStore.REASON_RESTORE)) {
            return;
        }
        profiles.clear();
        profiles.addAll(restored);
        selectedProfileIndex = Math.max(0,
                Math.min(snapshot.selectedIndex, profiles.size() - 1));
        finishProfileImport(uiString(R.string.profile_snapshot_restored,
                uiQuantity(R.plurals.profile_count,
                        restored.size(), restored.size())));
    }

    private PortalSettingsDraft ensurePortalSettingsDraft() {
        if (portalSettingsDraft == null || !portalSettingsDraft.belongsTo(selectedProfile)) {
            portalSettingsDraft = new PortalSettingsDraft(selectedProfile);
        }
        return portalSettingsDraft;
    }

    private boolean isShowingPortalSettings() {
        return activeScreen == SCREEN_SETTINGS && activeSettingsSection == SETTINGS_MAGNIFIER
                && portalSettingsDraft != null && portalSettingsDraft.belongsTo(selectedProfile);
    }

    private boolean portalSettingsCaptureBusy() {
        return pendingMagnifierRegionUsesSettingsDraft
                || pendingMagnifierRegionAfterProjectionUsesSettingsDraft;
    }

    private void refreshPortalSettings() {
        if (isShowingPortalSettings() && portalSettingsView != null) {
            portalSettingsView.refresh(InputBridge.portalInteractiveReady(this), portalSettingsCaptureBusy());
        }
    }

    private void clearPortalSettings() {
        if (pendingMagnifierRegionAfterProjectionUsesSettingsDraft) {
            clearPendingMagnifierRegionAfterProjection();
            pendingMagnifierProjectionItem = null;
        }
        if (pendingMagnifierRegionUsesSettingsDraft) cancelMagnifierRegionCapture();
        portalSettingsDraft = null;
        portalSettingsView = null;
        returnToPortalFromConnection = false;
    }

    private boolean confirmDiscardPortalSettings(Runnable afterDiscard) {
        if (portalSettingsDraft == null || !portalSettingsDraft.hasChanges(selectedProfile)) return false;
        showSettingsDecisionPanel(uiString(R.string.portal_settings_leave_title),
                uiString(R.string.portal_settings_leave_hint), null, null,
                uiString(R.string.portal_settings_leave_discard), () -> {
                    clearPortalSettings();
                    afterDiscard.run();
                });
        return true;
    }

    private void openLayoutFromPortalSettings() {
        if (!isShowingPortalSettings() || portalSettingsDraft.selected() != null) return;
        clearPortalSettings();
        editableWidgetLayout();
        activeScreen = SCREEN_MAIN;
        rebuildContent();
        showWidgetGridEditor();
    }

    private void savePortalSettings() {
        if (!isShowingPortalSettings() || portalSettingsCaptureBusy()
                || !portalSettingsDraft.hasChanges(selectedProfile)) return;
        for (PortalSettingsDraft.Entry entry : portalSettingsDraft.entries()) {
            if (entry.touched != 0 && portalSettingsDraft.savedItem(selectedProfile, entry) == null) {
                showErrorAction(uiString(R.string.portal_settings_layout_changed));
                return;
            }
        }
        boolean rebuild = false;
        for (PortalSettingsDraft.Entry entry : portalSettingsDraft.entries()) {
            WidgetLayout.Item target = portalSettingsDraft.savedItem(selectedProfile, entry);
            int changes = entry.dirtyMask(target);
            if (changes != 0) rebuild |= applyPortalSettings(target, entry, changes);
            entry.touched = 0;
        }
        ProfileStore.saveProfiles(this, profiles);
        showAction(uiString(R.string.settings_section_saved, settingsSectionTitle()));
        if (rebuild) rebuildContent();
        else refreshPortalSettings();
    }

    private boolean applyPortalSettings(WidgetLayout.Item target, PortalSettingsDraft.Entry entry,
            int changes) {
        entry.copyTo(target, changes);
        mirrorMagnifierIntoEquivalentDraft(target);
        boolean fpsChanged = (changes & PortalSettingsDraft.FPS) != 0;
        boolean shapeChanged = (changes & PortalSettingsDraft.SHAPE) != 0;
        boolean modeChanged = (changes & PortalSettingsDraft.MODE) != 0;
        boolean renderChanged = (changes & (PortalSettingsDraft.REGION
                | PortalSettingsDraft.ZOOM | PortalSettingsDraft.SHAPE)) != 0;

        if ((shapeChanged || modeChanged)
                && (WidgetLayout.isInteractiveMagnifier(target) || WidgetLayout.isCircularMagnifier(target))
                && UpperScreenProjectionService.isPortalFrozen(target.itemId)) {
            UpperScreenProjectionService.setPortalFrozen(target.itemId, false);
        }
        if (renderChanged) {
            applyMagnifierRegionRuntime(target);
        } else if (fpsChanged) {
            if (UpperScreenProjectionService.isMultiPortalMode()) {
                UpperScreenProjectionService.updatePortalFps(target.itemId, target.magnifierFps);
            } else {
                UpperScreenProjectionService.setFrameRate(target.magnifierFps);
            }
        }
        if (modeChanged) InputBridge.cancelPortalTouch(this);
        return shapeChanged || modeChanged;
    }

    private void mirrorMagnifierIntoEquivalentDraft(WidgetLayout.Item profileItem) {
        WidgetLayout.Item draftItem = equivalentDraftWidgetItem(
                profileItem, WidgetLayout.TYPE_MAGNIFIER);
        if (draftItem == null) {
            return;
        }
        draftItem.magnifierFps = profileItem.magnifierFps;
        draftItem.magnifierZoom = profileItem.magnifierZoom;
        draftItem.magnifierLeft = profileItem.magnifierLeft;
        draftItem.magnifierTop = profileItem.magnifierTop;
        draftItem.magnifierRight = profileItem.magnifierRight;
        draftItem.magnifierBottom = profileItem.magnifierBottom;
        draftItem.magnifierAspectRatio = profileItem.magnifierAspectRatio;
        draftItem.magnifierMode = profileItem.magnifierMode;
        draftItem.magnifierShape = profileItem.magnifierShape;
    }

    private void populateAiServiceSettings(LinearLayout content) {
        boolean guideSelected = settingsGuideAiSelected;
        TranslationProviderConfig translation = ensureSettingsTranslationProviderDraft();
        if (settingsAiEditorVisible) {
            int title = guideSelected ? R.string.settings_ai_guide_details
                    : R.string.settings_ai_translation_details;
            addSettingsOverviewHeading(content, uiString(title), uiString(R.string.common_back),
                    () -> showAiSettingsView(guideSelected, false), false);
            if (guideSelected) {
                populateGuideAiEditor(content, ensureSettingsGuideAiDraft(), translation);
            } else {
                populateTranslationSettingsContent(content);
            }
            LinearLayout restoreRow = settingsActionRow(content);
            restoreRow.addView(LibraryPageUi.action(this,
                    uiString(R.string.settings_ai_discard_changes),
                    () -> runAfterTextInputFocusRelease(this::resetActiveSettingsSection)));
            return;
        }

        addSettingsOverviewHeading(content, uiString(R.string.ai_service_title),
                uiString(R.string.settings_global_scope), null, false);
        addSettingsSectionLabel(content, R.string.settings_ai_active_models);
        LinearLayout models = addSettingsColumn(content);
        LinearLayout.LayoutParams modelParams = new LinearLayout.LayoutParams(-1, -2);
        modelParams.bottomMargin = dp(10);
        models.setLayoutParams(modelParams);

        String translationModel = translation.isComplete()
                ? translation.resolvedModel() : uiString(R.string.settings_ai_not_configured);
        String provider = TranslationProviderConfig.PROVIDER_CUSTOM.equals(translation.provider)
                ? uiString(R.string.translation_provider_custom) : "SiliconFlow";
        models.addView(aiServiceRow(R.drawable.ic_guide,
                uiString(R.string.settings_category_translation), provider, translationModel,
                !guideSelected, () -> showAiSettingsView(false, false)));

        GuideAiSettings guide = ensureSettingsGuideAiDraft();
        if (guide != null) {
            String mode = guide.effectiveMode(translation);
            GuideAiSettings.Service service = guide.service(translation);
            String model = service != null ? service.model : uiString(
                    GuideAiSettings.LOCAL.equals(mode)
                            ? R.string.ai_service_local : R.string.settings_ai_not_configured);
            int source = GuideAiSettings.SEPARATE.equals(mode) ? R.string.ai_service_separate
                    : GuideAiSettings.SHARED.equals(mode) ? R.string.ai_service_shared
                    : R.string.ai_service_local;
            models.addView(LibraryPageUi.divider(this));
            models.addView(aiServiceRow(R.drawable.ic_guide, uiString(R.string.ai_service_guide),
                    uiString(source), model, guideSelected, () -> showAiSettingsView(true, false)));
        }

        addSettingsOverviewHeading(content, uiString(guideSelected
                        ? R.string.settings_ai_guide_details : R.string.settings_ai_translation_details),
                uiString(R.string.settings_ai_edit), () -> showAiSettingsView(guideSelected, true),
                true);

        if (guideSelected) {
            populateGuideAiOverview(content, guide, translation);
        } else {
            LinearLayout test = settingsActionRow(content);
            test.addView(LibraryPageUi.action(this, uiString(R.string.translation_test_connection),
                    this::testTranslationConnection));
            if (selectedProfile.safeWidgetLayout().findItem(WidgetLayout.TYPE_TRANSLATION) == null) {
                addSettingsHelp(content, uiString(R.string.translation_missing_help));
            }
        }
    }

    private void showAiSettingsView(boolean guide, boolean edit) {
        if (settingsGuideAiSelected == guide && settingsAiEditorVisible == edit) return;
        runAfterTextInputFocusRelease(() -> {
            settingsGuideAiSelected = guide;
            settingsAiEditorVisible = edit;
            if (settingsContentScroll != null) settingsContentScroll.scrollTo(0, 0);
            refreshSettingsContent();
        });
    }

    private View aiServiceRow(int iconRes, String label, String source, String model,
            boolean selected, Runnable open) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(46));
        row.setPadding(dp(7), dp(3), dp(5), dp(3));
        row.setSelected(selected);
        row.setFocusable(true);
        row.setOnClickListener(view -> open.run());
        if (selected) {
            int accent = HeimdallUi.accent(this);
            LayerDrawable indicator = new LayerDrawable(new Drawable[]{
                    new ColorDrawable(HeimdallUi.withAlpha(accent, 0x1A)),
                    new ColorDrawable(accent)
            });
            indicator.setLayerWidth(1, dp(3));
            indicator.setLayerGravity(1, Gravity.START | Gravity.FILL_VERTICAL);
            row.setBackground(indicator);
            row.setForeground(LibraryPageUi.feedback(this));
        } else {
            row.setBackground(LibraryPageUi.feedback(this));
        }

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(selected ? HeimdallUi.accent(this) : HeimdallUi.mutedTextColor(this));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(icon, new LinearLayout.LayoutParams(dp(16), dp(16)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(7), 0, dp(4), 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        copy.addView(LibraryPageUi.label(this, label, HeimdallUi.TYPE_BODY, true));
        TextView mode = LibraryPageUi.label(this, source, HeimdallUi.TYPE_META, false);
        mode.setTextColor(HeimdallUi.mutedTextColor(this));
        copy.addView(mode);

        TextView value = LibraryPageUi.label(this, model, HeimdallUi.TYPE_HELP, true);
        value.setMaxLines(2);
        value.setEllipsize(TextUtils.TruncateAt.END);
        value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.addView(value, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView forward = new ImageView(this);
        forward.setImageResource(R.drawable.ic_chevron_forward);
        forward.setColorFilter(HeimdallUi.mutedTextColor(this));
        forward.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(forward, new LinearLayout.LayoutParams(dp(13), dp(13)));
        row.setContentDescription(label + ", " + source + ", " + model);
        return row;
    }

    private GuideAiSettings ensureSettingsGuideAiDraft() {
        if (settingsGuideAiDraft == null) settingsGuideAiDraft = TranslationSettingsStore.loadGuide(this);
        return settingsGuideAiDraft;
    }

    private void populateGuideAiOverview(LinearLayout content, GuideAiSettings draft,
            TranslationProviderConfig translation) {
        if (GuideAiSettings.LOCAL.equals(draft.effectiveMode(translation))) {
            addSettingsHelp(content, uiString(R.string.ai_service_local_help));
            return;
        }
        GuideAiSettings.Service service = draft.service(translation);
        if (service == null) {
            addSettingsHelp(content, uiString(R.string.ai_service_incomplete));
            return;
        }
        addSettingsSectionLabel(content, R.string.settings_ai_screen_input);
        GuideAiSettings.ScreenInput input = draft.screenInput(service);
        LinearLayout options = settingsActionRow(content);
        addAiScreenOption(options, draft, service, input, GuideAiSettings.ScreenInput.ASK,
                R.string.settings_ai_ask_first);
        addAiScreenOption(options, draft, service, input, GuideAiSettings.ScreenInput.IMAGE,
                R.string.settings_ai_send_image);
        addAiScreenOption(options, draft, service, input, GuideAiSettings.ScreenInput.OCR,
                R.string.settings_ai_use_ocr);
        int screenHint = input == GuideAiSettings.ScreenInput.IMAGE ? R.string.ai_service_vision_ready
                : input == GuideAiSettings.ScreenInput.OCR ? R.string.ai_service_vision_ocr
                : R.string.ai_service_vision_ask;
        addSettingsHelp(content, uiString(screenHint));

        content.addView(LibraryPageUi.divider(this));
        LinearLayout tests = new LinearLayout(this);
        tests.setGravity(Gravity.CENTER_VERTICAL);
        tests.setMinimumHeight(dp(44));
        LinearLayout testCopy = new LinearLayout(this);
        testCopy.setOrientation(LinearLayout.VERTICAL);
        testCopy.setPadding(dp(3), dp(4), dp(4), dp(4));
        tests.addView(testCopy, new LinearLayout.LayoutParams(0, -2, 1));
        testCopy.addView(LibraryPageUi.label(this, uiString(R.string.translation_test_connection),
                HeimdallUi.TYPE_HELP, true));
        TextView status = LibraryPageUi.label(this, uiString(R.string.settings_ai_test_status,
                        uiString(draft.textVerified(service) ? R.string.settings_ai_text_tested
                                : R.string.settings_ai_text_untested),
                        uiString(draft.verifiedImage.equals(service.signature())
                                ? R.string.settings_ai_image_tested
                                : R.string.settings_ai_image_untested)),
                HeimdallUi.TYPE_HELP, false);
        status.setTextColor(HeimdallUi.mutedTextColor(this));
        testCopy.addView(status);
        Button testText = LibraryPageUi.action(this, uiString(R.string.settings_ai_test_text),
                () -> testGuideAiService(false));
        Button testImage = LibraryPageUi.action(this, uiString(R.string.settings_ai_test_image),
                () -> testGuideAiService(true));
        testText.setTextSize(HeimdallUi.TYPE_HELP);
        testImage.setTextSize(HeimdallUi.TYPE_HELP);
        tests.addView(testText, new LinearLayout.LayoutParams(-2, dp(42)));
        tests.addView(testImage, new LinearLayout.LayoutParams(-2, dp(42)));
        content.addView(tests, new LinearLayout.LayoutParams(-1, -2));
        addSettingsHelp(content, uiString(R.string.ai_service_test_help));
        addSettingsHelp(content, uiString(R.string.ai_service_search_notice));
    }

    private void addAiScreenOption(LinearLayout row, GuideAiSettings draft,
            GuideAiSettings.Service service, GuideAiSettings.ScreenInput current,
            GuideAiSettings.ScreenInput choice, int label) {
        Button button = editorButton(uiString(label), () -> {
            if (current == choice) return;
            draft.setScreenInput(service, choice);
            refreshSettingsContent();
        });
        HeimdallUi.applyChoiceButton(this, button, current == choice);
        button.setSelected(current == choice);
        row.addView(button);
    }

    private void populateGuideAiEditor(LinearLayout content, GuideAiSettings draft,
            TranslationProviderConfig translation) {
        String selected = draft.effectiveMode(translation);
        addSettingsSectionLabel(content, R.string.settings_ai_source);
        LinearLayout modes = settingsActionRow(content);
        addGuideAiMode(modes, draft, selected, GuideAiSettings.SHARED, R.string.ai_service_shared);
        addGuideAiMode(modes, draft, selected, GuideAiSettings.SEPARATE, R.string.ai_service_separate);
        addGuideAiMode(modes, draft, selected, GuideAiSettings.LOCAL, R.string.ai_service_local);
        if (GuideAiSettings.LOCAL.equals(selected)) {
            addSettingsHelp(content, uiString(R.string.ai_service_local_help));
            return;
        }

        if (GuideAiSettings.SHARED.equals(selected)) {
            addSettingsHelp(content, uiString(R.string.ai_service_shared_help));
            String guideModel = GuideAiSettings.LEGACY.equals(draft.mode)
                    ? GuideAiSettings.DEEPSEEK_MODEL : draft.sharedModel;
            addGuideAiField(content, R.string.ai_service_optional_model, guideModel,
                    translation.resolvedModel(), false, value -> {
                        draft.mode = GuideAiSettings.SHARED;
                        draft.sharedModel = value;
                    });
        } else {
            addGuideAiField(content, R.string.translation_base_url, draft.baseUrl,
                    "https://example.com/v1", false, value -> draft.baseUrl = value);
            addGuideAiField(content, R.string.translation_model, draft.model, "", false,
                    value -> draft.model = value);
            addGuideAiField(content, R.string.translation_api_key, draft.apiKey, "", true,
                    value -> draft.apiKey = value);
        }
    }

    private void addGuideAiMode(LinearLayout row, GuideAiSettings draft, String selected,
            String mode, int label) {
        Button button = editorButton(uiString(label), () -> {
            if (mode.equals(selected)) return;
            if (GuideAiSettings.LEGACY.equals(draft.mode) && GuideAiSettings.SHARED.equals(selected)) {
                draft.sharedModel = GuideAiSettings.DEEPSEEK_MODEL;
            }
            draft.mode = mode;
            refreshSettingsContent();
        });
        HeimdallUi.applyChoiceButton(this, button, mode.equals(selected));
        row.addView(button);
    }

    private void addGuideAiField(LinearLayout content, int label, String value, String hint,
            boolean password, TranslationTextConsumer consumer) {
        addSettingsLabel(content, uiString(label));
        EditText field = settingsEditText(value);
        if (password) field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setHint(hint);
        watchTranslationText(field, consumer);
        content.addView(field, translationInputParams());
    }

    private void testGuideAiService(boolean vision) {
        if (guideAiTestRunning) return;
        GuideAiSettings draft = ensureSettingsGuideAiDraft();
        TranslationProviderConfig translation = ensureSettingsTranslationProviderDraft();
        GuideAiSettings.Service service = draft.service(translation);
        if (service == null) {
            showErrorAction(uiString(R.string.ai_service_incomplete));
            return;
        }
        guideAiTestRunning = true;
        showAction(uiString(R.string.translation_testing_connection));
        new Thread(() -> {
            boolean passed;
            try {
                passed = GuideAskCloud.testConnection(service, vision ? guideAiTestImage() : "");
            } catch (Exception unavailable) {
                passed = false;
            }
            boolean result = passed;
            uiHandler.post(() -> {
                guideAiTestRunning = false;
                if (isFinishing() || isDestroyed() || activeScreen != SCREEN_SETTINGS
                        || activeSettingsSection != SETTINGS_TRANSLATION
                        || settingsGuideAiDraft != draft || settingsTranslationProviderDraft != translation) {
                    return;
                }
                GuideAiSettings.Service current = draft.service(translation);
                String signature = service.signature();
                if (current == null || !signature.equals(current.signature())) return;
                if (vision) draft.verifiedImage = result ? signature : "";
                else draft.verifiedText = result ? signature : "";
                if (settingsGuideAiSelected) refreshSettingsContent();
                if (result) showConfirmationAction(uiString(R.string.ai_service_test_success));
                else showErrorAction(uiString(R.string.ai_service_test_failed));
            });
        }, "heimdall-guide-ai-test").start();
    }

    private static String guideAiTestImage() {
        Bitmap sample = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        try {
            sample.eraseColor(android.graphics.Color.GREEN);
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            if (!sample.compress(Bitmap.CompressFormat.JPEG, 90, bytes)) {
                throw new IllegalStateException("Could not encode the test image");
            }
            return android.util.Base64.encodeToString(bytes.toByteArray(), android.util.Base64.NO_WRAP);
        } finally {
            sample.recycle();
        }
    }

    private void populateTranslationSettingsContent(LinearLayout content) {
        TranslationProviderConfig provider = ensureSettingsTranslationProviderDraft();

        addSettingsLabel(content, uiString(R.string.translation_provider));
        LinearLayout providerRow = settingsActionRow(content);
        providerRow.addView(translationProviderButton("SiliconFlow",
                TranslationProviderConfig.PROVIDER_SILICONFLOW));
        providerRow.addView(translationProviderButton(
                uiString(R.string.translation_provider_custom),
                TranslationProviderConfig.PROVIDER_CUSTOM));

        if (TranslationProviderConfig.PROVIDER_SILICONFLOW.equals(provider.provider)) {
            addSettingsLabel(content, uiString(R.string.translation_region));
            LinearLayout endpointRow = settingsActionRow(content);
            endpointRow.addView(translationRegionButton(
                    uiString(R.string.translation_region_china),
                    TranslationProviderConfig.REGION_CHINA));
            endpointRow.addView(translationRegionButton(
                    uiString(R.string.translation_region_global),
                    TranslationProviderConfig.REGION_GLOBAL));
            addSettingsInfoCard(content, uiString(R.string.translation_provider_details),
                    provider.resolvedBaseUrl() + "\n" + provider.resolvedModel(),
                    HeimdallUi.SEMANTIC_NEUTRAL);
        } else {
            addSettingsLabel(content, uiString(R.string.translation_base_url));
            EditText baseUrl = settingsEditText(provider.customBaseUrl);
            baseUrl.setHint("https://example.com/v1");
            watchTranslationText(baseUrl, value -> provider.customBaseUrl = value);
            content.addView(baseUrl, translationInputParams());
            addSettingsLabel(content, uiString(R.string.translation_model));
            EditText model = settingsEditText(provider.customModel);
            watchTranslationText(model, value -> provider.customModel = value);
            content.addView(model, translationInputParams());
        }

        addSettingsLabel(content, uiString(R.string.translation_api_key));
        EditText apiKey = settingsEditText(provider.activeApiKey());
        apiKey.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        apiKey.setHint("sk-...");
        watchTranslationText(apiKey, provider::setActiveApiKey);
        content.addView(apiKey, translationInputParams());
        addSettingsHelp(content, uiString(R.string.translation_settings_help));
    }

    private TranslationProviderConfig ensureSettingsTranslationProviderDraft() {
        if (settingsTranslationProviderDraft == null) {
            settingsTranslationProviderDraft = TranslationSettingsStore.load(this);
        }
        return settingsTranslationProviderDraft;
    }

    private Button translationProviderButton(String label, String providerId) {
        Button button = editorButton(label, () -> {
            ensureSettingsTranslationProviderDraft().provider = providerId;
            refreshSettingsContent();
        });
        HeimdallUi.applyChoiceButton(this, button, providerId.equals(
                ensureSettingsTranslationProviderDraft().provider));
        return button;
    }

    private Button translationRegionButton(String label, String region) {
        Button button = editorButton(label, () -> {
            ensureSettingsTranslationProviderDraft().region = region;
            refreshSettingsContent();
        });
        HeimdallUi.applyChoiceButton(this, button, region.equals(
                ensureSettingsTranslationProviderDraft().region));
        return button;
    }

    private LinearLayout.LayoutParams translationInputParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(42));
        params.setMargins(0, 0, 0, dp(6));
        return params;
    }

    private interface TranslationTextConsumer { void accept(String value); }

    private void watchTranslationText(EditText input, TranslationTextConsumer consumer) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                consumer.accept(s == null ? "" : s.toString().trim());
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
    }

    private void testTranslationConnection() {
        TranslationProviderConfig provider = ensureSettingsTranslationProviderDraft().copy();
        if (!provider.isComplete()) {
            showErrorAction(uiString(R.string.translation_provider_incomplete));
            return;
        }
        showAction(uiString(R.string.translation_testing_connection));
        TranslationApiClient client = new TranslationApiClient();
        client.translate(provider, "Hello", TranslationConfig.LANGUAGE_CHINESE_SIMPLIFIED,
                new TranslationApiClient.Callback() {
                    @Override public void onSuccess(String translatedText) {
                        client.shutdown();
                        showConfirmationAction(
                                uiString(R.string.translation_connection_success));
                    }
                    @Override public void onError(String message) {
                        client.shutdown();
                        showErrorAction(uiString(R.string.translation_connection_failed, message));
                    }
                });
    }

    private boolean applySettingsTranslationDraft() {
        TranslationProviderConfig provider = ensureSettingsTranslationProviderDraft();
        GuideAiSettings guide = ensureSettingsGuideAiDraft();
        boolean guideServiceChanged = false;
        if (guide != null) {
            GuideAiSettings.Service saved = TranslationSettingsStore.loadGuide(this)
                    .service(TranslationSettingsStore.load(this));
            GuideAiSettings.Service next = guide.service(provider);
            guideServiceChanged = saved == null ? next != null
                    : next == null || !saved.signature().equals(next.signature());
        }
        if (!TranslationSettingsStore.save(this, provider, guide)) {
            showErrorAction(uiString(R.string.translation_secure_save_failed));
            return false;
        }
        if (guideServiceChanged) guideAskSession = new GuideAskSession();
        settingsTranslationProviderDraft = null;
        settingsGuideAiDraft = null;
        return true;
    }

    private void applyProfileSettingsInputs() {
        if (settingsProfileNameInput == null
                || settingsProfileDefaultInput == null) {
            return;
        }
        selectedProfile.name = nonEmpty(settingsProfileNameInput.getText().toString(), selectedProfile.name);
        selectedProfile.mode = "\u901a\u7528";
        selectedProfile.packageHint = settingsProfilePackageDraft == null
                ? "" : settingsProfilePackageDraft.trim();
        selectedProfile.gameContextBinding = settingsGameContextBindingDraft == null
                ? selectedProfile.safeGameContextBinding()
                : settingsGameContextBindingDraft.copy();
        selectedProfile.defaultForPackage = settingsProfileDefaultInput.isChecked()
                && selectedProfile.packageHint.length() > 0;
        if (selectedProfile.normalizedThemeId().length() == 0) {
            selectedProfile.setThemeId(HeimdallUi.theme(this));
        }
        if (selectedProfile.defaultForPackage) {
            for (GameProfile profile : profiles) {
                if (profile != selectedProfile
                        && selectedProfile.packageHint.equalsIgnoreCase(profile.packageHint)) {
                    profile.defaultForPackage = false;
                }
            }
        }
    }

    private String profileDetectionText(ForegroundAppTracker.Snapshot snapshot) {
        if (snapshot == null) {
            return uiString(R.string.profile_detection_unavailable_detail);
        }
        String title = snapshot.windowTitle.length() == 0
                ? uiString(R.string.profile_detection_window_title_unavailable)
                : snapshot.windowTitle;
        String activity = snapshot.className.length() == 0
                ? uiString(R.string.profile_detection_activity_unknown)
                : snapshot.className;
        return uiString(R.string.profile_detection_detail,
                snapshot.packageName, title, activity);
    }

    private String profileDetectionSummary(ForegroundAppTracker.Snapshot snapshot) {
        if (snapshot == null) {
            return uiString(R.string.profile_detection_unavailable_summary);
        }
        return uiString(R.string.profile_detection_app_only_summary);
    }

    private String profileGameContextBindingSummary(GameContextBinding binding) {
        if (binding == null || !binding.isBound()) {
            return uiString(R.string.profile_game_not_bound);
        }
        if (binding.isPlatformBinding()) {
            return uiString(R.string.profile_platform_bound, nonEmpty(binding.label,
                    uiString(R.string.profile_platform_unknown_label)));
        }
        return uiString(R.string.profile_game_bound, nonEmpty(binding.label,
                uiString(R.string.profile_game_unknown_label)));
    }

    private String profileCurrentGameSummary(GameContextSnapshot snapshot) {
        if (snapshot == null || snapshot.state == GameContextSnapshot.State.UNKNOWN) {
            return uiString(R.string.profile_current_game_unknown);
        }
        if (snapshot.state == GameContextSnapshot.State.NONE) {
            return uiString(R.string.profile_current_game_none);
        }
        String game = nonEmpty(snapshot.label,
                uiString(R.string.profile_game_unknown_label));
        if (snapshot.hasPlatformIdentity()) {
            return uiString(R.string.profile_current_game_and_platform_detected,
                    game, nonEmpty(snapshot.platformLabel,
                            uiString(R.string.profile_platform_unknown_label)));
        }
        return uiString(R.string.profile_current_game_detected, game);
    }

    private void updateSettingsDetectedGameStatus(GameContextSnapshot snapshot) {
        TextView status = settingsDetectedGameStatus;
        if (status == null || !status.isAttachedToWindow()) return;
        status.setText(profileCurrentGameSummary(snapshot));
        if (settingsBindPlatformButton != null
                && settingsBindPlatformButton.isAttachedToWindow()) {
            settingsBindPlatformButton.setEnabled(
                    snapshot != null && snapshot.hasPlatformIdentity());
        }
        if (status.getParent() instanceof LinearLayout) {
            HeimdallUi.applySemanticPanel(this, (LinearLayout) status.getParent(),
                    HeimdallUi.SEMANTIC_NEUTRAL);
        }
    }

    private void updateProfileGameContextStatus(TextView status, GameContextBinding binding) {
        status.setText(profileGameContextBindingSummary(binding));
        if (status.getParent() instanceof LinearLayout) {
            HeimdallUi.applySemanticPanel(this, (LinearLayout) status.getParent(),
                    binding != null && binding.isBound()
                            ? HeimdallUi.SEMANTIC_SUCCESS : HeimdallUi.SEMANTIC_NEUTRAL);
        }
    }

    private LinearLayout settingsActionRow(LinearLayout content) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row, new LinearLayout.LayoutParams(-1, dp(48)));
        return row;
    }

    private void addSettingsLabel(LinearLayout content, String label) {
        TextView title = text(label, 12, MUTED, true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(24));
        params.setMargins(0, dp(2), 0, 0);
        content.addView(title, params);
    }

    private void styleSettingsSeekBar(SeekBar seekBar) {
        int active = HeimdallUi.accent(this);
        int track = HeimdallUi.componentColors(this).sliderTrack;
        seekBar.setProgressTintList(ColorStateList.valueOf(active));
        seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(track));
        seekBar.setThumbTintList(ColorStateList.valueOf(active));
        seekBar.setSplitTrack(false);
    }

    private int joystickBrightnessPercent(SeekBar seekBar) {
        return ThemeJoystickLighting.MIN_BRIGHTNESS_PERCENT
                + seekBar.getProgress() * ThemeJoystickLighting.BRIGHTNESS_STEP_PERCENT;
    }

    private void updateJoystickBrightnessLabel(SeekBar seekBar, TextView valueLabel) {
        int percent = joystickBrightnessPercent(seekBar);
        String value = uiString(R.string.settings_joystick_lighting_brightness_value, percent);
        valueLabel.setText(value);
        seekBar.setContentDescription(uiString(
                R.string.settings_joystick_lighting_brightness) + ", " + value);
    }

    private void setJoystickBrightnessControlEnabled(SeekBar seekBar,
            TextView title, TextView value, boolean enabled) {
        seekBar.setEnabled(enabled);
        float alpha = enabled ? 1f : 0.45f;
        seekBar.setAlpha(alpha);
        title.setAlpha(alpha);
        value.setAlpha(alpha);
    }

    private EditText settingsEditText(String value) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(value == null ? "" : value);
        input.setTextColor(HeimdallUi.textColor(this));
        input.setTextSize(12);
        input.setBackground(HeimdallUi.fieldPanel(this, 8));
        input.setPadding(dp(10), 0, dp(10), 0);
        bindTextInputFocus(input);
        return input;
    }

    private String localizedTouchpadModeLabel(String mode) {
        return TouchpadSettingsController.localizedModeLabel(this, mode);
    }

    private TouchpadSettings ensureSettingsTouchpadDraft() {
        if (settingsTouchpadDraft == null) {
            settingsTouchpadDraft = selectedProfile.safeTouchpadSettings().copy();
        }
        return settingsTouchpadDraft;
    }

    private void selectTouchpadModeDraft(String mode) {
        touchpadSettingsController.selectMode(mode);
    }

    private void clearSettingsTouchpadInputs() {
        touchpadSettingsController.clearInputs();
    }

    private void addSettingsHelp(LinearLayout content, String message) {
        TextView help = text(message, 11, MUTED, false);
        help.setGravity(Gravity.TOP | Gravity.LEFT);
        help.setMinHeight(dp(34));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(4), 0, dp(8));
        content.addView(help, params);
    }

    private TextView addSettingsInfoCard(LinearLayout content, String title, String body, int semantic) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.setMinimumHeight(dp(70));
        HeimdallUi.applySemanticPanel(this, card, semantic);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(4), 0, dp(8));
        content.addView(card, params);

        TextView titleView = text(title, 12, TEXT, true);
        card.addView(titleView, new LinearLayout.LayoutParams(-1, dp(22)));

        TextView bodyView = text(body, 11, MUTED, false);
        bodyView.setGravity(Gravity.TOP | Gravity.LEFT);
        card.addView(bodyView, new LinearLayout.LayoutParams(-1, -2));
        return bodyView;
    }

    private void showSettingsDecisionPanel(String title, String message,
                                           String secondaryLabel, Runnable secondaryAction,
                                           String primaryLabel, Runnable primaryAction) {
        showSettingsDecisionPanel(title, message, secondaryLabel, secondaryAction,
                primaryLabel, primaryAction, null);
    }

    private PanelOverlay showSettingsDecisionPanel(String title, String message,
                                           String secondaryLabel, Runnable secondaryAction,
                                           String primaryLabel, Runnable primaryAction,
                                           Runnable onDismiss) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));
        shell.setPadding(dp(16), dp(14), dp(16), dp(12));

        TextView titleView = text(title, HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(titleView, new LinearLayout.LayoutParams(-1, dp(36)));

        TextView messageView = text(message, 12, MUTED, false);
        messageView.setGravity(Gravity.TOP | Gravity.LEFT);
        messageView.setLineSpacing(0f, 1.12f);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(-1, -2);
        messageParams.setMargins(0, dp(4), 0, dp(14));
        shell.addView(messageView, messageParams);

        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(56)));

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));
        if (secondaryLabel != null && secondaryAction != null) {
            actions.addView(editorButton(secondaryLabel, () -> {
                if (overlayHolder[0] != null) {
                    dismissPanelAnimated(overlayHolder[0], secondaryAction);
                }
            }));
        }
        if (primaryLabel != null && primaryAction != null) {
            Button primary = editorButton(primaryLabel, () -> {
                if (overlayHolder[0] != null) {
                    dismissPanelAnimated(overlayHolder[0], primaryAction);
                }
            });
            HeimdallUi.applyPrimaryActionButton(this, primary);
            actions.addView(primary);
        }

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(620), -2, Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlayHolder[0] = showPanelOverlay(shell, params, onDismiss);
        return overlayHolder[0];
    }

    private void showInformationPanel(String title, String message) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));
        shell.setPadding(dp(16), dp(14), dp(16), dp(12));

        TextView titleView = text(title, HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(titleView, new LinearLayout.LayoutParams(-1, dp(36)));

        ScrollView scroll = new ScrollView(this);
        TextView messageView = text(message, 13, MUTED, false);
        messageView.setGravity(Gravity.TOP | Gravity.LEFT);
        messageView.setLineSpacing(0f, 1.12f);
        messageView.setPadding(0, dp(6), 0, dp(12));
        scroll.addView(messageView, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(56)));
        actions.addView(editorButton(uiString(R.string.common_close), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(620), settingsOverlayHeight(520), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlayHolder[0] = showPanelOverlay(shell, params, null);
    }

    private int settingsOverlayWidth(int preferredDp) {
        int available = getResources().getDisplayMetrics().widthPixels - dp(32);
        return Math.max(dp(280), Math.min(dp(preferredDp), available));
    }

    private int settingsOverlayHeight(int preferredDp) {
        int available = getResources().getDisplayMetrics().heightPixels - dp(64);
        return Math.max(dp(320), Math.min(dp(preferredDp), available));
    }

    private void applySettingsTouchpadInputs() {
        touchpadSettingsController.applyInputs();
    }

    private void useHomeLayoutScheme(GameProfile profile, WidgetLayout layout) {
        if (!isShowingHomeLayoutSettings(profile)) return;
        if (!hasUnsavedWidgetLayout() || draftWidgetLayout.hasSameContent(layout)) {
            openHomeLayoutEditor(profile, layout);
            return;
        }
        showSettingsDecisionPanel(uiString(R.string.home_layout_replace_draft),
                uiString(R.string.home_layout_replace_draft_hint),
                null, null, uiString(R.string.home_layout_use_draft),
                () -> openHomeLayoutEditor(profile, layout));
    }

    private boolean isShowingMacroSettings(GameProfile profile) {
        return profile != null && selectedProfile == profile && activeScreen == SCREEN_SETTINGS
                && activeSettingsSection == SETTINGS_MACRO;
    }

    private boolean confirmDiscardMacroSettings(Runnable afterDiscard) {
        if (!isShowingMacroSettings(selectedProfile) || settingsMacroDraft == null
                || !settingsMacroDraft.hasChanges(selectedProfile)) return false;
        showSettingsDecisionPanel(uiString(R.string.macro_settings_leave_title),
                uiString(R.string.macro_settings_leave_hint), null, null,
                uiString(R.string.macro_settings_discard_and_return), () -> {
                    settingsMacroDraft = null;
                    macroSettingsView = null;
                    afterDiscard.run();
                });
        return true;
    }

    private void saveMacroSettings(GameProfile profile) {
        MacroSettingsDraft draft = settingsMacroDraft;
        if (!isShowingMacroSettings(profile) || draft == null || !draft.hasChanges(profile)) return;
        if (!draft.applyTo(profile, draftWidgetLayout)) {
            showErrorAction(uiString(R.string.macro_settings_layout_changed));
            return;
        }
        ProfileStore.saveProfiles(this, profiles);
        if (macroSettingsView != null) macroSettingsView.refreshSaveState();
        showAction(uiString(R.string.settings_section_saved, settingsSectionTitle()));
        updateBridgeStatus();
    }

    private void openLayoutFromMacroSettings(GameProfile profile) {
        if (!isShowingMacroSettings(profile)
                || confirmDiscardMacroSettings(() -> openLayoutFromMacroSettings(profile))) return;
        settingsMacroDraft = null;
        macroSettingsView = null;
        activeScreen = SCREEN_MAIN;
        editableWidgetLayout();
        rebuildContent();
        showWidgetGridEditor();
    }

    private void showMacroSettingsProtection(GameProfile profile) {
        MacroSettingsDraft draft = settingsMacroDraft;
        if (!isShowingMacroSettings(profile) || draft == null) return;
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(16), dp(12), dp(16), dp(10));
        shell.setBackground(HeimdallUi.settingsContentPanel(this, HeimdallUi.RADIUS_PANEL));
        shell.addView(text(uiString(R.string.macro_settings_mapping_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(-1, dp(36)));
        SettingsSwitch protection = new SettingsSwitch(this);
        UiText.setText(protection, R.string.macro_settings_protect_thor_mapping);
        protection.setChecked(draft.protectMapping);
        protection.setOnCheckedChangeListener((button, checked) -> {
            draft.protectMapping = checked;
            if (macroSettingsView != null) macroSettingsView.refreshSaveState();
        });
        shell.addView(protection, new LinearLayout.LayoutParams(-1, -2));
        addSettingsHelp(shell, uiString(R.string.macro_settings_protect_thor_mapping_help));
        PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout actions = settingsActionRow(shell);
        actions.addView(editorButton(uiString(R.string.common_back), () -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        }));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(620), -2, Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void openMacroSettingsPicker(GameProfile profile, String itemId) {
        if (!isShowingMacroSettings(profile)) return;
        WidgetLayout.Item group = profile.safeWidgetLayout().findItemById(itemId);
        if (group == null || !WidgetLayout.TYPE_MACRO_GROUP.equals(group.type)) {
            showErrorAction(uiString(R.string.macro_settings_layout_changed));
            return;
        }
        showMacroPicker(group, false);
    }

    private void addMacroPickerFilter(LinearLayout filters, int label, boolean selected, Runnable open) {
        Button filter = editorButton(uiString(label), () -> {
            if (!selected) open.run();
        });
        HeimdallUi.applyChoiceButton(this, filter, selected);
        filters.addView(filter);
    }

    private boolean isShowingHomeLayoutSettings(GameProfile profile) {
        return selectedProfile == profile && activeScreen == SCREEN_SETTINGS
                && activeSettingsSection == SETTINGS_LAYOUT;
    }

    private void openHomeLayoutEditor(GameProfile profile, WidgetLayout layout) {
        if (!isShowingHomeLayoutSettings(profile)) return;
        if (layout != null) draftWidgetLayout = layout;
        else editableWidgetLayout();
        activeScreen = SCREEN_MAIN;
        rebuildContent();
        showWidgetGridEditor();
    }

    private void setTouchpadModeFromSettings(String mode) {
        selectTouchpadModeDraft(mode);
    }

    private String settingsSectionTitle() {
        if (activeSettingsSection == SETTINGS_ABOUT) {
            return uiString(R.string.settings_category_about);
        }
        if (activeSettingsSection == SETTINGS_GETTING_STARTED) {
            return uiString(R.string.settings_category_getting_started);
        }
        if (activeSettingsSection == SETTINGS_LAYOUT) {
            return uiString(R.string.settings_category_main);
        }
        if (activeSettingsSection == SETTINGS_TOUCHPAD) {
            return uiString(R.string.settings_category_controls);
        }
        if (activeSettingsSection == SETTINGS_MACRO) {
            return uiString(R.string.settings_category_macros);
        }
        if (activeSettingsSection == SETTINGS_MAGNIFIER) {
            return uiString(R.string.settings_category_magnifier);
        }
        if (activeSettingsSection == SETTINGS_TRANSLATION) {
            return uiString(R.string.ai_service_title);
        }
        if (activeSettingsSection == SETTINGS_INPUT) {
            return uiString(R.string.settings_category_connection);
        }
        if (activeSettingsSection == SETTINGS_APPEARANCE) {
            return uiString(R.string.settings_category_appearance);
        }
        if (activeSettingsSection == SETTINGS_DIAGNOSTICS) {
            return uiString(R.string.settings_category_diagnostics);
        }
        return uiString(R.string.settings_category_profile_center);
    }

    private String settingsSectionSummary() {
        if (activeSettingsSection == SETTINGS_ABOUT) {
            return uiString(R.string.about_summary);
        }
        if (activeSettingsSection == SETTINGS_GETTING_STARTED) {
            return uiString(R.string.settings_summary_getting_started);
        }
        if (activeSettingsSection == SETTINGS_LAYOUT) {
            return uiString(hasUnsavedWidgetLayout()
                    ? R.string.settings_summary_layout_draft
                    : R.string.settings_summary_layout_saved);
        }
        if (activeSettingsSection == SETTINGS_TOUCHPAD) {
            return uiString(R.string.settings_summary_touchpad);
        }
        if (activeSettingsSection == SETTINGS_MACRO) {
            return uiString(R.string.settings_summary_macros);
        }
        if (activeSettingsSection == SETTINGS_MAGNIFIER) {
            PortalSettingsDraft.Entry draft = ensurePortalSettingsDraft().selected();
            if (draft == null) {
                return uiString(R.string.settings_summary_magnifier_missing);
            }
            return uiString(R.string.settings_summary_magnifier);
        }
        if (activeSettingsSection == SETTINGS_TRANSLATION) {
            return uiString(R.string.ai_service_summary);
        }
        if (activeSettingsSection == SETTINGS_INPUT) {
            return uiString(R.string.settings_summary_connection);
        }
        if (activeSettingsSection == SETTINGS_APPEARANCE) {
            return uiString(R.string.settings_summary_appearance);
        }
        if (activeSettingsSection == SETTINGS_DIAGNOSTICS) {
            return uiString(R.string.settings_summary_diagnostics);
        }
        return uiString(R.string.settings_summary_profile);
    }

    private void resetActiveSettingsSection() {
        if (activeSettingsSection == SETTINGS_LAYOUT) {
            draftWidgetLayout = WidgetLayout.defaultLayout();
            showDebugAction(uiString(R.string.grid_layout_reset_preview));
            refreshSettingsContent();
            return;
        } else if (activeSettingsSection == SETTINGS_TOUCHPAD) {
            settingsTouchpadDraft = new TouchpadSettings();
            settingsTouchpadMode = settingsTouchpadDraft.mode;
            clearSettingsTouchpadInputs();
            showDebugAction(uiString(R.string.settings_reset_touchpad_draft));
            refreshSettingsContent();
            return;
        } else if (activeSettingsSection == SETTINGS_TRANSLATION) {
            settingsTranslationProviderDraft = TranslationSettingsStore.load(this);
            settingsGuideAiDraft = null;
            showDebugAction(uiString(R.string.settings_reset_translation_draft));
            refreshSettingsContent();
            return;
        } else if (activeSettingsSection == SETTINGS_APPEARANCE) {
            settingsThemeDraft = HeimdallUi.THEME_HEIMDALL_BLUE;
            if (settingsAppearanceTab == AppearanceSettingsView.MY_THEMES) {
                settingsAppearanceTab = AppearanceSettingsView.BUILT_IN;
            }
            settingsPerformanceCompatibilityDraft = false;
            showDebugAction(uiString(R.string.settings_reset_appearance_draft));
            refreshSettingsContent();
            return;
        }
        ProfileStore.saveProfiles(this, profiles);
        parkKeyboardInputSessionIfUnused();
        showDebugAction(uiString(R.string.settings_section_reset, settingsSectionTitle()));
        refreshSettingsContent();
    }

    private void saveActiveSettingsSection() {
        boolean savingLayout = activeSettingsSection == SETTINGS_LAYOUT;
        if (activeSettingsSection == SETTINGS_LAYOUT && draftWidgetLayout != null) {
            selectedProfile.widgetLayout = draftWidgetLayout.copy();
            draftWidgetLayout = null;
        }
        if (activeSettingsSection == SETTINGS_TOUCHPAD) {
            applySettingsTouchpadInputs();
            TouchpadSettings savedTouchpadSettings = ensureSettingsTouchpadDraft().copy();
            boolean wasVirtualMouse = TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(
                    TouchpadSettings.normalizeMode(touchpadSettings.mode));
            boolean virtualMouseGesturesChanged = wasVirtualMouse
                    && touchpadSettings.virtualMouseGesturesEnabled
                            != savedTouchpadSettings.virtualMouseGesturesEnabled;
            boolean isVirtualMouse = TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(
                    TouchpadSettings.normalizeMode(savedTouchpadSettings.mode));
            virtualMouseEntryHintPending = isVirtualMouse
                    && (!wasVirtualMouse || virtualMouseGesturesChanged);
            selectedProfile.touchpadSettings = savedTouchpadSettings;
            touchpadSettings = selectedProfile.safeTouchpadSettings();
            closeVirtualMouseDispatcherIfUnused();
            settingsTouchpadDraft = null;
        }
        if (activeSettingsSection == SETTINGS_TRANSLATION) {
            if (!applySettingsTranslationDraft()) return;
            showDebugAction(uiString(R.string.settings_section_saved,
                    settingsSectionTitle()));
            refreshSettingsContent();
            return;
        }
        if (activeSettingsSection == SETTINGS_PROFILE) {
            applyProfileSettingsInputs();
            if (settingsAutoSwitchDraft != null) {
                ForegroundAppTracker.setEnabled(this, settingsAutoSwitchDraft);
                settingsAutoSwitchDraft = null;
                updateProfileAwarenessRegistration();
            }
            if (settingsDesktopProfileInput != null) {
                String selectedId = selectedProfile.safeProfileId();
                String savedId = ProfileStore.loadDesktopProfileId(this);
                if (settingsDesktopProfileInput.isChecked()) {
                    ProfileStore.saveDesktopProfileId(this, selectedId);
                } else if (selectedId.equals(savedId)) {
                    ProfileStore.saveDesktopProfileId(this, "");
                }
            }
        }
        boolean themeChanged = activeSettingsSection == SETTINGS_APPEARANCE;
        if (themeChanged) {
            if (hasAppearanceThemeChange()) {
                settingsThemeDraft = HeimdallUi.effectiveThemeId(this, settingsThemeDraft);
                selectedProfile.setThemeId(settingsThemeDraft);
                HeimdallUi.setTheme(this, settingsThemeDraft);
                HeimdallUi.setActiveProfileTheme(settingsThemeDraft);
            }
            if (Boolean.FALSE.equals(settingsJoystickLightingDraft)) {
                ThemeJoystickLighting.setEnabled(this, false);
            }
            if (settingsJoystickBrightnessDraft != null) {
                ThemeJoystickLighting.setBrightnessPercent(this, settingsJoystickBrightnessDraft);
            }
            if (Boolean.TRUE.equals(settingsJoystickLightingDraft)) {
                ThemeJoystickLighting.setEnabled(this, true);
            } else {
                ThemeJoystickLighting.syncIfEnabled(this);
            }
            settingsJoystickLightingDraft = null;
            settingsJoystickBrightnessDraft = null;
            boolean compatibilityEnabled = settingsPerformanceCompatibilityDraft == null
                    ? ThorPerformanceCompatibility.isEnabled(this)
                    : settingsPerformanceCompatibilityDraft;
            ThorPerformanceCompatibility.setEnabled(this, compatibilityEnabled);
            thorPerformanceCompatibility.apply(this, compatibilityEnabled
                    || DebugPerformanceDiagnostics.isCompositionProbe());
            enterImmersiveMode();
        }
        ProfileStore.saveProfiles(this, profiles);
        parkKeyboardInputSessionIfUnused();
        showDebugAction(savingLayout
                ? uiString(R.string.grid_layout_saved)
                : uiString(R.string.settings_section_saved, settingsSectionTitle()));
        updateBridgeStatus();
        if (themeChanged) {
            rebuildContent();
        } else {
            refreshSettingsContent();
        }
    }

    private void showWidgetLayoutPresetPicker() {
        String[] labels = {
                uiString(R.string.grid_preset_balanced),
                uiString(R.string.grid_preset_controls),
                uiString(R.string.grid_preset_macros),
                uiString(R.string.grid_preset_edit)
        };
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(12), dp(14), dp(12));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY,
                        HeimdallUi.RADIUS_PANEL, HeimdallUi.STROKE_SELECTED));

        TextView title = text(uiString(R.string.grid_preset_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(40)));

        for (int index = 0; index < labels.length; index++) {
            final int presetIndex = index;
            Button option = editorButton(labels[index], () -> {
                dismissDialog(holder);
                applyWidgetLayoutPreset(presetIndex);
            });
            option.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            LinearLayout.LayoutParams optionParams =
                    new LinearLayout.LayoutParams(-1, dp(50));
            optionParams.setMargins(0, dp(2), 0, dp(2));
            shell.addView(option, optionParams);
        }

        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.setMargins(0, dp(6), 0, dp(4));
        shell.addView(divider, dividerParams);

        Button cancel = editorButton(uiString(R.string.common_cancel),
                () -> dismissDialog(holder));
        shell.addView(cancel, new LinearLayout.LayoutParams(-1, dp(48)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(shell)
                .create();
        holder[0] = dialog;
        dialog.setOnDismissListener(dismissed -> holder[0] = null);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.getDecorView().setPadding(0, 0, 0, 0);
            window.setLayout(settingsOverlayWidth(620),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void applyWidgetLayoutPreset(int which) {
        if (which == 1) {
            draftWidgetLayout = WidgetLayout.fpsLayout();
        } else if (which == 2) {
            draftWidgetLayout = WidgetLayout.macroFocusLayout();
        } else if (which == 3) {
            activeScreen = SCREEN_MAIN;
            editableWidgetLayout();
            showWidgetGridEditor();
            return;
        } else {
            draftWidgetLayout = WidgetLayout.defaultLayout();
        }
        activeScreen = SCREEN_MAIN;
        rebuildContent();
        showAction(uiString(R.string.grid_preset_previewed,
                widgetLayoutPresetLabel(currentWidgetLayout().preset)));
    }

    private String widgetLayoutPresetLabel(String preset) {
        if (WidgetLayout.PRESET_FPS.equals(preset)) {
            return uiString(R.string.grid_preset_name_controls);
        }
        if (WidgetLayout.PRESET_MACRO_FOCUS.equals(preset)) {
            return uiString(R.string.grid_preset_name_macros);
        }
        if (WidgetLayout.PRESET_CUSTOM.equals(preset)) {
            return uiString(R.string.grid_preset_name_custom);
        }
        return uiString(R.string.grid_preset_name_balanced);
    }

    private void showWidgetGridEditor() {
        if (widgetGridDialog != null && widgetGridDialog.isShowing()) return;
        normalizeGridEditorLayout();
        GameProfile editingProfile = selectedProfile;
        WidgetGridEditorPanel panel = new WidgetGridEditorPanel(this,
                nonEmpty(editingProfile.name, uiString(R.string.common_profile_fallback)));
        applySystemGestureExclusion(panel);

        WidgetGridEditor gridEditor = new WidgetGridEditor(this, new WidgetGridEditor.Host() {
            @Override
            public WidgetLayout currentLayout() {
                return currentWidgetLayout();
            }

            @Override
            public WidgetLayout editableLayout() {
                return editableWidgetLayout();
            }

            @Override
            public void replaceDraftLayout(WidgetLayout layout) {
                draftWidgetLayout = layout;
            }

            @Override
            public void showDebug(String message) {
                panel.setDraftDirty(hasUnsavedWidgetLayout());
                panel.setFeedback(message, false);
            }

            @Override
            public void showError(String message) {
                panel.setFeedback(message, true);
                showErrorAction(message);
            }

            @Override
            public void onSelectionChanged(WidgetLayout.Item item) {
                updateGridEditorSelection(panel, item);
            }
        });
        applySystemGestureExclusion(gridEditor);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(panel).create();
        widgetGridDialog = dialog;
        panel.bindEditor(gridEditor, () -> {
            if (editingProfile != selectedProfile || widgetGridDialog != dialog) return;
            if (commitWidgetLayoutDraft(message -> panel.setFeedback(message, true))) {
                panel.setDraftDirty(false);
                panel.setFeedback(uiString(R.string.grid_layout_saved), false);
                gridEditor.invalidate();
            }
        }, dialog::dismiss, () -> {
            if (editingProfile != selectedProfile || widgetGridDialog != dialog) return;
            draftWidgetLayout = null;
            dialog.dismiss();
            showAction(uiString(R.string.grid_draft_discarded));
        });
        panel.setDraftDirty(hasUnsavedWidgetLayout());

        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(dismissed -> {
            if (widgetGridDialog == dialog) widgetGridDialog = null;
            rebuildContent();
        });
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        }
        dialog.show();
        if (window != null) {
            window.getDecorView().setPadding(0, 0, 0, 0);
            applySystemGestureExclusion(window.getDecorView());
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
        }
    }

    private void updateGridEditorSelection(WidgetGridEditorPanel panel, WidgetLayout.Item item) {
        if (item == null) {
            panel.setSelection(null, "", false);
            panel.setSelectionHint("");
            return;
        }
        panel.setSelection(item, WidgetGridEditor.widgetTypeLabel(this, item.type),
                WidgetGridEditor.canDuplicate(item));
        if (!WidgetLayout.TYPE_QUICK_ACTIONS.equals(item.type)
                || !item.safeQuickActions().mediaControls) {
            panel.setSelectionHint("");
            return;
        }
        int[] minimum = quickActionsSuggestedGrid(item, item.safeQuickActions());
        panel.setSelectionHint(minimum == null
                ? uiString(R.string.quick_actions_resize_required)
                : uiString(R.string.quick_actions_grid_hint, minimum[0], minimum[1], item.w, item.h));
    }

    private void normalizeGridEditorLayout() {
        WidgetLayout layout = editableWidgetLayout();
        layout.columns = WidgetGridEditor.COLUMNS;
        layout.rows = WidgetGridEditor.ROWS;
        layout.sanitize();
    }

    private String inputDiagnosticText(InputBackendDiagnostics.Snapshot snapshot) {
        boolean shizukuReady = ShizukuNativeController.isReady();
        String shizuku = snapshot.shizukuInstalled
                ? uiString(R.string.diagnostic_detected_value, snapshot.shizukuPackageName)
                : uiString(R.string.diagnostic_not_detected);
        String root = snapshot.suFound
                ? uiString(R.string.diagnostic_possible_value, snapshot.suPath)
                : uiString(R.string.diagnostic_not_detected);
        return uiString(R.string.diagnostic_backend_title) + "\n"
                + uiString(R.string.diagnostic_accessibility, yesNo(snapshot.accessibilityReady)) + "\n"
                + uiString(R.string.diagnostic_controller,
                NativeGamepadPath.statusLabel(this, shizukuReady)) + "\n"
                + NativeGamepadPath.debugLabel(this, shizukuReady) + "\n"
                + uiString(R.string.diagnostic_shizuku, shizuku) + "\n"
                + uiString(R.string.diagnostic_shizuku_status,
                ShizukuNativeController.statusLabel()) + "\n"
                + uiString(R.string.diagnostic_root, root) + "\n"
                + uiString(R.string.diagnostic_uinput, uinputDiagnosticLabel(snapshot)) + "\n"
                + uiString(R.string.diagnostic_uinput_open,
                yesNo(snapshot.uinputOpenProbeOk), snapshot.uinputOpenProbeMessage) + "\n"
                + uiString(R.string.diagnostic_recommendation, snapshot.recommendedRoute);
    }

    private String uinputDiagnosticLabel(InputBackendDiagnostics.Snapshot snapshot) {
        if (!snapshot.uinputExists) {
            return uiString(R.string.diagnostic_not_detected);
        }
        String direct = uiString(R.string.diagnostic_uinput_direct,
                yesNo(snapshot.uinputReadable), yesNo(snapshot.uinputWritable));
        if (ShizukuNativeController.isReady()) {
            return uiString(R.string.diagnostic_uinput_shizuku, direct);
        }
        return direct;
    }

    private String yesNo(boolean value) {
        return uiString(value ? R.string.common_yes : R.string.common_no);
    }

    private void showMapPanel() {
        switchPlayScreen(SCREEN_MAP);
    }

    private void openMapFullscreen(int mode) {
        if (mode == MAP_VIEW_INTERACTIVE
                && releaseInteractiveMapTextInputThen(() -> openMapFullscreen(mode))) {
            return;
        }
        if (mode == MAP_VIEW_LOCAL && selectedLocalMap() == null) {
            showErrorAction(uiString(R.string.map_select_local_first));
            return;
        }
        if (mode == MAP_VIEW_INTERACTIVE
                && normalizeInteractiveMapUrl(selectedProfile.interactiveMapUrl).length() == 0) {
            showErrorAction(uiString(R.string.map_add_interactive_first));
            return;
        }
        if (mode == MAP_VIEW_INTERACTIVE && activeMapWebView != null) {
            String current = activeMapWebView.getUrl();
            if (current != null && (current.startsWith("https://") || current.startsWith("http://"))) {
                mapWebCurrentUrl = current;
            }
        }
        activeMapViewerMode = mode;
        mapViewerFullscreen = true;
        rebuildContent();
    }

    private View createFullscreenMapLayout() {
        profileIconView = null;
        profileTitle = null;
        systemStatusController.clearViews();
        statusText = null;
        profileList = null;
        touchPadView = null;
        macroGrids.clear();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(HeimdallUi.componentColors(this).fullscreenBackground);
        applySystemGestureExclusion(root);

        if (activeMapViewerMode == MAP_VIEW_LOCAL) {
            addFullscreenLocalMap(root);
        } else {
            addFullscreenInteractiveMap(root);
        }
        return root;
    }

    private void addFullscreenLocalMap(FrameLayout root) {
        MapEntry map = selectedLocalMap();
        if (map == null) {
            closeMapFullscreen();
            return;
        }
        Bitmap bitmap = loadLocalMapBitmap(map.uri, map.title,
                Math.max(dp(2400), getResources().getDisplayMetrics().widthPixels * 3));
        activeLocalMapBitmap = bitmap;
        if (bitmap == null) {
            TextView error = text(uiString(R.string.map_read_error),
                    14, HeimdallUi.semanticColor(this, HeimdallUi.SEMANTIC_ERROR), false);
            error.setGravity(Gravity.CENTER);
            root.addView(error, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout errorToolbar = fullscreenMapToolbar(
                    nonEmpty(map.title, uiString(R.string.map_local)));
            addMapIconTool(errorToolbar, R.drawable.ic_open_external,
                    uiString(R.string.common_open_external), this::openProfileMap);
            addMapIconTool(errorToolbar, R.drawable.ic_fullscreen_exit,
                    uiString(R.string.common_exit_fullscreen), this::closeMapFullscreen);
            installFullscreenMapControls(root, errorToolbar, error);
            return;
        }

        ZoomableMapView viewer = new ZoomableMapView(this);
        viewer.setImageBitmap(bitmap);
        viewer.setBackgroundColor(0xFF030507);
        root.addView(viewer, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout toolbar = fullscreenMapToolbar(
                nonEmpty(map.title, uiString(R.string.map_local)));
        addMapIconTool(toolbar, R.drawable.ic_refresh,
                uiString(R.string.map_reset_zoom), viewer::resetZoom);
        addMapIconTool(toolbar, R.drawable.ic_open_external,
                uiString(R.string.common_open_external), this::openProfileMap);
        addMapIconTool(toolbar, R.drawable.ic_fullscreen_exit,
                uiString(R.string.common_exit_fullscreen), this::closeMapFullscreen);
        installFullscreenMapControls(root, toolbar, viewer);
    }

    private void addFullscreenInteractiveMap(FrameLayout root) {
        LinearLayout toolbar = interactiveMapToolbar();
        addInteractiveMapLoadIndicator(toolbar, true);
        addMapIconTool(toolbar, R.drawable.ic_arrow_back,
                uiString(R.string.common_previous), () -> {
            if (activeMapWebView != null && activeMapWebView.canGoBack()) {
                activeMapWebView.goBack();
            }
        });
        addMapIconTool(toolbar, R.drawable.ic_arrow_forward,
                uiString(R.string.common_next), () -> {
            if (activeMapWebView != null && activeMapWebView.canGoForward()) {
                activeMapWebView.goForward();
            }
        });
        addMapIconTool(toolbar, R.drawable.ic_refresh,
                uiString(R.string.common_refresh), () -> {
            if (activeMapWebView != null) {
                activeMapWebView.reload();
            }
        });
        addInteractiveMapBrowserTools(toolbar);
        addMapIconTool(toolbar, R.drawable.ic_open_external,
                uiString(R.string.common_open_external), this::openInteractiveMapExternally);
        addMapIconTool(toolbar, R.drawable.ic_fullscreen_exit,
                uiString(R.string.common_exit_fullscreen), this::closeMapFullscreen);
        compactFullscreenInteractiveToolbar(toolbar);

        try {
            activeMapWebView = buildInteractiveMapWebView();
            root.addView(activeMapWebView, new FrameLayout.LayoutParams(-1, -1));
            installFullscreenMapControls(root, toolbar, activeMapWebView, true);
            loadInteractiveMap(activeMapWebView);
        } catch (Exception ex) {
            activeMapWebView = null;
            updateMapWebStatusError(R.string.map_embedded_browser_unavailable);
            TextView error = text(uiString(R.string.map_embedded_browser_unavailable),
                    14, HeimdallUi.semanticColor(this, HeimdallUi.SEMANTIC_ERROR), false);
            error.setGravity(Gravity.CENTER);
            root.addView(error, new FrameLayout.LayoutParams(-1, -1));
            installFullscreenMapControls(root, toolbar, error, true);
        }
    }

    private LinearLayout fullscreenMapToolbar(String title) {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8), dp(3), dp(4), dp(3));
        toolbar.setBackground(HeimdallUi.fullscreenToolbarPanel(
                this, HeimdallUi.RADIUS_PANEL));
        TextView titleView = text(title, 13, TEXT, true);
        titleView.setSingleLine(true);
        toolbar.addView(titleView, new LinearLayout.LayoutParams(0, -1, 1));
        return toolbar;
    }

    private LinearLayout interactiveMapToolbar() {
        LinearLayout toolbar = fullscreenMapToolbar("");
        toolbar.getChildAt(0).setVisibility(View.GONE);
        toolbar.setBackground(HeimdallUi.fullscreenInteractiveToolbarPanel(
                this, HeimdallUi.RADIUS_PANEL));
        return toolbar;
    }

    private void addMapIconTool(LinearLayout toolbar, int iconRes, String description, Runnable action) {
        ImageButton button = compactMapIconButton(iconRes, description, action);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(42), dp(42));
        params.setMargins(dp(2), 0, dp(2), 0);
        toolbar.addView(button, params);
    }

    private void addInteractiveMapBrowserTools(LinearLayout toolbar) {
        boolean desktop = InteractiveMapBrowserSettings.isDesktop(
                selectedProfile.interactiveMapBrowserMode);
        String currentMode = uiString(desktop
                ? R.string.map_browser_desktop
                : R.string.map_browser_mobile);
        addMapIconTool(toolbar,
                desktop ? R.drawable.ic_desktop_mode : R.drawable.ic_mobile_mode,
                uiString(R.string.map_browser_identity_current, currentMode),
                this::toggleInteractiveMapBrowserMode);
    }

    private void addInteractiveMapLoadIndicator(LinearLayout toolbar, boolean revealsControls) {
        InteractiveMapLoadIndicator indicator = new InteractiveMapLoadIndicator(this);
        if (revealsControls) {
            indicator.setRevealControlsAction(this::showFullscreenMapControls);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                dp(revealsControls ? 38 : 46), dp(42));
        int horizontalMargin = dp(revealsControls ? 1 : 2);
        params.setMargins(horizontalMargin, 0, horizontalMargin, 0);
        toolbar.addView(indicator, 1, params);
        activeMapLoadIndicator = indicator;
    }

    private void compactFullscreenInteractiveToolbar(LinearLayout toolbar) {
        toolbar.setPadding(dp(4), dp(3), dp(4), dp(3));
    }

    private void requestInteractiveMapTextInput() {
        if (activeMapWebView == null) {
            return;
        }
        requestTextInputFocus(activeMapWebView);
    }

    private boolean releaseInteractiveMapTextInputThen(Runnable afterRelease) {
        return activeMapWebView != null
                && thorTextInputFocusLease.isActiveInputInside(activeMapWebView)
                && releaseTextInputFocusThen(afterRelease);
    }

    private void toggleInteractiveMapBrowserMode() {
        runAfterTextInputFocusRelease(() -> {
            if (activeMapWebView != null) {
                String current = activeMapWebView.getUrl();
                if (current != null
                        && (current.startsWith("https://") || current.startsWith("http://"))) {
                    mapWebCurrentUrl = current;
                }
            }
            boolean useDesktop = !InteractiveMapBrowserSettings.isDesktop(
                    selectedProfile.interactiveMapBrowserMode);
            selectedProfile.interactiveMapBrowserMode = useDesktop
                    ? InteractiveMapBrowserSettings.MODE_DESKTOP
                    : InteractiveMapBrowserSettings.MODE_MOBILE;
            ProfileStore.saveProfiles(this, profiles);
            Toast.makeText(this,
                    uiString(R.string.map_browser_mode_changed, uiString(useDesktop
                            ? R.string.map_browser_desktop
                            : R.string.map_browser_mobile)),
                    Toast.LENGTH_SHORT).show();
            rebuildContent();
        });
    }

    private ImageButton compactMapIconButton(int iconRes, String description, Runnable action) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(iconRes);
        button.setColorFilter(HeimdallUi.textColor(this));
        button.setContentDescription(description);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(10), dp(10), dp(10), dp(10));
        button.setBackground(HeimdallUi.fullscreenToolbarControl(
                this, HeimdallUi.RADIUS_BUTTON));
        button.setOnClickListener(v -> {
            action.run();
            if (mapViewerFullscreen) {
                showFullscreenMapControls();
            }
        });
        return button;
    }

    private void installFullscreenMapControls(FrameLayout root, LinearLayout toolbar, View content) {
        installFullscreenMapControls(root, toolbar, content, false);
    }

    private void installFullscreenMapControls(FrameLayout root, LinearLayout toolbar, View content,
            boolean persistentCompact) {
        fullscreenMapControlsPersistent = persistentCompact;
        FrameLayout.LayoutParams toolbarParams = new FrameLayout.LayoutParams(
                persistentCompact ? ViewGroup.LayoutParams.WRAP_CONTENT
                        : ViewGroup.LayoutParams.MATCH_PARENT,
                dp(50));
        toolbarParams.gravity = Gravity.TOP | Gravity.LEFT;
        toolbarParams.setMargins(dp(8), dp(8), dp(8), 0);
        root.addView(toolbar, toolbarParams);
        fullscreenMapControls = toolbar;

        if (persistentCompact) {
            fullscreenMapReveal = null;
            toolbar.setOnTouchListener((view, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    showFullscreenMapControls();
                }
                return false;
            });
            uiHandler.removeCallbacks(hideFullscreenMapControls);
            setFullscreenMapControlsVisible(false);
            return;
        }

        ImageButton reveal = compactMapIconButton(R.drawable.ic_toolbar_reveal,
                uiString(R.string.map_show_navigation), this::showFullscreenMapControls);
        reveal.setBackground(HeimdallUi.fullscreenRevealControl(this, 8));
        FrameLayout.LayoutParams revealParams = new FrameLayout.LayoutParams(dp(46), dp(24));
        revealParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        revealParams.setMargins(0, dp(3), 0, 0);
        root.addView(reveal, revealParams);
        fullscreenMapReveal = reveal;

        content.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getY() <= dp(26) || event.getY() >= view.getHeight() - dp(26))) {
                showFullscreenMapControls();
            }
            return false;
        });
        toolbar.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                showFullscreenMapControls();
            }
            return false;
        });
        showFullscreenMapControls();
    }

    private void showFullscreenMapControls() {
        setFullscreenMapControlsVisible(true);
        uiHandler.removeCallbacks(hideFullscreenMapControls);
        uiHandler.postDelayed(hideFullscreenMapControls, 3000);
    }

    private void setFullscreenMapControlsVisible(boolean visible) {
        if (fullscreenMapControlsPersistent
                && fullscreenMapControls instanceof LinearLayout) {
            LinearLayout toolbar = (LinearLayout) fullscreenMapControls;
            toolbar.setVisibility(View.VISIBLE);
            for (int index = 0; index < toolbar.getChildCount(); index++) {
                View child = toolbar.getChildAt(index);
                child.setVisibility(index == 0
                        ? View.GONE
                        : index == 1 || visible ? View.VISIBLE : View.GONE);
            }
            return;
        }
        if (fullscreenMapControls != null) {
            fullscreenMapControls.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (fullscreenMapReveal != null) {
            fullscreenMapReveal.setVisibility(visible ? View.GONE : View.VISIBLE);
        }
    }

    private void closeMapFullscreen() {
        if (releaseInteractiveMapTextInputThen(this::closeMapFullscreen)) {
            return;
        }
        uiHandler.removeCallbacks(hideFullscreenMapControls);
        if (activeMapWebView != null) {
            String current = activeMapWebView.getUrl();
            if (current != null && (current.startsWith("https://") || current.startsWith("http://"))) {
                mapWebCurrentUrl = current;
            }
        }
        fullscreenMapControls = null;
        fullscreenMapReveal = null;
        fullscreenMapControlsPersistent = false;
        mapViewerFullscreen = false;
        rebuildContent();
    }

    private View createMapPage() {
        int generation = ++galleryLoadGeneration;
        LinearLayout root = createLibrarySurface();
        root.addView(libraryHeader(uiString(R.string.nav_map), null,
                activeGalleryCategory == GALLERY_MAPS && activeMapViewerMode == MAP_VIEW_LOCAL
                        ? () -> showMapAddActions(selectedProfile) : null));

        LinearLayout categories = new LinearLayout(this);
        root.addView(categories, new LinearLayout.LayoutParams(-1, dp(43)));
        addGalleryCategory(categories, GALLERY_MAPS, R.string.gallery_maps);
        addGalleryCategory(categories, GALLERY_SCREENSHOTS, R.string.gallery_screenshots);
        addGalleryCategory(categories, GALLERY_OTHER, R.string.gallery_other);
        root.addView(LibraryPageUi.divider(this));

        if (activeGalleryCategory != GALLERY_MAPS) {
            GalleryMediaGrid grid = new GalleryMediaGrid(this, item -> {
                if (item.canvas != null) {
                    showGalleryCanvas(item);
                } else {
                    showGalleryScreenshot(item);
                }
            });
            root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
            if (activeGalleryCategory == GALLERY_SCREENSHOTS) {
                loadGalleryScreenshots(grid, selectedProfile, generation);
            } else {
                showGalleryOther(grid, selectedProfile);
            }
            return root;
        }

        if (activeMapViewerMode == MAP_VIEW_INTERACTIVE) {
            Button back = LibraryPageUi.action(this, uiString(R.string.library_back_to_maps),
                    this::openGalleryMapLibrary);
            back.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            setLeftIcon(back, R.drawable.ic_arrow_back, HeimdallUi.textColor(this), dp(16));
            back.setCompoundDrawablePadding(dp(8));
            root.addView(back, new LinearLayout.LayoutParams(-1, dp(44)));
            root.addView(createInteractiveMapPage(), new LinearLayout.LayoutParams(-1, 0, 1));
        } else {
            root.addView(createLocalMapPage(), new LinearLayout.LayoutParams(-1, 0, 1));
        }
        return root;
    }

    private void addGalleryCategory(LinearLayout row, int category, int labelRes) {
        Button button = LibraryPageUi.action(this, uiString(labelRes), () -> {
            if (activeGalleryCategory == category) return;
            runAfterTextInputFocusRelease(() -> {
                activeGalleryCategory = category;
                rebuildContent();
            });
        });
        LibraryPageUi.styleTab(button, activeGalleryCategory == category);
        row.addView(button, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void openGalleryMapLibrary() {
        runAfterTextInputFocusRelease(() -> {
            activeMapViewerMode = MAP_VIEW_LOCAL;
            editingInteractiveMapInline = false;
            rebuildContent();
        });
    }

    private void openGalleryInteractiveMap(boolean edit) {
        activeMapViewerMode = MAP_VIEW_INTERACTIVE;
        editingMapMarkerInline = null;
        creatingMapMarkerInline = false;
        editingInteractiveMapInline = edit;
        rebuildContent();
    }
    private void loadGalleryScreenshots(GalleryMediaGrid grid, GameProfile profile,
            int generation) {
        String profileId = profile.safeProfileId();
        new Thread(() -> {
            List<GalleryScreenshotStore.Entry> screenshots = null;
            try (GalleryScreenshotStore store = new GalleryScreenshotStore(this)) {
                screenshots = store.list(profileId);
            } catch (Exception ignored) {
            }
            List<GalleryScreenshotStore.Entry> result = screenshots;
            runOnUiThread(() -> {
                if (generation != galleryLoadGeneration || activeScreen != SCREEN_MAP
                        || selectedProfile != profile
                        || activeGalleryCategory != GALLERY_SCREENSHOTS) return;
                if (result == null) {
                    grid.showMessage(uiString(R.string.gallery_load_failed));
                    return;
                }
                grid.showItems(galleryScreenshotItems(result),
                        uiString(R.string.gallery_screenshots_empty));
            });
        }, "heimdall-gallery-screenshots").start();
    }

    private List<GalleryMediaGrid.Item> galleryScreenshotItems(
            List<GalleryScreenshotStore.Entry> screenshots) {
        List<GalleryMediaGrid.Item> items = new ArrayList<>();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm",
                Locale.getDefault());
        for (GalleryScreenshotStore.Entry entry : screenshots) {
            items.add(new GalleryMediaGrid.Item(entry.uri,
                    format.format(new Date(entry.createdAt)),
                    uiString(R.string.gallery_screenshot_detail), null, true));
        }
        return items;
    }

    private void showGalleryOther(GalleryMediaGrid grid, GameProfile profile) {
        grid.showItems(galleryOtherItems(profile), uiString(R.string.gallery_other_empty));
    }

    private List<GalleryMediaGrid.Item> galleryOtherItems(GameProfile profile) {
        List<GalleryMediaGrid.Item> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int number = 0;
        for (WidgetLayout.Item widget : profile.safeWidgetLayout().items) {
            if (!WidgetLayout.TYPE_CANVAS.equals(widget.type)
                    || widget.canvasConfig == null || !widget.canvasConfig.hasAsset()
                    || widget.canvasConfig.video) {
                continue;
            }
            CanvasConfig owner = widget.canvasConfig;
            int slideCount = owner.slides.isEmpty() ? 1 : owner.slides.size();
            for (int i = 0; i < slideCount; i++) {
                CanvasConfig image = owner.slideConfig(i);
                if (!seen.add(image.assetId)) continue;
                number++;
                File file = CanvasAssetStore.resolve(this, image.assetId);
                items.add(new GalleryMediaGrid.Item(file == null ? null : Uri.fromFile(file),
                        uiString(R.string.gallery_canvas_asset, number),
                        uiString(file == null ? R.string.gallery_canvas_missing
                                : R.string.gallery_canvas_detail), image, false));
            }
        }
        return items;
    }

    private GalleryMediaGrid.Item galleryMapItem(MapEntry map, int index) {
        String source = map.uri == null ? "" : map.uri.trim();
        Uri uri = source.isEmpty() ? null : source.contains("://")
                ? Uri.parse(source) : Uri.fromFile(new File(source));
        return new GalleryMediaGrid.Item(uri,
                nonEmpty(map.title, uiString(R.string.map_numbered, index + 1)),
                uiString(R.string.gallery_maps), null, false);
    }

    private void chooseGalleryCanvasTarget(GameProfile profile, GalleryMediaGrid.Item source) {
        if (profile == null || selectedProfile != profile || source == null) return;
        if (hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.canvas_save_layout_first));
            return;
        }
        List<WidgetLayout.Item> targets = profile.safeWidgetLayout()
                .findItems(WidgetLayout.TYPE_CANVAS);
        if (targets.isEmpty()) {
            showInformationPanel(uiString(R.string.gallery_canvas_choose_target),
                    uiString(R.string.gallery_canvas_no_target));
            return;
        }
        if (targets.size() == 1) {
            applyGalleryCanvasSource(profile, targets.get(0), source, 0, 0);
            return;
        }

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(12), dp(14), dp(12));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY,
                        HeimdallUi.RADIUS_PANEL, 2));
        TextView title = text(uiString(R.string.gallery_canvas_choose_target),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(42)));
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, dp(350)));
        final PanelOverlay[] overlay = new PanelOverlay[1];
        for (int i = 0; i < targets.size(); i++) {
            WidgetLayout.Item target = targets.get(i);
            View row = galleryCanvasTargetRow(target, i + 1, () -> {
                if (overlay[0] != null) {
                    dismissPanelAnimated(overlay[0], () ->
                            applyGalleryCanvasSource(profile, target, source, 0, 0));
                }
            });
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(74));
            rowParams.setMargins(0, dp(3), 0, dp(3));
            list.addView(row, rowParams);
        }
        Button close = canvasOptionButton(R.string.common_close, () -> {
            if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
        });
        shell.addView(close);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(520), -2, Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlay[0] = showPanelOverlay(shell, params, null);
    }

    private View galleryCanvasTargetRow(WidgetLayout.Item target, int number,
            Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(5), dp(5), dp(9), dp(5));
        row.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuControl(this, HeimdallUi.RADIUS_CARD, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.LIST_CONTROL,
                        HeimdallUi.RADIUS_CARD, 1));
        CanvasConfig config = target.canvasConfig;
        boolean hasAsset = config != null && config.hasAsset();
        FrameLayout preview = new FrameLayout(this);
        preview.setBackgroundColor(0xFF05070A);
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.addView(image, new FrameLayout.LayoutParams(-1, -1));
        TextView state = text(uiString(hasAsset
                ? R.string.gallery_loading_preview : R.string.gallery_canvas_empty_preview),
                10, MUTED, false);
        state.setGravity(Gravity.CENTER);
        preview.addView(state, new FrameLayout.LayoutParams(-1, -1));
        row.addView(preview, new LinearLayout.LayoutParams(dp(74), -1));
        if (hasAsset) {
            File file = CanvasAssetStore.resolve(this, config.assetId);
            if (file == null) {
                UiText.setText(state, R.string.gallery_image_unavailable);
            } else if (config.video) {
                UiText.setText(state, R.string.gallery_canvas_video_preview);
            } else {
                GalleryThumbnailLoader.load(this, Uri.fromFile(file), image, available -> {
                    state.setVisibility(available ? View.GONE : View.VISIBLE);
                    if (!available) UiText.setText(state, R.string.gallery_image_unavailable);
                });
            }
        }
        int label = hasAsset ? R.string.gallery_canvas_target_filled
                : R.string.gallery_canvas_target_empty;
        TextView title = text(uiString(label, number), 13, TEXT, true);
        title.setPadding(dp(12), 0, 0, 0);
        row.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        row.setContentDescription(uiString(label, number));
        row.setOnClickListener(view -> action.run());
        return row;
    }

    private void applyGalleryCanvasSource(GameProfile profile, WidgetLayout.Item target,
            GalleryMediaGrid.Item source, int frameWidth, int frameHeight) {
        if (!isCanvasTargetValid(profile, target) || selectedProfile != profile
                || hasUnsavedWidgetLayout()) return;
        cancelPendingCanvasImport();
        int width = frameWidth;
        int height = frameHeight;
        if (width <= 0 || height <= 0) {
            if (contentHost == null || contentHost.getWidth() <= 0
                    || contentHost.getHeight() <= 0) {
                showErrorAction(uiString(R.string.canvas_unavailable));
                return;
            }
            WidgetLayout layout = profile.safeWidgetLayout();
            width = Math.max(1, Math.round(target.w * contentHost.getWidth()
                    / (float) Math.max(1, layout.columns)) - dp(6) * 2);
            height = Math.max(1, Math.round(target.h * contentHost.getHeight()
                    / (float) Math.max(1, layout.rows)) - dp(6) * 2);
        }
        if (source.canvas != null) {
            CanvasConfig existing = source.canvas;
            if (!existing.hasAsset()
                    || CanvasAssetStore.resolve(this, existing.assetId) == null) {
                showErrorAction(uiString(R.string.gallery_image_unavailable));
                return;
            }
            if (!CanvasAnimationPolicy.canAssign(profile.safeWidgetLayout(), target,
                    existing.animated)) {
                showErrorAction(uiString(R.string.canvas_animated_profile_limit));
                return;
            }
            CanvasConfig draft = new CanvasConfig();
            draft.assetId = existing.assetId;
            draft.animated = existing.animated;
            draft.video = existing.video;
            if (target.canvasConfig != null) draft.shape = target.canvasConfig.shape;
            showCanvasCompositionEditor(profile, target, draft, true, width, height, true);
        } else if (source.uri != null) {
            importCanvasImage(profile, target, source.uri, width, height, true);
        } else {
            showErrorAction(uiString(R.string.gallery_image_unavailable));
        }
    }

    private void showGalleryScreenshot(GalleryMediaGrid.Item item) {
        if (item.uri == null) {
            showErrorAction(uiString(R.string.gallery_image_unavailable));
            return;
        }
        GameProfile profile = selectedProfile;
        final PanelOverlay[] overlay = new PanelOverlay[1];
        GalleryPhotoViewer viewer = new GalleryPhotoViewer(this, item.uri, item.title, () -> {
            if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
        }, () -> showGalleryMediaActions(profile, item, overlay[0]));
        overlay[0] = showPanelOverlay(viewer,
                new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER), viewer::release);
    }

    private void showGalleryCanvas(GalleryMediaGrid.Item item) {
        CanvasConfig config = item.canvas;
        if (config == null || !config.hasAsset()
                || CanvasAssetStore.resolve(this, config.assetId) == null) {
            showErrorAction(uiString(R.string.gallery_image_unavailable));
            return;
        }
        GameProfile profile = selectedProfile;
        final PanelOverlay[] overlay = new PanelOverlay[1];
        FullscreenImageViewer viewer = new FullscreenImageViewer(this, config,
                new FullscreenImageViewer.Listener() {
                    @Override public void onClose() {
                        if (overlay[0] != null) dismissPanelAnimated(overlay[0]);
                    }
                    @Override public void onEditComposition() { }
                }, item.uri == null ? null
                        : () -> showGalleryMediaActions(profile, item, overlay[0]));
        canvasOverlayActive = true;
        activeCanvasFullscreenViewer = viewer;
        updateCanvasPlayback();
        overlay[0] = showPanelOverlay(viewer,
                new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER), () -> {
                    if (activeCanvasFullscreenViewer == viewer) {
                        activeCanvasFullscreenViewer = null;
                    }
                    canvasOverlayActive = false;
                    viewer.release();
                    updateCanvasPlayback();
                });
        if (overlay[0] == null) {
            activeCanvasFullscreenViewer = null;
            canvasOverlayActive = false;
            viewer.release();
            updateCanvasPlayback();
        }
    }

    private void showGalleryMediaActions(GameProfile profile, GalleryMediaGrid.Item item,
            PanelOverlay viewer) {
        if (profile != selectedProfile || !panelOverlays.contains(viewer)) return;
        showLibraryActions(item.title,
                new int[] { R.string.gallery_use_for_canvas, R.string.gallery_remove_reference },
                item.uri == null ? null : () -> dismissPanelAnimated(viewer,
                        () -> chooseGalleryCanvasTarget(profile, item)),
                !item.removable ? null : () -> dismissPanelAnimated(viewer, () -> {
                    if (profile == selectedProfile) confirmGalleryScreenshotRemoval(item.uri);
                }));
    }
    private void confirmGalleryScreenshotRemoval(Uri uri) {
        if (uri == null || selectedProfile == null) return;
        GameProfile profile = selectedProfile;
        String profileId = profile.safeProfileId();
        showSettingsDecisionPanel(uiString(R.string.gallery_remove_reference),
                uiString(R.string.gallery_remove_screenshot_confirm), null, null,
                uiString(R.string.gallery_remove_reference), () -> {
                    new Thread(() -> {
                        try (GalleryScreenshotStore store = new GalleryScreenshotStore(this)) {
                            store.remove(profileId, uri);
                        } catch (Exception ignored) {
                            runOnUiThread(() -> showErrorAction(
                                    uiString(R.string.gallery_load_failed)));
                            return;
                        }
                        runOnUiThread(() -> {
                            if (selectedProfile == profile && activeScreen == SCREEN_MAP
                                    && activeGalleryCategory == GALLERY_SCREENSHOTS) {
                                rebuildContent();
                            }
                        });
                    }, "heimdall-gallery-remove").start();
                });
    }

    private View createLocalMapPage() {
        GameProfile profile = selectedProfile;
        List<MapEntry> maps = profile.safeMaps();
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));

        for (int i = 0; i < maps.size(); i++) {
            MapEntry map = maps.get(i);
            String title = nonEmpty(map.title, uiString(R.string.map_numbered, i + 1));
            if (list.getChildCount() > 0) list.addView(LibraryPageUi.divider(this));
            list.addView(LibraryPageUi.row(this, R.drawable.ic_map, title,
                    uiString(R.string.map_local), () -> {
                        if (!selectLibraryMap(profile, map)) return;
                        openMapFullscreen(MAP_VIEW_LOCAL);
                    }, () -> showLocalMapActions(profile, map, title)));
        }

        if (!normalizeInteractiveMapUrl(profile.interactiveMapUrl).isEmpty()) {
            if (list.getChildCount() > 0) list.addView(LibraryPageUi.divider(this));
            String type = uiString(R.string.map_interactive);
            String title = nonEmpty(profile.interactiveMapTitle, type);
            list.addView(LibraryPageUi.row(this, R.drawable.ic_open_external, title,
                    type.equals(title) ? "" : type, () -> {
                        if (selectedProfile == profile) openGalleryInteractiveMap(false);
                    }, null));
        }
        if (list.getChildCount() == 0) addLibraryEmptyMessage(list, R.string.map_empty);
        return scroll;
    }

    private void showMapAddActions(GameProfile profile) {
        boolean hasInteractiveMap = !normalizeInteractiveMapUrl(profile.interactiveMapUrl).isEmpty();
        showLibraryActions(uiString(R.string.library_add),
                new int[] { R.string.map_add, R.string.library_add_interactive_map },
                () -> {
                    if (selectedProfile == profile) chooseMapFile();
                }, hasInteractiveMap ? null : () -> {
                    if (selectedProfile == profile) openGalleryInteractiveMap(true);
                });
    }

    private boolean selectLibraryMap(GameProfile profile, MapEntry map) {
        if (selectedProfile != profile) return false;
        int index = profile.safeMaps().indexOf(map);
        if (index < 0) return false;
        activeLocalMapIndex = index;
        return true;
    }

    private void showLocalMapActions(GameProfile profile, MapEntry map, String title) {
        showLibraryActions(title, new int[] { R.string.map_rename, R.string.map_delete,
                        R.string.gallery_use_for_canvas },
                () -> {
                    if (selectLibraryMap(profile, map)) renameSelectedLocalMap();
                }, () -> {
                    if (selectLibraryMap(profile, map)) deleteSelectedLocalMap();
                }, isImageDocument(map.uri, map.title) ? () -> {
                    if (selectLibraryMap(profile, map)) {
                        chooseGalleryCanvasTarget(profile, galleryMapItem(map, activeLocalMapIndex));
                    }
                } : null);
    }
    private Bitmap loadLocalMapBitmap(String uriString, String fileName, int maxSide) {
        if (uriString == null || uriString.trim().length() == 0) {
            return null;
        }
        Uri uri = Uri.parse(uriString.contains("://") ? uriString : "file://" + uriString);
        if (isPdfDocument(uriString, fileName)) {
            return renderPdfFirstPage(uri, maxSide);
        }
        if (isImageDocument(uriString, fileName)) {
            return decodeImagePreview(uri, maxSide);
        }
        return null;
    }

    private View createInteractiveMapPage() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), 0, dp(4), dp(4));

        String savedUrl = selectedProfile.interactiveMapUrl == null
                ? ""
                : selectedProfile.interactiveMapUrl.trim();
        if (editingInteractiveMapInline || savedUrl.length() == 0) {
            addInteractiveMapEditor(panel);
            return panel;
        }

        LinearLayout toolbar = interactiveMapToolbar();
        addInteractiveMapLoadIndicator(toolbar, false);
        addMapIconTool(toolbar, R.drawable.ic_arrow_back,
                uiString(R.string.common_previous), () -> {
            if (activeMapWebView != null && activeMapWebView.canGoBack()) {
                activeMapWebView.goBack();
            }
        });
        addMapIconTool(toolbar, R.drawable.ic_arrow_forward,
                uiString(R.string.common_next), () -> {
            if (activeMapWebView != null && activeMapWebView.canGoForward()) {
                activeMapWebView.goForward();
            }
        });
        addMapIconTool(toolbar, R.drawable.ic_refresh,
                uiString(R.string.common_refresh), () -> {
            if (activeMapWebView != null) {
                activeMapWebView.reload();
            }
        });
        addInteractiveMapBrowserTools(toolbar);
        addMapIconTool(toolbar, R.drawable.ic_fullscreen,
                uiString(R.string.common_fullscreen),
                () -> openMapFullscreen(MAP_VIEW_INTERACTIVE));
        addMapIconTool(toolbar, R.drawable.ic_edit,
                uiString(R.string.map_edit_interactive), () -> {
            editingInteractiveMapInline = true;
            rebuildContent();
        });
        addMapIconTool(toolbar, R.drawable.ic_open_external,
                uiString(R.string.common_open_external), this::openInteractiveMapExternally);
        panel.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(50)));

        FrameLayout browserFrame = new FrameLayout(this);
        LinearLayout.LayoutParams browserParams = new LinearLayout.LayoutParams(-1, 0, 1);
        browserParams.setMargins(0, dp(4), 0, 0);
        panel.addView(browserFrame, browserParams);

        try {
            activeMapWebView = buildInteractiveMapWebView();
            browserFrame.addView(activeMapWebView, new FrameLayout.LayoutParams(-1, -1));
            loadInteractiveMap(activeMapWebView);
        } catch (Exception ex) {
            activeMapWebView = null;
            updateMapWebStatusError(R.string.map_embedded_browser_unavailable);
            TextView error = text(uiString(R.string.map_embedded_browser_unavailable),
                    13, DANGER, false);
            error.setGravity(Gravity.CENTER);
            browserFrame.addView(error, new FrameLayout.LayoutParams(-1, -1));
        }
        return panel;
    }

    private void addInteractiveMapEditor(LinearLayout panel) {
        LinearLayout card = inlineEditorCard(panel,
                selectedProfile.interactiveMapUrl == null || selectedProfile.interactiveMapUrl.trim().length() == 0
                        ? uiString(R.string.map_add_interactive)
                        : uiString(R.string.map_edit_interactive));
        EditText titleInput = inlineEditText(
                nonEmpty(selectedProfile.interactiveMapTitle,
                        uiString(R.string.map_interactive)),
                uiString(R.string.map_name));
        card.addView(titleInput, blockParams(42, 0, 8));
        EditText urlInput = inlineEditText(
                selectedProfile.interactiveMapUrl == null ? "" : selectedProfile.interactiveMapUrl,
                "https://map.example.com");
        urlInput.setSingleLine(true);
        card.addView(urlInput, blockParams(42, 0, 8));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(actions, new LinearLayout.LayoutParams(-1, dp(48)));
        if (selectedProfile.interactiveMapUrl != null
                && selectedProfile.interactiveMapUrl.trim().length() > 0) {
            actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
                runAfterTextInputFocusRelease(() -> {
                    editingInteractiveMapInline = false;
                    rebuildContent();
                });
            }));
        }
        Button confirm = editorButton(uiString(R.string.map_save_and_open), () -> {
            String normalized = normalizeInteractiveMapUrl(urlInput.getText().toString());
            if (normalized.length() == 0) {
                showErrorAction(uiString(R.string.map_invalid_url));
                return;
            }
            String title = nonEmpty(titleInput.getText().toString(),
                    uiString(R.string.map_interactive));
            runAfterTextInputFocusRelease(() -> {
                selectedProfile.interactiveMapTitle = title;
                selectedProfile.interactiveMapUrl = normalized;
                ProfileStore.saveProfiles(this, profiles);
                editingInteractiveMapInline = false;
                activeMapViewerMode = MAP_VIEW_INTERACTIVE;
                mapWebCurrentUrl = null;
                rebuildContent();
            });
        });
        HeimdallUi.applyPrimaryActionButton(this, confirm);
        actions.addView(confirm);
    }

    private WebView buildInteractiveMapWebView() {
        InteractiveMapWebView webView = new InteractiveMapWebView(this);
        webView.setOnTextInputRequested(this::requestInteractiveMapTextInput);
        webView.setBackgroundColor(0xFF05070A);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        InteractiveMapBrowserSettings.apply(this, settings,
                selectedProfile.interactiveMapBrowserMode);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(webView, true);
        }
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int progress) {
                if (progress < 100) {
                    updateMapWebStatusLoading();
                }
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                activeMapWebError = false;
                updateMapWebStatusLoading();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleInteractiveMapNavigation(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleInteractiveMapNavigation(Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (url != null && (url.startsWith("https://") || url.startsWith("http://"))) {
                    mapWebCurrentUrl = url;
                }
                if (!activeMapWebError) {
                    updateMapWebStatusLoaded();
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    activeMapWebError = true;
                    updateMapWebStatusError(R.string.map_load_failed);
                }
            }
        });
        return webView;
    }

    private void loadInteractiveMap(WebView webView) {
        String baseUrl = normalizeInteractiveMapUrl(selectedProfile.interactiveMapUrl);
        String url = normalizeInteractiveMapUrl(mapWebCurrentUrl);
        webView.loadUrl(url.length() == 0 ? baseUrl : url);
    }

    private boolean handleInteractiveMapNavigation(Uri uri) {
        String scheme = uri == null ? "" : nonEmpty(uri.getScheme(), "").toLowerCase(Locale.US);
        if ("http".equals(scheme) || "https".equals(scheme)) {
            return false;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ex) {
            updateMapWebStatusError(R.string.map_link_open_failed);
        }
        return true;
    }

    private String normalizeInteractiveMapUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.length() == 0) {
            return "";
        }
        if (!value.contains("://")) {
            value = "https://" + value;
        }
        try {
            Uri uri = Uri.parse(value);
            String scheme = nonEmpty(uri.getScheme(), "").toLowerCase(Locale.US);
            if (("http".equals(scheme) || "https".equals(scheme))
                    && uri.getHost() != null && uri.getHost().trim().length() > 0) {
                return uri.toString();
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private void openInteractiveMapExternally() {
        if (releaseInteractiveMapTextInputThen(this::openInteractiveMapExternally)) {
            return;
        }
        String url = normalizeInteractiveMapUrl(selectedProfile.interactiveMapUrl);
        if (url.length() == 0) {
            showErrorAction(uiString(R.string.map_add_interactive_first));
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ex) {
            showErrorAction(uiString(R.string.map_external_browser_failed));
        }
    }

    private void updateMapWebStatusLoading() {
        if (activeMapLoadIndicator != null) {
            activeMapLoadIndicator.setLoading();
        }
    }

    private void updateMapWebStatusLoaded() {
        if (activeMapLoadIndicator != null) {
            activeMapLoadIndicator.setLoaded();
        }
    }

    private void updateMapWebStatusError(int descriptionRes) {
        if (activeMapLoadIndicator == null) {
            return;
        }
        activeMapLoadIndicator.setError(descriptionRes);
    }

    private void chooseMapFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf", "text/html"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_MAP_FILE);
        } catch (Exception ex) {
            showErrorAction(uiString(R.string.error_system_file_picker));
        }
    }

    private void openProfileMap() {
        MapEntry map = selectedLocalMap();
        if (map == null || map.uri.trim().length() == 0) {
            showErrorAction(uiString(R.string.map_choose_file_first));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri = Uri.parse(map.uri.trim());
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        boolean pdf = isPdfDocument(map.uri, map.title);
        if (pdf) {
            intent.setDataAndType(uri, "application/pdf");
        } else {
            intent.setDataAndType(uri, "*/*");
        }
        startExternalActivity(intent, uiString(R.string.map_open_chooser),
                R.string.map_open_failed, pdf);
    }

    private MapEntry selectedLocalMap() {
        List<MapEntry> maps = selectedProfile.safeMaps();
        if (maps.isEmpty()) {
            activeLocalMapIndex = 0;
            return null;
        }
        activeLocalMapIndex = Math.max(0, Math.min(activeLocalMapIndex, maps.size() - 1));
        return maps.get(activeLocalMapIndex);
    }

    private void renameSelectedLocalMap() {
        MapEntry map = selectedLocalMap();
        if (map == null) {
            return;
        }

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(16), dp(14), dp(16), dp(12));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        TextView title = text(uiString(R.string.map_rename_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(38)));

        TextView label = text(uiString(R.string.map_name),
                HeimdallUi.TYPE_LABEL, MUTED, true);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, dp(26));
        labelParams.setMargins(0, dp(4), 0, 0);
        shell.addView(label, labelParams);

        EditText input = inlineEditText(nonEmpty(map.title,
                uiString(R.string.common_map_fallback)), uiString(R.string.map_name));
        input.setSingleLine(true);
        input.setSelectAllOnFocus(true);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, dp(48));
        inputParams.setMargins(0, 0, 0, dp(14));
        shell.addView(input, inputParams);

        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(56)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));
        Button save = editorButton(uiString(R.string.common_save), () -> {
            if (overlayHolder[0] == null) {
                return;
            }
            dismissPanelAnimated(overlayHolder[0], () -> {
                map.title = nonEmpty(input.getText().toString(),
                        uiString(R.string.common_map_fallback));
                selectedProfile.syncLegacyMapFields();
                ProfileStore.saveProfiles(this, profiles);
                rebuildContent();
            });
        });
        HeimdallUi.applyPrimaryActionButton(this, save);
        actions.addView(save);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(560), -2, Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlayHolder[0] = showPanelOverlay(shell, params, null);
        requestPanelTextInput(overlayHolder[0], input);
    }

    private void deleteSelectedLocalMap() {
        MapEntry map = selectedLocalMap();
        if (map == null) {
            return;
        }
        showSettingsDecisionPanel(
                uiString(R.string.map_delete_title),
                uiString(R.string.map_delete_message,
                        nonEmpty(map.title, uiString(R.string.common_map_fallback))),
                null,
                null,
                uiString(R.string.common_delete),
                () -> {
                    if (!selectedProfile.removeMapAt(activeLocalMapIndex)) {
                        return;
                    }
                    activeLocalMapIndex = Math.max(0,
                            Math.min(activeLocalMapIndex, selectedProfile.maps.size() - 1));
                    ProfileStore.saveProfiles(this, profiles);
                    rebuildContent();
                });
    }

    private String documentDisplayName(Uri uri) {
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String name = cursor.getString(index);
                    if (name != null && name.trim().length() > 0) {
                        return name.trim();
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return "";
    }

    private String stripFileExtension(String name) {
        String value = name == null ? "" : name.trim();
        int dot = value.lastIndexOf('.');
        return dot > 0 ? value.substring(0, dot) : value;
    }

    private String markerLabel(MapMarker marker) {
        String position = nonEmpty(marker.position,
                uiString(R.string.map_marker_position_missing));
        return uiString(R.string.map_marker_summary,
                nonEmpty(marker.title, uiString(R.string.map_marker_fallback)), position);
    }

    private void showMapMarkerDetail(MapMarker marker) {
        showInformationPanel(
                nonEmpty(marker.title, uiString(R.string.map_marker_title)),
                uiString(R.string.map_marker_detail,
                        nonEmpty(marker.position, uiString(R.string.common_not_set)),
                        nonEmpty(marker.note, uiString(R.string.map_marker_no_note))));
    }

    private void showMapMarkerEditor(AlertDialog[] parentDialogHolder, MapMarker editingMarker) {
        editingMapMarkerInline = editingMarker;
        creatingMapMarkerInline = editingMarker == null;
        showMapPanel();
    }

    private void addMapMarkerInlineEditor(LinearLayout panel, MapMarker editingMarker) {
        boolean editing = editingMarker != null;
        LinearLayout card = inlineEditorCard(panel, uiString(editing
                ? R.string.map_marker_edit : R.string.map_marker_add));

        TextView titleLabel = text(uiString(R.string.map_marker_name), 12, MUTED, true);
        card.addView(titleLabel, new LinearLayout.LayoutParams(-1, dp(22)));
        EditText titleInput = inlineEditText(editing ? editingMarker.title : "",
                uiString(R.string.map_marker_name_hint));
        card.addView(titleInput, blockParams(42, 0, 8));

        TextView positionLabel = text(uiString(R.string.map_marker_position),
                12, MUTED, true);
        card.addView(positionLabel, new LinearLayout.LayoutParams(-1, dp(22)));
        EditText positionInput = inlineEditText(editing ? editingMarker.position : "",
                uiString(R.string.map_marker_position_hint));
        card.addView(positionInput, blockParams(42, 0, 8));

        TextView noteLabel = text(uiString(R.string.map_marker_note), 12, MUTED, true);
        card.addView(noteLabel, new LinearLayout.LayoutParams(-1, dp(22)));
        EditText noteInput = inlineEditText(editing ? editingMarker.note : "",
                uiString(R.string.map_marker_note_hint));
        noteInput.setSingleLine(false);
        noteInput.setMinLines(4);
        noteInput.setGravity(Gravity.TOP | Gravity.LEFT);
        card.addView(noteInput, blockParams(112, 0, 8));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(actions, new LinearLayout.LayoutParams(-1, dp(48)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            editingMapMarkerInline = null;
            creatingMapMarkerInline = false;
            rebuildContent();
        }));
        actions.addView(editorButton(uiString(R.string.common_save), () -> {
            String title = nonEmpty(titleInput.getText().toString(),
                    uiString(R.string.map_marker_fallback));
            String position = positionInput.getText().toString().trim();
            String note = noteInput.getText().toString().trim();
            if (editing) {
                editingMarker.title = title;
                editingMarker.position = position;
                editingMarker.note = note;
            } else {
                selectedProfile.mapMarkers.add(new MapMarker(title, note, position));
            }
            ProfileStore.saveProfiles(this, profiles);
            editingMapMarkerInline = null;
            creatingMapMarkerInline = false;
            showMapPanel();
        }));
    }

    private void copyMapMarker(MapMarker marker) {
        ClipboardManager manager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (manager == null) {
            showErrorAction(uiString(R.string.map_marker_copy_failed));
            return;
        }
        String content = uiString(R.string.map_marker_clipboard_content,
                nonEmpty(marker.title, uiString(R.string.map_marker_fallback)),
                nonEmpty(marker.position, uiString(R.string.map_marker_position_missing)),
                nonEmpty(marker.note, ""));
        manager.setPrimaryClip(ClipData.newPlainText(
                nonEmpty(marker.title, uiString(R.string.map_marker_title)), content));
        showAction(uiString(R.string.map_marker_copied));
    }

    private GuideAskSearch.Source pendingGuideAskSource;
    private GuideAskSession guideAskSession = new GuideAskSession();
    private GuideAskPanel guideConversationPanel;
    private boolean guideLibraryVisible;
    private GuideEntry lastGuideRead;
    private boolean guideArchiveTabVisible;

    private void showGuidePanel() {
        switchPlayScreen(SCREEN_GUIDE);
    }

    private View createGuideConversationPage() {
        GameProfile profile = selectedProfile;
        List<GuideEntry> guides = new ArrayList<>();
        for (GuideEntry guide : profile.guides) {
            if (isInlineTextGuide(guide) || GuideEntry.TYPE_LINK.equals(guide.type)) {
                guides.add(guide);
            }
        }

        GuideAskPanel[] holder = new GuideAskPanel[1];
        GuideRomObservation[] observedGame = new GuideRomObservation[1];
        int[] probeGeneration = {0};
        if (guideConversationGameChanged(GameContextTracker.latest())) {
            guideAskSession = new GuideAskSession();
        }
        Button library = pageActionButton(uiString(R.string.guide_library),
                R.drawable.ic_guide, () -> showGuideLibrary(true));
        bindGuideLibrarySwipe(library, true);
        GuideAskPanel panel = new GuideAskPanel(this, guides, profile,
                nonEmpty(profile.packageHint, ""), library, guideAskSession,
                new GuideAskPanel.Listener() {
                    @Override public void afterTextInput(Runnable action) {
                        runAfterTextInputFocusRelease(action);
                    }

                    @Override public void observeRom(
                            java.util.function.Consumer<GuideRomObservation> callback) {
                        observedGame[0] = null;
                        int request = ++probeGeneration[0];
                        long started = System.currentTimeMillis();
                        ThorAccessibilityService service = ThorAccessibilityService.getInstance();
                        if (service != null) service.refreshForegroundApp();
                        ForegroundAppTracker.Snapshot foreground = ForegroundAppTracker.latest();
                        final ForegroundAppTracker.Snapshot upper = foreground != null
                                && foreground.displayId == Display.DEFAULT_DISPLAY
                                && foreground.observedAtMs >= started ? foreground : null;
                        GameContextSnapshot prior = GameContextTracker.latest();
                        if (upper == null && gameContextController != null && gameContextRouteAvailable()) {
                            java.util.function.Consumer<ShizukuGameContextController.GuideRead> finish =
                                    reading -> {
                                if (request != probeGeneration[0] || !isOpen()) return;
                                probeGeneration[0]++;
                                UpperGameActivity shell = reading == null ? null : reading.upper;
                                ForegroundAppTracker.Snapshot scope = shell == null ? null : shell.foreground;
                                GameContextSnapshot rom = reading == null ? GameContextSnapshot.UNKNOWN : reading.game;
                                GuideNativeGame app = GuideNativeGame.detect(AssistantActivity.this, scope, profile);
                                finishObservation(new GuideRomObservation(scope, scope, rom,
                                        prior, "", profiles, app, shell), callback);
                            };
                            uiHandler.postDelayed(() -> finish.accept(null), 3800L);
                            gameContextController.readUpperForGuide(finish);
                            return;
                        }
                        GuideNativeGame nativeApp = GuideNativeGame.detect(
                                AssistantActivity.this, upper, profile);
                        if (nativeApp != null) {
                            finishObservation(new GuideRomObservation(upper, upper,
                                    GameContextSnapshot.UNKNOWN, prior, "", profiles, nativeApp), callback);
                            return;
                        }
                        GameContextSnapshot[] reply = {null};
                        String[] history = {null};
                        Runnable finish = () -> {
                            if (request != probeGeneration[0] || !isOpen()) return;
                            probeGeneration[0]++;
                            finishObservation(new GuideRomObservation(upper, foreground,
                                    reply[0] == null ? GameContextSnapshot.UNKNOWN : reply[0],
                                    prior, nonEmpty(history[0], ""), profiles), callback);
                        };
                        Runnable finishIfReady = () -> {
                            if (reply[0] != null && (reply[0].state != GameContextSnapshot.State.UNKNOWN
                                    || history[0] != null)) finish.run();
                        };
                        uiHandler.postDelayed(finish, 1500L);
                        String pkg = foreground == null || foreground.displayId != Display.DEFAULT_DISPLAY
                                ? "" : foreground.packageName;
                        GuideRetroArchHistory.read(pkg, title -> runOnUiThread(() -> {
                            history[0] = title;
                            finishIfReady.run();
                        }));
                        if (gameContextController == null || upper == null) {
                            reply[0] = GameContextSnapshot.UNKNOWN;
                            finishIfReady.run();
                        } else {
                            gameContextController.readForGuide(upper, snapshot -> runOnUiThread(() -> {
                                reply[0] = snapshot;
                                finishIfReady.run();
                            }));
                        }
                    }

                    private void finishObservation(GuideRomObservation result,
                            java.util.function.Consumer<GuideRomObservation> callback) {
                        observedGame[0] = result;
                        HeimdallStabilityDiagnostics.recordGameContextDiagnostic(
                                AssistantActivity.this, "guide probe state=" + result.game.state
                                + " scope=" + (result.privilegedActivity != null ? "privileged"
                                    : result.upper != null ? "accessibility" : "unavailable")
                                + " historyCandidate=" + result.usesHistory()
                                + " bindings=" + result.boundTitles.size());
                        callback.accept(result);
                    }

                    @Override public void validateBeforeDelivery(
                            java.util.function.Consumer<Boolean> callback) {
                        GuideRomObservation expected = observedGame[0];
                        if (expected == null || expected.privilegedActivity == null
                                || gameContextController == null) {
                            callback.accept(true);
                            return;
                        }
                        boolean[] completed = {false};
                        java.util.function.Consumer<ShizukuGameContextController.GuideRead> finish = reading -> {
                            if (completed[0]) return;
                            completed[0] = true;
                            callback.accept(isOpen() && expected.matchesFreshRead(reading, guideAskSession.game));
                        };
                        uiHandler.postDelayed(() -> finish.accept(null), 3800L);
                        gameContextController.readUpperForGuide(finish);
                    }

                    @Override public boolean isOpen() {
                        return selectedProfile == profile && activeScreen == SCREEN_GUIDE
                                && !guideLibraryVisible && viewingGuideInline == null
                                && editingGuideTypeInline == null && holder[0] != null
                                && holder[0].isAttachedToWindow();
                    }

                    @Override public boolean isCurrent() {
                        if (!isOpen()) return false;
                        GuideRomObservation observed = observedGame[0];
                        if (!guideObservationChanged(observed, GameContextTracker.latest())) return true;
                        showAction(uiString(R.string.guide_ask_game_changed));
                        return false;
                    }

                    @Override public void onSource(GuideAskSearch.Source source) {
                        if (source.guide != null) {
                            if (selectedProfile == profile && profile.guides.contains(source.guide)) {
                                pendingGuideAskSource = source;
                                openGuide(source.guide);
                            } else {
                                showErrorAction(uiString(R.string.guide_ask_source_failed));
                            }
                            return;
                        }
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(source.url)));
                        } catch (Exception failure) {
                            showErrorAction(uiString(R.string.guide_ask_source_failed));
                        }
                    }

                    @Override public void onServiceSettings() {
                        if (!isOpen()) return;
                        activeSettingsSection = SETTINGS_TRANSLATION;
                        settingsGuideAiSelected = true;
                        settingsAiEditorVisible = false;
                        showSettingsPanel();
                    }

                    @Override public void onGameChanged() {
                        if (!isOpen()) return;
                        guideAskSession = new GuideAskSession();
                        refreshCurrentPlayContent(SCREEN_GUIDE);
                    }
                });
        holder[0] = panel;
        guideConversationPanel = panel;
        panel.setForegroundGame(GuideNativeGame.detect(
                this, ForegroundAppTracker.latest(), profile));
        for (EditText input : panel.inputs()) bindTextInputFocus(input);
        panel.post(panel::refreshGameTitle);
        return panel;
    }

    private void syncGuideForeground(ForegroundAppTracker.Snapshot foreground) {
        if (activeScreen != SCREEN_GUIDE || guideLibraryVisible || viewingGuideInline != null
                || editingGuideTypeInline != null || guideConversationPanel == null
                || !guideConversationPanel.isAttachedToWindow()) return;
        GameContextSnapshot snapshot = GameContextTracker.latest();
        if (guideConversationGameChanged(snapshot)) {
            resetGuideConversationIfGameChanged(snapshot);
            return;
        }
        guideConversationPanel.setForegroundGame(GuideNativeGame.detect(this, foreground, selectedProfile));
    }

    private boolean guideConversationGameChanged(GameContextSnapshot snapshot) {
        return guideObservationChanged(guideAskSession.observation, snapshot);
    }

    private boolean guideObservationChanged(GuideRomObservation observation,
            GameContextSnapshot snapshot) {
        return observation != null
                && ((observation.nativeApp != null && ForegroundAppTracker.isUpperLauncherVisible())
                    || observation.changed(ForegroundAppTracker.latest(), snapshot, guideAskSession.game));
    }

    private void resetGuideConversationIfGameChanged(GameContextSnapshot snapshot) {
        if (!guideConversationGameChanged(snapshot)) return;
        guideAskSession = new GuideAskSession();
        if (activeScreen == SCREEN_GUIDE && !guideLibraryVisible
                && viewingGuideInline == null && editingGuideTypeInline == null) {
            refreshCurrentPlayContent(SCREEN_GUIDE);
            showAction(uiString(R.string.guide_ask_game_changed));
        }
    }

    private void showGuideLibrary(boolean visible) {
        if (releaseTextInputFocusThen(() -> showGuideLibrary(visible))) return;
        guideLibraryVisible = visible;
        refreshCurrentPlayContent(SCREEN_GUIDE);
    }

    private void bindGuideLibrarySwipe(View handle, boolean opening) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float startX;
            private float startY;

            @Override public boolean onTouch(View view, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    startX = event.getRawX();
                    startY = event.getRawY();
                } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    float dx = event.getRawX() - startX;
                    if ((opening ? -dx : dx) > dp(40)
                            && Math.abs(dx) > Math.abs(event.getRawY() - startY)) {
                        view.setPressed(false);
                        showGuideLibrary(opening);
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private View createGuideAskHistory() {
        return new GuideAskHistoryPanel(this, url -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception unavailable) {
                showErrorAction(uiString(R.string.guide_ask_source_failed));
            }
        }, (question, remove) -> showSettingsDecisionPanel(
                uiString(R.string.guide_ask_history_delete),
                uiString(R.string.guide_ask_history_delete_message,
                        GuideAskSearch.bounded(question, 120)),
                null, null, uiString(R.string.common_delete), remove),
                removed -> guideAskSession.forgetSaved(
                        removed.optLong("time"), removed.optString("question")));
    }
    private View createGuidePage() {
        if (viewingGuideInline != null) {
            return createGuideReaderPage(viewingGuideInline);
        }
        if (editingGuideTypeInline != null) {
            return createGuideEditorPage(editingGuideTypeInline, editingGuideInline);
        }
        if (!guideLibraryVisible && selectedProfile != null) {
            return createGuideConversationPage();
        }
        return createGuideLibraryPage();
    }

    private View createGuideLibraryPage() {
        GameProfile profile = selectedProfile;
        LinearLayout root = createLibrarySurface();
        Button back = null;
        if (profile != null) {
            back = LibraryPageUi.action(this, "", () -> showGuideLibrary(false));
            back.setContentDescription(uiString(R.string.guide_ask_title));
            back.setGravity(Gravity.CENTER);
            setLeftIcon(back, R.drawable.ic_arrow_back, HeimdallUi.textColor(this), dp(19));
            bindGuideLibrarySwipe(back, false);
        }
        root.addView(libraryHeader(uiString(R.string.guide_library), back,
                profile == null ? null : () -> showGuideAddActions(profile)));
        if (profile == null) return root;

        FrameLayout content = new FrameLayout(this);
        LinearLayout tabs = new LinearLayout(this);
        root.addView(tabs, new LinearLayout.LayoutParams(-1, dp(43)));
        Button guides = LibraryPageUi.action(this, uiString(R.string.library_guide_materials),
                () -> selectGuideLibraryTab(false, content));
        Button archive = LibraryPageUi.action(this, uiString(R.string.guide_ask_history),
                () -> selectGuideLibraryTab(true, content));
        tabs.addView(guides, new LinearLayout.LayoutParams(0, -1, 1));
        tabs.addView(archive, new LinearLayout.LayoutParams(0, -1, 1));
        content.addView(createGuideMaterials(profile), new FrameLayout.LayoutParams(-1, -1));
        guides.setOnClickListener(view -> updateGuideLibraryTab(false, content, guides, archive));
        archive.setOnClickListener(view -> updateGuideLibraryTab(true, content, guides, archive));
        updateGuideLibraryTab(guideArchiveTabVisible, content, guides, archive);
        root.addView(LibraryPageUi.divider(this));
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        return root;
    }

    private void updateGuideLibraryTab(boolean archiveVisible, FrameLayout content,
            Button guides, Button archive) {
        selectGuideLibraryTab(archiveVisible, content);
        LibraryPageUi.styleTab(guides, !archiveVisible);
        LibraryPageUi.styleTab(archive, archiveVisible);
    }

    private void selectGuideLibraryTab(boolean archiveVisible, FrameLayout content) {
        guideArchiveTabVisible = archiveVisible;
        if (archiveVisible && content.getChildCount() == 1) {
            content.addView(createGuideAskHistory(), new FrameLayout.LayoutParams(-1, -1));
        }
        content.getChildAt(0).setVisibility(archiveVisible ? View.GONE : View.VISIBLE);
        if (content.getChildCount() > 1) {
            content.getChildAt(1).setVisibility(archiveVisible ? View.VISIBLE : View.GONE);
        }
    }

    private View createGuideMaterials(GameProfile profile) {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));

        GuideEntry resume = lastGuideRead != null && profile.guides.contains(lastGuideRead)
                ? lastGuideRead : profile.guides.stream()
                .filter(guide -> isInlineTextGuide(guide)
                        && (guide.readerAnchor > 0 || guide.readerScrollY > 0))
                .findFirst().orElse(null);
        if (resume != null) {
            addLibrarySectionLabel(list, R.string.library_continue_reading);
            list.addView(LibraryPageUi.row(this, R.drawable.ic_guide, guideLibraryTitle(resume),
                    uiString(R.string.library_last_read), () -> openLibraryGuide(profile, resume), null));
        }

        if (profile.guides.isEmpty()) {
            addLibraryEmptyMessage(list, R.string.guide_empty);
        } else {
            addLibrarySectionLabel(list, R.string.library_all_guides);
            for (int i = 0; i < profile.guides.size(); i++) {
                GuideEntry guide = profile.guides.get(i);
                if (i > 0) list.addView(LibraryPageUi.divider(this));
                int typeRes = R.string.guide_type_note;
                int icon = R.drawable.ic_edit;
                if (GuideEntry.TYPE_LINK.equals(guide.type)) {
                    typeRes = R.string.guide_type_link;
                    icon = R.drawable.ic_open_external;
                } else if (GuideEntry.TYPE_FILE.equals(guide.type)) {
                    typeRes = R.string.guide_type_file;
                    icon = R.drawable.ic_guide;
                }
                list.addView(LibraryPageUi.row(this, icon, guideLibraryTitle(guide), uiString(typeRes),
                        () -> openLibraryGuide(profile, guide),
                        () -> showGuideEntryActions(profile, guide)));
            }
        }
        return scroll;
    }

    private void openLibraryGuide(GameProfile profile, GuideEntry guide) {
        if (selectedProfile == profile && profile.guides.contains(guide)) openGuide(guide);
    }

    private String guideLibraryTitle(GuideEntry guide) {
        return nonEmpty(guide.title, uiString(R.string.common_guide_fallback));
    }

    private void showGuideAddActions(GameProfile profile) {
        showLibraryActions(uiString(R.string.library_add),
                new int[] { R.string.guide_add_note, R.string.guide_add_link, R.string.guide_add_file },
                () -> addGuideFromLibrary(profile, GuideEntry.TYPE_NOTE),
                () -> addGuideFromLibrary(profile, GuideEntry.TYPE_LINK),
                () -> addGuideFromLibrary(profile, GuideEntry.TYPE_FILE));
    }

    private void addGuideFromLibrary(GameProfile profile, String type) {
        if (selectedProfile == profile) showGuideEditor(null, type, null);
    }

    private void showGuideEntryActions(GameProfile profile, GuideEntry guide) {
        int copyLabel = GuideEntry.TYPE_LINK.equals(guide.type)
                ? R.string.guide_copy_link : R.string.guide_copy_content;
        showLibraryActions(guideLibraryTitle(guide),
                new int[] { copyLabel, R.string.guide_edit, R.string.guide_delete },
                () -> {
                    if (selectedProfile == profile && profile.guides.contains(guide)) {
                        copyGuideContent(guide);
                    }
                }, () -> {
                    if (selectedProfile == profile && profile.guides.contains(guide)) {
                        showGuideEditor(null, guide.type, guide);
                    }
                }, () -> deleteGuideFromLibrary(profile, guide));
    }

    private void deleteGuideFromLibrary(GameProfile profile, GuideEntry guide) {
        if (selectedProfile != profile || !profile.guides.remove(guide)) return;
        ProfileStore.saveProfiles(this, profiles);
        if (lastGuideRead == guide) lastGuideRead = null;
        if (editingGuideInline == guide) {
            editingGuideInline = null;
            editingGuideTypeInline = null;
        }
        if (viewingGuideInline == guide) {
            flushGuideReadingPosition();
            viewingGuideInline = null;
            guideReaderFullscreen = false;
            invalidateGuideTextCache();
        }
        showGuidePanel();
    }

    private LinearLayout createLibrarySurface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), 0, dp(12), dp(6));
        root.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 12)
                : HeimdallUi.surfacePanel(this, 12));
        return root;
    }

    private View libraryHeader(String title, Button back, Runnable add) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(53));
        if (back != null) header.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView name = LibraryPageUi.label(this, title, HeimdallUi.TYPE_EDITOR_TITLE, true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            name.setAccessibilityHeading(true);
        }
        header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        if (add != null) {
            Button button = LibraryPageUi.action(this, uiString(R.string.library_add), add);
            setLeftIcon(button, R.drawable.ic_add, HeimdallUi.accent(this), dp(17));
            button.setCompoundDrawablePadding(dp(4));
            header.addView(button, new LinearLayout.LayoutParams(-2, dp(44)));
        }
        return header;
    }

    private void addLibrarySectionLabel(LinearLayout list, int labelRes) {
        TextView label = LibraryPageUi.label(this, uiString(labelRes), HeimdallUi.TYPE_HELP, true);
        label.setTextColor(HeimdallUi.mutedTextColor(this));
        label.setPadding(dp(4), dp(14), 0, dp(3));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            label.setAccessibilityHeading(true);
        }
        list.addView(label, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addLibraryEmptyMessage(LinearLayout list, int messageRes) {
        TextView empty = LibraryPageUi.label(this, uiString(messageRes), HeimdallUi.TYPE_BODY, false);
        empty.setTextColor(HeimdallUi.mutedTextColor(this));
        empty.setPadding(dp(4), dp(18), dp(4), dp(12));
        list.addView(empty, new LinearLayout.LayoutParams(-1, -2));
    }

    private void showLibraryActions(String title, int[] labels, Runnable... actions) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(8), dp(14), dp(8));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY,
                        HeimdallUi.RADIUS_PANEL, 2));
        PanelOverlay[] overlay = new PanelOverlay[1];
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = LibraryPageUi.label(this, title, HeimdallUi.TYPE_EDITOR_TITLE, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            name.setAccessibilityHeading(true);
        }
        header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        Button close = gridCloseButton(() -> dismissPanelAnimated(overlay[0]));
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(44), dp(44)));
        shell.addView(header, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < labels.length; i++) {
            Runnable action = actions[i];
            if (action == null) continue;
            shell.addView(LibraryPageUi.divider(this));
            Button button = LibraryPageUi.action(this, uiString(labels[i]),
                    () -> dismissPanelAnimated(overlay[0], action));
            button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            shell.addView(button, new LinearLayout.LayoutParams(-1, dp(48)));
        }
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(500), -2, Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlay[0] = showPanelOverlay(shell, params, null);
    }
    private void showGuideEditor(AlertDialog[] parentDialogHolder, String type, GuideEntry editingGuide) {
        flushGuideReadingPosition();
        invalidateGuideTextCache();
        guideReaderFullscreen = false;
        viewingGuideInline = null;
        editingGuideInline = editingGuide;
        editingGuideTypeInline = GuideEntry.normalizeType(type);
        showGuidePanel();
    }

    private View createGuideEditorPage(String type, GuideEntry editingGuide) {
        boolean editing = editingGuide != null;
        boolean fileType = GuideEntry.TYPE_FILE.equals(type);
        boolean noteType = GuideEntry.TYPE_NOTE.equals(type);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(8);
        panel.setPadding(pad, pad, pad, pad);
        panel.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 12)
                : HeimdallUi.surfacePanel(this, 12));

        LinearLayout editor = new LinearLayout(this);
        editor.setOrientation(LinearLayout.VERTICAL);
        editor.setPadding(dp(10), dp(8), dp(10), dp(8));
        editor.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuPanel(this, 10)
                : HeimdallUi.insetPanel(this, 10));
        if (noteType) {
            ScrollView noteViewport = new ScrollView(this);
            int minEditorHeight = dp(300);
            FrameLayout noteForm = new FrameLayout(this);
            noteForm.addView(editor, new FrameLayout.LayoutParams(-1, minEditorHeight));
            noteViewport.addView(noteForm, new ScrollView.LayoutParams(-1, -2));
            noteViewport.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                ViewGroup.LayoutParams params = editor.getLayoutParams();
                int height = Math.max(minEditorHeight, bottom - top);
                if (params.height != height) {
                    params.height = height;
                    editor.setLayoutParams(params);
                }
            });
            panel.addView(noteViewport, new LinearLayout.LayoutParams(-1, 0, 1));
        } else {
            panel.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));
        }

        TextView editorTitle = text(uiString(editing
                        ? R.string.guide_edit_title : R.string.guide_add_title),
                13, PRIMARY, true);
        editorTitle.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        editor.addView(editorTitle, new LinearLayout.LayoutParams(-1, dp(30)));

        String initialTitle = editing
                ? (editingGuide.title == null ? "" : editingGuide.title)
                : (fileType ? "" : defaultGuideTitle(type));
        EditText titleInput = inlineEditText(initialTitle,
                uiString(R.string.guide_title));

        final GuideFileTitleState fileTitleState;
        if (fileType) {
            fileTitleState = new GuideFileTitleState();
            fileTitleState.userEdited = editing && initialTitle.trim().length() > 0;
            titleInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence value, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence value, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable value) {
                    if (!fileTitleState.applyingAutomaticTitle) {
                        fileTitleState.userEdited = true;
                    }
                }
            });
        } else {
            fileTitleState = null;
        }

        final String[] fileUriDraft = {fileType && editing && editingGuide.content != null
                ? editingGuide.content : ""};
        final EditText contentInput = fileType ? null : inlineEditText(
                editing && editingGuide.content != null ? editingGuide.content : "",
                guideHint(type));

        if (noteType) {
            bindTapToEditTextInputFocus(contentInput);
            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            editor.addView(titleRow, new LinearLayout.LayoutParams(-1, dp(48)));

            TextView titleLabel = text(uiString(R.string.guide_title), 12, MUTED, true);
            titleLabel.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            titleRow.addView(titleLabel, new LinearLayout.LayoutParams(dp(58), -1));

            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -1, 1);
            titleParams.setMargins(0, dp(3), dp(6), dp(3));
            titleRow.addView(titleInput, titleParams);

            Button importButton = actionButton(uiString(R.string.guide_import_text),
                    () -> chooseGuideTextFile(contentInput));
            HeimdallUi.applySecondaryButton(this, importButton);
            importButton.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
            LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(dp(180), -1);
            importParams.setMargins(0, dp(3), 0, dp(3));
            titleRow.addView(importButton, importParams);

            TextView contentLabel = text(guideContentLabel(type), 12, MUTED, true);
            contentLabel.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            editor.addView(contentLabel, new LinearLayout.LayoutParams(-1, dp(26)));

            contentInput.setSingleLine(false);
            contentInput.setMinLines(7);
            contentInput.setGravity(Gravity.TOP | Gravity.START);
            LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1);
            contentParams.setMargins(0, 0, 0, dp(8));
            editor.addView(contentInput, contentParams);
        } else {
            ScrollView formScroll = new ScrollView(this);
            formScroll.setFillViewport(true);
            editor.addView(formScroll, new LinearLayout.LayoutParams(-1, 0, 1));

            LinearLayout form = new LinearLayout(this);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setPadding(0, dp(2), 0, dp(8));
            formScroll.addView(form, new ScrollView.LayoutParams(-1, -2));

            TextView titleLabel = text(uiString(R.string.guide_title), 12, MUTED, true);
            form.addView(titleLabel, new LinearLayout.LayoutParams(-1, dp(26)));
            form.addView(titleInput, blockParams(42, 0, 8));

            TextView contentLabel = text(guideContentLabel(type), 12, MUTED, true);
            form.addView(contentLabel, new LinearLayout.LayoutParams(-1, dp(26)));

            if (fileType) {
                TextView fileSummary = guideFileSelectionSummary(fileUriDraft[0],
                        editing ? editingGuide.title : "");
                form.addView(fileSummary, blockParams(54, 0, 8));

                LinearLayout fileActions = new LinearLayout(this);
                fileActions.setOrientation(LinearLayout.HORIZONTAL);
                form.addView(fileActions, new LinearLayout.LayoutParams(-1, dp(48)));
                fileActions.addView(editorButton(uiString(R.string.guide_choose_file),
                        () -> chooseGuideFile(fileSummary, fileUriDraft,
                                titleInput, fileTitleState)));
            } else {
                contentInput.setSingleLine(false);
                contentInput.setMinLines(3);
                contentInput.setGravity(Gravity.TOP | Gravity.START);
                form.addView(contentInput, blockParams(84, 0, 8));
            }

            TextView help = text(guideHelp(type), 12, 0xFF5F6368, false);
            help.setTextColor(MUTED);
            form.addView(help, blockParams(52, 0, 8));
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        editor.addView(actions, new LinearLayout.LayoutParams(-1, dp(48)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            editingGuideInline = null;
            editingGuideTypeInline = null;
            showGuidePanel();
        }));
        actions.addView(editorButton(uiString(R.string.common_save), () -> {
            String content = fileType ? fileUriDraft[0].trim()
                    : contentInput.getText().toString().trim();
            if (content.length() == 0) {
                showErrorAction(uiString(R.string.guide_content_required));
                return;
            }
            if (editing) {
                boolean contentChanged = !GuideEntry.normalizeType(type).equals(editingGuide.type)
                        || !content.equals(editingGuide.content);
                editingGuide.title = nonEmpty(titleInput.getText().toString(), defaultGuideTitle(type));
                editingGuide.type = GuideEntry.normalizeType(type);
                editingGuide.content = content;
                if (contentChanged) {
                    editingGuide.clearReadingPosition();
                }
            } else {
                selectedProfile.guides.add(new GuideEntry(
                        nonEmpty(titleInput.getText().toString(), defaultGuideTitle(type)),
                        type,
                        content));
            }
            ProfileStore.saveProfiles(this, profiles);
            editingGuideInline = null;
            editingGuideTypeInline = null;
            showAction(uiString(editing ? R.string.guide_updated : R.string.guide_saved));
            showGuidePanel();
        }));
        return panel;
    }

    private TextView guideFileSelectionSummary(String uriString, String fallbackTitle) {
        String displayName = "";
        if (uriString != null && uriString.trim().length() > 0) {
            try {
                displayName = documentDisplayName(Uri.parse(uriString.trim()));
            } catch (Exception ignored) {
            }
        }
        TextView summary = text(nonEmpty(displayName,
                nonEmpty(fallbackTitle, uiString(R.string.guide_no_file))),
                12, TEXT, false);
        summary.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        summary.setPadding(dp(10), dp(6), dp(10), dp(6));
        summary.setMaxLines(2);
        summary.setEllipsize(android.text.TextUtils.TruncateAt.END);
        summary.setBackground(HeimdallUi.fieldPanel(this, 8));
        return summary;
    }

    private void copyGuideContent(GuideEntry guide) {
        ClipboardManager manager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (manager == null) {
            showErrorAction(uiString(R.string.map_marker_copy_failed));
            return;
        }
        String content = GuideEntry.TYPE_LINK.equals(guide.type) ? guideUri(guide).toString() : guide.content;
        manager.setPrimaryClip(ClipData.newPlainText(
                nonEmpty(guide.title, uiString(R.string.common_guide_fallback)), content));
        showAction(uiString(GuideEntry.TYPE_LINK.equals(guide.type)
                ? R.string.guide_link_copied : R.string.guide_copied));
    }

    private void chooseGuideFile(TextView fileSummary, String[] fileUriDraft,
            EditText titleInput, GuideFileTitleState titleState) {
        if (releaseTextInputFocusThen(() -> chooseGuideFile(
                fileSummary, fileUriDraft, titleInput, titleState))) {
            return;
        }
        pendingGuideFileSummary = fileSummary;
        pendingGuideFileUriDraft = fileUriDraft;
        pendingGuideFileTitleInput = titleInput;
        pendingGuideFileTitleState = titleState;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf", "text/plain", "text/markdown", "text/html", "image/*"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_GUIDE_FILE);
        } catch (Exception ex) {
            clearPendingGuideFileSelection();
            showErrorAction(uiString(R.string.error_system_file_picker));
        }
    }

    private void clearPendingGuideFileSelection() {
        pendingGuideFileSummary = null;
        pendingGuideFileUriDraft = null;
        pendingGuideFileTitleInput = null;
        pendingGuideFileTitleState = null;
    }

    private void chooseGuideTextFile(EditText targetInput) {
        if (releaseTextInputFocusThen(() -> chooseGuideTextFile(targetInput))) {
            return;
        }
        guideTextImportGeneration++;
        pendingGuideTextInput = targetInput;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/plain", "text/markdown", "text/*"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_GUIDE_TEXT_FILE);
        } catch (Exception ex) {
            showErrorAction(uiString(R.string.error_system_file_picker));
        }
    }

    private String defaultGuideTitle(String type) {
        if (GuideEntry.TYPE_LINK.equals(type)) {
            return uiString(R.string.guide_default_link);
        }
        if (GuideEntry.TYPE_FILE.equals(type)) {
            return uiString(R.string.guide_default_file);
        }
        return uiString(R.string.guide_default_note);
    }

    private String guideContentLabel(String type) {
        if (GuideEntry.TYPE_LINK.equals(type)) {
            return uiString(R.string.guide_field_link);
        }
        if (GuideEntry.TYPE_FILE.equals(type)) {
            return uiString(R.string.guide_field_file);
        }
        return uiString(R.string.guide_field_note);
    }

    private String guideHint(String type) {
        if (GuideEntry.TYPE_LINK.equals(type)) {
            return "https://...";
        }
        if (GuideEntry.TYPE_FILE.equals(type)) {
            return uiString(R.string.guide_file_hint);
        }
        return uiString(R.string.guide_note_hint);
    }

    private String guideHelp(String type) {
        if (GuideEntry.TYPE_LINK.equals(type)) {
            return uiString(R.string.guide_link_help);
        }
        if (GuideEntry.TYPE_FILE.equals(type)) {
            return uiString(R.string.guide_file_help);
        }
        return uiString(R.string.guide_note_help);
    }

    private void openGuide(GuideEntry guide) {
        flushGuideReadingPosition();
        invalidateGuideTextCache();
        guideReaderFullscreen = false;
        if (GuideEntry.TYPE_NOTE.equals(guide.type)) {
            viewingGuideInline = guide;
            editingGuideInline = null;
            editingGuideTypeInline = null;
            showGuidePanel();
            return;
        }

        if (GuideEntry.TYPE_FILE.equals(guide.type)
                && isPdfDocument(guide.content, guide.title)) {
            openGuideExternally(guide);
            return;
        }

        if (GuideEntry.TYPE_FILE.equals(guide.type)
                && canPreviewInline(guide.content, guide.title)) {
            viewingGuideInline = guide;
            editingGuideInline = null;
            editingGuideTypeInline = null;
            showGuidePanel();
            return;
        }

        openGuideExternally(guide);
    }

    private View createGuideReaderPage(GuideEntry guide) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(8), dp(8), dp(8));
        panel.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 12)
                : HeimdallUi.surfacePanel(this, 12));

        if (isInlineTextGuide(guide)) {
            panel.addView(createGuideReaderToolbar(guide, false),
                    new LinearLayout.LayoutParams(-1, dp(48)));
            GuideTextReaderView reader = createGuideTextReaderView(guide);
            reader.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncMenuPanel(this, 8)
                    : HeimdallUi.rounded(this, HeimdallUi.COLOR_SURFACE_INSET, 0, 8, 0));
            LinearLayout.LayoutParams readerParams = new LinearLayout.LayoutParams(-1, 0, 1);
            readerParams.setMargins(0, dp(4), 0, 0);
            panel.addView(reader, readerParams);
            loadGuideText(reader, guide);
        } else if (GuideEntry.TYPE_FILE.equals(guide.type)) {
            panel.addView(createGuideReaderToolbar(guide, false),
                    new LinearLayout.LayoutParams(-1, dp(48)));
            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(8), dp(8), dp(8), dp(8));
            panel.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
            addDocumentPreview(content,
                    nonEmpty(guide.title, uiString(R.string.guide_default_file)),
                    guide.content, guide.title, false);
        } else {
            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(8), dp(8), dp(8), dp(8));
            panel.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
            addTextPreview(content, guideUri(guide).toString(), 86);
        }
        return panel;
    }

    private boolean isInlineTextGuide(GuideEntry guide) {
        return guide != null && (GuideEntry.TYPE_NOTE.equals(guide.type)
                || (GuideEntry.TYPE_FILE.equals(guide.type)
                && isTextDocument(guide.content, guide.title)));
    }

    private LinearLayout createGuideReaderToolbar(GuideEntry guide, boolean fullscreen) {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(4), dp(3), dp(4), dp(3));
        if (fullscreen) {
            toolbar.setBackground(HeimdallUi.fullscreenToolbarPanel(
                    this, HeimdallUi.RADIUS_PANEL));
        } else {
            toolbar.setBackgroundColor(Color.TRANSPARENT);
        }
        addGuideIconTool(toolbar, R.drawable.ic_arrow_back,
                fullscreen ? uiString(R.string.common_exit_fullscreen)
                        : uiString(R.string.guide_close_reader),
                fullscreen ? this::closeGuideFullscreen : this::closeGuideReader);
        TextView title = text(nonEmpty(guide.title, uiString(R.string.common_guide_fallback)),
                13, TEXT, true);
        title.setSingleLine(true);
        title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, -1, 1));

        if (isInlineTextGuide(guide)) {
            String currentLayout = GuideEntry.READER_MODE_ORIGINAL.equals(guide.readerMode)
                    ? uiString(R.string.guide_layout_original)
                    : uiString(R.string.guide_layout_reading);
            addGuideIconTool(toolbar, R.drawable.ic_reader_layout,
                    uiString(R.string.guide_layout_action, currentLayout),
                    () -> showGuideReaderOptions(guide));
            addGuideIconTool(toolbar, R.drawable.ic_bookmark,
                    uiString(R.string.guide_bookmark_action),
                    () -> showGuideBookmarks(guide));
            addGuideIconTool(toolbar, R.drawable.ic_chapters,
                    uiString(R.string.guide_chapters_action),
                    () -> showGuideChapters(guide));
            addGuideIconTool(toolbar, R.drawable.ic_search,
                    uiString(R.string.guide_search_action),
                    () -> showGuideSearch(guide));

            if (!fullscreen) {
                addGuideIconTool(toolbar, R.drawable.ic_fullscreen,
                        uiString(R.string.guide_enter_fullscreen), this::openGuideFullscreen);
            }
        }
        if (!GuideEntry.TYPE_NOTE.equals(guide.type)) {
            addGuideIconTool(toolbar, R.drawable.ic_open_external,
                    uiString(R.string.common_open_external), () -> openGuideExternally(guide));
        }
        return toolbar;
    }

    private void addGuideIconTool(LinearLayout toolbar, int iconRes, String description,
            Runnable action) {
        ImageButton button = compactMapIconButton(iconRes, description, action);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(42), dp(40));
        params.setMargins(dp(2), 0, dp(2), 0);
        toolbar.addView(button, params);
    }

    private GuideTextReaderView createGuideTextReaderView(GuideEntry guide) {
        boolean original = GuideEntry.READER_MODE_ORIGINAL.equals(guide.readerMode);
        GuideTextReaderView reader = new GuideTextReaderView(this, original);
        reader.showMessage(uiString(R.string.guide_loading_text), MUTED);
        return reader;
    }

    private void loadGuideText(GuideTextReaderView reader, GuideEntry guide) {
        flushGuideReadingPosition();
        activeGuideReaderView = reader;
        activeGuideReaderEntry = guide;
        activeGuideReaderFingerprint = "";
        if (cachedGuideTextEntry == guide && cachedGuideTextDocument != null) {
            attachGuideTextDocument(reader, guide, cachedGuideTextDocument);
            return;
        }
        int generation = ++guideTextLoadGeneration;
        GuideTextLoader.load(this, guide, result -> {
            if (generation != guideTextLoadGeneration || viewingGuideInline != guide
                    || activeGuideReaderView != reader) {
                return;
            }
            if (result.document == null) {
                if (pendingGuideAskSource != null && pendingGuideAskSource.guide == guide) {
                    pendingGuideAskSource = null;
                }
                int message = result.failure == GuideTextLoader.Failure.TOO_LARGE
                        ? R.string.guide_text_too_large : R.string.guide_text_read_failed;
                reader.showMessage(uiString(message),
                        HeimdallUi.semanticColor(this, HeimdallUi.SEMANTIC_ERROR));
                return;
            }
            cachedGuideTextEntry = guide;
            cachedGuideTextDocument = result.document;
            attachGuideTextDocument(reader, guide, result.document);
        });
    }

    private void attachGuideTextDocument(GuideTextReaderView reader, GuideEntry guide,
            GuideTextDocument document) {
        activeGuideReaderFingerprint = document.fingerprint;
        boolean restore = guide.hasReadingPositionFor(document.fingerprint);
        GuideTextReaderView.Position position = new GuideTextReaderView.Position(
                restore ? guide.readerAnchor : 0,
                restore ? guide.readerAnchorTop : 0,
                restore ? guide.readerHorizontalColumn : 0,
                restore ? guide.readerViewportWidth : 0);
        reader.setDocument(document, position);
        GuideAskSearch.Source askSource = pendingGuideAskSource;
        if (askSource != null) {
            pendingGuideAskSource = null;
            if (askSource.guide == guide && askSource.fingerprint.equals(document.fingerprint)) {
                reader.scrollToPosition(new GuideTextReaderView.Position(
                        askSource.anchor, 0, 0, reader.getWidth()));
            } else if (askSource.guide == guide) {
                showErrorAction(uiString(R.string.guide_ask_source_changed));
            }
        }
    }

    private void closeGuideReader() {
        if (viewingGuideInline != null) lastGuideRead = viewingGuideInline;
        flushGuideReadingPosition();
        pendingGuideAskSource = null;
        guideReaderFullscreen = false;
        viewingGuideInline = null;
        invalidateGuideTextCache();
        rebuildContent();
    }

    private void invalidateGuideTextCache() {
        guideTextLoadGeneration++;
        cachedGuideTextEntry = null;
        cachedGuideTextDocument = null;
    }

    private void showGuideReaderOptions(GuideEntry guide) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(12), dp(14), dp(12));
        shell.setBackground(guideReaderOverlayPanel());
        TextView title = text(uiString(R.string.guide_layout_title), 15, TEXT, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(38)));

        PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.addView(guideReaderOptionButton(uiString(R.string.guide_layout_reading),
                GuideEntry.READER_MODE_READING.equals(guide.readerMode),
                () -> applyGuideReaderOptions(holder[0], guide,
                        GuideEntry.READER_MODE_READING)));
        modeRow.addView(guideReaderOptionButton(uiString(R.string.guide_layout_original),
                GuideEntry.READER_MODE_ORIGINAL.equals(guide.readerMode),
                () -> applyGuideReaderOptions(holder[0], guide,
                        GuideEntry.READER_MODE_ORIGINAL)));
        shell.addView(modeRow, new LinearLayout.LayoutParams(-1, dp(52)));

        TextView note = text(uiString(R.string.guide_layout_help), 11, MUTED, false);
        note.setGravity(Gravity.TOP | Gravity.START);
        note.setPadding(dp(4), dp(6), dp(4), 0);
        shell.addView(note, new LinearLayout.LayoutParams(-1, 0, 1));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(440), dp(170));
        params.gravity = Gravity.CENTER;
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private Button guideReaderOptionButton(String label, boolean selected, Runnable action) {
        Button button = editorButton(label, action);
        HeimdallUi.applyChoiceButton(this, button, selected);
        return button;
    }

    private void applyGuideReaderOptions(PanelOverlay overlay, GuideEntry guide,
            String mode) {
        Runnable apply = () -> {
            flushGuideReadingPosition();
            if (guide.updateReaderPresentation(mode)) {
                ProfileStore.saveProfiles(this, profiles);
            }
            rebuildContent();
        };
        if (overlay != null) {
            dismissPanelAnimated(overlay, apply);
        } else {
            apply.run();
        }
    }

    private void showGuideBookmarks(GuideEntry guide) {
        if (guide == null || viewingGuideInline != guide) {
            return;
        }
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(12), dp(14), dp(12));
        shell.setBackground(guideReaderOverlayPanel());

        PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(uiString(R.string.guide_bookmarks), 15, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        ImageButton add = compactMapIconButton(R.drawable.ic_add,
                uiString(R.string.guide_bookmark_add),
                () -> addGuideBookmark(holder[0], guide));
        header.addView(add, new LinearLayout.LayoutParams(dp(42), dp(40)));
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));

        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setVerticalScrollBarEnabled(true);
        scroller.setScrollbarFadingEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(4), 0, dp(4));
        scroller.addView(list, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroller, new LinearLayout.LayoutParams(-1, 0, 1));

        if (guide.bookmarks.isEmpty()) {
            TextView empty = text(uiString(R.string.guide_bookmark_empty), 13, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(18), dp(18), dp(18), dp(18));
            list.addView(empty, new LinearLayout.LayoutParams(-1, dp(110)));
        } else {
            List<GuideEntry.Bookmark> ordered = new ArrayList<>(guide.bookmarks);
            String fingerprint = activeGuideReaderFingerprint;
            Collections.sort(ordered, (left, right) -> {
                boolean leftCurrent = left.belongsTo(fingerprint);
                boolean rightCurrent = right.belongsTo(fingerprint);
                if (leftCurrent != rightCurrent) {
                    return leftCurrent ? -1 : 1;
                }
                return Integer.compare(left.anchor, right.anchor);
            });
            for (GuideEntry.Bookmark bookmark : ordered) {
                list.addView(guideBookmarkRow(holder, guide, bookmark),
                        new LinearLayout.LayoutParams(-1, dp(56)));
            }
        }

        Button close = editorButton(uiString(R.string.common_close), () -> {
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0]);
            }
        });
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(-1, dp(44));
        closeParams.setMargins(0, dp(8), 0, 0);
        shell.addView(close, closeParams);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(600), settingsOverlayHeight(620), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void showGuideChapters(GuideEntry guide) {
        if (guide == null || viewingGuideInline != guide
                || activeGuideReaderEntry != guide
                || cachedGuideTextEntry != guide || cachedGuideTextDocument == null) {
            showErrorAction(uiString(R.string.guide_chapters_wait));
            return;
        }
        GuideTextDocument document = cachedGuideTextDocument;
        String source = guide.content == null ? "" : guide.content.toLowerCase(Locale.US);
        String type = GuideEntry.TYPE_FILE.equals(guide.type) ? mimeType(guide.content) : null;
        boolean markdown = GuideEntry.TYPE_NOTE.equals(guide.type)
                || source.matches(".*\\.(?:md|markdown)(?:[?#].*)?$")
                || "text/markdown".equals(type);
        final PanelOverlay[] holder = new PanelOverlay[1];
        GuideChapterPanel panel = new GuideChapterPanel(this, document, markdown,
                new GuideChapterPanel.Listener() {
                    @Override public void onJump(GuideChapterIndex.Chapter chapter) {
                        if (holder[0] == null) return;
                        if (!chapter.belongsTo(activeGuideReaderFingerprint)
                                || cachedGuideTextDocument != document
                                || viewingGuideInline != guide) {
                            showErrorAction(uiString(R.string.guide_chapters_stale));
                            return;
                        }
                        dismissPanelAnimated(holder[0], () -> {
                            GuideTextReaderView reader = activeGuideReaderView;
                            if (reader == null || activeGuideReaderEntry != guide
                                    || cachedGuideTextDocument != document
                                    || !chapter.belongsTo(activeGuideReaderFingerprint)) {
                                showErrorAction(uiString(R.string.guide_chapters_stale));
                                return;
                            }
                            reader.scrollToPosition(new GuideTextReaderView.Position(
                                    chapter.anchor, 0, 0, reader.getWidth()));
                        });
                    }

                    @Override public void onClose() {
                        if (holder[0] != null) dismissPanelAnimated(holder[0]);
                    }
                });
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(600), settingsOverlayHeight(620), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        holder[0] = showPanelOverlay(panel, params, null);
    }

    private void showGuideSearch(GuideEntry guide) {
        if (guide == null || viewingGuideInline != guide
                || activeGuideReaderEntry != guide
                || cachedGuideTextEntry != guide || cachedGuideTextDocument == null) {
            showErrorAction(uiString(R.string.guide_search_wait));
            return;
        }
        GuideTextDocument document = cachedGuideTextDocument;
        final PanelOverlay[] holder = new PanelOverlay[1];
        GuideSearchPanel panel = new GuideSearchPanel(this, document,
                new GuideSearchPanel.Listener() {
                    @Override public void onSearchRequested(Runnable action) {
                        runAfterTextInputFocusRelease(action);
                    }

                    @Override public void onJump(GuideTextSearch.Hit hit) {
                        if (holder[0] == null) return;
                        dismissPanelAnimated(holder[0], () -> {
                            GuideTextReaderView reader = activeGuideReaderView;
                            if (viewingGuideInline != guide || activeGuideReaderEntry != guide
                                    || cachedGuideTextDocument != document || reader == null) {
                                return;
                            }
                            int column = GuideEntry.READER_MODE_ORIGINAL.equals(guide.readerMode)
                                    ? hit.horizontalColumn : 0;
                            reader.scrollToSearchMatch(hit.anchor, hit.length, column);
                        });
                    }

                    @Override public void onClose() {
                        if (holder[0] != null) dismissPanelAnimated(holder[0]);
                    }
                });
        bindTextInputFocus(panel.queryInput());
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(600), settingsOverlayHeight(620), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        holder[0] = showPanelOverlay(panel, params, null);
    }

    private Drawable guideReaderOverlayPanel() {
        if (HeimdallUi.isFreyaFamily(this)) {
            return HeimdallUi.cncFlush(this, 12);
        }
        return HeimdallUi.glassSurface(this, ThemeGlassColors.OPAQUE_CHROME, 12, 1);
    }

    private View guideBookmarkRow(PanelOverlay[] holder, GuideEntry guide,
            GuideEntry.Bookmark bookmark) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        boolean current = bookmark.belongsTo(activeGuideReaderFingerprint);
        String fallback = uiString(R.string.guide_bookmark_default,
                Math.max(1, guide.bookmarks.indexOf(bookmark) + 1));
        String label = nonEmpty(bookmark.label, fallback);
        Button open = new Button(this);
        open.setAllCaps(false);
        open.setSingleLine(true);
        open.setText(current ? label : uiString(R.string.guide_bookmark_stale, label));
        open.setTextSize(13);
        open.setTextColor(current ? HeimdallUi.textColor(this) : HeimdallUi.mutedTextColor(this));
        open.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        open.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuControl(this, 8, false, !current)
                : HeimdallUi.surfacePanel(this, 8));
        open.setMinHeight(0);
        open.setMinWidth(0);
        open.setPadding(dp(10), 0, dp(8), 0);
        open.setContentDescription(uiString(R.string.guide_bookmark_open, label));
        open.setOnClickListener(view -> {
            if (!bookmark.belongsTo(activeGuideReaderFingerprint)) {
                showErrorAction(uiString(R.string.guide_bookmark_stale_message));
                return;
            }
            jumpToGuideBookmark(holder[0], guide, bookmark, label);
        });
        row.addView(open, new LinearLayout.LayoutParams(0, dp(52), 1));

        ImageButton delete = iconButton(R.drawable.ic_trash,
                uiString(R.string.guide_bookmark_delete), true,
                () -> deleteGuideBookmark(holder[0], guide, bookmark));
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(58), dp(48));
        deleteParams.setMargins(dp(4), dp(2), 0, dp(2));
        row.addView(delete, deleteParams);
        return row;
    }

    private void addGuideBookmark(PanelOverlay overlay, GuideEntry guide) {
        if (activeGuideReaderView == null || activeGuideReaderEntry != guide
                || activeGuideReaderFingerprint.length() == 0
                || cachedGuideTextEntry != guide || cachedGuideTextDocument == null) {
            showErrorAction(uiString(R.string.guide_bookmark_loading));
            return;
        }
        if (guide.bookmarks.size() >= GuideEntry.MAX_BOOKMARKS) {
            showErrorAction(uiString(R.string.guide_bookmark_limit));
            return;
        }
        GuideTextReaderView.Position position = activeGuideReaderView.capturePosition();
        if (guide.hasBookmarkAt(activeGuideReaderFingerprint, position.anchor)) {
            showAction(uiString(R.string.guide_bookmark_duplicate));
            return;
        }
        String heading = cachedGuideTextDocument.nearbyMarkdownHeading(position.anchor);
        String label = nonEmpty(heading, uiString(R.string.guide_bookmark_default,
                guide.bookmarks.size() + 1));
        GuideEntry.Bookmark bookmark = guide.addBookmark(label, position.anchor,
                position.anchorTop, position.horizontalColumn, position.viewportWidth,
                activeGuideReaderFingerprint);
        if (bookmark == null) {
            showErrorAction(uiString(R.string.guide_bookmark_limit));
            return;
        }
        ProfileStore.saveProfiles(this, profiles);
        Runnable refresh = () -> {
            showAction(uiString(R.string.guide_bookmark_added));
            showGuideBookmarks(guide);
        };
        if (overlay != null) {
            dismissPanelAnimated(overlay, refresh);
        } else {
            refresh.run();
        }
    }

    private void jumpToGuideBookmark(PanelOverlay overlay, GuideEntry guide,
            GuideEntry.Bookmark bookmark, String label) {
        GuideTextReaderView reader = activeGuideReaderView;
        if (reader == null || activeGuideReaderEntry != guide
                || !bookmark.belongsTo(activeGuideReaderFingerprint)) {
            showErrorAction(uiString(R.string.guide_bookmark_stale_message));
            return;
        }
        GuideTextReaderView.Position position = new GuideTextReaderView.Position(
                bookmark.anchor, bookmark.anchorTop, bookmark.horizontalColumn,
                bookmark.viewportWidth);
        Runnable jump = () -> {
            reader.scrollToPosition(position);
            if (guide.updateReadingPosition(0, bookmark.anchor, bookmark.anchorTop,
                    bookmark.horizontalColumn, bookmark.viewportWidth,
                    bookmark.fingerprint)) {
                ProfileStore.saveProfiles(this, profiles);
            }
            showAction(uiString(R.string.guide_bookmark_open, label));
        };
        if (overlay != null) {
            dismissPanelAnimated(overlay, jump);
        } else {
            jump.run();
        }
    }

    private void deleteGuideBookmark(PanelOverlay overlay, GuideEntry guide,
            GuideEntry.Bookmark bookmark) {
        if (!guide.removeBookmark(bookmark)) {
            return;
        }
        ProfileStore.saveProfiles(this, profiles);
        Runnable refresh = () -> {
            showAction(uiString(R.string.guide_bookmark_deleted));
            showGuideBookmarks(guide);
        };
        if (overlay != null) {
            dismissPanelAnimated(overlay, refresh);
        } else {
            refresh.run();
        }
    }

    private void openGuideFullscreen() {
        if (!isInlineTextGuide(viewingGuideInline)) {
            return;
        }
        flushGuideReadingPosition();
        guideReaderFullscreen = true;
        rebuildContent();
    }

    private View createFullscreenGuideLayout() {
        profileIconView = null;
        profileTitle = null;
        systemStatusController.clearViews();
        statusText = null;
        profileList = null;
        touchPadView = null;
        macroGrids.clear();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(HeimdallUi.componentColors(this).fullscreenBackground);
        applySystemGestureExclusion(root);
        GuideEntry guide = viewingGuideInline;
        if (!isInlineTextGuide(guide)) {
            guideReaderFullscreen = false;
            return root;
        }
        GuideTextReaderView reader = createGuideTextReaderView(guide);
        root.addView(reader, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout toolbar = createGuideReaderToolbar(guide, true);
        installFullscreenGuideControls(root, toolbar, reader);
        loadGuideText(reader, guide);
        return root;
    }

    private void installFullscreenGuideControls(FrameLayout root, LinearLayout toolbar,
            View content) {
        FrameLayout.LayoutParams toolbarParams = new FrameLayout.LayoutParams(-1, dp(50));
        toolbarParams.gravity = Gravity.TOP;
        toolbarParams.setMargins(dp(8), dp(8), dp(8), 0);
        root.addView(toolbar, toolbarParams);
        fullscreenGuideControls = toolbar;

        ImageButton reveal = compactMapIconButton(R.drawable.ic_toolbar_reveal,
                uiString(R.string.guide_show_toolbar), this::showFullscreenGuideControls);
        reveal.setBackground(HeimdallUi.fullscreenRevealControl(this, 8));
        FrameLayout.LayoutParams revealParams = new FrameLayout.LayoutParams(dp(46), dp(24));
        revealParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        revealParams.setMargins(0, dp(3), 0, 0);
        root.addView(reveal, revealParams);
        fullscreenGuideReveal = reveal;

        content.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getY() <= dp(26)
                    || event.getY() >= view.getHeight() - dp(26))) {
                showFullscreenGuideControls();
            }
            return false;
        });
        toolbar.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                showFullscreenGuideControls();
            }
            return false;
        });
        showFullscreenGuideControls();
    }

    private void showFullscreenGuideControls() {
        setFullscreenGuideControlsVisible(true);
        uiHandler.removeCallbacks(hideFullscreenGuideControls);
        uiHandler.postDelayed(hideFullscreenGuideControls, 3000);
    }

    private void setFullscreenGuideControlsVisible(boolean visible) {
        if (fullscreenGuideControls != null) {
            fullscreenGuideControls.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (fullscreenGuideReveal != null) {
            fullscreenGuideReveal.setVisibility(visible ? View.GONE : View.VISIBLE);
        }
    }

    private void closeGuideFullscreen() {
        uiHandler.removeCallbacks(hideFullscreenGuideControls);
        flushGuideReadingPosition();
        fullscreenGuideControls = null;
        fullscreenGuideReveal = null;
        guideReaderFullscreen = false;
        rebuildContent();
    }

    private void leaveGuideFullscreenState() {
        uiHandler.removeCallbacks(hideFullscreenGuideControls);
        fullscreenGuideControls = null;
        fullscreenGuideReveal = null;
        guideReaderFullscreen = false;
    }

    private void addDocumentPreview(LinearLayout parent, String title, String uriString,
            String fileName, boolean mapPreview) {
        LinearLayout card = mapPreview
                ? inlineEditorCard(parent, uiString(R.string.guide_preview_title, title))
                : parent;
        String raw = uriString == null ? "" : uriString.trim();
        if (raw.length() == 0) {
            addTextPreview(card, uiString(R.string.guide_no_file), 64);
            return;
        }
        Uri uri = Uri.parse(raw.contains("://") ? raw : "file://" + raw);
        if (isPdfDocument(raw, fileName)) {
            Bitmap page = renderPdfFirstPage(uri, Math.max(dp(480), getResources().getDisplayMetrics().widthPixels - dp(48)));
            if (page != null) {
                addBitmapPreview(card, page, 260);
                addPreviewCaption(card, uiString(R.string.guide_pdf_first_page));
            } else {
                addTextPreview(card, uiString(R.string.guide_pdf_preview_failed), 72);
            }
            return;
        }
        if (isImageDocument(raw, fileName)) {
            Bitmap bitmap = decodeImagePreview(uri, Math.max(dp(720), getResources().getDisplayMetrics().widthPixels));
            if (bitmap != null) {
                addBitmapPreview(card, bitmap, 260);
            } else {
                addTextPreview(card, uiString(R.string.guide_image_preview_failed), 72);
            }
            return;
        }
        if (isTextDocument(raw, fileName)) {
            String text = readTextDocument(uri, 60000);
            addReaderText(card, text.length() == 0
                    ? uiString(R.string.guide_text_read_failed) : text);
            return;
        }
        addTextPreview(card, uiString(R.string.guide_embedded_unsupported, raw), 96);
    }

    private void addBitmapPreview(LinearLayout parent, Bitmap bitmap, int heightDp) {
        ImageView image = new ImageView(this);
        image.setImageBitmap(bitmap);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setAdjustViewBounds(true);
        image.setBackground(rounded(HeimdallUi.componentColors(this).mediaPreviewBackground,
                HeimdallUi.border(this), 8));
        image.setPadding(dp(4), dp(4), dp(4), dp(4));
        parent.addView(image, blockParams(heightDp, 4, 8));
    }

    private void addTextPreview(LinearLayout parent, String value, int heightDp) {
        TextView body = text(nonEmpty(value, uiString(R.string.common_no_content)),
                12, TEXT, false);
        body.setGravity(Gravity.TOP | Gravity.START);
        body.setPadding(dp(10), dp(8), dp(10), dp(8));
        body.setBackground(HeimdallUi.insetPanel(this, 8));
        body.setTextIsSelectable(true);
        parent.addView(body, blockParams(heightDp, 4, 8));
    }

    private void addPreviewCaption(LinearLayout parent, String value) {
        TextView caption = text(nonEmpty(value, uiString(R.string.common_no_content)),
                12, MUTED, false);
        caption.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        caption.setPadding(dp(10), dp(2), dp(10), dp(2));
        parent.addView(caption, blockParams(34, 0, 6));
    }

    private TextView addReaderText(LinearLayout parent, String value) {
        TextView body = text(nonEmpty(value, uiString(R.string.common_no_content)),
                13, TEXT, false);
        body.setGravity(Gravity.TOP | Gravity.START);
        body.setPadding(dp(10), dp(10), dp(10), dp(14));
        body.setLineSpacing(dp(2), 1f);
        body.setTextIsSelectable(true);
        parent.addView(body, new LinearLayout.LayoutParams(-1, -2));
        return body;
    }

    private void flushGuideReadingPosition() {
        if (activeGuideReaderView == null || activeGuideReaderEntry == null) {
            return;
        }
        saveGuideReadingPosition();
        activeGuideReaderView = null;
        activeGuideReaderEntry = null;
        activeGuideReaderFingerprint = "";
    }

    private void saveGuideReadingPosition() {
        GuideTextReaderView reader = activeGuideReaderView;
        GuideEntry guide = activeGuideReaderEntry;
        if (reader == null || guide == null || activeGuideReaderFingerprint.length() == 0) {
            return;
        }
        GuideTextReaderView.Position position = reader.capturePosition();
        boolean changed = guide.updateReadingPosition(0, position.anchor,
                position.anchorTop, position.horizontalColumn, position.viewportWidth,
                activeGuideReaderFingerprint);
        if (changed) {
            ProfileStore.saveProfiles(this, profiles);
        }
    }

    private Bitmap decodeImagePreview(Uri uri, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream boundsStream = getContentResolver().openInputStream(uri);
            if (boundsStream != null) {
                BitmapFactory.decodeStream(boundsStream, null, bounds);
                boundsStream.close();
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 1;
            int largest = Math.max(bounds.outWidth, bounds.outHeight);
            while (largest / options.inSampleSize > maxSide) {
                options.inSampleSize *= 2;
            }
            InputStream imageStream = getContentResolver().openInputStream(uri);
            if (imageStream == null) {
                return null;
            }
            Bitmap bitmap = BitmapFactory.decodeStream(imageStream, null, options);
            imageStream.close();
            return bitmap;
        } catch (Exception ignored) {
            return null;
        }
    }

    private Bitmap renderPdfFirstPage(Uri uri, int maxWidth) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            return null;
        }
        try {
            ParcelFileDescriptor descriptor = getContentResolver().openFileDescriptor(uri, "r");
            if (descriptor == null) {
                return null;
            }
            PdfRenderer renderer = new PdfRenderer(descriptor);
            if (renderer.getPageCount() == 0) {
                renderer.close();
                descriptor.close();
                return null;
            }
            PdfRenderer.Page page = renderer.openPage(0);
            float scale = Math.min(2.0f, Math.max(0.4f, maxWidth / (float) Math.max(1, page.getWidth())));
            int width = Math.max(1, Math.round(page.getWidth() * scale));
            int height = Math.max(1, Math.round(page.getHeight() * scale));
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(0xFFFFFFFF);
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            page.close();
            renderer.close();
            descriptor.close();
            return bitmap;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String readTextDocument(Uri uri, int maxBytes) {
        try {
            InputStream input = getContentResolver().openInputStream(uri);
            if (input == null) {
                return "";
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int total = 0;
            int readLimit = Math.max(1, maxBytes) + 1;
            int read;
            while ((read = input.read(buffer)) != -1 && total < readLimit) {
                int count = Math.min(read, readLimit - total);
                output.write(buffer, 0, count);
                total += count;
            }
            input.close();
            boolean truncated = total > maxBytes;
            byte[] bytes = output.toByteArray();
            if (truncated) {
                bytes = Arrays.copyOf(bytes, maxBytes);
            }
            String text = GuideTextDecoder.decode(bytes, truncated);
            if (truncated) {
                text += uiString(R.string.guide_preview_truncated);
            }
            return text;
        } catch (Exception ignored) {
            return "";
        }
    }

    private boolean canPreviewInline(String uriString, String fileName) {
        return isImageDocument(uriString, fileName)
                || isTextDocument(uriString, fileName);
    }

    private boolean isPdfDocument(String uriString, String fileName) {
        String mime = mimeType(uriString);
        return "application/pdf".equals(mime) || looksLikePdf(uriString) || looksLikePdf(fileName);
    }

    private boolean isImageDocument(String uriString, String fileName) {
        String mime = mimeType(uriString);
        String lower = ((uriString == null ? "" : uriString) + " " + (fileName == null ? "" : fileName)).toLowerCase(Locale.US);
        return (mime != null && mime.startsWith("image/"))
                || lower.contains(".png") || lower.contains(".jpg") || lower.contains(".jpeg")
                || lower.contains(".webp") || lower.contains(".gif");
    }

    private boolean isTextDocument(String uriString, String fileName) {
        String mime = mimeType(uriString);
        String lower = ((uriString == null ? "" : uriString) + " " + (fileName == null ? "" : fileName)).toLowerCase(Locale.US);
        return (mime != null && mime.startsWith("text/"))
                || lower.contains(".txt") || lower.contains(".md") || lower.contains(".markdown");
    }

    private String mimeType(String uriString) {
        if (uriString == null || uriString.trim().length() == 0) {
            return null;
        }
        try {
            return getContentResolver().getType(Uri.parse(uriString.trim()));
        } catch (Exception ignored) {
            return null;
        }
    }

    private void openGuideExternally(GuideEntry guide) {
        if (GuideEntry.TYPE_NOTE.equals(guide.type)) {
            showAction(uiString(R.string.guide_read_in_heimdall));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri = guideUri(guide);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        boolean pdf = false;
        if (GuideEntry.TYPE_FILE.equals(guide.type)) {
            pdf = isPdfDocument(guide.content, guide.title);
            if (pdf) {
                intent.setDataAndType(uri, "application/pdf");
            } else {
                intent.setDataAndType(uri, "*/*");
            }
        } else {
            intent.setData(uri);
        }
        startExternalActivity(intent, uiString(R.string.guide_open_chooser),
                R.string.guide_open_failed, pdf,
                GuideEntry.TYPE_LINK.equals(guide.type)
                        ? () -> showGuideLinkFallback(guide) : null);
    }

    private void startExternalActivity(Intent intent, String chooserTitle,
            int errorMessageRes, boolean preferDefaultHandler) {
        startExternalActivity(intent, chooserTitle, errorMessageRes, preferDefaultHandler, null);
    }

    private void startExternalActivity(Intent intent, String chooserTitle,
            int errorMessageRes, boolean preferDefaultHandler, Runnable onFailure) {
        if (preferDefaultHandler) {
            try {
                startActivity(intent);
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            startActivity(Intent.createChooser(intent, chooserTitle));
        } catch (Exception ex) {
            if (onFailure != null) {
                onFailure.run();
            } else {
                showErrorAction(uiString(errorMessageRes));
            }
        }
    }

    private void showGuideLinkFallback(GuideEntry guide) {
        showSettingsDecisionPanel(uiString(R.string.guide_link_open_failed_title),
                uiString(R.string.guide_link_open_failed_help), null, null,
                uiString(R.string.guide_copy_link), () -> copyGuideContent(guide));
    }

    private Uri guideUri(GuideEntry guide) {
        String raw = guide.content == null ? "" : guide.content.trim();
        if (GuideEntry.TYPE_LINK.equals(guide.type) && !raw.contains("://")) {
            raw = "https://" + raw;
        }
        if (GuideEntry.TYPE_FILE.equals(guide.type) && !raw.contains("://")) {
            raw = "file://" + raw;
        }
        return Uri.parse(raw);
    }

    private boolean looksLikePdf(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).endsWith(".pdf");
    }

    private void setProfilePackageDraft(String packageName) {
        settingsProfilePackageDraft = packageName == null ? "" : packageName.trim();
        if (settingsProfileAppStatus != null) {
            settingsProfileAppStatus.setText(profilePackageDraftLabel());
        }
    }

    private String profilePackageDraftLabel() {
        return settingsProfilePackageDraft == null || settingsProfilePackageDraft.isEmpty()
                ? uiString(R.string.profile_app_not_bound)
                : appLabelForPackage(settingsProfilePackageDraft);
    }

    private void showRecentAppPicker() {
        List<String> packages = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Set<String> recentPackages = new HashSet<>(InputBridge.getRecentPackageNames());
        for (String packageName : InputBridge.getRecentPackageNames()) {
            if (seen.add(packageName)) packages.add(packageName);
        }
        Intent launchIntent = new Intent(Intent.ACTION_MAIN);
        launchIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<String> installed = new ArrayList<>();
        for (ResolveInfo app : getPackageManager().queryIntentActivities(launchIntent, 0)) {
            if (app.activityInfo != null && app.activityInfo.packageName != null) {
                installed.add(app.activityInfo.packageName);
            }
        }
        installed.sort((left, right) -> appLabelForPackage(left)
                .compareToIgnoreCase(appLabelForPackage(right)));
        for (String packageName : installed) {
            if (seen.add(packageName)) packages.add(packageName);
        }
        if (packages.isEmpty()) {
                showErrorAction(uiString(R.string.profile_recent_apps_empty));
            return;
        }
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));
        shell.setPadding(dp(14), dp(12), dp(14), dp(10));

        TextView title = text(uiString(R.string.profile_recent_app_picker_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(34)));
        TextView subtitle = text(uiString(R.string.profile_recent_app_picker_subtitle),
                11, MUTED, false);
        shell.addView(subtitle, new LinearLayout.LayoutParams(-1, dp(28)));

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        for (String packageName : packages) {
            String appName = appLabelForPackage(packageName);
            String appSource = uiString(recentPackages.contains(packageName)
                    ? R.string.profile_recently_detected : R.string.profile_installed_app);
            list.addView(settingsMenuButton(appName, appSource, () -> {
                setProfilePackageDraft(packageName);
                showAction(uiString(R.string.profile_app_selected, appName));
                if (overlayHolder[0] != null) {
                    dismissPanelAnimated(overlayHolder[0]);
                }
            }));
        }

        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(54)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(660), settingsOverlayHeight(620), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlayHolder[0] = showPanelOverlay(shell, params, null);
    }

    private String appLabelForPackage(String packageName) {
        try {
            ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            CharSequence label = getPackageManager().getApplicationLabel(info);
            return nonEmpty(label == null ? null : label.toString(), packageName);
        } catch (PackageManager.NameNotFoundException ignored) {
            return packageName;
        }
    }

    private void showProfileExportDialog() {
        showSettingsDecisionPanel(uiString(R.string.profile_export),
                uiString(R.string.profile_export_summary),
                uiString(R.string.profile_export_current), () -> exportProfiles(false),
                uiString(R.string.profile_export_all), () -> exportProfiles(true));
    }

    private void showProfileImportDialog(AlertDialog[] parentDialogHolder) {
        if (releaseTextInputFocusThen(() -> showProfileImportDialog(parentDialogHolder))) {
            return;
        }
        if (parentDialogHolder != null && parentDialogHolder[0] != null) {
            parentDialogHolder[0].dismiss();
        }
        cancelPendingProfileBundleWork();
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                ProfileBundleStore.MIME_TYPE, "application/json", "application/octet-stream"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_IMPORT_PROFILES);
        } catch (Exception ex) {
            showErrorAction(uiString(R.string.error_profile_import_picker));
        }
    }

    private void exportProfiles(boolean allProfiles) {
        if (releaseTextInputFocusThen(() -> exportProfiles(allProfiles))) {
            return;
        }
        cancelPendingProfileBundleWork();
        List<GameProfile> exportList = new ArrayList<>();
        if (allProfiles) {
            exportList.addAll(profiles);
        } else {
            exportList.add(selectedProfile);
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        try {
            pendingProfileExportProfiles = ProfileStore.profilesFromJson(
                    ProfileStore.profilesToJson(exportList));
        } catch (JSONException ex) {
            pendingProfileExportProfiles = null;
            showErrorAction(uiString(R.string.error_profile_export_empty));
            return;
        }
        String filename = allProfiles
                ? "heimdall-profiles-" + timestamp + ProfileBundleStore.FILE_EXTENSION
                : "heimdall-profile-" + safeFilename(selectedProfile.name) + "-" + timestamp
                        + ProfileBundleStore.FILE_EXTENSION;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(ProfileBundleStore.MIME_TYPE);
        intent.putExtra(Intent.EXTRA_TITLE, filename);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_EXPORT_PROFILES);
        } catch (Exception ex) {
            pendingProfileExportProfiles = null;
            showErrorAction(uiString(R.string.error_profile_export_picker));
        }
    }

    private void writeProfileExport(Uri uri) {
        if (pendingProfileExportProfiles == null || pendingProfileExportProfiles.isEmpty()) {
            showErrorAction(uiString(R.string.error_profile_export_empty));
            return;
        }
        List<GameProfile> exportProfiles = pendingProfileExportProfiles;
        pendingProfileExportProfiles = null;
        cancelPendingProfileBundleRequest();
        showAction(uiString(R.string.profile_export_preparing));
        final ProfileBundleStore.Request[] holder = new ProfileBundleStore.Request[1];
        holder[0] = ProfileBundleStore.exportAsync(this, exportProfiles,
                new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()), uri,
                new ProfileBundleStore.ExportCallback() {
                    @Override
                    public void onExported(int assetCount, long assetBytes) {
                        if (pendingProfileBundleRequest != holder[0]) {
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        showAction(uiString(R.string.profile_export_complete,
                                assetCount, android.text.format.Formatter.formatShortFileSize(
                                        AssistantActivity.this, assetBytes)));
                    }

                    @Override
                    public void onError(ProfileBundleStore.Failure failure) {
                        if (pendingProfileBundleRequest != holder[0]) {
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        showErrorAction(profileBundleFailureMessage(failure));
                    }
                });
        pendingProfileBundleRequest = holder[0];
    }

    private void readProfileImport(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
        cancelPendingProfileBundleWork();
        showAction(uiString(R.string.profile_import_validating));
        final ProfileBundleStore.Request[] holder = new ProfileBundleStore.Request[1];
        holder[0] = ProfileBundleStore.prepareImportAsync(this, uri,
                new ProfileBundleStore.ImportCallback() {
                    @Override
                    public void onPrepared(ProfileBundleStore.PreparedImport preparedImport) {
                        if (pendingProfileBundleRequest != holder[0]) {
                            preparedImport.close();
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        pendingProfileImport = preparedImport;
                        showProfileImportConfirm(preparedImport);
                    }

                    @Override
                    public void onError(ProfileBundleStore.Failure failure) {
                        if (pendingProfileBundleRequest != holder[0]) {
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        showErrorAction(profileBundleFailureMessage(failure));
                    }
                });
        pendingProfileBundleRequest = holder[0];
    }

    private void showCommunityProfiles() {
        if (communityProfileGalleryOverlay != null) {
            return;
        }
        CommunityProfileGalleryView gallery = new CommunityProfileGalleryView(this,
                BuildConfig.COMMUNITY_PROFILE_CATALOG_URL, BuildConfig.VERSION_CODE,
                new CommunityProfileGalleryView.Listener() {
                    @Override
                    public void onCloseRequested() {
                        if (communityProfileGalleryOverlay != null) {
                            dismissPanelAnimated(communityProfileGalleryOverlay);
                        }
                    }

                    @Override
                    public void onImportRequested(CommunityProfileCatalog.Entry entry) {
                        downloadCommunityProfile(entry);
                    }
                });
        communityProfileGalleryView = gallery;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(1160), settingsOverlayHeight(900), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        communityProfileGalleryOverlay = showPanelOverlay(gallery, params, () -> {
            if (communityProfileGalleryView != null) {
                communityProfileGalleryView.close();
                communityProfileGalleryView = null;
            }
            communityProfileGalleryOverlay = null;
            if (communityProfileFlowActive) {
                cancelCommunityProfileFlow();
                cancelPendingProfileBundleWork();
            }
        });
        gallery.start();
    }

    private void downloadCommunityProfile(CommunityProfileCatalog.Entry entry) {
        if (entry == null || communityProfileFlowActive
                || !entry.supportsVersion(BuildConfig.VERSION_CODE)) {
            return;
        }
        cancelPendingProfileBundleWork();
        cancelCommunityProfileFlow();
        communityProfileFlowActive = true;
        if (communityProfileGalleryView != null) {
            communityProfileGalleryView.startDownload(
                    uiString(R.string.community_profile_downloading));
        }
        final CommunityProfileRepository.Request[] holder =
                new CommunityProfileRepository.Request[1];
        holder[0] = CommunityProfileRepository.downloadProfileAsync(this, entry,
                new CommunityProfileRepository.DownloadCallback() {
                    @Override
                    public void onProgress(long downloadedBytes, long totalBytes) {
                        if (pendingCommunityProfileDownload != holder[0]) {
                            return;
                        }
                        if (communityProfileGalleryView != null) {
                            communityProfileGalleryView.updateDownloadProgress(
                                    downloadedBytes, totalBytes);
                        }
                    }

                    @Override
                    public void onDownloaded(File file, String source) {
                        if (pendingCommunityProfileDownload != holder[0]) {
                            CommunityProfileRepository.deleteDownloadedProfile(file);
                            return;
                        }
                        pendingCommunityProfileDownload = null;
                        pendingCommunityProfileFile = file;
                        prepareCommunityProfileImport(entry, file);
                    }

                    @Override
                    public void onFailure(String detail) {
                        if (pendingCommunityProfileDownload != holder[0]) {
                            return;
                        }
                        pendingCommunityProfileDownload = null;
                        communityProfileFlowActive = false;
                        if (communityProfileGalleryView != null) {
                            communityProfileGalleryView.setOperationState(false,
                                    uiString(R.string.error_community_profile_download));
                        } else {
                            showErrorAction(uiString(R.string.error_community_profile_download));
                        }
                    }
                });
        pendingCommunityProfileDownload = holder[0];
    }

    private void prepareCommunityProfileImport(CommunityProfileCatalog.Entry entry, File file) {
        if (communityProfileGalleryView != null) {
            communityProfileGalleryView.setOperationState(true,
                    uiString(R.string.community_profile_validating));
        }
        final ProfileBundleStore.Request[] holder = new ProfileBundleStore.Request[1];
        holder[0] = ProfileBundleStore.prepareImportAsync(this, Uri.fromFile(file),
                new ProfileBundleStore.ImportCallback() {
                    @Override
                    public void onPrepared(ProfileBundleStore.PreparedImport preparedImport) {
                        deletePendingCommunityProfileFile();
                        if (pendingProfileBundleRequest != holder[0]) {
                            preparedImport.close();
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        if (preparedImport.legacyJson || preparedImport.profiles.size() != 1) {
                            preparedImport.close();
                            communityProfileFlowActive = false;
                            if (communityProfileGalleryView != null) {
                                communityProfileGalleryView.setOperationState(false,
                                        uiString(R.string.error_community_profile_bundle));
                            } else {
                                showErrorAction(uiString(R.string.error_community_profile_bundle));
                            }
                            return;
                        }
                        pendingProfileImport = preparedImport;
                        showCommunityProfileImportConfirm(entry, preparedImport);
                    }

                    @Override
                    public void onError(ProfileBundleStore.Failure failure) {
                        deletePendingCommunityProfileFile();
                        if (pendingProfileBundleRequest != holder[0]) {
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        communityProfileFlowActive = false;
                        if (communityProfileGalleryView != null) {
                            communityProfileGalleryView.setOperationState(false,
                                    profileBundleFailureMessage(failure));
                        } else {
                            showErrorAction(profileBundleFailureMessage(failure));
                        }
                    }
                });
        pendingProfileBundleRequest = holder[0];
    }

    private void showCommunityProfileImportConfirm(CommunityProfileCatalog.Entry entry,
            ProfileBundleStore.PreparedImport preparedImport) {
        String assetSummary = uiQuantity(
                R.plurals.community_profile_asset_summary, preparedImport.assetCount,
                preparedImport.assetCount,
                android.text.format.Formatter.formatShortFileSize(this,
                        preparedImport.assetBytes));
        String message = uiString(R.string.community_profile_import_confirm_message,
                entry.name, entry.author, assetSummary);
        showSettingsDecisionPanel(uiString(R.string.community_profile_import_confirm_title),
                message, null, null,
                uiString(R.string.community_profile_import_as_new), () -> {
                    communityProfileFlowActive = false;
                    PanelOverlay galleryOverlay = communityProfileGalleryOverlay;
                    if (galleryOverlay != null) {
                        dismissPanelAnimated(galleryOverlay,
                                () -> installPreparedProfiles(preparedImport, false));
                    } else {
                        installPreparedProfiles(preparedImport, false);
                    }
                }, () -> uiHandler.post(() -> {
                    if (pendingProfileImport == preparedImport && communityProfileFlowActive) {
                        preparedImport.close();
                        pendingProfileImport = null;
                        communityProfileFlowActive = false;
                        if (communityProfileGalleryView != null) {
                            communityProfileGalleryView.finishOperation();
                        }
                    }
                }));
    }

    private void cancelCommunityProfileFlow() {
        communityProfileFlowActive = false;
        if (pendingCommunityProfileDownload != null) {
            pendingCommunityProfileDownload.cancel();
            pendingCommunityProfileDownload = null;
        }
        deletePendingCommunityProfileFile();
    }

    private void deletePendingCommunityProfileFile() {
        CommunityProfileRepository.deleteDownloadedProfile(pendingCommunityProfileFile);
        pendingCommunityProfileFile = null;
    }

    private void showProfileImportConfirm(ProfileBundleStore.PreparedImport preparedImport) {
        List<GameProfile> imported = preparedImport.profiles;
        String firstName = imported.isEmpty() ? "" : imported.get(0).name;
        String importedCount = uiQuantity(R.plurals.profile_count,
                imported.size(), imported.size());
        String currentCount = uiQuantity(R.plurals.profile_count,
                profiles.size(), profiles.size());
        String message = uiString(R.string.profile_import_read_summary, importedCount)
                + (firstName == null || firstName.length() == 0 ? ""
                : "\n" + uiString(R.string.profile_import_first_name, firstName))
                + "\n" + (preparedImport.legacyJson
                ? uiString(R.string.profile_import_legacy_summary)
                : uiString(R.string.profile_import_asset_summary,
                        preparedImport.assetCount,
                        android.text.format.Formatter.formatShortFileSize(
                                this, preparedImport.assetBytes)))
                + "\n\n" + uiString(R.string.profile_import_choice_summary, currentCount);
        showSettingsDecisionPanel(uiString(R.string.profile_import), message,
                uiString(R.string.profile_import_replace_all),
                () -> installPreparedProfiles(preparedImport, true),
                uiString(R.string.profile_import_append),
                () -> installPreparedProfiles(preparedImport, false));
    }

    private void installPreparedProfiles(ProfileBundleStore.PreparedImport preparedImport,
            boolean replaceAll) {
        if (pendingProfileImport != preparedImport || preparedImport == null) {
            showErrorAction(uiString(R.string.error_profile_import_read));
            return;
        }
        pendingProfileImport = null;
        cancelPendingProfileBundleRequest();
        showAction(uiString(R.string.profile_import_installing));
        final ProfileBundleStore.Request[] holder = new ProfileBundleStore.Request[1];
        holder[0] = ProfileBundleStore.installAsync(this, preparedImport,
                new ProfileBundleStore.InstallCallback() {
                    @Override
                    public void onInstalled(List<GameProfile> imported) {
                        if (pendingProfileBundleRequest != holder[0]) {
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        if (replaceAll) {
                            replaceProfiles(imported);
                        } else {
                            appendProfiles(imported);
                        }
                    }

                    @Override
                    public void onError(ProfileBundleStore.Failure failure) {
                        if (pendingProfileBundleRequest != holder[0]) {
                            return;
                        }
                        pendingProfileBundleRequest = null;
                        showErrorAction(profileBundleFailureMessage(failure));
                    }
                });
        pendingProfileBundleRequest = holder[0];
    }

    private String profileBundleFailureMessage(ProfileBundleStore.Failure failure) {
        if (failure == null) {
            return uiString(R.string.error_profile_import_read);
        }
        String detail = nonEmpty(failure.detail, uiString(R.string.profile_asset_unknown));
        if (failure.code == ProfileBundleStore.ErrorCode.MISSING_ASSET) {
            return uiString(R.string.error_profile_bundle_missing_asset, detail);
        }
        if (failure.code == ProfileBundleStore.ErrorCode.UNSUPPORTED_ASSET) {
            return uiString(R.string.error_profile_bundle_unsupported_asset, detail);
        }
        if (failure.code == ProfileBundleStore.ErrorCode.TOO_LARGE) {
            return uiString(R.string.error_profile_bundle_too_large, detail);
        }
        if (failure.code == ProfileBundleStore.ErrorCode.UNSUPPORTED_VERSION) {
            return uiString(R.string.error_profile_bundle_version, detail);
        }
        if (failure.code == ProfileBundleStore.ErrorCode.UNSAFE_PATH) {
            return uiString(R.string.error_profile_bundle_unsafe_path, detail);
        }
        if (failure.code == ProfileBundleStore.ErrorCode.CORRUPT
                || failure.code == ProfileBundleStore.ErrorCode.INVALID_FORMAT) {
            return uiString(R.string.error_profile_bundle_corrupt, detail);
        }
        if (failure.code == ProfileBundleStore.ErrorCode.EMPTY) {
            return uiString(R.string.error_profile_import_format);
        }
        return uiString(R.string.error_profile_bundle_storage, detail);
    }

    private void cancelPendingProfileBundleRequest() {
        if (pendingProfileBundleRequest != null) {
            pendingProfileBundleRequest.cancel();
            pendingProfileBundleRequest = null;
        }
    }

    private void cancelPendingProfileBundleWork() {
        cancelPendingProfileBundleRequest();
        pendingProfileExportProfiles = null;
        if (pendingProfileImport != null) {
            pendingProfileImport.close();
            pendingProfileImport = null;
        }
    }

    private void appendProfiles(List<GameProfile> imported) {
        for (GameProfile profile : imported) {
            profile.name = uniqueProfileName(profile.name);
            profiles.add(profile);
        }
        selectedProfileIndex = Math.max(0, profiles.size() - imported.size());
        finishProfileImport(uiString(R.string.profile_import_appended,
                uiQuantity(R.plurals.profile_count,
                        imported.size(), imported.size())));
    }

    private void replaceProfiles(List<GameProfile> imported) {
        if (!protectProfilesBefore(ProfileSnapshotStore.REASON_REPLACE_ALL)) {
            return;
        }
        profiles.clear();
        profiles.addAll(imported);
        selectedProfileIndex = 0;
        finishProfileImport(uiString(R.string.profile_import_replaced,
                uiQuantity(R.plurals.profile_count,
                        imported.size(), imported.size())));
    }

    private boolean protectProfilesBefore(String reason) {
        if (ProfileSnapshotStore.createSnapshot(this, profiles, selectedProfileIndex, reason)) {
            return true;
        }
        showErrorAction(uiString(R.string.error_profile_snapshot_save));
        return false;
    }

    private void finishProfileImport(String message) {
        selectedProfile = profiles.get(selectedProfileIndex);
        draftWidgetLayout = null;
        settingsTouchpadDraft = null;
        settingsProfileView = PROFILE_OVERVIEW;
        settingsGameContextBindingDraft = null;
        settingsProfilePackageDraft = null;
        clearAppearanceDrafts();
        settingsMacroDraft = null;
        macroSettingsView = null;
        applySelectedProfileTheme();
        touchpadSettings = selectedProfile.safeTouchpadSettings();
        closeVirtualMouseDispatcherIfUnused();
        ProfileStore.saveSelectedIndex(this, selectedProfileIndex);
        ProfileStore.saveProfiles(this, profiles);
        FirstSetupState.markProfileCreated(this);
        renderProfiles();
        renderSelectedProfile();
        rebuildContent();
        refreshFirstSetupView();
        showAction(message);
    }

    private String uniqueProfileName(String rawName) {
        String base = nonEmpty(rawName, uiString(R.string.profile_imported_fallback)).trim();
        String candidate = base;
        int index = 2;
        while (profileNameExists(candidate)) {
            candidate = uiString(R.string.profile_import_name_suffix, base, index);
            index++;
        }
        return candidate;
    }

    private boolean profileNameExists(String name) {
        for (GameProfile profile : profiles) {
            if (name.equals(profile.name)) {
                return true;
            }
        }
        return false;
    }

    static String safeFilename(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.length() == 0) {
            name = "profile";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean safe = Character.isLetterOrDigit(c) || c == '-' || c == '_';
            builder.append(safe ? c : '-');
        }
        String result = builder.toString();
        return result.length() == 0 ? "profile" : result;
    }

    private boolean touchpadModeAvailable(String mode) {
        String normalized = TouchpadSettings.normalizeMode(mode);
        if (TouchpadSettings.MODE_TOUCH_DRAG.equals(normalized)) {
            return true;
        }
        if (TouchpadSettings.MODE_RIGHT_STICK.equals(normalized)) {
            return InputBridge.nativeStickRoute(this, true)
                    != InputBridge.NativeStickRoute.UNAVAILABLE;
        }
        if (TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(normalized)) {
            return ThorDirectController.isReady(this)
                    || (InputBridge.advancedControlsEnabled(this)
                    && ShizukuNativeController.isReady());
        }
        if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(normalized)) {
            return relativeMouseBackendAvailable();
        }
        if (TouchpadSettings.MODE_RELATIVE_MOVE.equals(normalized)) {
            return InputBridge.supportsRelativeMove(this);
        }
        if (TouchpadSettings.MODE_MOUSE_POINTER.equals(normalized)) {
            return InputBridge.supportsMouseMode(this);
        }
        if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(normalized)) {
            return InputBridge.virtualMouseRoute(this)
                    != InputBridge.VirtualMouseRoute.UNAVAILABLE;
        }
        return false;
    }

    private boolean relativeMouseBackendAvailable() {
        InputBridge.NativeStickRoute route = InputBridge.nativeStickRoute(this, false);
        return route == InputBridge.NativeStickRoute.THOR_DIRECT
                || (route == InputBridge.NativeStickRoute.SHIZUKU
                        && NativeGamepadPath.resolveDevice() != null);
    }

    private void rebuildContent() {
        if (releaseTextInputFocusThen(this::rebuildContent)) {
            return;
        }
        dismissFullVirtualKeyboard(false);
        flushGuideReadingPosition();
        cancelSettingsTransition();
        cancelContentTransitions();
        clearPanelOverlays();
        if (settingsContentScroll != null) {
            settingsContentScrollY = settingsContentScroll.getScrollY();
        }
        settingsContentScroll = null;
        settingsContentContainer = null;
        releaseMapWebView();
        releaseLocalMapBitmap();
        setContentView(createLayout());
        attachStartupReadiness();
        attachFirstSetup();
        systemStatusController.resetCachedLabels();
        renderProfiles();
        renderSelectedProfile();
        systemStatusController.update();
        DebugPerformanceDiagnostics.attachRootObservers(this);
        updateGameFocusProtection();
        if (activeScreen == SCREEN_SETTINGS && settingsContentScroll != null) {
            int restoreY = Math.max(0, settingsContentScrollY);
            settingsContentScroll.post(() -> settingsContentScroll.scrollTo(0, restoreY));
        }
    }

    private void switchPlayScreen(int targetScreen) {
        if (releaseTextInputFocusThen(() -> switchPlayScreen(targetScreen))) {
            return;
        }
        flushGuideReadingPosition();
        if (guideReaderFullscreen && targetScreen != SCREEN_GUIDE) {
            leaveGuideFullscreenState();
        }
        if (settingsTransitionState != SETTINGS_TRANSITION_NONE) {
            return;
        }
        if (targetScreen == SCREEN_SETTINGS) {
            showSettingsPanel();
            return;
        }
        if (!isPlayScreen(targetScreen)) {
            return;
        }
        if (activeScreen == SCREEN_SETTINGS && activeSettingsSection == SETTINGS_PROFILE) {
            settingsProfilePackageDraft = null;
            settingsProfileAppStatus = null;
        }
        if (contentHost == null || currentContentPage == null
                || activeScreen == SCREEN_SETTINGS || mapViewerFullscreen) {
            activeScreen = targetScreen;
            rebuildContent();
            return;
        }
        if (activeScreen == targetScreen) {
            refreshCurrentPlayContent(targetScreen);
            return;
        }

        clearPanelOverlays();

        View outgoingPage = currentContentPage;
        int outgoingScreen = contentPageScreen(outgoingPage, activeScreen);
        removeAllContentPages();

        activeScreen = targetScreen;
        settingsContentScroll = null;
        settingsContentContainer = null;
        View incomingPage = createContentPage(targetScreen);
        applyFlatUiPolicy(incomingPage);
        currentContentPage = incomingPage;
        contentHost.addView(incomingPage, new FrameLayout.LayoutParams(-1, -1));
        updateGameFocusProtection();
        updateDockNavSelection(shouldAnimateUi());
        renderSelectedProfile();

        if (!shouldAnimateUi()) {
            incomingPage.setAlpha(1f);
            incomingPage.setTranslationX(0f);
            cleanupContentPage(outgoingScreen);
            return;
        }

        int generation = ++contentTransitionGeneration;
        int direction = targetScreen > outgoingScreen ? 1 : -1;
        incomingPage.setAlpha(1f);
        incomingPage.setTranslationX(direction * dp(CONTENT_ENTER_TRANSLATION_DP));
        trackAnimatedView(incomingPage);

        cleanupContentPage(outgoingScreen);
        incomingPage.animate()
                .translationX(0f)
                .setDuration(CONTENT_TRANSITION_MS)
                .setInterpolator(UI_EASE_OUT)
                .withEndAction(() -> {
                    if (generation == contentTransitionGeneration && incomingPage.getParent() != null) {
                        incomingPage.setAlpha(1f);
                        incomingPage.setTranslationX(0f);
                    }
                    finishAnimatedView(incomingPage);
                })
                .start();
    }

    private void refreshCurrentPlayContent(int screen) {
        if (releaseTextInputFocusThen(() -> refreshCurrentPlayContent(screen))) {
            return;
        }
        flushGuideReadingPosition();
        if (contentHost == null || currentContentPage == null || !isPlayScreen(screen)) {
            activeScreen = screen;
            rebuildContent();
            return;
        }
        clearPanelOverlays();
        removeStaleContentPages();
        View oldPage = currentContentPage;
        int oldScreen = contentPageScreen(oldPage, screen);
        oldPage.animate().cancel();
        finishAnimatedView(oldPage);
        removeContentPage(oldPage);
        cleanupContentPage(oldScreen);

        activeScreen = screen;
        View newPage = createContentPage(screen);
        applyFlatUiPolicy(newPage);
        currentContentPage = newPage;
        contentHost.addView(newPage, new FrameLayout.LayoutParams(-1, -1));
        updateGameFocusProtection();
        updateDockNavSelection(false);
        renderSelectedProfile();
    }

    private void cancelSettingsTransition() {
        settingsTransitionGeneration++;
        settingsTransitionState = SETTINGS_TRANSITION_NONE;
        closeSettingsAfterEnter = false;
        if (bottomDock != null) {
            bottomDock.animate().cancel();
            bottomDock.setTranslationY(0f);
            finishAnimatedView(bottomDock);
        }
        if (currentContentPage != null) {
            currentContentPage.animate().cancel();
            currentContentPage.setAlpha(1f);
            currentContentPage.setTranslationY(0f);
            currentContentPage.setVisibility(View.VISIBLE);
            finishAnimatedView(currentContentPage);
        }
        setDockNavButtonsEnabled(true);
    }

    private boolean isPlayScreen(int screen) {
        return screen == SCREEN_MAIN || screen == SCREEN_MAP || screen == SCREEN_GUIDE;
    }

    private void cancelContentTransitions() {
        contentTransitionGeneration++;
        if (contentHost == null) {
            return;
        }
        for (int i = contentHost.getChildCount() - 1; i >= 0; i--) {
            View child = contentHost.getChildAt(i);
            child.animate().cancel();
            finishAnimatedView(child);
        }
    }

    private void removeStaleContentPages() {
        if (contentHost == null) {
            return;
        }
        for (int i = contentHost.getChildCount() - 1; i >= 0; i--) {
            View child = contentHost.getChildAt(i);
            child.animate().cancel();
            finishAnimatedView(child);
            if (child != currentContentPage) {
                int screen = contentPageScreen(child, -1);
                contentHost.removeViewAt(i);
                cleanupContentPage(screen);
            }
        }
    }

    private void removeAllContentPages() {
        if (contentHost == null) {
            return;
        }
        for (int i = contentHost.getChildCount() - 1; i >= 0; i--) {
            View child = contentHost.getChildAt(i);
            child.animate().cancel();
            finishAnimatedView(child);
            contentHost.removeViewAt(i);
        }
        currentContentPage = null;
    }

    private void removeContentPage(View page) {
        if (contentHost != null && page != null && page.getParent() == contentHost) {
            contentHost.removeView(page);
        }
    }

    private int contentPageScreen(View page, int fallback) {
        Object tag = page == null ? null : page.getTag();
        if (tag instanceof Integer) {
            return (Integer) tag;
        }
        return fallback;
    }

    private void cleanupContentPage(int screen) {
        if (screen == SCREEN_MAP) {
            releaseMapWebView();
            releaseLocalMapBitmap();
        } else if (screen == SCREEN_MAIN) {
            releaseMagnifierViews();
        }
    }

    private void updateDockNavSelection(boolean animateIndicator) {
        for (DockNavButton button : dockNavButtons) {
            boolean selected = activeScreen == button.navScreen();
            HeimdallUi.applyNavButton(this, button, selected);
            button.setNavIcon(button.navIconRes(), selected);
        }
        if (dockNavBar != null) {
            dockNavBar.setSelectedIndex(dockIndexForScreen(activeScreen),
                    animateIndicator && shouldAnimateUi());
        }
    }

    private void refreshSettingsContent() {
        if (releaseTextInputFocusThen(this::refreshSettingsContent)) {
            return;
        }
        if (activeScreen == SCREEN_SETTINGS && activeSettingsSection == SETTINGS_APPEARANCE
                && settingsAppearanceView != null) {
            renderAppearanceSettings();
            renderSelectedProfile();
            systemStatusController.update();
            return;
        }
        if (activeScreen != SCREEN_SETTINGS
                || settingsContentScroll == null
                || settingsContentContainer == null) {
            rebuildContent();
            return;
        }
        int restoreY = settingsContentScroll.getScrollY();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            settingsContentContainer.suppressLayout(true);
        }
        try {
            settingsContentContainer.removeAllViews();
            populateSettingsContent(settingsContentContainer);
        } finally {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                settingsContentContainer.suppressLayout(false);
            }
        }
        settingsContentContainer.requestLayout();
        DebugPerformanceDiagnostics.countRequestLayout("Settings content");
        renderSelectedProfile();
        systemStatusController.update();
        settingsContentScroll.post(() -> settingsContentScroll.scrollTo(0, restoreY));
    }

    private void releaseMapWebView() {
        if (activeMapWebView == null) {
            activeMapLoadIndicator = null;
            activeMapWebError = false;
            return;
        }
        try {
            if (activeMapWebView instanceof InteractiveMapWebView) {
                ((InteractiveMapWebView) activeMapWebView).setOnTextInputRequested(null);
            }
            activeMapWebView.stopLoading();
            activeMapWebView.setWebChromeClient(null);
            activeMapWebView.setWebViewClient(null);
            activeMapWebView.loadUrl("about:blank");
            activeMapWebView.removeAllViews();
            activeMapWebView.destroy();
        } catch (Exception ignored) {
        }
        activeMapWebView = null;
        activeMapLoadIndicator = null;
        activeMapWebError = false;
    }

    private void releaseLocalMapBitmap() {
        if (activeLocalMapBitmap != null && !activeLocalMapBitmap.isRecycled()) {
            activeLocalMapBitmap.recycle();
        }
        activeLocalMapBitmap = null;
    }

    private void setTextIfChanged(TextView view, String value) {
        if (view == null) {
            return;
        }
        String next = value == null ? "" : value;
        if (!next.contentEquals(view.getText())) {
            view.setText(next);
        }
    }

    private void applyFlatUiPolicy(View view) {
        if (!DebugPerformanceDiagnostics.isFlatUi() || view == null) {
            return;
        }
        view.setElevation(0f);
        if (view.getLayerType() == View.LAYER_TYPE_SOFTWARE) {
            view.setLayerType(View.LAYER_TYPE_NONE, null);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyFlatUiPolicy(group.getChildAt(i));
            }
        }
    }

    private final class DelayedEditLongPressGesture implements Runnable {
        private final View host;
        private final Runnable editAction;
        private final int touchSlop;
        private float downX;
        private float downY;
        private boolean pending;
        private boolean triggered;

        DelayedEditLongPressGesture(View host, Runnable editAction) {
            this.host = host;
            this.editAction = editAction;
            touchSlop = ViewConfiguration.get(host.getContext()).getScaledTouchSlop();
        }

        boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                cancelPending();
                triggered = false;
                downX = event.getX();
                downY = event.getY();
                pending = true;
                host.postDelayed(this, HeimdallInteraction.EDIT_LONG_PRESS_TIMEOUT_MS);
            } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
                cancelPending();
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (event.getPointerCount() != 1
                        || Math.abs(event.getX() - downX) > touchSlop
                        || Math.abs(event.getY() - downY) > touchSlop) {
                    cancelPending();
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                boolean consume = triggered;
                cancelPending();
                triggered = false;
                return consume;
            }
            return triggered;
        }

        @Override
        public void run() {
            if (!pending || !host.isAttachedToWindow() || !host.isShown() || !host.isEnabled()) {
                cancelPending();
                return;
            }
            pending = false;
            triggered = true;
            host.cancelLongPress();
            host.setPressed(false);
            host.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            editAction.run();
        }

        void detach() {
            cancelPending();
            triggered = false;
        }

        private void cancelPending() {
            if (pending) {
                host.removeCallbacks(this);
                pending = false;
            }
        }
    }

    private final class TrackedLinearLayout extends LinearLayout {
        private String component;
        private DelayedEditLongPressGesture delayedEditGesture;

        TrackedLinearLayout(String value) {
            super(AssistantActivity.this);
            component = value;
        }

        void setDelayedEditAction(Runnable action) {
            delayedEditGesture = action == null
                    ? null : new DelayedEditLongPressGesture(this, action);
            setLongClickable(false);
            setClickable(action != null);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (delayedEditGesture != null && delayedEditGesture.onTouchEvent(event)) {
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDetachedFromWindow() {
            if (delayedEditGesture != null) {
                delayedEditGesture.detach();
            }
            super.onDetachedFromWindow();
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            DebugPerformanceDiagnostics.countDraw(component);
            super.dispatchDraw(canvas);
        }

        @Override
        public void invalidate() {
            if (component != null) {
                DebugPerformanceDiagnostics.countInvalidate(component);
            }
            super.invalidate();
        }

        @Override
        public void postInvalidate() {
            if (component != null) {
                DebugPerformanceDiagnostics.countPostInvalidate(component);
            }
            super.postInvalidate();
        }

        @Override
        public void postInvalidateOnAnimation() {
            if (component != null) {
                DebugPerformanceDiagnostics.countPostInvalidateOnAnimation(component);
            }
            super.postInvalidateOnAnimation();
        }

        @Override
        public void requestLayout() {
            if (component != null) {
                DebugPerformanceDiagnostics.countRequestLayout(component);
            }
            super.requestLayout();
        }
    }

    private final class TrackedTextView extends TextView {
        private String component;

        TrackedTextView(String value) {
            super(AssistantActivity.this);
            component = value;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            DebugPerformanceDiagnostics.countDraw(component);
            super.onDraw(canvas);
        }

        @Override
        public void invalidate() {
            if (component != null) {
                DebugPerformanceDiagnostics.countInvalidate(component);
            }
            super.invalidate();
        }

        @Override
        public void postInvalidate() {
            if (component != null) {
                DebugPerformanceDiagnostics.countPostInvalidate(component);
            }
            super.postInvalidate();
        }

        @Override
        public void postInvalidateOnAnimation() {
            if (component != null) {
                DebugPerformanceDiagnostics.countPostInvalidateOnAnimation(component);
            }
            super.postInvalidateOnAnimation();
        }

        @Override
        public void requestLayout() {
            if (component != null) {
                DebugPerformanceDiagnostics.countRequestLayout(component);
            }
            super.requestLayout();
        }
    }

    NumberStepper compactNumberStepper(int min, int max, int selected) {
        return new NumberStepper(min, max, selected);
    }

    final class NumberStepper extends LinearLayout {
        private int min;
        private int max;
        private java.util.function.IntConsumer onValueChanged;
        private int current;
        private final TextView valueLabel;
        private final TextView decrement;
        private final TextView increment;

        NumberStepper(int min, int max, int selected) {
            super(AssistantActivity.this);
            this.min = min;
            this.max = Math.max(min, max);
            current = Math.max(min, Math.min(this.max, selected));
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER);
            setPadding(dp(2), dp(2), dp(2), dp(2));
            setBackground(HeimdallUi.fieldPanel(AssistantActivity.this, 7));

            decrement = stepButton("-");
            valueLabel = text(String.valueOf(current), 14, TEXT, true);
            valueLabel.setGravity(Gravity.CENTER);
            valueLabel.setSingleLine(true);
            increment = stepButton("+");

            addView(decrement, new LinearLayout.LayoutParams(dp(40), -1));
            addView(valueLabel, new LinearLayout.LayoutParams(0, -1, 1));
            addView(increment, new LinearLayout.LayoutParams(dp(40), -1));
            decrement.setOnClickListener(v -> setValue(current - 1));
            increment.setOnClickListener(v -> setValue(current + 1));
            refresh();
        }

        private TextView stepButton(String label) {
            TextView button = text(label, 16, TEXT, true);
            button.setGravity(Gravity.CENTER);
            button.setSingleLine(true);
            button.setBackgroundColor(Color.TRANSPARENT);
            button.setClickable(true);
            button.setFocusable(true);
            return button;
        }

        private void setValue(int value) {
            int clamped = Math.max(min, Math.min(max, value));
            if (clamped == current) {
                return;
            }
            current = clamped;
            refresh();
            if (onValueChanged != null) onValueChanged.accept(current);
        }

        void setOnValueChanged(java.util.function.IntConsumer listener) {
            onValueChanged = listener;
        }

        void bind(int min, int max, int value, String label) {
            this.min = min;
            this.max = Math.max(min, max);
            current = Math.max(min, Math.min(this.max, value));
            decrement.setContentDescription(label + " \u2212");
            increment.setContentDescription(label + " +");
            refresh();
        }

        private void refresh() {
            valueLabel.setText(String.valueOf(current));
            decrement.setAlpha(current > min ? 1f : 0.28f);
            increment.setAlpha(current < max ? 1f : 0.28f);
            decrement.setEnabled(current > min);
            increment.setEnabled(current < max);
        }

        int value() {
            return current;
        }
    }

    private int dockIndexForScreen(int screen) {
        if (screen <= SCREEN_MAIN) {
            return 0;
        }
        if (screen >= SCREEN_SETTINGS) {
            return 3;
        }
        return screen;
    }

    private final class QuickVolumeSeekBar extends SeekBar {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        QuickVolumeSeekBar(Context context) {
            super(context);
            setPadding(dp(7), 0, dp(7), 0);
            setThumb(new ColorDrawable(Color.TRANSPARENT));
            setProgressDrawable(new ColorDrawable(Color.TRANSPARENT));
            setSplitTrack(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            DebugPerformanceDiagnostics.countDraw("Quick Actions volume");
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            float left = getPaddingLeft();
            float right = width - getPaddingRight();
            float centerY = height / 2f;
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            float trackHalf = dp(HeimdallUi.VOLUME_TRACK_HEIGHT) / 2f;
            float fraction = getMax() <= 0 ? 0f : getProgress() / (float) getMax();
            float thumbX = left + (right - left) * fraction;

            trackPaint.setStyle(Paint.Style.FILL);
            if (freya) {
                trackPaint.setColor(0x44526170);
                canvas.drawRoundRect(left, centerY - trackHalf - dp(1), right,
                        centerY + trackHalf + dp(1), trackHalf + dp(1), trackHalf + dp(1), trackPaint);
            }
            trackPaint.setColor(HeimdallUi.volumeTrack(AssistantActivity.this));
            canvas.drawRoundRect(left, centerY - trackHalf, right, centerY + trackHalf,
                    trackHalf, trackHalf, trackPaint);

            if (thumbX > left) {
                trackPaint.setColor(HeimdallUi.volumeActive(AssistantActivity.this));
                canvas.drawRoundRect(left, centerY - trackHalf, thumbX, centerY + trackHalf,
                        trackHalf, trackHalf, trackPaint);
            }

            float thumbRadius = dp(HeimdallUi.VOLUME_THUMB_SIZE) / 2f;
            if (freya) {
                trackPaint.setColor(0x55455260);
                canvas.drawCircle(thumbX, centerY + dp(1), thumbRadius + dp(1), trackPaint);
            }
            ThemeComponentColors colors = HeimdallUi.componentColors(AssistantActivity.this);
            if (isPressed()) {
                trackPaint.setColor(HeimdallUi.withAlpha(
                        HeimdallUi.volumeActive(AssistantActivity.this), 0x44));
                canvas.drawCircle(thumbX, centerY, thumbRadius + dp(4), trackPaint);
            }
            trackPaint.setColor(isPressed()
                    ? colors.quickVolumeThumbPressed : colors.quickVolumeThumbIdle);
            canvas.drawCircle(thumbX, centerY, thumbRadius, trackPaint);
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeWidth(dp(1));
            trackPaint.setColor(colors.quickVolumeThumbEdge);
            canvas.drawCircle(thumbX, centerY, thumbRadius, trackPaint);
            trackPaint.setStyle(Paint.Style.FILL);
            trackPaint.setColor(colors.quickVolumeThumbHighlight);
            canvas.drawCircle(thumbX - thumbRadius * 0.3f, centerY - thumbRadius * 0.3f,
                    Math.max(1f, thumbRadius * 0.16f), trackPaint);
        }
    }

    private final class QuickActionButtonView extends ImageButton {
        static final int STATE_IDLE = 0;
        static final int STATE_MAGNIFIER_STOP = 1;
        static final int STATE_RECORDING_STOP = 2;
        private static final int RESULT_NONE = 0;
        private static final int RESULT_SUCCESS = 1;
        private static final int RESULT_ERROR = 2;
        private static final long RESULT_VISIBLE_MS = 800L;
        private static final long RESULT_ENTER_MS = 70L;
        private static final long RESULT_EXIT_MS = 110L;
        private static final long RESULT_HOLD_MS =
                RESULT_VISIBLE_MS - RESULT_ENTER_MS - RESULT_EXIT_MS;
        private static final float RESULT_TINT_OPACITY = 0.68f;

        private int visualState = STATE_IDLE;
        private int actionIconRes;
        private int transientResult = RESULT_NONE;
        private float resultProgress;
        private ValueAnimator resultAnimator;
        private DelayedEditLongPressGesture delayedEditGesture;
        private final Runnable beginResultExit = this::startResultExit;
        private final Runnable clearResult = this::clearTransientResult;

        QuickActionButtonView(Context context) {
            super(context);
        }

        void setDelayedEditAction(Runnable action) {
            delayedEditGesture = action == null
                    ? null : new DelayedEditLongPressGesture(this, action);
            setLongClickable(false);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (delayedEditGesture != null && delayedEditGesture.onTouchEvent(event)) {
                return true;
            }
            return super.onTouchEvent(event);
        }

        void setActionIcon(int iconRes) {
            actionIconRes = iconRes;
            if (transientResult == RESULT_NONE) {
                setImageResource(iconRes);
            }
        }

        void setVisualState(int value) {
            visualState = value;
            applyStateColor();
            setBackgroundColor(Color.TRANSPARENT);
            invalidate();
        }

        void showTransientResult(boolean success) {
            cancelResultAnimation();
            removeCallbacks(clearResult);
            removeCallbacks(beginResultExit);
            transientResult = success ? RESULT_SUCCESS : RESULT_ERROR;
            setImageResource(actionIconRes);
            resultProgress = shouldAnimateUi() ? 0f : 1f;
            applyStateColor();
            invalidate();
            if (shouldAnimateUi()) {
                animateResultProgress(1f, RESULT_ENTER_MS,
                        () -> postDelayed(beginResultExit, RESULT_HOLD_MS));
            } else {
                postDelayed(clearResult, RESULT_VISIBLE_MS);
            }
        }

        void clearTransientResult() {
            removeCallbacks(clearResult);
            removeCallbacks(beginResultExit);
            cancelResultAnimation();
            if (transientResult == RESULT_NONE) {
                return;
            }
            finishTransientResult();
        }

        private void startResultExit() {
            if (transientResult == RESULT_NONE) {
                return;
            }
            animateResultProgress(0f, RESULT_EXIT_MS, this::finishTransientResult);
        }

        private void finishTransientResult() {
            resultProgress = 0f;
            transientResult = RESULT_NONE;
            if (actionIconRes != 0) {
                setImageResource(actionIconRes);
            }
            applyStateColor();
            invalidate();
        }

        private void animateResultProgress(float target, long duration, Runnable endAction) {
            cancelResultAnimation();
            ValueAnimator animator = ValueAnimator.ofFloat(resultProgress, target);
            resultAnimator = animator;
            animator.setDuration(duration);
            animator.setInterpolator(UI_EASE_OUT);
            animator.addUpdateListener(valueAnimator -> {
                resultProgress = (float) valueAnimator.getAnimatedValue();
                applyStateColor();
                invalidate();
            });
            animator.addListener(new AnimatorListenerAdapter() {
                private boolean cancelled;

                @Override
                public void onAnimationCancel(Animator animation) {
                    cancelled = true;
                }

                @Override
                public void onAnimationEnd(Animator animation) {
                    if (resultAnimator == animation) {
                        resultAnimator = null;
                    }
                    if (!cancelled && endAction != null) {
                        endAction.run();
                    }
                }
            });
            animator.start();
        }

        private void cancelResultAnimation() {
            if (resultAnimator != null) {
                resultAnimator.cancel();
                resultAnimator = null;
            }
        }

        @Override
        public void invalidate() {
            DebugPerformanceDiagnostics.countInvalidate("Quick Action button");
            super.invalidate();
        }

        private int baseStateColor() {
            if (visualState == STATE_RECORDING_STOP) {
                return HeimdallUi.semanticColor(
                        AssistantActivity.this, HeimdallUi.SEMANTIC_RECORDING);
            }
            if (visualState == STATE_MAGNIFIER_STOP) {
                return HeimdallUi.componentColors(
                        AssistantActivity.this).quickActionMagnifierStop;
            }
            return HeimdallUi.componentColors(AssistantActivity.this).quickActionIconIdle;
        }

        private int resultColor() {
            if (transientResult == RESULT_SUCCESS) {
                return HeimdallUi.semanticColor(
                        AssistantActivity.this, HeimdallUi.SEMANTIC_SUCCESS);
            }
            if (transientResult == RESULT_ERROR) {
                return HeimdallUi.semanticColor(
                        AssistantActivity.this, HeimdallUi.SEMANTIC_ERROR);
            }
            return baseStateColor();
        }

        private int blendColor(int from, int to, float progress) {
            float amount = Math.max(0f, Math.min(1f, progress));
            return Color.argb(
                    Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * amount),
                    Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * amount),
                    Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * amount),
                    Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * amount));
        }

        private void applyStateColor() {
            setColorFilter(blendColor(baseStateColor(), resultColor(),
                    resultProgress * RESULT_TINT_OPACITY));
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            DebugPerformanceDiagnostics.countDraw("Quick Action button");
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            Drawable icon = getDrawable();
            if (icon != null) {
                int size = Math.min(dp(HeimdallUi.QUICK_ACTION_ICON_SIZE),
                        Math.max(dp(22), Math.min(width, height) - dp(18)));
                int left = (width - size) / 2;
                int top = (height - size) / 2 + (isPressed() ? dp(1) : 0);
                icon.setAlpha(255);
                icon.setBounds(left, top, left + size, top + size);
                icon.draw(canvas);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            if (delayedEditGesture != null) {
                delayedEditGesture.detach();
            }
            removeCallbacks(clearResult);
            removeCallbacks(beginResultExit);
            cancelResultAnimation();
            resultProgress = 0f;
            transientResult = RESULT_NONE;
            super.onDetachedFromWindow();
        }
    }

    private static final class GuideFileTitleState {
        boolean userEdited;
        boolean applyingAutomaticTitle;
    }

    private static final class MacroGridBinding {
        final LinearLayout grid;
        final WidgetLayout.Item item;

        MacroGridBinding(LinearLayout grid, WidgetLayout.Item item) {
            this.grid = grid;
            this.item = item;
        }
    }

    private static final class PanelOverlay {
        final TextInputViewport scrim;
        final View panel;
        final Runnable onDismiss;

        PanelOverlay(TextInputViewport scrim, View panel, Runnable onDismiss) {
            this.scrim = scrim;
            this.panel = panel;
            this.onDismiss = onDismiss;
        }
    }

    private static final class GamepadRecordingSession {
        final List<MacroStep> draftSteps;
        final LinearLayout stepsList;
        final int replaceIndex;
        final TextView headerTitle;
        final TextView headerSubtitle;
        final LinearLayout body;
        final LinearLayout actions;
        PanelOverlay overlay;
        NativeGamepadPath.Device device;
        Runnable ticker;
        long startedAtMs;
        boolean cancelled;
        boolean testing;
        String sequence;
        Button resultRetakeButton;
        Button resultTestButton;
        Button resultCommitButton;

        GamepadRecordingSession(List<MacroStep> draftSteps, LinearLayout stepsList,
                int replaceIndex, TextView headerTitle, TextView headerSubtitle,
                LinearLayout body, LinearLayout actions) {
            this.draftSteps = draftSteps;
            this.stepsList = stepsList;
            this.replaceIndex = replaceIndex;
            this.headerTitle = headerTitle;
            this.headerSubtitle = headerSubtitle;
            this.body = body;
            this.actions = actions;
        }
    }

    private void addProfileFrom(GameProfile source) {
        List<Macro> macros = new ArrayList<>();
        for (Macro macro : source.macros) {
            List<MacroStep> steps = new ArrayList<>();
            for (MacroStep step : macro.steps) {
                steps.add(new MacroStep(step.type, step.value));
            }
            Macro copy = new Macro(macro.label, steps);
            copy.highlighted = macro.highlighted;
            copy.role = macro.normalizedRole();
            copy.iconKey = macro.iconKey;
            copy.loopMaxSeconds = macro.loopMaxSeconds;
            macros.add(copy);
        }
        GameProfile profile = new GameProfile(uiString(R.string.profile_copy_name, source.name),
                uiString(R.string.profile_generic_game),
                source.packageHint, source.macroCount, macros);
        profile.romContextHint = "";
        profile.gameContextBinding = new GameContextBinding();
        profile.defaultForPackage = false;
        profile.setThemeId(HeimdallUi.effectiveThemeId(this, source.normalizedThemeId()));
        profile.iconUri = source.iconUri;
        for (GuideEntry guide : source.guides) {
            profile.guides.add(guide.copy());
        }
        for (MapEntry map : source.safeMaps()) {
            profile.maps.add(new MapEntry(map.title, map.uri));
        }
        profile.syncLegacyMapFields();
        profile.interactiveMapTitle = source.interactiveMapTitle;
        profile.interactiveMapUrl = source.interactiveMapUrl;
        profile.interactiveMapBrowserMode = InteractiveMapBrowserSettings.normalize(
                source.interactiveMapBrowserMode);
        for (MapMarker marker : source.mapMarkers) {
            profile.mapMarkers.add(new MapMarker(marker.title, marker.note, marker.position));
        }
        profile.macroColumns = source.macroColumns;
        profile.macroRows = source.macroRows;
        profile.rightHandPriority = source.rightHandPriority;
        profile.protectThorMappingDuringEnhancedTouch =
                source.protectThorMappingDuringEnhancedTouch;
        profile.touchpadSettings = source.safeTouchpadSettings().copy();
        profile.widgetLayout = source.safeWidgetLayout().copy();
        profile.normalizeLayout();
        profiles.add(profile);
        selectedProfileIndex = profiles.size() - 1;
        selectedProfile = profile;
        draftWidgetLayout = null;
        settingsTouchpadDraft = null;
        settingsProfileView = PROFILE_OVERVIEW;
        settingsGameContextBindingDraft = null;
        settingsProfilePackageDraft = null;
        clearAppearanceDrafts();
        settingsMacroDraft = null;
        macroSettingsView = null;
        applySelectedProfileTheme();
        touchpadSettings = selectedProfile.safeTouchpadSettings();
        closeVirtualMouseDispatcherIfUnused();
        ProfileStore.saveSelectedIndex(this, selectedProfileIndex);
        ProfileStore.saveProfiles(this, profiles);
        FirstSetupState.markProfileCreated(this);
        rebuildContent();
        showAction(uiString(R.string.profile_copied, profile.name));
    }

    private void addBlankProfile() {
        List<Macro> macros = new ArrayList<>();
        int defaultCount = 4;
        for (int i = 0; i < defaultCount; i++) {
            macros.add(new Macro(uiString(R.string.macro_default_name, i + 1),
                    ProfileStore.steps("wait:80ms")));
        }
        GameProfile profile = new GameProfile(uiString(R.string.profile_new_name),
                uiString(R.string.profile_generic_game), "", defaultCount, macros);
        profile.macroColumns = 4;
        profile.macroRows = 0;
        profile.rightHandPriority = true;
        profile.setThemeId(HeimdallUi.theme(this));
        profile.normalizeLayout();
        profiles.add(profile);
        selectedProfileIndex = profiles.size() - 1;
        selectedProfile = profile;
        draftWidgetLayout = null;
        settingsTouchpadDraft = null;
        settingsProfileView = PROFILE_OVERVIEW;
        settingsGameContextBindingDraft = null;
        settingsProfilePackageDraft = null;
        clearAppearanceDrafts();
        settingsMacroDraft = null;
        macroSettingsView = null;
        applySelectedProfileTheme();
        touchpadSettings = selectedProfile.safeTouchpadSettings();
        closeVirtualMouseDispatcherIfUnused();
        ProfileStore.saveSelectedIndex(this, selectedProfileIndex);
        ProfileStore.saveProfiles(this, profiles);
        FirstSetupState.markProfileCreated(this);
        rebuildContent();
        showAction(uiString(R.string.profile_created));
    }

    private void deleteProfile(int index) {
        if (profiles.size() <= 1) {
            showErrorAction(uiString(R.string.profile_keep_one));
            return;
        }
        if (index < 0 || index >= profiles.size()) {
            return;
        }
        if (!protectProfilesBefore(ProfileSnapshotStore.REASON_DELETE)) {
            return;
        }
        String removedName = profiles.get(index).name;
        String removedId = profiles.get(index).safeProfileId();
        profiles.remove(index);
        if (removedId.equals(ProfileStore.loadDesktopProfileId(this))) {
            ProfileStore.saveDesktopProfileId(this, "");
        }
        if (selectedProfileIndex >= profiles.size()) {
            selectedProfileIndex = profiles.size() - 1;
        }
        if (index < selectedProfileIndex) {
            selectedProfileIndex--;
        }
        selectedProfile = profiles.get(selectedProfileIndex);
        draftWidgetLayout = null;
        settingsTouchpadDraft = null;
        settingsProfileView = PROFILE_OVERVIEW;
        settingsGameContextBindingDraft = null;
        settingsProfilePackageDraft = null;
        clearAppearanceDrafts();
        settingsMacroDraft = null;
        macroSettingsView = null;
        applySelectedProfileTheme();
        touchpadSettings = selectedProfile.safeTouchpadSettings();
        closeVirtualMouseDispatcherIfUnused();
        ProfileStore.saveSelectedIndex(this, selectedProfileIndex);
        ProfileStore.saveProfiles(this, profiles);
        rebuildContent();
        showAction(uiString(R.string.profile_deleted_recoverable, removedName));
    }

    private String nonEmpty(String value, String fallback) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.length() == 0 ? fallback : trimmed;
    }

    private void showTranslationEditor(WidgetLayout.Item item) {
        WidgetLayout.Item profileItem = resolveTranslationProfileItem(item);
        if (profileItem == null) {
            showErrorAction(uiString(R.string.translation_widget_unavailable));
            return;
        }
        WidgetLayout.Item draftItem = translationEditorDraft != null
                && profileItem.itemId.equals(translationEditorDraft.itemId)
                ? translationEditorDraft : profileItem.copy();
        translationEditorDraft = draftItem;
        TranslationConfig draft = draftItem.safeTranslation();
        final PanelOverlay[] holder = new PanelOverlay[1];

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(10), dp(14), dp(10));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView title = text(uiString(R.string.translation_editor_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        View headerDivider = new View(this);
        headerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(headerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        TextView help = text(uiString(R.string.translation_editor_help),
                HeimdallUi.TYPE_META, MUTED, false);
        help.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        shell.addView(help, new LinearLayout.LayoutParams(-1, dp(36)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(2), dp(2), dp(2), dp(8));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        addSettingsLabel(body, uiString(R.string.translation_source_region));
        TextView regionSummary = text("", HeimdallUi.TYPE_HELP, MUTED, false);
        regionSummary.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        regionSummary.setPadding(dp(10), dp(6), dp(10), dp(6));
        regionSummary.setBackground(HeimdallUi.fieldPanel(this, 8));
        body.addView(regionSummary, new LinearLayout.LayoutParams(-1, dp(46)));
        Button selectRegion = editorButton(uiString(R.string.translation_select_region),
                this::startTranslationRegionCapture);
        LinearLayout.LayoutParams regionActionParams = new LinearLayout.LayoutParams(-1, dp(46));
        regionActionParams.setMargins(0, dp(5), 0, dp(8));
        body.addView(selectRegion, regionActionParams);

        addSettingsLabel(body, uiString(R.string.translation_ocr_script));
        LinearLayout scriptRow = settingsActionRow(body);
        Button latin = editorButton("Latin", () -> {
            draft.ocrScript = TranslationConfig.SCRIPT_LATIN;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        Button japanese = editorButton("\u65e5\u672c\u8a9e", () -> {
            draft.ocrScript = TranslationConfig.SCRIPT_JAPANESE;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        Button chinese = editorButton("\u4e2d\u6587", () -> {
            draft.ocrScript = TranslationConfig.SCRIPT_CHINESE;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        Button korean = editorButton("\ud55c\uad6d\uc5b4", () -> {
            draft.ocrScript = TranslationConfig.SCRIPT_KOREAN;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        scriptRow.addView(latin);
        scriptRow.addView(japanese);
        scriptRow.addView(chinese);
        scriptRow.addView(korean);

        addSettingsLabel(body, uiString(R.string.translation_target_language));
        LinearLayout targetRowOne = settingsActionRow(body);
        Button simplified = editorButton("\u7b80\u4f53\u4e2d\u6587", () -> {
            draft.targetLanguage = TranslationConfig.LANGUAGE_CHINESE_SIMPLIFIED;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        Button traditional = editorButton("\u7e41\u9ad4\u4e2d\u6587", () -> {
            draft.targetLanguage = TranslationConfig.LANGUAGE_CHINESE_TRADITIONAL;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        targetRowOne.addView(simplified);
        targetRowOne.addView(traditional);
        LinearLayout targetRowTwo = settingsActionRow(body);
        Button english = editorButton("English", () -> {
            draft.targetLanguage = TranslationConfig.LANGUAGE_ENGLISH;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        Button targetJapanese = editorButton("\u65e5\u672c\u8a9e", () -> {
            draft.targetLanguage = TranslationConfig.LANGUAGE_JAPANESE;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        Button targetKorean = editorButton("\ud55c\uad6d\uc5b4", () -> {
            draft.targetLanguage = TranslationConfig.LANGUAGE_KOREAN;
            if (translationEditorRefresh != null) translationEditorRefresh.run();
        });
        targetRowTwo.addView(english);
        targetRowTwo.addView(targetJapanese);
        targetRowTwo.addView(targetKorean);

        addSettingsLabel(body, uiString(R.string.translation_text_size));
        LinearLayout textSizeRow = settingsActionRow(body);
        Button textCompact = editorButton(
                uiString(R.string.translation_text_size_compact), () -> {
                    draft.textSizePreset = TranslationConfig.TEXT_SIZE_COMPACT;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        Button textStandard = editorButton(
                uiString(R.string.translation_text_size_standard), () -> {
                    draft.textSizePreset = TranslationConfig.TEXT_SIZE_STANDARD;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        Button textLarge = editorButton(
                uiString(R.string.translation_text_size_large), () -> {
                    draft.textSizePreset = TranslationConfig.TEXT_SIZE_LARGE;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        Button textExtraLarge = editorButton(
                uiString(R.string.translation_text_size_extra_large), () -> {
                    draft.textSizePreset = TranslationConfig.TEXT_SIZE_EXTRA_LARGE;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        textSizeRow.addView(textCompact);
        textSizeRow.addView(textStandard);
        textSizeRow.addView(textLarge);
        textSizeRow.addView(textExtraLarge);

        addSettingsLabel(body, uiString(R.string.translation_line_spacing));
        LinearLayout lineSpacingRow = settingsActionRow(body);
        Button spacingCompact = editorButton(
                uiString(R.string.translation_line_spacing_compact), () -> {
                    draft.lineSpacingPreset = TranslationConfig.LINE_SPACING_COMPACT;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        Button spacingStandard = editorButton(
                uiString(R.string.translation_line_spacing_standard), () -> {
                    draft.lineSpacingPreset = TranslationConfig.LINE_SPACING_STANDARD;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        Button spacingRelaxed = editorButton(
                uiString(R.string.translation_line_spacing_relaxed), () -> {
                    draft.lineSpacingPreset = TranslationConfig.LINE_SPACING_RELAXED;
                    if (translationEditorRefresh != null) translationEditorRefresh.run();
                });
        lineSpacingRow.addView(spacingCompact);
        lineSpacingRow.addView(spacingStandard);
        lineSpacingRow.addView(spacingRelaxed);

        addSettingsLabel(body, uiString(R.string.translation_layout_preview));
        TextView layoutPreview = text(uiString(R.string.translation_layout_preview_text),
                draft.textSizeSp(), HeimdallUi.translationTextColor(this), true);
        layoutPreview.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        layoutPreview.setPadding(dp(12), dp(8), dp(12), dp(8));
        layoutPreview.setBackground(HeimdallUi.translationContentPanel(this, 8));
        body.addView(layoutPreview, new LinearLayout.LayoutParams(-1, dp(104)));

        translationEditorRefresh = () -> {
            regionSummary.setText(uiString(R.string.translation_region_summary,
                    Math.round(draft.regionLeft * 100f),
                    Math.round(draft.regionTop * 100f),
                    Math.round(draft.regionRight * 100f),
                    Math.round(draft.regionBottom * 100f)));
            HeimdallUi.applyChoiceButton(this, latin,
                    TranslationConfig.SCRIPT_LATIN.equals(draft.ocrScript));
            HeimdallUi.applyChoiceButton(this, japanese,
                    TranslationConfig.SCRIPT_JAPANESE.equals(draft.ocrScript));
            HeimdallUi.applyChoiceButton(this, chinese,
                    TranslationConfig.SCRIPT_CHINESE.equals(draft.ocrScript));
            HeimdallUi.applyChoiceButton(this, korean,
                    TranslationConfig.SCRIPT_KOREAN.equals(draft.ocrScript));
            HeimdallUi.applyChoiceButton(this, simplified,
                    TranslationConfig.LANGUAGE_CHINESE_SIMPLIFIED.equals(
                            draft.targetLanguage));
            HeimdallUi.applyChoiceButton(this, traditional,
                    TranslationConfig.LANGUAGE_CHINESE_TRADITIONAL.equals(
                            draft.targetLanguage));
            HeimdallUi.applyChoiceButton(this, english,
                    TranslationConfig.LANGUAGE_ENGLISH.equals(draft.targetLanguage));
            HeimdallUi.applyChoiceButton(this, targetJapanese,
                    TranslationConfig.LANGUAGE_JAPANESE.equals(draft.targetLanguage));
            HeimdallUi.applyChoiceButton(this, targetKorean,
                    TranslationConfig.LANGUAGE_KOREAN.equals(draft.targetLanguage));
            HeimdallUi.applyChoiceButton(this, textCompact,
                    TranslationConfig.TEXT_SIZE_COMPACT.equals(draft.textSizePreset));
            HeimdallUi.applyChoiceButton(this, textStandard,
                    TranslationConfig.TEXT_SIZE_STANDARD.equals(draft.textSizePreset));
            HeimdallUi.applyChoiceButton(this, textLarge,
                    TranslationConfig.TEXT_SIZE_LARGE.equals(draft.textSizePreset));
            HeimdallUi.applyChoiceButton(this, textExtraLarge,
                    TranslationConfig.TEXT_SIZE_EXTRA_LARGE.equals(draft.textSizePreset));
            HeimdallUi.applyChoiceButton(this, spacingCompact,
                    TranslationConfig.LINE_SPACING_COMPACT.equals(
                            draft.lineSpacingPreset));
            HeimdallUi.applyChoiceButton(this, spacingStandard,
                    TranslationConfig.LINE_SPACING_STANDARD.equals(
                            draft.lineSpacingPreset));
            HeimdallUi.applyChoiceButton(this, spacingRelaxed,
                    TranslationConfig.LINE_SPACING_RELAXED.equals(
                            draft.lineSpacingPreset));
            layoutPreview.setTextSize(draft.textSizeSp());
            layoutPreview.setLineSpacing(dp(draft.lineSpacingExtraDp()), 1f);
        };
        translationEditorRefresh.run();

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        }));
        Button save = editorButton(uiString(R.string.common_save), () -> {
            TranslationConfig saved = draft.copy();
            profileItem.translationConfig = saved.copy();
            item.translationConfig = saved.copy();
            mirrorTranslationIntoDraft(profileItem, saved);
            invalidateTranslationRuntime(profileItem);
            ProfileStore.saveProfiles(this, profiles);
            showAction(uiString(R.string.translation_editor_saved));
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0], this::rebuildContent);
            } else {
                rebuildContent();
            }
        });
        HeimdallUi.applyPrimaryActionButton(this, save);
        actions.addView(save);

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(700), metrics.widthPixels - dp(40)),
                Math.min(dp(760), metrics.heightPixels - dp(72)), Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, () -> {
            if (translationEditorDraft == draftItem) translationEditorDraft = null;
            translationEditorRefresh = null;
        });
    }

    private void showKeyboardPadEditor(WidgetLayout.Item item) {
        if (item == null || hasUnsavedWidgetLayout()) {
            showErrorAction(uiString(R.string.keyboard_pad_save_layout_first));
            return;
        }
        WidgetLayout.Item profileItem = resolveProfileWidgetItem(
                item, WidgetLayout.TYPE_KEYBOARD_PAD);
        if (profileItem == null) {
            showErrorAction(uiString(R.string.keyboard_pad_save_layout_first));
            return;
        }
        if (keyboardPadEditorActive) {
            return;
        }
        parkKeyboardInputSession();
        keyboardPadEditorActive = true;
        KeyboardPad draft = item.safeKeyboardPad().copy();
        final PanelOverlay[] holder = new PanelOverlay[1];

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(12), dp(8), dp(12), dp(8));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(50)));
        TextView title = text(uiString(R.string.keyboard_pad_editor_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        View divider = new View(this);
        divider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        TextView help = text(uiString(R.string.keyboard_pad_editor_help),
                HeimdallUi.TYPE_META, MUTED, false);
        help.setGravity(Gravity.CENTER_VERTICAL);
        help.setPadding(dp(2), 0, dp(2), 0);
        shell.addView(help, new LinearLayout.LayoutParams(-1, dp(30)));

        final KeyboardPadView[] previewHolder = new KeyboardPadView[1];
        final Runnable[] refreshEditor = new Runnable[1];
        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        toolsRow.setGravity(Gravity.CENTER_VERTICAL);
        toolsRow.setPadding(dp(2), dp(2), dp(2), dp(2));
        shell.addView(toolsRow, new LinearLayout.LayoutParams(-1, dp(54)));

        LinearLayout countRow = new LinearLayout(this);
        countRow.setOrientation(LinearLayout.HORIZONTAL);
        countRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams countRowParams = new LinearLayout.LayoutParams(0, -1, 0.44f);
        countRowParams.setMargins(0, 0, dp(8), 0);
        toolsRow.addView(countRow, countRowParams);
        TextView countLabel = text(uiString(R.string.keyboard_pad_key_count),
                HeimdallUi.TYPE_LABEL, TEXT, true);
        countLabel.setGravity(Gravity.CENTER_VERTICAL);
        countRow.addView(countLabel, new LinearLayout.LayoutParams(0, -1, 1));
        Button removeKey = editorButton("\u2212", () -> {
            draft.resizeKeyCount(draft.keys.size() - 1);
            if (refreshEditor[0] != null) refreshEditor[0].run();
        });
        countRow.addView(removeKey, new LinearLayout.LayoutParams(dp(44), -1));
        TextView countValue = text(String.valueOf(draft.keys.size()),
                HeimdallUi.TYPE_SECTION_TITLE, TEXT, true);
        countValue.setGravity(Gravity.CENTER);
        countRow.addView(countValue, new LinearLayout.LayoutParams(dp(42), -1));
        Button addKey = editorButton("+", () -> {
            draft.resizeKeyCount(draft.keys.size() + 1);
            if (refreshEditor[0] != null) refreshEditor[0].run();
        });
        countRow.addView(addKey, new LinearLayout.LayoutParams(dp(44), -1));

        LinearLayout layoutRow = new LinearLayout(this);
        layoutRow.setOrientation(LinearLayout.HORIZONTAL);
        layoutRow.setGravity(Gravity.CENTER_VERTICAL);
        toolsRow.addView(layoutRow, new LinearLayout.LayoutParams(0, -1, 0.56f));
        TextView layoutLabel = text(uiString(R.string.keyboard_pad_layout),
                HeimdallUi.TYPE_LABEL, TEXT, true);
        layoutLabel.setGravity(Gravity.CENTER_VERTICAL);
        layoutRow.addView(layoutLabel, new LinearLayout.LayoutParams(0, -1, 1));
        Button horizontalLayout = editorButton(
                uiString(R.string.keyboard_pad_layout_horizontal), () -> {
                    draft.setLayoutMode(KeyboardPad.LAYOUT_HORIZONTAL);
                    if (refreshEditor[0] != null) refreshEditor[0].run();
                });
        layoutRow.addView(horizontalLayout, new LinearLayout.LayoutParams(dp(104), -1));
        Button verticalLayout = editorButton(
                uiString(R.string.keyboard_pad_layout_vertical), () -> {
                    draft.setLayoutMode(KeyboardPad.LAYOUT_VERTICAL);
                    if (refreshEditor[0] != null) refreshEditor[0].run();
                });
        LinearLayout.LayoutParams verticalLayoutParams =
                new LinearLayout.LayoutParams(dp(104), -1);
        verticalLayoutParams.setMargins(dp(4), 0, 0, 0);
        layoutRow.addView(verticalLayout, verticalLayoutParams);

        KeyboardPadView preview = new KeyboardPadView(this, draft, true, true,
                new KeyboardPadView.Listener() {
                    @Override public void onPress(KeyboardPad.Key key) {}
                    @Override public void onHoldStart(Object token, KeyboardPad.Key key) {}
                    @Override public void onHoldEnd(Object token) {}
                    @Override public void onHeimdallAction(String actionId) {}
                    @Override public void onEditRequested() {}

                    @Override
                    public void onKeyEditRequested(KeyboardPad.Key key) {
                        showKeyboardPadKeyEditor(key, () -> {
                            if (refreshEditor[0] != null) refreshEditor[0].run();
                        }, draft.keys.size() <= KeyboardPad.MIN_KEY_COUNT ? null : () -> {
                            draft.keys.remove(key);
                            draft.applyCompactLayout();
                            if (refreshEditor[0] != null) refreshEditor[0].run();
                        });
                    }

                    @Override public void onInteractionBlocked() {}
                });
        previewHolder[0] = preview;
        refreshEditor[0] = () -> {
            int keyCount = draft.keys.size();
            countValue.setText(String.valueOf(keyCount));
            removeKey.setEnabled(keyCount > KeyboardPad.MIN_KEY_COUNT);
            addKey.setEnabled(keyCount < KeyboardPad.MAX_KEY_COUNT);
            HeimdallUi.applyChoiceButton(this, horizontalLayout,
                    KeyboardPad.LAYOUT_HORIZONTAL.equals(draft.layoutMode));
            HeimdallUi.applyChoiceButton(this, verticalLayout,
                    KeyboardPad.LAYOUT_VERTICAL.equals(draft.layoutMode));
            if (previewHolder[0] != null) previewHolder[0].refresh();
        };
        refreshEditor[0].run();
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, 0, 1);
        previewParams.setMargins(dp(2), dp(4), dp(2), dp(6));
        shell.addView(preview, previewParams);

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        }));
        Button save = editorButton(uiString(R.string.common_save), () -> {
            KeyboardPad saved = draft.copy();
            profileItem.keyboardPad = saved.copy();
            item.keyboardPad = saved.copy();
            mirrorKeyboardPadIntoEquivalentDraft(profileItem, saved);
            ProfileStore.saveProfiles(this, profiles);
            showAction(uiString(R.string.keyboard_pad_saved));
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0], this::rebuildContent);
            } else {
                rebuildContent();
            }
        });
        HeimdallUi.applyPrimaryActionButton(this, save);
        actions.addView(save);

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(760), metrics.widthPixels - dp(40)),
                Math.min(dp(780), metrics.heightPixels - dp(72)), Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, () -> {
            keyboardPadEditorActive = false;
            preview.release();
        });
        if (holder[0] == null) {
            keyboardPadEditorActive = false;
        }
    }

    private void showKeyboardPadKeyEditor(KeyboardPad.Key key, Runnable onSaved,
            Runnable onDeleted) {
        int[] draftKeyCode = {KeyboardKeyCatalog.isWinKeyCode(key.binding.linuxKeyCode)
                ? KeyboardKeyCatalog.KEY_A : key.binding.linuxKeyCode};
        boolean[] draftModifiers = {key.binding.ctrl, key.binding.shift, key.binding.alt};
        String[] draftBehavior = {KeyboardPad.normalizeBehavior(key.behavior)};
        String[] draftIconKey = {key.display.iconKey};
        String[] draftActionType = {KeyboardPad.normalizeActionType(key.actionType)};
        String[] draftHeimdallAction = {KeyboardPad.normalizeHeimdallAction(key.heimdallAction)};
        final PanelOverlay[] holder = new PanelOverlay[1];

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(10), dp(14), dp(10));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 14, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(50)));
        TextView title = text(uiString(R.string.keyboard_pad_key_editor_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setScrollbarFadingEnabled(false);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(2), dp(4), dp(2), dp(10));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        body.addView(text(uiString(R.string.keyboard_pad_action_type),
                HeimdallUi.TYPE_LABEL, MUTED, true),
                new LinearLayout.LayoutParams(-1, dp(28)));
        LinearLayout actionTypeRow = new LinearLayout(this);
        actionTypeRow.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(actionTypeRow, new LinearLayout.LayoutParams(-1, dp(50)));
        final Button[] actionTypeButtons = new Button[2];
        Button keyboardBindingAction = editorButton(
                uiString(R.string.keyboard_pad_action_keyboard_binding), () -> {
                    draftActionType[0] = KeyboardPad.ACTION_KEYBOARD_BINDING;
                    draftHeimdallAction[0] = "";
                    HeimdallUi.applyChoiceButton(this, actionTypeButtons[0], true);
                    HeimdallUi.applyChoiceButton(this, actionTypeButtons[1], false);
                });
        actionTypeButtons[0] = keyboardBindingAction;
        actionTypeRow.addView(keyboardBindingAction,
                new LinearLayout.LayoutParams(0, -1, 1));
        Button openFullKeyboardAction = editorButton(
                uiString(R.string.keypad_action_open_full_keyboard), () -> {
                    draftActionType[0] = KeyboardPad.ACTION_HEIMDALL;
                    draftHeimdallAction[0] =
                            HeimdallActionCatalog.ACTION_OPEN_VIRTUAL_KEYBOARD;
                    HeimdallUi.applyChoiceButton(this, actionTypeButtons[0], false);
                    HeimdallUi.applyChoiceButton(this, actionTypeButtons[1], true);
                });
        actionTypeButtons[1] = openFullKeyboardAction;
        LinearLayout.LayoutParams internalActionParams =
                new LinearLayout.LayoutParams(0, -1, 1);
        internalActionParams.setMargins(dp(4), 0, 0, 0);
        actionTypeRow.addView(openFullKeyboardAction, internalActionParams);
        HeimdallUi.applyChoiceButton(this, keyboardBindingAction,
                KeyboardPad.ACTION_KEYBOARD_BINDING.equals(draftActionType[0]));
        HeimdallUi.applyChoiceButton(this, openFullKeyboardAction,
                KeyboardPad.ACTION_HEIMDALL.equals(draftActionType[0]));
        TextView actionTypeHelp = text(uiString(R.string.keyboard_pad_action_help),
                HeimdallUi.TYPE_META, MUTED, false);
        actionTypeHelp.setPadding(dp(2), dp(2), dp(2), dp(4));
        body.addView(actionTypeHelp, new LinearLayout.LayoutParams(-1, dp(42)));

        body.addView(text(uiString(R.string.keyboard_pad_keyboard_key),
                HeimdallUi.TYPE_LABEL, MUTED, true),
                new LinearLayout.LayoutParams(-1, dp(28)));
        Button keyButton = editorButton(KeyboardKeyCatalog.labelForCode(draftKeyCode[0]),
                () -> showKeyboardKeyPicker(draftKeyCode, null));
        keyButton.setOnClickListener(v -> showKeyboardKeyPicker(draftKeyCode, keyButton));
        HeimdallUi.applyChoiceButton(this, keyButton, true);
        body.addView(keyButton, new LinearLayout.LayoutParams(-1, dp(50)));

        body.addView(text(uiString(R.string.keyboard_pad_modifiers),
                HeimdallUi.TYPE_LABEL, MUTED, true),
                new LinearLayout.LayoutParams(-1, dp(32)));
        LinearLayout modifierRow = new LinearLayout(this);
        modifierRow.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(modifierRow, new LinearLayout.LayoutParams(-1, dp(48)));
        String[] modifierLabels = {"Ctrl", "Shift", "Alt"};
        CheckBox[] modifierInputs = new CheckBox[modifierLabels.length];
        for (int i = 0; i < modifierLabels.length; i++) {
            CheckBox input = new CheckBox(this);
            input.setText(modifierLabels[i]);
            input.setChecked(draftModifiers[i]);
            input.setTextSize(12);
            styleCheckBox(input);
            final int index = i;
            input.setOnCheckedChangeListener((button, checked) -> draftModifiers[index] = checked);
            modifierInputs[i] = input;
            modifierRow.addView(input, new LinearLayout.LayoutParams(0, -1, 1));
        }

        body.addView(text(uiString(R.string.keyboard_pad_behavior),
                HeimdallUi.TYPE_LABEL, MUTED, true),
                new LinearLayout.LayoutParams(-1, dp(32)));
        LinearLayout behaviorRow = new LinearLayout(this);
        behaviorRow.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(behaviorRow, new LinearLayout.LayoutParams(-1, dp(48)));
        String[] behaviorValues = {KeyboardPad.BEHAVIOR_PRESS,
                KeyboardPad.BEHAVIOR_WHILE_HELD};
        String[] behaviorLabels = {uiString(R.string.keyboard_pad_behavior_press),
                uiString(R.string.keyboard_pad_behavior_while_held)};
        Button[] behaviorButtons = new Button[behaviorValues.length];
        for (int i = 0; i < behaviorValues.length; i++) {
            final String value = behaviorValues[i];
            Button button = editorButton(behaviorLabels[i], () -> {
                draftBehavior[0] = value;
                for (int j = 0; j < behaviorButtons.length; j++) {
                    HeimdallUi.applyChoiceButton(this, behaviorButtons[j],
                            behaviorValues[j].equals(draftBehavior[0]));
                }
            });
            HeimdallUi.applyChoiceButton(this, button, value.equals(draftBehavior[0]));
            behaviorButtons[i] = button;
            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(0, -1, 1);
            buttonParams.setMargins(i == 0 ? 0 : dp(4), 0, 0, 0);
            behaviorRow.addView(button, buttonParams);
        }
        TextView behaviorHelp = text(uiString(R.string.keyboard_pad_behavior_help),
                HeimdallUi.TYPE_META, MUTED, false);
        behaviorHelp.setPadding(dp(2), dp(2), dp(2), dp(6));
        body.addView(behaviorHelp, new LinearLayout.LayoutParams(-1, dp(54)));

        body.addView(text(uiString(R.string.keyboard_pad_display_label),
                HeimdallUi.TYPE_LABEL, MUTED, true),
                new LinearLayout.LayoutParams(-1, dp(28)));
        EditText labelInput = new EditText(this);
        labelInput.setSingleLine(true);
        labelInput.setText(key.display.label);
        labelInput.setHint(KeyboardKeyCatalog.bindingSummary(key.binding));
        styleDarkEditText(labelInput);
        body.addView(labelInput, new LinearLayout.LayoutParams(-1, dp(50)));

        body.addView(text(uiString(R.string.keyboard_pad_display_icon),
                HeimdallUi.TYPE_LABEL, MUTED, true),
                new LinearLayout.LayoutParams(-1, dp(32)));
        Button iconButton = editorButton(keyboardPadIconLabel(draftIconKey[0]),
                () -> showKeyboardPadIconPicker(draftIconKey, null));
        iconButton.setOnClickListener(v -> showKeyboardPadIconPicker(draftIconKey, iconButton));
        body.addView(iconButton, new LinearLayout.LayoutParams(-1, dp(50)));
        TextView displayHelp = text(uiString(R.string.keyboard_pad_display_hint),
                HeimdallUi.TYPE_META, MUTED, false);
        displayHelp.setPadding(dp(2), dp(4), dp(2), dp(4));
        body.addView(displayHelp, new LinearLayout.LayoutParams(-1, dp(44)));

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(5), 0, 0);
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));
        if (onDeleted != null) {
            actions.addView(editorButton(uiString(R.string.keyboard_pad_delete_key), () -> {
                if (holder[0] != null) {
                    dismissPanelAnimated(holder[0], onDeleted);
                } else {
                    onDeleted.run();
                }
            }));
        }
        actions.addView(editorButton(uiString(R.string.common_cancel), () -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        }));
        Button save = editorButton(uiString(R.string.common_save), () -> {
            key.binding.linuxKeyCode = draftKeyCode[0];
            key.binding.ctrl = draftModifiers[0];
            key.binding.shift = draftModifiers[1];
            key.binding.alt = draftModifiers[2];
            key.binding.win = false;
            key.display.label = labelInput.getText().toString().trim();
            key.display.iconKey = draftIconKey[0] == null ? "" : draftIconKey[0].trim();
            key.behavior = KeyboardPad.normalizeBehavior(draftBehavior[0]);
            key.actionType = KeyboardPad.normalizeActionType(draftActionType[0]);
            key.heimdallAction = KeyboardPad.normalizeHeimdallAction(
                    draftHeimdallAction[0]);
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0], onSaved);
            } else if (onSaved != null) {
                onSaved.run();
            }
        });
        HeimdallUi.applyPrimaryActionButton(this, save);
        actions.addView(save);

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(620), metrics.widthPixels - dp(56)),
                Math.min(dp(820), metrics.heightPixels - dp(72)), Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void showKeyboardKeyPicker(int[] draftKeyCode, Button valueButton) {
        final PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(12), dp(10), dp(12), dp(10));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 12, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.PICKER, 12, 1));
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));
        header.addView(text(uiString(R.string.keyboard_pad_keyboard_key),
                HeimdallUi.TYPE_PAGE_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setScrollbarFadingEnabled(false);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));

        List<KeyboardKeyCatalog.Option> options = KeyboardKeyCatalog.configurableOptions();
        final int columns = 5;
        for (int start = 0; start < options.size(); start += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            list.addView(row, new LinearLayout.LayoutParams(-1, dp(54)));
            for (int column = 0; column < columns; column++) {
                int index = start + column;
                if (index >= options.size()) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1));
                    continue;
                }
                KeyboardKeyCatalog.Option option = options.get(index);
                Button button = editorButton(option.label, () -> {
                    draftKeyCode[0] = option.linuxKeyCode;
                    if (valueButton != null) valueButton.setText(option.label);
                    if (holder[0] != null) dismissPanelAnimated(holder[0]);
                });
                button.setTextSize(option.label.length() > 7 ? 9 : 11);
                HeimdallUi.applyChoiceButton(this, button,
                        option.linuxKeyCode == draftKeyCode[0]);
                LinearLayout.LayoutParams buttonParams =
                        new LinearLayout.LayoutParams(0, -1, 1);
                buttonParams.setMargins(column == 0 ? 0 : dp(3), dp(2), 0, dp(2));
                row.addView(button, buttonParams);
            }
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(720), metrics.widthPixels - dp(48)),
                Math.min(dp(760), metrics.heightPixels - dp(88)), Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private void showKeyboardPadIconPicker(String[] draftIconKey, Button valueButton) {
        final PanelOverlay[] holder = new PanelOverlay[1];
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(12), dp(10), dp(12), dp(10));
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 12, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.PICKER, 12, 1));
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));
        header.addView(text(uiString(R.string.keyboard_pad_icon_picker_title),
                HeimdallUi.TYPE_PAGE_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(0, -1, 1));
        Button close = gridCloseButton(() -> {
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        close.setContentDescription(uiString(R.string.common_close));
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(38)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setScrollbarFadingEnabled(false);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));

        Button noIcon = editorButton(uiString(R.string.keyboard_pad_display_no_icon), () -> {
            draftIconKey[0] = "";
            if (valueButton != null) {
                valueButton.setText(uiString(R.string.keyboard_pad_display_no_icon));
            }
            if (holder[0] != null) dismissPanelAnimated(holder[0]);
        });
        HeimdallUi.applyChoiceButton(this, noIcon,
                draftIconKey[0] == null || draftIconKey[0].trim().isEmpty());
        LinearLayout.LayoutParams noIconParams = new LinearLayout.LayoutParams(-1, dp(48));
        noIconParams.setMargins(0, 0, 0, dp(4));
        list.addView(noIcon, noIconParams);

        List<MacroIconRepository.MacroIconOption> options =
                MacroIconRepository.builtInOptions(this);
        final int columns = 4;
        for (int start = 0; start < options.size(); start += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            list.addView(row, new LinearLayout.LayoutParams(-1, dp(108)));
            for (int column = 0; column < columns; column++) {
                int index = start + column;
                if (index >= options.size()) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1));
                    continue;
                }
                MacroIconRepository.MacroIconOption option = options.get(index);
                View cell = keyboardPadIconPickerCell(option,
                        option.key.equals(draftIconKey[0]), () -> {
                    draftIconKey[0] = option.key;
                    if (valueButton != null) valueButton.setText(option.displayName);
                    if (holder[0] != null) dismissPanelAnimated(holder[0]);
                });
                LinearLayout.LayoutParams buttonParams =
                        new LinearLayout.LayoutParams(0, -1, 1);
                buttonParams.setMargins(dp(3), dp(3), dp(3), dp(3));
                row.addView(cell, buttonParams);
            }
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                Math.min(dp(680), metrics.widthPixels - dp(48)),
                Math.min(dp(760), metrics.heightPixels - dp(88)), Gravity.CENTER);
        holder[0] = showPanelOverlay(shell, params, null);
    }

    private View keyboardPadIconPickerCell(MacroIconRepository.MacroIconOption option,
            boolean selected, Runnable action) {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 10, selected, false)
                : HeimdallUi.glassSurface(this, selected
                                ? ThemeGlassColors.KEYBOARD_ICON_SELECTED
                                : ThemeGlassColors.ICON_CELL,
                        10, selected ? 2 : 1));
        frame.setPadding(dp(8), dp(7), dp(8), dp(7));
        frame.setClickable(true);
        frame.setFocusable(true);
        frame.setOnClickListener(v -> action.run());
        frame.setContentDescription(option.displayName);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        frame.addView(content, new FrameLayout.LayoutParams(-1, -1));

        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable drawable = option.load(this);
        if (drawable != null) {
            drawable = drawable.mutate();
            if (option.tintable) {
                drawable.setTint(HeimdallUi.textColor(this));
            } else {
                drawable.clearColorFilter();
            }
        }
        image.setImageDrawable(drawable);
        content.addView(image, new LinearLayout.LayoutParams(dp(42), dp(42)));

        TextView label = text(option.displayName, HeimdallUi.TYPE_META,
                selected ? TEXT : MUTED, selected);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        content.addView(label, new LinearLayout.LayoutParams(-1, dp(26)));

        if (selected) {
            TextView check = text("\u2713", 12, TEXT, true);
            check.setGravity(Gravity.CENTER);
            check.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncRaised(this, 8, true, false)
                    : HeimdallUi.glassSurface(this, ThemeGlassColors.SELECTED_BADGE,
                            8, 1));
            FrameLayout.LayoutParams checkParams = new FrameLayout.LayoutParams(
                    dp(20), dp(20), Gravity.TOP | Gravity.RIGHT);
            frame.addView(check, checkParams);
        }
        return frame;
    }

    private String keyboardPadIconLabel(String iconKey) {
        if (iconKey == null || iconKey.trim().isEmpty()) {
            return uiString(R.string.keyboard_pad_display_no_icon);
        }
        MacroIconRepository.MacroIconOption option =
                MacroIconRepository.findByKey(this, iconKey.trim());
        return option == null
                ? uiString(R.string.keyboard_pad_display_no_icon)
                : option.displayName;
    }

    private void showMacroEditor(Macro macro) {
        List<MacroStep> draftSteps = new ArrayList<>();
        for (MacroStep step : macro.steps) {
            draftSteps.add(new MacroStep(step.type, step.value));
        }
        String[] draftIconKey = {macro.iconKey};
        String[] draftRole = {macro.normalizedRole()};

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout editorShell = new LinearLayout(this) {
            @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                // Leave room for the existing text viewport to reveal a focused field.
                boolean compact = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED
                        && MeasureSpec.getSize(heightMeasureSpec) < dp(148);
                int visibility = compact ? GONE : VISIBLE;
                if (header.getVisibility() != visibility) {
                    header.setVisibility(visibility);
                    footer.setVisibility(visibility);
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };
        editorShell.setOrientation(LinearLayout.VERTICAL);
        editorShell.setFocusableInTouchMode(true);
        editorShell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));
        editorShell.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout identity = new LinearLayout(this);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        identity.setPaddingRelative(dp(16), 0, dp(12), 0);
        header.addView(identity, new LinearLayout.LayoutParams(-1, dp(52)));
        header.addView(LibraryPageUi.divider(this));

        ImageView iconPreview = new ImageView(this);
        iconPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iconPreview.setPadding(dp(7), dp(7), dp(7), dp(7));
        iconPreview.setBackground(HeimdallUi.fieldPanel(this, 8));
        updateMacroIconPreview(iconPreview, macro, draftIconKey[0]);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(34), dp(34));
        iconParams.setMarginEnd(dp(9));
        identity.addView(iconPreview, iconParams);

        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setGravity(Gravity.CENTER_VERTICAL);
        identity.addView(names, new LinearLayout.LayoutParams(0, -1, 1));
        names.addView(text(uiString(R.string.macro_editor_title), HeimdallUi.TYPE_META, MUTED, false));
        TextView namePreview = text(nonEmpty(macro.label,
                uiString(R.string.common_macro_fallback)), HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        namePreview.setSingleLine(true);
        namePreview.setEllipsize(TextUtils.TruncateAt.END);
        names.addView(namePreview);

        LinearLayout settings = new LinearLayout(this);
        settings.setOrientation(LinearLayout.VERTICAL);
        settings.setVisibility(View.GONE);
        Button settingsButton = macroEditorAction(R.string.macro_editor_button_settings,
                R.drawable.ic_settings, () -> {});
        settingsButton.setOnClickListener(view -> runAfterTextInputFocusRelease(() -> {
            boolean opening = settings.getVisibility() != View.VISIBLE;
            settings.setVisibility(opening ? View.VISIBLE : View.GONE);
            LibraryPageUi.styleTab(settingsButton, opening);
            if (opening) settings.post(() ->
                    requestMacroEditorReveal(settings, dp(96)));
        }));
        LibraryPageUi.styleTab(settingsButton, false);
        identity.addView(settingsButton, new LinearLayout.LayoutParams(-2, dp(44)));

        ScrollView stepScroll = new ScrollView(this);
        stepScroll.setFillViewport(false);
        editorShell.addView(stepScroll, new LinearLayout.LayoutParams(-1, -2, 1f));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPaddingRelative(dp(16), 0, dp(16), 0);
        stepScroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        LinearLayout stepActions = new LinearLayout(this);
        stepActions.setGravity(Gravity.CENTER_VERTICAL);
        TextView stepHeading = LibraryPageUi.label(this, uiString(R.string.macro_editor_steps),
                HeimdallUi.TYPE_SECTION_TITLE, true);
        stepHeading.setSingleLine(true);
        stepHeading.setEllipsize(TextUtils.TruncateAt.END);
        stepActions.addView(stepHeading, new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(stepActions, new LinearLayout.LayoutParams(-1, dp(44)));
        body.addView(LibraryPageUi.divider(this));

        LinearLayout stepsList = new LinearLayout(this);
        stepsList.setOrientation(LinearLayout.VERTICAL);
        stepsList.setTag(Boolean.TRUE);
        LinearLayout stepTools = createMacroStepTools(draftSteps, stepsList);
        body.addView(stepTools, new LinearLayout.LayoutParams(-1, -2));
        body.addView(stepsList, new LinearLayout.LayoutParams(-1, -2));
        renderStepList(draftSteps, stepsList);
        body.addView(LibraryPageUi.divider(this));

        Button record = macroEditorAction(R.string.macro_editor_record_controller,
                R.drawable.ic_macro_gamepad,
                () -> showGamepadRecordingPanel(draftSteps, stepsList, -1));
        stepActions.addView(record, new LinearLayout.LayoutParams(-2, -1));
        Button addStep = macroEditorAction(R.string.macro_editor_add_step, R.drawable.ic_add,
                () -> runAfterTextInputFocusRelease(() -> stepTools.setVisibility(
                        stepTools.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE)));
        addStep.setTextColor(HeimdallUi.accent(this));
        stepActions.addView(addStep, new LinearLayout.LayoutParams(-2, -1));

        body.addView(settings, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout namesRow = macroEditorSettingsRow(settings);
        LinearLayout nameCell = macroEditorSettingsCell(namesRow, false);
        TextView nameLabel = macroEditorSettingLabel(R.string.macro_editor_button_name);
        nameCell.addView(nameLabel, new LinearLayout.LayoutParams(-2, -2));
        EditText labelInput = new EditText(this);
        labelInput.setSingleLine(true);
        labelInput.setText(macro.label);
        labelInput.setTextSize(HeimdallUi.TYPE_BODY);
        labelInput.setId(View.generateViewId());
        nameLabel.setLabelFor(labelInput.getId());
        styleDarkEditText(labelInput);
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(0, dp(36), 1);
        fieldParams.setMarginStart(dp(6));
        nameCell.addView(labelInput, fieldParams);
        labelInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) {
                namePreview.setText(nonEmpty(value.toString().trim(),
                        uiString(R.string.common_macro_fallback)));
            }
            @Override public void afterTextChanged(Editable text) {}
        });

        LinearLayout iconCell = macroEditorSettingsCell(namesRow, true);
        iconCell.addView(macroEditorSettingLabel(R.string.macro_editor_icon),
                new LinearLayout.LayoutParams(0, -2, 1));
        Button chooseIcon = macroEditorAction(R.string.macro_editor_choose_icon, R.drawable.ic_edit,
                () -> showMacroIconPicker(macro, draftIconKey, iconPreview));
        iconCell.addView(chooseIcon, new LinearLayout.LayoutParams(-2, -1));
        Button defaultIcon = LibraryPageUi.action(this, uiString(R.string.macro_editor_use_default), () -> {
            draftIconKey[0] = null;
            updateMacroIconPreview(iconPreview, macro, null);
        });
        iconCell.addView(defaultIcon, new LinearLayout.LayoutParams(-2, -1));
        settings.addView(LibraryPageUi.divider(this));

        LinearLayout repeatRow = macroEditorSettingsRow(settings);
        LinearLayout roleCell = macroEditorSettingsCell(repeatRow, false);
        roleCell.addView(macroEditorSettingLabel(R.string.macro_editor_emphasis),
                new LinearLayout.LayoutParams(0, -2, 1));
        addMacroRoleChoices(roleCell, draftRole);
        LinearLayout repeatCell = macroEditorSettingsCell(repeatRow, true);
        MacroRepeatOptions repeat = new MacroRepeatOptions(this, macro.loopMaxSeconds,
                this::styleDarkEditText);
        repeatCell.addView(repeat.toggle(), new LinearLayout.LayoutParams(-1, -2));
        settings.addView(LibraryPageUi.divider(this));
        settings.addView(repeat, new LinearLayout.LayoutParams(-1, -2));

        if (isEnhancedTouchModeActive()) {
            int helpText = shouldProtectThorMappingFromControllerMacros()
                    ? R.string.macro_editor_help_enhanced_touch
                    : R.string.macro_editor_help_enhanced_touch_controller_enabled;
            TextView help = text(uiString(helpText), HeimdallUi.TYPE_META, MUTED, false);
            help.setPadding(0, dp(7), 0, dp(7));
            body.addView(help);
        }

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        editorShell.addView(footer, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        actionRow.setPaddingRelative(dp(12), dp(3), dp(12), dp(3));
        footer.addView(actionRow, new LinearLayout.LayoutParams(-1, dp(48)));

        Button clearSteps = LibraryPageUi.action(this, uiString(R.string.macro_editor_clear_steps), () -> {
            draftSteps.clear();
            renderStepList(draftSteps, stepsList);
        });
        clearSteps.setTextColor(HeimdallUi.mutedTextColor(this));
        actionRow.addView(clearSteps, new LinearLayout.LayoutParams(-2, -1));
        actionRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        Button cancelButton = LibraryPageUi.action(this, uiString(R.string.common_cancel), () -> {
            if (overlayHolder[0] != null) dismissPanelAnimated(overlayHolder[0]);
        });
        actionRow.addView(cancelButton, new LinearLayout.LayoutParams(dp(68), -1));

        Button saveButton = editorButton(uiString(R.string.common_save), () -> {
            int loopSeconds;
            try {
                loopSeconds = repeat.durationSeconds();
            } catch (NumberFormatException invalidDuration) {
                showErrorAction(uiString(R.string.macro_loop_invalid_duration));
                return;
            }
            String label = labelInput.getText().toString().trim();
            macro.label = label.length() == 0 ? "Macro" : label;
            macro.role = Macro.normalizeRole(draftRole[0]);
            macro.highlighted = Macro.ROLE_PRIMARY.equals(macro.role);
            macro.iconKey = draftIconKey[0] == null || draftIconKey[0].trim().length() == 0
                    ? null : draftIconKey[0].trim();
            macro.loopMaxSeconds = loopSeconds;
            macro.steps.clear();
            macro.steps.addAll(draftSteps);
            if (macro.steps.isEmpty()) {
                macro.steps.add(new MacroStep(MacroStep.TYPE_WAIT, "80ms"));
            }
            ProfileStore.saveProfiles(this, profiles);
            renderSelectedProfile();
            showAction(uiString(R.string.macro_saved, macro.label));
            if (overlayHolder[0] != null) dismissPanelAnimated(overlayHolder[0]);
        });
        HeimdallUi.applyPrimaryActionButton(this, saveButton);
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(dp(74), -1);
        saveParams.setMarginStart(dp(6));
        actionRow.addView(saveButton, saveParams);

        activeDraftSteps = draftSteps;
        activeStepsList = stepsList;
        activeEditingMacro = macro;
        captureInProgress = false;

        FrameLayout.LayoutParams editorParams = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        editorParams.setMargins(dp(27), dp(8), dp(27), dp(8));
        overlayHolder[0] = showPanelOverlay(editorShell, editorParams, () -> {
            activeStepsList = null;
            if (!captureInProgress) {
                activeDraftSteps = null;
                activeEditingMacro = null;
            }
        });
    }

    private LinearLayout createMacroStepTools(List<MacroStep> draftSteps, LinearLayout stepsList) {
        LinearLayout stepTools = new LinearLayout(this);
        stepTools.setOrientation(LinearLayout.VERTICAL);
        stepTools.setVisibility(View.GONE);
        LinearLayout captureRow = new LinearLayout(this);
        captureRow.setOrientation(LinearLayout.HORIZONTAL);
        stepTools.addView(captureRow, new LinearLayout.LayoutParams(-1, dp(44)));
        captureRow.addView(LibraryPageUi.action(this, uiString(R.string.macro_editor_capture_tap), () -> {
            stepTools.setVisibility(View.GONE);
            startCapture(draftSteps, stepsList, CoordinateCaptureActivity.MODE_TAP);
        }), new LinearLayout.LayoutParams(0, -1, 1));
        captureRow.addView(LibraryPageUi.action(this, uiString(R.string.macro_editor_capture_hold), () -> {
            stepTools.setVisibility(View.GONE);
            startCapture(draftSteps, stepsList, CoordinateCaptureActivity.MODE_HOLD);
        }), new LinearLayout.LayoutParams(0, -1, 1));
        captureRow.addView(LibraryPageUi.action(this, uiString(R.string.macro_editor_capture_swipe), () -> {
            stepTools.setVisibility(View.GONE);
            startCapture(draftSteps, stepsList, CoordinateCaptureActivity.MODE_SWIPE);
        }), new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout otherSteps = new LinearLayout(this);
        otherSteps.setOrientation(LinearLayout.HORIZONTAL);
        otherSteps.setGravity(Gravity.CENTER_VERTICAL);
        stepTools.addView(otherSteps, new LinearLayout.LayoutParams(-1, dp(48)));
        otherSteps.addView(LibraryPageUi.action(this,
                uiString(R.string.macro_editor_compose_controller), () -> {
                    stepTools.setVisibility(View.GONE);
                    showGamepadSequenceEditor(draftSteps, stepsList, -1);
                }), new LinearLayout.LayoutParams(0, -1, 1));
        EditText waitInput = new EditText(this);
        waitInput.setSingleLine(true);
        waitInput.setText("80");
        waitInput.setTextSize(HeimdallUi.TYPE_BODY);
        waitInput.setGravity(Gravity.CENTER);
        waitInput.setContentDescription(uiString(R.string.macro_editor_wait_millis));
        styleDarkEditText(waitInput);
        otherSteps.addView(waitInput, new LinearLayout.LayoutParams(dp(74), dp(42)));
        TextView waitUnit = text("ms", HeimdallUi.TYPE_META, MUTED, false);
        waitUnit.setPadding(dp(5), 0, dp(5), 0);
        otherSteps.addView(waitUnit, new LinearLayout.LayoutParams(-2, -2));
        otherSteps.addView(LibraryPageUi.action(this, uiString(R.string.macro_editor_add_wait),
                () -> runAfterTextInputFocusRelease(() -> {
                    addWaitStep(draftSteps, stepsList, waitInput);
                    stepTools.setVisibility(View.GONE);
                    View lastStep = stepsList.getChildAt(stepsList.getChildCount() - 1);
                    if (lastStep != null) lastStep.post(() ->
                            requestMacroEditorReveal(lastStep, lastStep.getHeight()));
                })), new LinearLayout.LayoutParams(-2, -1));
        stepTools.addView(LibraryPageUi.divider(this));

        return stepTools;
    }

    private void requestMacroEditorReveal(View target, int height) {
        target.requestRectangleOnScreen(
                new Rect(0, 0, target.getWidth(), Math.min(height, target.getHeight())), true);
    }

    private LinearLayout macroEditorSettingsRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, new LinearLayout.LayoutParams(-1, dp(46)));
        return row;
    }

    private LinearLayout macroEditorSettingsCell(LinearLayout row, boolean trailing) {
        LinearLayout cell = new LinearLayout(this);
        cell.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1,
                trailing ? 1f : 1.2f);
        if (trailing) params.setMarginStart(dp(14));
        row.addView(cell, params);
        return cell;
    }

    private TextView macroEditorSettingLabel(int label) {
        return text(uiString(label), HeimdallUi.TYPE_META, MUTED, false);
    }

    private void addMacroRoleChoices(LinearLayout row, String[] draftRole) {
        String[] roles = {Macro.ROLE_PRIMARY, Macro.ROLE_SECONDARY, Macro.ROLE_UTILITY};
        int[] labels = {R.string.macro_role_short_high, R.string.macro_role_short_medium,
                R.string.macro_role_short_low};
        Button[] buttons = new Button[roles.length];
        for (int i = 0; i < roles.length; i++) {
            String role = roles[i];
            Button choice = LibraryPageUi.action(this, uiString(labels[i]), () -> {
                draftRole[0] = role;
                for (int j = 0; j < buttons.length; j++) {
                    LibraryPageUi.styleTab(buttons[j], roles[j].equals(role));
                }
            });
            choice.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
            choice.setSingleLine(true);
            choice.setPadding(dp(4), 0, dp(4), 0);
            LibraryPageUi.styleTab(choice, role.equals(draftRole[0]));
            buttons[i] = choice;
            row.addView(choice, new LinearLayout.LayoutParams(-2, -1));
        }
    }

    private Button macroEditorAction(int label, int icon, Runnable action) {
        Button button = LibraryPageUi.action(this, uiString(label), action);
        button.setPaddingRelative(dp(8), 0, dp(12), 0);
        button.setCompoundDrawablePadding(dp(7));
        setLeftIcon(button, icon, HeimdallUi.textColor(this), dp(16));
        return button;
    }

    private void styleDarkEditText(EditText input) {
        input.setTextColor(HeimdallUi.textColor(this));
        input.setHintTextColor(HeimdallUi.mutedTextColor(this));
        input.setBackground(HeimdallUi.fieldPanel(this, 9));
        input.setPadding(dp(10), 0, dp(10), 0);
        bindTextInputFocus(input);
    }

    private boolean shouldAnimateUi() {
        return !DebugPerformanceDiagnostics.isFlatUi() && ValueAnimator.areAnimatorsEnabled();
    }

    private void trackAnimatedView(View view) {
        if (!transientAnimatedViews.contains(view)) {
            transientAnimatedViews.add(view);
        }
    }

    private void finishAnimatedView(View view) {
        transientAnimatedViews.remove(view);
    }

    private void preparePanelForDeferredEnter(View panel) {
        if (panel == null) {
            return;
        }
        panel.setAlpha(0f);
        panel.setVisibility(View.INVISIBLE);
    }

    private void animatePanelIn(View panel) {
        if (panel == null) {
            return;
        }
        panel.animate().cancel();
        finishAnimatedView(panel);
        closingAnimatedPanels.remove(panel);
        panel.setScaleX(1f);
        panel.setScaleY(1f);
        if (!shouldAnimateUi()) {
            panel.setAlpha(1f);
            panel.setVisibility(View.VISIBLE);
            return;
        }
        panel.setAlpha(0f);
        trackAnimatedView(panel);
        ViewTreeObserver observer = panel.getViewTreeObserver();
        observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (panel.getViewTreeObserver().isAlive()) {
                    panel.getViewTreeObserver().removeOnPreDrawListener(this);
                }
                if (panel.getParent() == null || closingAnimatedPanels.contains(panel)) {
                    finishAnimatedView(panel);
                    return true;
                }
                panel.setVisibility(View.VISIBLE);
                panel.setAlpha(0f);
                panel.postOnAnimation(() -> startPanelEnterAnimation(panel));
                return true;
            }
        });
        panel.requestLayout();
    }

    private void startPanelEnterAnimation(View panel) {
        if (panel.getParent() == null || closingAnimatedPanels.contains(panel)) {
            finishAnimatedView(panel);
            return;
        }
        panel.animate().cancel();
        panel.setScaleX(1f);
        panel.setScaleY(1f);
        panel.animate()
                .alpha(1f)
                .setDuration(PANEL_ENTER_MS)
                .setInterpolator(UI_EASE_OUT)
                .withEndAction(() -> {
                    if (panel.getParent() != null && !closingAnimatedPanels.contains(panel)) {
                        panel.setAlpha(1f);
                        panel.setVisibility(View.VISIBLE);
                    }
                    finishAnimatedView(panel);
                })
                .start();
    }

    private void clearDismissedPanelAnimation(View panel) {
        panel.animate().cancel();
        panel.setAlpha(1f);
        panel.setVisibility(View.VISIBLE);
        finishAnimatedView(panel);
        closingAnimatedPanels.remove(panel);
    }

    private PanelOverlay showPanelOverlay(View panel, FrameLayout.LayoutParams panelParams, Runnable onDismiss) {
        if (overlayHost == null || panel == null) {
            if (onDismiss != null) {
                onDismiss.run();
            }
            return null;
        }
        TextInputViewport scrim = new TextInputViewport(this);
        scrim.setClickable(true);
        scrim.setFocusable(false);
        scrim.setBackgroundColor(HeimdallUi.componentColors(this).overlayScrim);
        scrim.setAlpha(0f);
        scrim.setVisibility(View.INVISIBLE);
        applySystemGestureExclusion(scrim);
        preparePanelForDeferredEnter(panel);
        scrim.addView(panel, panelParams);

        PanelOverlay overlay = new PanelOverlay(scrim, panel, onDismiss);
        panelOverlays.add(overlay);
        updateGameFocusProtection();
        updateCanvasPlayback();
        overlayHost.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        animatePanelOverlayIn(overlay);
        return overlay;
    }

    private void requestPanelTextInput(PanelOverlay overlay, EditText input) {
        if (overlay == null) {
            return;
        }
        ViewTreeObserver observer = overlay.panel.getViewTreeObserver();
        observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (observer.isAlive()) {
                    observer.removeOnPreDrawListener(this);
                }
                if (input.isShown() && !closingAnimatedPanels.contains(overlay.panel)
                        && !panelOverlays.isEmpty()
                        && panelOverlays.get(panelOverlays.size() - 1) == overlay) {
                    requestTextInputFocus(input);
                }
                return true;
            }
        });
    }

    private void animatePanelOverlayIn(PanelOverlay overlay) {
        if (overlay == null) {
            return;
        }
        View scrim = overlay.scrim;
        View panel = overlay.panel;
        scrim.animate().cancel();
        if (!shouldAnimateUi()) {
            scrim.setAlpha(1f);
            scrim.setVisibility(View.VISIBLE);
            panel.setAlpha(1f);
            panel.setVisibility(View.VISIBLE);
            return;
        }
        trackAnimatedView(scrim);
        ViewTreeObserver observer = scrim.getViewTreeObserver();
        observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (scrim.getViewTreeObserver().isAlive()) {
                    scrim.getViewTreeObserver().removeOnPreDrawListener(this);
                }
                if (scrim.getParent() == null
                        || !panelOverlays.contains(overlay)
                        || closingAnimatedPanels.contains(panel)) {
                    finishAnimatedView(scrim);
                    return true;
                }
                scrim.setVisibility(View.VISIBLE);
                scrim.setAlpha(0f);
                panel.setVisibility(View.VISIBLE);
                panel.setAlpha(0f);
                scrim.postOnAnimation(() -> {
                    if (scrim.getParent() == null
                            || !panelOverlays.contains(overlay)
                            || closingAnimatedPanels.contains(panel)) {
                        finishAnimatedView(scrim);
                        return;
                    }
                    scrim.animate()
                            .alpha(1f)
                            .setDuration(PANEL_ENTER_MS)
                            .setInterpolator(UI_EASE_OUT)
                            .withEndAction(() -> finishAnimatedView(scrim))
                            .start();
                    startPanelEnterAnimation(panel);
                });
                return true;
            }
        });
        scrim.requestLayout();
    }

    private boolean dismissTopPanelOverlay() {
        if (panelOverlays.isEmpty()) {
            return false;
        }
        dismissPanelAnimated(panelOverlays.get(panelOverlays.size() - 1));
        return true;
    }

    private void dismissPanelAnimated(PanelOverlay overlay) {
        dismissPanelAnimated(overlay, null);
    }

    private void dismissPanelAnimated(PanelOverlay overlay, Runnable afterDismiss) {
        if (overlay == null || !panelOverlays.contains(overlay) || closingAnimatedPanels.contains(overlay.panel)) {
            return;
        }
        if (thorTextInputFocusLease.isActiveInputInside(overlay.panel)
                && releaseTextInputFocusThen(() -> dismissPanelAnimated(overlay, afterDismiss))) {
            return;
        }
        if (!shouldAnimateUi()) {
            removePanelOverlay(overlay, afterDismiss);
            return;
        }
        closingAnimatedPanels.add(overlay.panel);
        trackAnimatedView(overlay.scrim);
        trackAnimatedView(overlay.panel);
        overlay.scrim.animate().cancel();
        overlay.panel.animate().cancel();
        overlay.scrim.setVisibility(View.VISIBLE);
        overlay.panel.setVisibility(View.VISIBLE);
        overlay.scrim.animate()
                .alpha(0f)
                .setDuration(PANEL_EXIT_MS)
                .setInterpolator(UI_EASE_OUT)
                .start();
        overlay.panel.animate()
                .alpha(0f)
                .setDuration(PANEL_EXIT_MS)
                .setInterpolator(UI_EASE_OUT)
                .withEndAction(() -> removePanelOverlay(overlay, afterDismiss))
                .start();
    }

    private void removePanelOverlay(PanelOverlay overlay, Runnable afterDismiss) {
        if (overlay == null) {
            return;
        }
        overlay.scrim.animate().cancel();
        overlay.panel.animate().cancel();
        finishAnimatedView(overlay.scrim);
        finishAnimatedView(overlay.panel);
        closingAnimatedPanels.remove(overlay.panel);
        panelOverlays.remove(overlay);
        updateGameFocusProtection();
        updateCanvasPlayback();
        if (overlay.scrim.getParent() instanceof ViewGroup) {
            ((ViewGroup) overlay.scrim.getParent()).removeView(overlay.scrim);
        }
        if (overlay.onDismiss != null) {
            overlay.onDismiss.run();
        }
        if (afterDismiss != null) {
            afterDismiss.run();
        }
    }

    private void clearPanelOverlays() {
        for (PanelOverlay overlay : new ArrayList<>(panelOverlays)) {
            removePanelOverlay(overlay, null);
        }
        panelOverlays.clear();
    }

    private void updateMacroIconPreview(ImageView preview, Macro macro, String iconKey) {
        MacroIconRepository.MacroIconOption option = iconKey == null || iconKey.trim().length() == 0
                ? MacroIconRepository.defaultOption(this)
                : MacroIconRepository.findByKey(this, iconKey);
        if (option == null) {
            option = MacroIconRepository.defaultOption(this);
        }
        Drawable drawable = option.load(this);
        if (drawable == null) {
            drawable = MacroIconRepository.defaultOption(this).load(this);
            option = MacroIconRepository.defaultOption(this);
        }
        if (drawable != null) {
            drawable = drawable.mutate();
            if (option.tintable) {
                drawable.setTint(HeimdallUi.textColor(this));
            } else {
                drawable.clearColorFilter();
            }
        }
        preview.setImageDrawable(drawable);
    }
    private void showMacroIconPicker(Macro macro, String[] draftIconKey, ImageView iconPreview) {
        List<MacroIconRepository.MacroIconOption> builtInOptions =
                MacroIconRepository.builtInOptions(this);
        List<MacroIconRepository.MacroIconOption> customOptions = MacroIconRepository.customOptions(this);

        LinearLayout pickerShell = new LinearLayout(this);
        pickerShell.setOrientation(LinearLayout.VERTICAL);
        pickerShell.setPadding(dp(14), dp(12), dp(14), dp(12));
        pickerShell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 12, false, false)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.PICKER, 12, 1));

        TextView title = text(uiString(R.string.macro_icon_picker_title),
                HeimdallUi.TYPE_PAGE_TITLE, TEXT, true);
        pickerShell.addView(title, new LinearLayout.LayoutParams(-1, dp(42)));

        final PanelOverlay[] overlayHolder = new PanelOverlay[1];
        Button importButton = editorButton(uiString(R.string.macro_icon_import), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0],
                        () -> chooseMacroIconFile(macro, draftIconKey, iconPreview));
            } else {
                chooseMacroIconFile(macro, draftIconKey, iconPreview);
            }
        });
        HeimdallUi.applySecondaryButton(this, importButton);
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(-1, dp(46));
        importParams.setMargins(0, 0, 0, dp(8));
        pickerShell.addView(importButton, importParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setSmoothScrollingEnabled(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        pickerShell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(0, 0, 0, dp(8));
        scroll.addView(panel, new ScrollView.LayoutParams(-1, -2));

        TextView builtInLabel = text(uiString(R.string.macro_icon_builtin),
                HeimdallUi.TYPE_LABEL, MUTED, true);
        panel.addView(builtInLabel, new LinearLayout.LayoutParams(-1, dp(24)));

        LinearLayout builtInList = new LinearLayout(this);
        builtInList.setOrientation(LinearLayout.VERTICAL);
        panel.addView(builtInList, new LinearLayout.LayoutParams(-1, -2));

        if (builtInOptions.isEmpty() && customOptions.isEmpty()) {
            TextView empty = text(uiString(R.string.macro_icon_empty), 12, MUTED, false);
            panel.addView(empty, new LinearLayout.LayoutParams(-1, dp(48)));
        }

        LinearLayout customList = null;
        if (!customOptions.isEmpty()) {
        TextView customLabel = text(uiString(R.string.macro_icon_custom),
                HeimdallUi.TYPE_LABEL, MUTED, true);
            LinearLayout.LayoutParams customLabelParams = new LinearLayout.LayoutParams(-1, dp(28));
            customLabelParams.setMargins(0, dp(8), 0, 0);
            panel.addView(customLabel, customLabelParams);
            customList = new LinearLayout(this);
            customList.setOrientation(LinearLayout.VERTICAL);
            panel.addView(customList, new LinearLayout.LayoutParams(-1, -2));
        }

        addMacroIconRows(builtInList, builtInOptions, draftIconKey, iconPreview,
                macro, overlayHolder, false);
        if (customList != null) {
            addMacroIconRows(customList, customOptions, draftIconKey, iconPreview,
                    macro, overlayHolder, true);
        }

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        pickerShell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(4), 0, 0);
        pickerShell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));
        actions.addView(editorButton(uiString(R.string.common_close), () -> {
            if (overlayHolder[0] != null) {
                dismissPanelAnimated(overlayHolder[0]);
            }
        }));

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams pickerParams = new FrameLayout.LayoutParams(
                Math.min(dp(620), metrics.widthPixels - dp(48)),
                Math.min(dp(760), metrics.heightPixels - dp(96)),
                Gravity.CENTER);
        overlayHolder[0] = showPanelOverlay(pickerShell, pickerParams, null);
    }

    private void chooseMacroIconFile(Macro macro, String[] draftIconKey, ImageView iconPreview) {
        if (releaseTextInputFocusThen(
                () -> chooseMacroIconFile(macro, draftIconKey, iconPreview))) {
            return;
        }
        pendingMacroIconMacro = macro;
        pendingMacroIconKey = draftIconKey;
        pendingMacroIconPreview = iconPreview;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/png", "image/webp"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_MACRO_ICON);
        } catch (Exception ignored) {
            pendingMacroIconMacro = null;
            pendingMacroIconKey = null;
            pendingMacroIconPreview = null;
            showErrorAction(uiString(R.string.error_open_image_picker));
        }
    }

    private void addMacroIconRows(LinearLayout list,
                                  List<MacroIconRepository.MacroIconOption> options,
                                  String[] draftIconKey,
                                  ImageView iconPreview,
                                  Macro macro,
                                  PanelOverlay[] overlayHolder,
                                  boolean allowDelete) {
        final int columns = 3;
        for (int start = 0; start < options.size(); start += columns) {
            boolean rowHasDelete = false;
            for (int column = 0; column < columns && start + column < options.size(); column++) {
                if (allowDelete && MacroIconRepository.isUserIconKey(
                        options.get(start + column).key)) {
                    rowHasDelete = true;
                    break;
                }
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            list.addView(row, new LinearLayout.LayoutParams(
                    -1, dp(rowHasDelete ? 154 : 114)));
            for (int column = 0; column < columns; column++) {
                int index = start + column;
                if (index >= options.size()) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1));
                    continue;
                }
                MacroIconRepository.MacroIconOption option = options.get(index);
                View cell = macroIconPickerCell(option, draftIconKey[0], () -> {
                    draftIconKey[0] = option.key;
                    updateMacroIconPreview(iconPreview, macro, draftIconKey[0]);
                    if (overlayHolder[0] != null) {
                        dismissPanelAnimated(overlayHolder[0]);
                    }
                }, allowDelete && MacroIconRepository.isUserIconKey(option.key)
                        ? () -> confirmDeleteMacroIcon(option, draftIconKey, iconPreview,
                                macro, overlayHolder[0])
                        : null);
                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(0, -1, 1);
                cellParams.setMargins(dp(4), dp(4), dp(4), dp(4));
                row.addView(cell, cellParams);
            }
        }
    }

    private View macroIconPickerCell(MacroIconRepository.MacroIconOption option,
                                     String selectedKey, Runnable action,
                                     Runnable deleteAction) {
        String effectiveSelectedKey = selectedKey == null || selectedKey.trim().length() == 0
                ? MacroIconRepository.defaultOption(this).key : selectedKey;
        boolean selected = sameIconKey(option.key, effectiveSelectedKey);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncRaised(this, 10, selected, false)
                : HeimdallUi.glassSurface(this, selected
                                ? ThemeGlassColors.MACRO_ICON_SELECTED
                                : ThemeGlassColors.ICON_CELL,
                        10, selected ? 2 : 1));
        frame.setPadding(dp(6), dp(6), dp(6), dp(6));
        frame.setOnClickListener(v -> action.run());
        frame.setContentDescription(option.displayName);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        frame.addView(content, new FrameLayout.LayoutParams(-1, -1));

        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable drawable = option.load(this);
        if (drawable != null) {
            drawable = drawable.mutate();
            if (option.tintable) {
                drawable.setTint(HeimdallUi.textColor(this));
            } else {
                drawable.clearColorFilter();
            }
        }
        image.setImageDrawable(drawable);
        content.addView(image, new LinearLayout.LayoutParams(
                dp(deleteAction == null ? 46 : 42), dp(deleteAction == null ? 46 : 42)));

        TextView label = text(option.displayName, HeimdallUi.TYPE_META, selected ? TEXT : MUTED, selected);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        content.addView(label, new LinearLayout.LayoutParams(
                -1, dp(deleteAction == null ? 26 : 24)));

        if (deleteAction != null) {
            Button delete = new Button(this);
            delete.setAllCaps(false);
            delete.setText(uiString(R.string.common_delete));
            delete.setTextSize(11);
            delete.setTextColor(HeimdallUi.semanticColor(this, HeimdallUi.SEMANTIC_ERROR));
            delete.setGravity(Gravity.CENTER);
            delete.setMinWidth(0);
            delete.setMinHeight(0);
            delete.setPadding(0, 0, 0, 0);
            delete.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncMenuControl(this, 8, false, false)
                    : rounded(DANGER_BG, DANGER, 8));
            delete.setContentDescription(uiString(
                    R.string.macro_icon_delete_accessibility, option.displayName));
            delete.setOnClickListener(view -> deleteAction.run());
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    -1, dp(40));
            deleteParams.setMargins(dp(8), dp(4), dp(8), 0);
            content.addView(delete, deleteParams);
        }

        if (selected) {
            TextView check = text("\u2713", 12, TEXT, true);
            check.setGravity(Gravity.CENTER);
            check.setBackground(HeimdallUi.isFreyaFamily(this)
                    ? HeimdallUi.cncRaised(this, 8, true, false)
                    : HeimdallUi.glassSurface(this, ThemeGlassColors.SELECTED_BADGE,
                            8, 1));
            FrameLayout.LayoutParams checkParams = new FrameLayout.LayoutParams(dp(20), dp(20),
                    Gravity.TOP | Gravity.RIGHT);
            frame.addView(check, checkParams);
        }

        return frame;
    }

    private void confirmDeleteMacroIcon(MacroIconRepository.MacroIconOption option,
                                        String[] draftIconKey,
                                        ImageView iconPreview,
                                        Macro macro,
                                        PanelOverlay pickerOverlay) {
        if (option == null || !MacroIconRepository.isUserIconKey(option.key)) {
            return;
        }
        int usageCount = macroIconUsageCount(option.key);
        if (draftIconKey != null && draftIconKey.length > 0
                && sameIconKey(option.key, draftIconKey[0])
                && (macro == null || !sameIconKey(option.key, macro.iconKey))) {
            usageCount++;
        }
        if (usageCount > 0) {
            showErrorAction(uiQuantity(
                    R.plurals.macro_icon_in_use, usageCount, usageCount));
            return;
        }
        showSettingsDecisionPanel(uiString(R.string.macro_icon_delete_title),
                uiString(R.string.macro_icon_delete_message, option.displayName),
                null, null, uiString(R.string.common_delete), () -> {
                    if (!MacroIconRepository.deleteUserIcon(this, option.key)) {
                        showErrorAction(uiString(R.string.error_macro_icon_delete));
                        return;
                    }
                    showAction(uiString(R.string.action_macro_icon_deleted));
                    Runnable reopen = () -> showMacroIconPicker(
                            macro, draftIconKey, iconPreview);
                    if (pickerOverlay != null) {
                        dismissPanelAnimated(pickerOverlay, reopen);
                    } else {
                        reopen.run();
                    }
                });
    }

    private int macroIconUsageCount(String iconKey) {
        int count = 0;
        for (GameProfile profile : profiles) {
            for (Macro candidate : profile.macros) {
                if (sameIconKey(iconKey, candidate.iconKey)) {
                    count++;
                }
            }
            if (profile.widgetLayout == null) {
                continue;
            }
            for (WidgetLayout.Item item : profile.widgetLayout.items) {
                if (item == null || !WidgetLayout.TYPE_KEYBOARD_PAD.equals(item.type)
                        || item.keyboardPad == null) {
                    continue;
                }
                for (KeyboardPad.Key key : item.keyboardPad.keys) {
                    if (key != null && key.display != null
                            && sameIconKey(iconKey, key.display.iconKey)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private boolean sameIconKey(String left, String right) {
        String l = left == null ? "" : left.trim();
        String r = right == null ? "" : right.trim();
        return l.equals(r);
    }

    private void startCapture(List<MacroStep> draftSteps, LinearLayout stepsList, String mode) {
        activeDraftSteps = draftSteps;
        activeStepsList = stepsList;
        captureInProgress = true;
        Intent intent = CoordinateCaptureActivity.createIntent(this, mode);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        Display targetDisplay = findCaptureDisplay();
        if (targetDisplay != null) {
            ActivityOptions options = ActivityOptions.makeBasic();
            options.setLaunchDisplayId(targetDisplay.getDisplayId());
            showAction(uiString(R.string.capture_upper_display,
                    targetDisplay.getDisplayId()));
            startActivity(intent, options.toBundle());
        } else {
            showAction(uiString(R.string.capture_current_display_fallback));
            startActivity(intent);
        }
    }

    private Display findCaptureDisplay() {
        DisplayManager manager = (DisplayManager) getSystemService(DISPLAY_SERVICE);
        if (manager == null) {
            return null;
        }
        // Thor's upper panel is the Android default display. Do not infer it by excluding
        // the Activity display: that deprecated value can change after MediaProjection UI.
        Display upper = manager.getDisplay(Display.DEFAULT_DISPLAY);
        if (upper != null && upper.isValid()) {
            return upper;
        }
        Display current = getWindow().getDecorView().getDisplay();
        int currentId = current == null ? Display.DEFAULT_DISPLAY : current.getDisplayId();
        Display[] displays = manager.getDisplays();
        Display best = null;
        int bestArea = -1;
        DisplayMetrics metrics = new DisplayMetrics();
        for (Display display : displays) {
            if (display.getDisplayId() == currentId) {
                continue;
            }
            display.getRealMetrics(metrics);
            int area = metrics.widthPixels * metrics.heightPixels;
            if (area > bestArea) {
                best = display;
                bestArea = area;
            }
        }
        return best;
    }

    private void updateTargetDisplayInfo() {
        Display display = null;
        DisplayManager manager = (DisplayManager) getSystemService(DISPLAY_SERVICE);
        if (manager != null) {
            display = manager.getDisplay(Display.DEFAULT_DISPLAY);
        }
        if (display == null) {
            display = findCaptureDisplay();
        }
        if (display == null) {
            display = getWindowManager().getDefaultDisplay();
        }
        if (display == null) {
            targetDisplayId = Display.DEFAULT_DISPLAY;
            targetDisplayWidth = 0;
            targetDisplayHeight = 0;
            targetDisplayDensityDpi = getResources().getDisplayMetrics().densityDpi;
            return;
        }
        DisplayMetrics metrics = new DisplayMetrics();
        display.getRealMetrics(metrics);
        targetDisplayId = display.getDisplayId();
        int width = metrics.widthPixels;
        int height = metrics.heightPixels;
        try {
            Display.Mode mode = display.getMode();
            if (mode != null && mode.getPhysicalWidth() > 0 && mode.getPhysicalHeight() > 0) {
                int physicalWidth = mode.getPhysicalWidth();
                int physicalHeight = mode.getPhysicalHeight();
                boolean metricsLandscape = metrics.widthPixels >= metrics.heightPixels;
                boolean modeLandscape = physicalWidth >= physicalHeight;
                if (metricsLandscape != modeLandscape) {
                    int swap = physicalWidth;
                    physicalWidth = physicalHeight;
                    physicalHeight = swap;
                }
                width = physicalWidth;
                height = physicalHeight;
            }
        } catch (Throwable ignored) {
        }
        targetDisplayWidth = width;
        targetDisplayHeight = height;
        targetDisplayDensityDpi = metrics.densityDpi;
    }

    private void addWaitStep(List<MacroStep> draftSteps, LinearLayout stepsList, EditText waitInput) {
        String raw = waitInput.getText().toString().trim().replace("ms", "");
        long ms;
        try {
            ms = Math.max(0L, Long.parseLong(raw));
        } catch (NumberFormatException ignored) {
            ms = 80L;
            waitInput.setText("80");
        }
        draftSteps.add(new MacroStep(MacroStep.TYPE_WAIT, ms + "ms"));
        renderStepList(draftSteps, stepsList);
    }

    private void showGamepadRecordingPanel(List<MacroStep> draftSteps,
            LinearLayout stepsList, int replaceIndex) {
        if (activeGamepadRecordingSession != null
                && activeGamepadRecordingSession.overlay != null) {
            dismissPanelAnimated(activeGamepadRecordingSession.overlay);
        }

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), 0, dp(18), 0);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(66)));

        TextView headerTitle = text(uiString(R.string.gamepad_record_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true);
        header.addView(headerTitle, new LinearLayout.LayoutParams(-1, dp(32)));
        TextView headerSubtitle = text(uiString(R.string.gamepad_record_prepare),
                11, MUTED, false);
        header.addView(headerSubtitle, new LinearLayout.LayoutParams(-1, dp(22)));

        View headerDivider = new View(this);
        headerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(headerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(16), dp(18), dp(12));
        ScrollView bodyScroll = new ScrollView(this);
        bodyScroll.setFillViewport(true);
        bodyScroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        shell.addView(bodyScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(dp(12), dp(4), dp(12), dp(4));
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(62)));

        GamepadRecordingSession session = new GamepadRecordingSession(
                draftSteps, stepsList, replaceIndex, headerTitle, headerSubtitle, body, actions);
        activeGamepadRecordingSession = session;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                settingsOverlayWidth(720), settingsOverlayHeight(520), Gravity.CENTER);
        params.setMargins(dp(12), dp(12), dp(12), dp(12));
        session.overlay = showPanelOverlay(shell, params, () -> endGamepadRecordingSession(session));
        if (session.overlay == null) {
            endGamepadRecordingSession(session);
            return;
        }
        renderGamepadRecordingPrepare(session);
    }

    private void showGamepadSequenceEditor(List<MacroStep> draftSteps,
            LinearLayout stepsList, int replaceIndex) {
        NativeGamepadPath.Device device = NativeGamepadPath.resolveDevice();
        if (device == null) {
            showErrorAction(uiString(R.string.gamepad_compose_no_controller));
            return;
        }

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncFlush(this, 14)
                : HeimdallUi.glassSurface(this, ThemeGlassColors.OVERLAY, 14, 2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), 0, dp(18), 0);
        shell.addView(header, new LinearLayout.LayoutParams(-1, dp(58)));
        header.addView(text(uiString(R.string.gamepad_compose_title),
                HeimdallUi.TYPE_EDITOR_TITLE, TEXT, true),
                new LinearLayout.LayoutParams(-1, dp(30)));
        header.addView(text(uiString(R.string.gamepad_compose_subtitle),
                10, MUTED, false), new LinearLayout.LayoutParams(-1, dp(20)));

        View headerDivider = new View(this);
        headerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(headerDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        GamepadSequenceComposer.EditableSequence restoredSequence = null;
        if (replaceIndex >= 0) {
            if (replaceIndex >= draftSteps.size()) {
                showErrorAction(uiString(R.string.gamepad_recompose_unavailable));
                return;
            }
            MacroStep existingStep = draftSteps.get(replaceIndex);
            if (existingStep != null && MacroStep.TYPE_GAMEPAD.equals(existingStep.type)) {
                restoredSequence = GamepadSequenceComposer.parseEditable(existingStep.value);
            }
            if (restoredSequence == null) {
                showErrorAction(uiString(R.string.gamepad_recompose_unavailable));
                return;
            }
        }
        GamepadSequenceEditorView editor = new GamepadSequenceEditorView(
                this, device, restoredSequence);
        // Numeric fields acquire the lease before EditText handles ACTION_DOWN.
        editor.bindTextInputs(this::bindTextInputFocus);
        shell.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(HeimdallUi.componentColors(this).structuralDivider);
        shell.addView(footerDivider, new LinearLayout.LayoutParams(-1, dp(1)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(dp(12), dp(4), dp(12), dp(4));
        shell.addView(actions, new LinearLayout.LayoutParams(-1, dp(58)));

        final PanelOverlay[] holder = new PanelOverlay[1];
        final boolean[] testing = {false};
        Button cancel = editorButton(uiString(R.string.common_cancel), () -> {
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0]);
            }
        });
        actions.addView(cancel);

        Button test = editorButton(uiString(R.string.gamepad_test), () -> {});
        Button commit = editorButton(uiString(replaceIndex >= 0
                ? R.string.gamepad_replace_step : R.string.gamepad_add_to_macro), () -> {});
        HeimdallUi.applyPrimaryActionButton(this, commit);
        actions.addView(test);
        actions.addView(commit);

        boolean replayReady = gamepadReplayRouteReady(device);
        test.setEnabled(replayReady);
        test.setAlpha(replayReady ? 1f : 0.48f);
        if (!replayReady) {
            editor.showStatus(uiString(R.string.gamepad_compose_test_ready) + "\n"
                    + uiString(R.string.controller_enhancement_unavailable));
        }

        test.setOnClickListener(v -> {
            if (testing[0]) {
                return;
            }
            if (editor.exceedsReplayDurationLimit()) {
                editor.showStatus(R.string.gamepad_compose_duration_limit);
                return;
            }
            String sequence = editor.buildSequence();
            if (sequence.length() == 0) {
                editor.showStatus(R.string.gamepad_compose_action_empty);
                return;
            }
            if (shouldProtectThorMappingFromControllerMacros()) {
                editor.showStatus(R.string.gamepad_test_enhanced_touch_blocked);
                showErrorAction(uiString(R.string.macro_enhanced_touch_controller_blocked));
                return;
            }
            testing[0] = true;
            editor.setControlsEnabled(false);
            test.setEnabled(false);
            commit.setEnabled(false);
            test.setAlpha(0.48f);
            commit.setAlpha(0.48f);
            editor.showStatus(R.string.gamepad_testing_replay);
            new Thread(() -> {
                String result;
                try {
                    result = NativeGamepadPath.userFacingError(this,
                            InputBridge.replayNativeGamepadSequence(this, sequence));
                } catch (Throwable t) {
                    result = t.getClass().getSimpleName() + ": "
                            + nonEmpty(t.getMessage(), "native controller replay failed");
                }
                String finalResult = result;
                runOnUiThread(() -> {
                    if (holder[0] == null || !panelOverlays.contains(holder[0])) {
                        return;
                    }
                    testing[0] = false;
                    editor.setControlsEnabled(true);
                    test.setEnabled(true);
                    commit.setEnabled(true);
                    test.setAlpha(1f);
                    commit.setAlpha(1f);
                    editor.showStatus(nativeGamepadReplaySucceeded(finalResult)
                            ? R.string.gamepad_test_complete : R.string.gamepad_test_failed);
                });
            }, "composed-gamepad-sequence-preview").start();
        });

        commit.setOnClickListener(v -> {
            if (testing[0]) {
                return;
            }
            if (editor.exceedsReplayDurationLimit()) {
                editor.showStatus(R.string.gamepad_compose_duration_limit);
                return;
            }
            String sequence = editor.buildSequence();
            GamepadSequenceSummary summary = gamepadSummary(sequence);
            if (!summary.valid || sequence.length() == 0) {
                editor.showStatus(R.string.gamepad_compose_action_empty);
                return;
            }
            MacroStep step = new MacroStep(MacroStep.TYPE_GAMEPAD, sequence);
            boolean replaced = replaceIndex >= 0 && replaceIndex < draftSteps.size();
            if (replaced) {
                draftSteps.set(replaceIndex, step);
            } else {
                draftSteps.add(step);
            }
            renderStepList(draftSteps, stepsList);
            showAction(uiString(replaced ? R.string.gamepad_step_replaced
                    : R.string.gamepad_step_added, summary.title));
            if (holder[0] != null) {
                dismissPanelAnimated(holder[0]);
            }
        });

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        params.setMargins(dp(8), dp(8), dp(8), dp(8));
        shell.setFocusableInTouchMode(true);
        holder[0] = showPanelOverlay(shell, params, () -> testing[0] = false);
        shell.requestFocus();
    }

    private boolean gamepadReplayRouteReady(NativeGamepadPath.Device device) {
        if (device == null) {
            return false;
        }
        if (ThorDirectController.isReady(this)) {
            return true;
        }
        if (InputBridge.advancedControlsEnabled(this)) {
            return ShizukuNativeController.isReady();
        }
        return device.writable;
    }

    private void renderGamepadRecordingPrepare(GamepadRecordingSession session) {
        if (!isActiveGamepadRecordingSession(session)) {
            return;
        }
        stopGamepadRecordingTicker(session);
        session.sequence = null;
        session.testing = false;
        session.device = NativeGamepadPath.resolveDevice();
        resetGamepadRecordingPanel(session, uiString(R.string.gamepad_record_title),
                uiString(R.string.gamepad_record_prepare));

        boolean ready = gamepadCaptureRouteReady(session.device);
        String deviceName = session.device == null ? ""
                : nonEmpty(session.device.name, "Controller");
        String title;
        String body;
        int semantic;
        if (session.device == null) {
            title = uiString(R.string.gamepad_no_controller_title);
            body = uiString(R.string.gamepad_no_controller_body);
            semantic = HeimdallUi.SEMANTIC_WARNING;
        } else if (ThorDirectController.isReady(this)) {
            title = uiString(R.string.gamepad_direct_ready_title, deviceName);
            body = uiString(R.string.gamepad_record_ready_body);
            semantic = HeimdallUi.SEMANTIC_SUCCESS;
        } else if (InputBridge.advancedControlsEnabled(this)) {
            if (ready) {
            title = uiString(R.string.gamepad_enhancement_ready_title, deviceName);
            body = uiString(R.string.gamepad_record_ready_body);
                semantic = HeimdallUi.SEMANTIC_SUCCESS;
            } else {
            title = uiString(R.string.gamepad_enhancement_not_ready_title);
            body = uiString(R.string.gamepad_enhancement_not_ready_body, deviceName);
                semantic = HeimdallUi.SEMANTIC_WARNING;
            }
        } else if (ready) {
            title = uiString(R.string.gamepad_direct_ready_title, deviceName);
            body = uiString(R.string.gamepad_record_ready_body);
            semantic = HeimdallUi.SEMANTIC_SUCCESS;
        } else {
            title = uiString(R.string.gamepad_channel_unavailable_title);
            body = uiString(R.string.gamepad_channel_unavailable_body, deviceName);
            semantic = HeimdallUi.SEMANTIC_WARNING;
        }
        addGamepadStateCard(session.body, title, body, semantic);

        TextView hint = text(uiString(R.string.gamepad_record_hint),
                11, MUTED, false);
        hint.setGravity(Gravity.TOP | Gravity.LEFT);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.setMargins(dp(2), dp(12), dp(2), 0);
        session.body.addView(hint, hintParams);

        addGamepadPanelAction(session, uiString(R.string.common_cancel), false,
                () -> dismissGamepadRecordingPanel(session));
        if (ready) {
            addGamepadPanelAction(session, uiString(R.string.gamepad_start_recording), true,
                    () -> startGamepadRecording(session));
        } else {
            addGamepadPanelAction(session, uiString(R.string.gamepad_check_again), true,
                    () -> renderGamepadRecordingPrepare(session));
        }
    }

    private boolean gamepadCaptureRouteReady(NativeGamepadPath.Device device) {
        if (device == null) {
            return false;
        }
        if (ThorDirectController.isReady(this)) {
            return true;
        }
        if (InputBridge.advancedControlsEnabled(this)) {
            return ShizukuNativeController.isReady();
        }
        return device.readable;
    }

    private void startGamepadRecording(GamepadRecordingSession session) {
        if (!isActiveGamepadRecordingSession(session)) {
            return;
        }
        if (session.testing) {
            showAction(uiString(R.string.gamepad_wait_for_test));
            return;
        }
        session.device = NativeGamepadPath.resolveDevice();
        if (!gamepadCaptureRouteReady(session.device)) {
            renderGamepadRecordingPrepare(session);
            return;
        }
        final String capturePath = session.device.path;
        session.startedAtMs = SystemClock.elapsedRealtime();
        session.sequence = null;
        renderGamepadRecordingActive(session);

        new Thread(() -> {
            String sequence;
            try {
                sequence = InputBridge.captureNativeGamepadSequence(this, capturePath, 4000);
            } catch (Throwable t) {
                sequence = t.getClass().getSimpleName() + ": "
                        + nonEmpty(t.getMessage(), "native controller record failed");
            }
            String finalSequence = sequence;
            runOnUiThread(() -> finishGamepadRecording(session, finalSequence));
        }, "native-controller-sequence-capture").start();
    }

    private void renderGamepadRecordingActive(GamepadRecordingSession session) {
        resetGamepadRecordingPanel(session, uiString(R.string.gamepad_record_title),
                uiString(R.string.gamepad_recording_title));
        LinearLayout card = addGamepadStateCard(session.body,
                uiString(R.string.gamepad_recording_title),
                uiString(R.string.gamepad_recording_body),
                HeimdallUi.SEMANTIC_RECORDING);
        TextView countdown = text(uiString(R.string.gamepad_recording_countdown, 4f),
                24, TEXT, true);
        countdown.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        LinearLayout.LayoutParams countdownParams = new LinearLayout.LayoutParams(-1, dp(48));
        countdownParams.setMargins(0, dp(4), 0, 0);
        card.addView(countdown, countdownParams);

        TextView hint = text(uiString(R.string.gamepad_recording_hint),
                11, MUTED, false);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.setMargins(dp(2), dp(12), dp(2), 0);
        session.body.addView(hint, hintParams);

        addGamepadPanelAction(session, uiString(R.string.gamepad_cancel_recording), false,
                () -> dismissGamepadRecordingPanel(session));

        session.ticker = new Runnable() {
            @Override
            public void run() {
                if (!isActiveGamepadRecordingSession(session) || session.cancelled) {
                    return;
                }
                long elapsed = SystemClock.elapsedRealtime() - session.startedAtMs;
                long remaining = Math.max(0L, 4000L - elapsed);
                countdown.setText(uiString(R.string.gamepad_recording_countdown,
                        remaining / 1000f));
                if (remaining > 0L) {
                    uiHandler.postDelayed(this, 100L);
                }
            }
        };
        uiHandler.post(session.ticker);
    }

    private void finishGamepadRecording(GamepadRecordingSession session, String sequence) {
        if (!isActiveGamepadRecordingSession(session) || session.cancelled) {
            return;
        }
        stopGamepadRecordingTicker(session);
        GamepadSequencePolicy.Inspection inspection =
                GamepadSequencePolicy.inspect(sequence);
        if (inspection.hasUnreleasedSystemNavigationKey) {
            renderGamepadRecordingError(session,
                    uiString(R.string.native_controller_replay_missing_release));
            return;
        }
        GamepadSequenceSummary summary = gamepadSummary(sequence);
        if (summary.valid && sequence != null && sequence.startsWith("seq:")) {
            session.sequence = sequence;
            renderGamepadRecordingResult(session, summary);
            return;
        }
        renderGamepadRecordingError(session, sequence);
    }

    private String gamepadSystemNavigationLabel(int scanCode) {
        if (scanCode == GamepadSequencePolicy.KEY_BACK) {
            return uiString(R.string.gamepad_system_key_back);
        }
        if (scanCode == GamepadSequencePolicy.KEY_RECENT_APPS
                || scanCode == GamepadSequencePolicy.KEY_APPSELECT) {
            return uiString(R.string.gamepad_system_key_recents);
        }
        return uiString(R.string.gamepad_system_key_home);
    }

    private void renderGamepadRecordingResult(GamepadRecordingSession session,
            GamepadSequenceSummary summary) {
        resetGamepadRecordingPanel(session, uiString(R.string.gamepad_record_complete),
                uiString(R.string.gamepad_confirm_recording));
        LinearLayout resultCard = addGamepadStateCard(session.body,
                summary.title, summary.subtitle, HeimdallUi.SEMANTIC_SUCCESS);
        resultCard.setPadding(dp(16), dp(14), dp(16), dp(14));

        if (summary.hitEventLimit) {
            addGamepadStateCard(session.body,
                    uiString(R.string.gamepad_many_inputs_title),
                    uiString(R.string.gamepad_many_inputs_body),
                    HeimdallUi.SEMANTIC_WARNING);
        }

        GamepadSequencePolicy.Inspection inspection =
                GamepadSequencePolicy.inspect(session.sequence);
        if (inspection.containsSystemNavigationKey()) {
            addGamepadStateCard(session.body,
                    uiString(R.string.gamepad_system_navigation_warning_title),
                    uiString(R.string.gamepad_system_navigation_warning_body,
                            gamepadSystemNavigationLabel(
                                    inspection.systemNavigationScanCode)),
                    HeimdallUi.SEMANTIC_WARNING);
        }

        TextView testStatus = text(uiString(R.string.gamepad_test_before_add),
                11, MUTED, false);
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(-1, -2);
        testParams.setMargins(dp(2), dp(10), dp(2), 0);
        session.body.addView(testStatus, testParams);

        addGamepadPanelAction(session, uiString(R.string.common_cancel), false,
                () -> dismissGamepadRecordingPanel(session));
        session.resultRetakeButton = addGamepadPanelAction(session,
                uiString(R.string.gamepad_rerecord), false,
                () -> startGamepadRecording(session));
        session.resultTestButton = addGamepadPanelAction(session,
                uiString(R.string.gamepad_test), false,
                () -> testGamepadSequence(session, testStatus));
        session.resultCommitButton = addGamepadPanelAction(session,
                uiString(session.replaceIndex >= 0 ? R.string.gamepad_replace_step
                        : R.string.gamepad_add_to_macro),
                true, () -> addRecordedGamepadStep(session, summary));
    }

    private void renderGamepadRecordingError(GamepadRecordingSession session, String detail) {
        boolean noEvents = detail == null || detail.trim().length() == 0
                || "NO_EVENTS".equals(detail.trim());
        resetGamepadRecordingPanel(session,
                uiString(noEvents ? R.string.gamepad_no_input_title
                        : R.string.gamepad_record_failed_title),
                uiString(R.string.gamepad_retry_subtitle));
        String title = noEvents ? uiString(R.string.gamepad_no_input_title)
                : friendlyGamepadCaptureErrorTitle(detail);
        String body = noEvents
                ? uiString(R.string.gamepad_no_input_body)
                : uiString(R.string.gamepad_record_failed_body);
        addGamepadStateCard(session.body, title, body,
                noEvents ? HeimdallUi.SEMANTIC_WARNING : HeimdallUi.SEMANTIC_ERROR);
        if (!noEvents) {
            addGamepadTechnicalDetails(session.body, detail);
        }
        addGamepadPanelAction(session, uiString(R.string.common_cancel), false,
                () -> dismissGamepadRecordingPanel(session));
        addGamepadPanelAction(session, uiString(R.string.gamepad_rerecord), true,
                () -> startGamepadRecording(session));
    }

    private String friendlyGamepadCaptureErrorTitle(String detail) {
        String lower = detail == null ? "" : detail.toLowerCase(Locale.US);
        if (lower.contains("shizuku") || lower.contains("user service")) {
            return uiString(R.string.gamepad_error_connection_lost);
        }
        if (lower.contains("not found") || lower.contains("\u672a\u627e\u5230")) {
            return uiString(R.string.gamepad_error_no_controller);
        }
        if (lower.contains("permission") || lower.contains("\u6743\u9650")
                || lower.contains("not readable") || lower.contains("\u4e0d\u53ef\u8bfb")) {
            return uiString(R.string.gamepad_error_channel_unavailable);
        }
        return uiString(R.string.gamepad_error_generic);
    }

    private void resetGamepadRecordingPanel(GamepadRecordingSession session,
            String title, String subtitle) {
        session.headerTitle.setText(title);
        session.headerSubtitle.setText(subtitle);
        session.body.removeAllViews();
        session.actions.removeAllViews();
        session.resultRetakeButton = null;
        session.resultTestButton = null;
        session.resultCommitButton = null;
    }

    private LinearLayout addGamepadStateCard(LinearLayout parent, String title,
            String message, int semantic) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        HeimdallUi.applySemanticPanel(this, card, semantic);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(8));
        parent.addView(card, params);

        TextView titleView = text(title, 18, TEXT, true);
        titleView.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        if (semantic == HeimdallUi.SEMANTIC_RECORDING) {
            titleView.setTextColor(0xFFFF6B7A);
        }
        card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));
        if (message != null && message.length() > 0) {
            TextView messageView = text(message, 12, MUTED, false);
            messageView.setGravity(Gravity.TOP | Gravity.LEFT);
            messageView.setLineSpacing(0f, 1.12f);
            LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(-1, -2);
            messageParams.setMargins(0, dp(6), 0, 0);
            card.addView(messageView, messageParams);
        }
        return card;
    }

    private void addGamepadTechnicalDetails(LinearLayout parent, String detail) {
        TextView detailView = text(detail, 10, MUTED, false);
        detailView.setVisibility(View.GONE);
        detailView.setTextIsSelectable(true);
        detailView.setPadding(dp(10), dp(8), dp(10), dp(8));
        detailView.setBackground(HeimdallUi.fieldPanel(this, 8));
        TextView toggle = text(uiString(R.string.gamepad_view_technical_details),
                11, MUTED, true);
        toggle.setClickable(true);
        toggle.setFocusable(true);
        toggle.setPadding(dp(2), dp(6), dp(2), dp(6));
        toggle.setOnClickListener(v -> {
            boolean show = detailView.getVisibility() != View.VISIBLE;
            detailView.setVisibility(show ? View.VISIBLE : View.GONE);
            toggle.setText(show ? R.string.gamepad_collapse_technical_details
                    : R.string.gamepad_view_technical_details);
        });
        parent.addView(toggle, new LinearLayout.LayoutParams(-1, dp(34)));
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.setMargins(0, 0, 0, dp(8));
        parent.addView(detailView, detailParams);
    }

    private Button addGamepadPanelAction(GamepadRecordingSession session,
            String label, boolean primary, Runnable action) {
        Button button = editorButton(label, action);
        if (primary) {
            HeimdallUi.applyPrimaryActionButton(this, button);
        }
        session.actions.addView(button);
        return button;
    }

    private void testGamepadSequence(GamepadRecordingSession session, TextView status) {
        if (!isActiveGamepadRecordingSession(session) || session.testing
                || session.sequence == null) {
            return;
        }
        if (shouldProtectThorMappingFromControllerMacros()) {
            status.setTextColor(HeimdallUi.COLOR_DANGER);
            UiText.setText(status, R.string.gamepad_test_enhanced_touch_blocked);
            showErrorAction(uiString(R.string.macro_enhanced_touch_controller_blocked));
            return;
        }
        session.testing = true;
        setGamepadResultActionsEnabled(session, false);
        status.setTextColor(MUTED);
        UiText.setText(status, R.string.gamepad_testing_replay);
        new Thread(() -> {
            String result;
            try {
                result = NativeGamepadPath.userFacingError(this,
                        InputBridge.replayNativeGamepadSequence(this, session.sequence));
            } catch (Throwable t) {
                result = t.getClass().getSimpleName() + ": "
                        + nonEmpty(t.getMessage(), "native controller replay failed");
            }
            String finalResult = result;
            runOnUiThread(() -> {
                if (!isActiveGamepadRecordingSession(session)) {
                    return;
                }
                session.testing = false;
                setGamepadResultActionsEnabled(session, true);
                if (nativeGamepadReplaySucceeded(finalResult)) {
                    status.setTextColor(HeimdallUi.COLOR_SUCCESS);
                    UiText.setText(status, R.string.gamepad_test_complete);
                } else {
                    status.setTextColor(HeimdallUi.COLOR_DANGER);
                    UiText.setText(status, R.string.gamepad_test_failed);
                }
            });
        }, "gamepad-sequence-preview").start();
    }

    private void setGamepadResultActionsEnabled(GamepadRecordingSession session,
            boolean enabled) {
        setGamepadResultActionEnabled(session.resultRetakeButton, enabled);
        setGamepadResultActionEnabled(session.resultTestButton, enabled);
        setGamepadResultActionEnabled(session.resultCommitButton, enabled);
    }

    private void setGamepadResultActionEnabled(Button button, boolean enabled) {
        if (button == null) {
            return;
        }
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.48f);
    }

    private void addRecordedGamepadStep(GamepadRecordingSession session,
            GamepadSequenceSummary summary) {
        if (!isActiveGamepadRecordingSession(session) || session.testing
                || session.sequence == null) {
            return;
        }
        MacroStep step = new MacroStep(MacroStep.TYPE_GAMEPAD, session.sequence);
        boolean replaced = session.replaceIndex >= 0
                && session.replaceIndex < session.draftSteps.size();
        if (replaced) {
            session.draftSteps.set(session.replaceIndex, step);
        } else {
            session.draftSteps.add(step);
        }
        renderStepList(session.draftSteps, session.stepsList);
        showAction(uiString(replaced ? R.string.gamepad_step_replaced
                : R.string.gamepad_step_added, summary.title));
        dismissGamepadRecordingPanel(session);
    }

    private void dismissGamepadRecordingPanel(GamepadRecordingSession session) {
        if (session != null && session.overlay != null) {
            dismissPanelAnimated(session.overlay);
        }
    }

    private boolean isActiveGamepadRecordingSession(GamepadRecordingSession session) {
        return session != null && !session.cancelled
                && activeGamepadRecordingSession == session
                && session.overlay != null && panelOverlays.contains(session.overlay);
    }

    private void stopGamepadRecordingTicker(GamepadRecordingSession session) {
        if (session != null && session.ticker != null) {
            uiHandler.removeCallbacks(session.ticker);
            session.ticker = null;
        }
    }

    private void endGamepadRecordingSession(GamepadRecordingSession session) {
        if (session == null) {
            return;
        }
        session.cancelled = true;
        session.testing = false;
        stopGamepadRecordingTicker(session);
        if (activeGamepadRecordingSession == session) {
            activeGamepadRecordingSession = null;
        }
    }

    private GamepadSequenceSummary gamepadSummary(String sequence) {
        NativeGamepadPath.Device device = NativeGamepadPath.resolveDevice();
        int axisX = device == null ? -1 : device.rightStickAxisX;
        int axisY = device == null ? -1 : device.rightStickAxisY;
        return GamepadSequenceSummary.summarize(this, sequence, axisX, axisY);
    }

    private boolean nativeGamepadReplaySucceeded(String result) {
        String lower = result == null ? "" : result.toLowerCase(Locale.US);
        return lower.contains("sequence ok") || lower.contains("combo ok");
    }

    private void renderStepList(List<MacroStep> steps, LinearLayout stepsList) {
        updateStepListHeight(steps, stepsList);
        stepsList.removeAllViews();
        if (steps.isEmpty()) {
            TextView empty = text(uiString(R.string.macro_steps_empty), 13, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            stepsList.addView(empty, new LinearLayout.LayoutParams(-1, dp(44)));
            return;
        }
        boolean flatEditor = Boolean.TRUE.equals(stepsList.getTag());
        for (int i = 0; i < steps.size(); i++) {
            if (flatEditor && i > 0) stepsList.addView(LibraryPageUi.divider(this));
            final int index = i;
            MacroStep step = steps.get(i);
            if (MacroStep.TYPE_GAMEPAD.equals(step.type)
                    && step.value != null && step.value.startsWith("seq:")) {
                GamepadSequenceSummary summary = gamepadSummary(step.value);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(3), 0, dp(3));

                if (flatEditor) {
                    addMacroEditorStepText(row, index, uiString(R.string.macro_editor_controller_step),
                            summary.title + "  \u00b7  " + summary.subtitle);
                } else {
                    LinearLayout labels = new LinearLayout(this);
                    labels.setOrientation(LinearLayout.VERTICAL);
                    labels.setGravity(Gravity.CENTER_VERTICAL);
                    labels.setPadding(0, 0, dp(6), 0);
                    row.addView(labels, new LinearLayout.LayoutParams(0, -1, 1));

                    TextView title = text((i + 1) + ". " + summary.title, 13, TEXT, true);
                    title.setMaxLines(2);
                    title.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
                    labels.addView(title, new LinearLayout.LayoutParams(-1, dp(36)));
                    TextView subtitle = text(summary.subtitle, 10, MUTED, false);
                    subtitle.setMaxLines(2);
                    labels.addView(subtitle, new LinearLayout.LayoutParams(-1, dp(36)));
                }

                boolean composed = GamepadSequenceComposer.parseEditable(step.value) != null;
                String editDescription = uiString(composed
                        ? R.string.gamepad_recompose : R.string.gamepad_rerecord);
                ImageButton edit = iconButton(composed
                                ? R.drawable.ic_edit : R.drawable.ic_refresh,
                        editDescription, false, () -> {
                            if (composed) {
                                showGamepadSequenceEditor(steps, stepsList, index);
                            } else {
                                showGamepadRecordingPanel(steps, stepsList, index);
                            }
                        });
                LinearLayout.LayoutParams editParams =
                        new LinearLayout.LayoutParams(dp(48), dp(48));
                editParams.setMargins(dp(2), 0, dp(2), 0);
                row.addView(edit, editParams);
                ImageButton delete = iconButton(R.drawable.ic_trash,
                        uiString(R.string.gamepad_delete_short), true, () -> {
                    steps.remove(index);
                    renderStepList(steps, stepsList);
                });
                LinearLayout.LayoutParams deleteParams =
                        new LinearLayout.LayoutParams(dp(48), dp(48));
                deleteParams.setMargins(dp(2), 0, 0, 0);
                row.addView(delete, deleteParams);
                if (flatEditor) {
                    edit.setBackground(LibraryPageUi.feedback(this));
                    delete.setBackground(LibraryPageUi.feedback(this));
                }
                stepsList.addView(row, new LinearLayout.LayoutParams(-1, dp(flatEditor ? 48 : 80)));
                if (!flatEditor && i < steps.size() - 1) {
                    View divider = new View(this);
                    divider.setBackgroundColor(
                            HeimdallUi.componentColors(this).structuralDividerSubtle);
                    stepsList.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
                }
                continue;
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(2), 0, dp(2));

            int stepTitle = flatEditor ? macroStepTitle(step) : 0;
            if (stepTitle != 0) {
                addMacroEditorStepText(row, index, uiString(stepTitle), step.value);
            } else {
                TextView label = text((i + 1) + ". " + stepDisplayText(step), 13, TEXT, false);
                row.addView(label, new LinearLayout.LayoutParams(0, dp(42), 1));
            }

            ImageButton delete = iconButton(R.drawable.ic_trash,
                    uiString(R.string.gamepad_delete_short), true, () -> {
                steps.remove(index);
                renderStepList(steps, stepsList);
            });
            if (flatEditor) delete.setBackground(LibraryPageUi.feedback(this));
            row.addView(delete, new LinearLayout.LayoutParams(dp(48), dp(48)));
            stepsList.addView(row, new LinearLayout.LayoutParams(-1, dp(flatEditor ? 50 : 52)));
        }
    }

    private void addMacroEditorStepText(LinearLayout row, int index, String title, String detail) {
        TextView position = text(Integer.toString(index + 1), HeimdallUi.TYPE_META, MUTED, false);
        position.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(position, new LinearLayout.LayoutParams(dp(24), -1));
        TextView step = text(title, HeimdallUi.TYPE_BODY, TEXT, true);
        step.setSingleLine(true);
        row.addView(step, new LinearLayout.LayoutParams(-2, -2));

        TextView value = text(detail == null ? "" : detail, HeimdallUi.TYPE_META, MUTED, false);
        value.setMaxLines(2);
        value.setEllipsize(TextUtils.TruncateAt.END);
        value.setPaddingRelative(dp(8), 0, dp(6), 0);
        row.addView(value, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private int macroStepTitle(MacroStep step) {
        if (MacroStep.TYPE_TAP.equals(step.type)) return R.string.macro_editor_capture_tap;
        if (MacroStep.TYPE_HOLD.equals(step.type)) return R.string.macro_editor_capture_hold;
        if (MacroStep.TYPE_SWIPE.equals(step.type)) return R.string.macro_editor_capture_swipe;
        if (MacroStep.TYPE_WAIT.equals(step.type)) return R.string.macro_editor_wait_step;
        return 0;
    }

    private String stepDisplayText(MacroStep step) {
        if (step == null) {
            return "";
        }
        if (MacroStep.TYPE_GAMEPAD.equals(step.type) && step.value != null && step.value.startsWith("seq:")) {
            GamepadSequenceSummary summary = gamepadSummary(step.value);
            return summary.title + "  \u00b7  " + summary.subtitle;
        }
        return step.toString();
    }

    private void updateStepListHeight(List<MacroStep> steps, LinearLayout stepsList) {
        if (stepsList == null || !(stepsList.getParent() instanceof ScrollView)) {
            return;
        }
        if (Boolean.TRUE.equals(stepsList.getTag())) {
            return;
        }
        ScrollView scrollView = (ScrollView) stepsList.getParent();
        ViewGroup.LayoutParams params = scrollView.getLayoutParams();
        if (params == null) {
            return;
        }
        params.height = stepListHeight(steps);
        scrollView.setLayoutParams(params);
    }

    private int stepListHeight(List<MacroStep> steps) {
        int count = steps == null ? 0 : steps.size();
        int visibleRows = Math.max(1, Math.min(4, count));
        if (count == 0) {
            return dp(54);
        }
        int heightDp = 8;
        for (int i = 0; i < visibleRows; i++) {
            MacroStep step = steps.get(i);
            boolean gamepadSequence = MacroStep.TYPE_GAMEPAD.equals(step.type)
                    && step.value != null && step.value.startsWith("seq:");
            heightDp += gamepadSequence ? 80 : 52;
            if (gamepadSequence && i < count - 1) {
                heightDp += 1;
            }
        }
        return dp(heightDp);
    }

    private void showAction(String message) {
        if (statusText != null) {
            statusText.setText(productStatusMessage(message));
        }
    }

    private void showErrorAction(String message) {
        String visible = message == null || message.trim().length() == 0
                ? uiString(R.string.status_updated) : message.trim();
        if (statusText != null) {
            statusText.setText(productStatusMessage(visible));
        }
        Toast.makeText(this, visible, Toast.LENGTH_SHORT).show();
    }

    private void showConfirmationAction(String message) {
        String visible = message == null || message.trim().length() == 0
                ? uiString(R.string.status_updated) : message.trim();
        if (statusText != null) {
            statusText.setText(productStatusMessage(visible));
        }
        Toast.makeText(this, visible, Toast.LENGTH_SHORT).show();
    }

    private void showDebugAction(String message) {
        if (statusText != null) {
            statusText.setText(productStatusMessage(message));
        }
    }

    private String productStatusMessage(String message) {
        if (message == null || message.trim().length() == 0) {
            return uiString(R.string.status_updated);
        }
        String value = message.trim();
        if (value.length() > 48) {
            return value.substring(0, 45) + "...";
        }
        return value;
    }

    private LinearLayout panel() {
        LinearLayout view = new LinearLayout(this);
        HeimdallUi.applyModulePanel(this, view);
        return view;
    }

    private Button actionButton(String label, Runnable action) {
        return HeimdallUi.baseButton(this, label, action);
    }

    private Button toolButton(String label, Runnable action) {
        Button button = actionButton(label, action);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), 0, dp(3), 0);
        button.setLayoutParams(params);
        return button;
    }

    private Button toolIconButton(String label, int iconRes, Runnable action) {
        Button button = actionButton(label, action);
        button.setTextSize(12);
        button.setGravity(Gravity.CENTER);
        button.setCompoundDrawablesWithIntrinsicBounds(iconRes, 0, 0, 0);
        button.setCompoundDrawablePadding(dp(5));
        button.setPadding(dp(8), 0, dp(6), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(2), 0, dp(2), 0);
        button.setLayoutParams(params);
        return button;
    }

    private Button navIconButton(String label, int iconRes, int screen, Runnable action) {
        DockNavButton button = new DockNavButton(this);
        button.setNavDestination(screen, iconRes);
        button.setText(label);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        boolean selected = activeScreen == screen;
        HeimdallUi.applyNavButton(this, button, selected);
        button.setNavIcon(iconRes, selected);
        dockNavButtons.add(button);
        return button;
    }

    private void setTopIcon(Button button, MacroIconRepository.MacroIconOption option,
                            int color, int sizePx, int paddingPx) {
        Drawable icon = option == null ? null : option.load(this);
        if (icon == null) {
            button.setCompoundDrawables(null, null, null, null);
            return;
        }
        icon = icon.mutate();
        if (option.tintable) {
            icon.setTint(color);
        } else {
            icon.clearColorFilter();
        }
        icon.setBounds(0, 0, sizePx, sizePx);
        button.setCompoundDrawables(null, icon, null, null);
        button.setCompoundDrawablePadding(paddingPx);
    }

    private void setLeftIcon(Button button, int iconRes, int color, int sizePx) {
        Drawable icon = getDrawable(iconRes);
        if (icon == null) {
            button.setCompoundDrawables(null, null, null, null);
            return;
        }
        icon = icon.mutate();
        icon.setTint(color);
        icon.setBounds(0, 0, sizePx, sizePx);
        button.setCompoundDrawables(icon, null, null, null);
    }

    private void setLeftIcon(Button button, int iconRes, ColorStateList colors, int sizePx) {
        Drawable icon = getDrawable(iconRes);
        if (icon == null) {
            button.setCompoundDrawables(null, null, null, null);
            return;
        }
        icon = icon.mutate();
        icon.setTintList(colors);
        icon.setBounds(0, 0, sizePx, sizePx);
        button.setCompoundDrawables(icon, null, null, null);
    }

    private Button editorButton(String label, Runnable action) {
        Button button = actionButton(label, action);
        HeimdallUi.applySecondaryButton(this, button);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), dp(4), dp(3), dp(4));
        button.setLayoutParams(params);
        return button;
    }

    private Button pageActionButton(String label, int iconRes, Runnable action) {
        Button button = actionButton(label, action);
        HeimdallUi.applySecondaryButton(this, button);
        button.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        button.setGravity(Gravity.CENTER);
        button.setCompoundDrawablePadding(dp(6));
        setLeftIcon(button, iconRes, HeimdallUi.textColor(this), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), dp(2), dp(3), dp(2));
        button.setLayoutParams(params);
        return button;
    }

    private LinearLayout inlineEditorCard(LinearLayout parent, String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuPanel(this, 10)
                : HeimdallUi.insetPanel(this, 10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(6), 0, dp(10));
        parent.addView(card, params);

        TextView titleView = text(title, 13, PRIMARY, true);
        card.addView(titleView, new LinearLayout.LayoutParams(-1, dp(26)));
        return card;
    }

    private EditText inlineEditText(String value, String hint) {
        EditText input = settingsEditText(value);
        input.setHint(hint);
        input.setHintTextColor(HeimdallUi.mutedTextColor(this));
        return input;
    }

    private void styleCheckBox(CheckBox checkBox) {
        checkBox.setTextColor(HeimdallUi.textColor(this));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            int checked = HeimdallUi.accent(this);
            int unchecked = HeimdallUi.componentColors(this).controlUnchecked;
            checkBox.setButtonTintList(new ColorStateList(
                    new int[][]{
                            new int[]{android.R.attr.state_checked},
                            new int[]{}
                    },
                    new int[]{checked, unchecked}));
        }
    }

    private LinearLayout.LayoutParams blockParams(int heightDp, int topDp, int bottomDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(heightDp));
        params.setMargins(0, dp(topDp), 0, dp(bottomDp));
        return params;
    }

    private Button settingsMenuButton(String title, String subtitle, Runnable action) {
        Button button = actionButton(title + "\n" + subtitle, action);
        button.setTextSize(13);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        button.setTextColor(HeimdallUi.textColor(this));
        HeimdallUi.applySecondaryButton(this, button);
        button.setPadding(dp(12), 0, dp(12), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(58));
        params.setMargins(0, dp(5), 0, dp(5));
        button.setLayoutParams(params);
        return button;
    }

    private void dismissDialog(AlertDialog[] holder) {
        if (holder != null && holder.length > 0 && holder[0] != null && holder[0].isShowing()) {
            holder[0].dismiss();
        }
    }

    private Button gridCloseButton(Runnable action) {
        Button button = actionButton("\u00d7", action);
        button.setTextSize(16);
        button.setTextColor(HeimdallUi.textColor(this));
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        HeimdallUi.applySecondaryButton(this, button);
        button.setPadding(0, 0, 0, 0);
        return button;
    }

    private Button compactButton(String label, Runnable action) {
        Button button = actionButton(label, action);
        button.setTextColor(HeimdallUi.textColor(this));
        button.setTextSize(11);
        HeimdallUi.applySecondaryButton(this, button);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(58), dp(48));
        params.setMargins(dp(3), dp(4), 0, dp(4));
        button.setLayoutParams(params);
        return button;
    }

    private LinearLayout listActionRow(String label, Runnable openAction, Runnable editAction) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        Button open = new Button(this);
        open.setAllCaps(false);
        open.setText(label);
        open.setTextSize(13);
        open.setTextColor(HeimdallUi.textColor(this));
        open.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        open.setBackground(HeimdallUi.isFreyaFamily(this)
                ? HeimdallUi.cncMenuControl(this, 8, false, false)
                : HeimdallUi.surfacePanel(this, 8));
        open.setMinHeight(0);
        open.setMinWidth(0);
        open.setPadding(dp(10), 0, dp(8), 0);
        open.setOnClickListener(v -> openAction.run());
        DelayedEditLongPressGesture editGesture =
                new DelayedEditLongPressGesture(open, editAction);
        open.setLongClickable(false);
        open.setOnTouchListener((view, event) -> editGesture.onTouchEvent(event));
        row.addView(open, new LinearLayout.LayoutParams(0, dp(52), 1));
        return row;
    }

    private ImageButton iconButton(int iconRes, String description, boolean danger, Runnable action) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(iconRes);
        int iconColor = danger
                ? HeimdallUi.semanticColor(this, HeimdallUi.SEMANTIC_ERROR)
                : HeimdallUi.textColor(this);
        button.setColorFilter(iconColor);
        if (HeimdallUi.isFreyaFamily(this)) {
            button.setBackground(HeimdallUi.cncMenuControl(this, 8, false, false));
        } else {
            button.setBackground(danger
                    ? rounded(DANGER_BG, DANGER, 8)
                    : HeimdallUi.surfacePanel(this, 8));
        }
        button.setContentDescription(description);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            button.setTooltipText(description);
        }
        button.setScaleType(ImageButton.ScaleType.CENTER);
        button.setPadding(dp(16), dp(16), dp(16), dp(16));
        button.setMinimumWidth(dp(48));
        button.setMinimumHeight(dp(48));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private LinearLayout.LayoutParams iconButtonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(48), dp(52));
        params.setMargins(dp(3), 0, 0, 0);
        return params;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        return HeimdallUi.text(this, value, sp, color, bold);
    }

    private int dp(int value) {
        return HeimdallUi.dp(this, value);
    }

    private GradientDrawable rounded(int color, int strokeColor, int radiusDp) {
        return HeimdallUi.rounded(this, color, strokeColor, radiusDp);
    }

    private final class TouchPadView extends View {
        private static final int LINUX_BTN_LEFT = 272;
        private static final int LINUX_BTN_RIGHT = 273;
        private static final int LINUX_BTN_MIDDLE = 274;
        private static final long VIRTUAL_MOUSE_TAP_PULSE_MS = 32L;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path surfaceClip = new Path();
        private float x = -1;
        private float y = -1;
        private float lastX = -1;
        private float lastY = -1;
        private float originX = -1;
        private float originY = -1;
        private float currentStickX;
        private float currentStickY;
        private float shizukuSmoothedDx;
        private float shizukuSmoothedDy;
        private float drawnSurfaceRadius;
        private float surfacePressProgress;
        private long lastDispatchTime;
        private boolean relativeMouseErrorShown;
        private InputBridge.NativeStickRoute relativeMouseRoute =
                InputBridge.NativeStickRoute.UNAVAILABLE;
        private long touchDragGestureToken;
        private boolean touchDragStarted;
        private boolean touchDragAcceptingMoves;
        private boolean touchDragErrorShown;
        private InputBridge.Callback touchDragCallback;
        private boolean rightStickGestureStarted;
        private boolean rightStickGestureActive;
        private boolean rightStickErrorShown;
        private InputBridge.NativeStickRoute rightStickRoute =
                InputBridge.NativeStickRoute.UNAVAILABLE;
        private ValueAnimator surfacePressAnimator;
        private int virtualMouseButton;
        private int virtualMouseButtonPointerId = -1;
        private int virtualMouseMotionPointerId = -1;
        private final int virtualMouseTouchSlop;
        private final int virtualMouseDoubleTapSlop;
        private final int virtualMouseDoubleTapTimeoutMs;
        private float virtualMouseLastX;
        private float virtualMouseLastY;
        private float virtualMouseGestureDownX;
        private float virtualMouseGestureDownY;
        private boolean virtualMouseTapCandidate;
        private boolean virtualMouseSecondTapCandidate;
        private boolean virtualMouseGestureLeftButtonDown;
        private boolean virtualMouseTapPulseDown;
        private VirtualMouseDispatcher virtualMouseTapPulseDispatcher;
        private long virtualMouseLastTapUpTime;
        private float virtualMouseLastTapX;
        private float virtualMouseLastTapY;
        private float virtualMouseScrollLastY;
        private float virtualMouseScrollAccumulator;
        private boolean virtualMouseScrolling;
        private boolean virtualMouseTwoFingerTapCandidate;
        private int virtualMouseTwoFingerPointerIdA = -1;
        private int virtualMouseTwoFingerPointerIdB = -1;
        private float virtualMouseTwoFingerStartAX;
        private float virtualMouseTwoFingerStartAY;
        private float virtualMouseTwoFingerStartBX;
        private float virtualMouseTwoFingerStartBY;
        private boolean virtualMouseThreeFingerGestureActive;
        private boolean virtualMouseThreeFingerTapCandidate;
        private final int[] virtualMouseThreeFingerPointerIds = {-1, -1, -1};
        private final float[] virtualMouseThreeFingerStartX = new float[3];
        private final float[] virtualMouseThreeFingerStartY = new float[3];
        private float virtualMouseLeftPressProgress;
        private float virtualMouseRightPressProgress;
        private float virtualMouseFeedbackLastX = -1f;
        private float virtualMouseFeedbackLastY = -1f;
        private boolean virtualMouseFeedbackButtonsVisible;
        private ValueAnimator virtualMouseLeftPressAnimator;
        private ValueAnimator virtualMouseRightPressAnimator;
        private final View virtualMouseFeedbackView = new View(AssistantActivity.this) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(
                        TouchpadSettings.normalizeMode(touchpadSettings.mode))
                        && !HeimdallUi.isFreyaFamily(AssistantActivity.this)) {
                    drawVirtualMouseFeedback(canvas);
                }
            }
        };
        private final Runnable relativeMouseNeutralReset = new Runnable() {
            @Override
            public void run() {
                emitRelativeMouseStick(0f, 0f);
                invalidate();
            }
        };
        private final Runnable rightStickKeepAlive = new Runnable() {
            @Override
            public void run() {
                if (!rightStickGestureActive
                        || rightStickRoute != InputBridge.NativeStickRoute.THOR_DIRECT) return;
                if (emitRightStick(currentStickX, currentStickY, false)) {
                    uiHandler.postDelayed(this, 200L);
                } else {
                    rightStickGestureActive = false;
                    clearUnavailableGestureVisual();
                }
            }
        };
        private final Runnable virtualMouseTapPulseUp =
                this::finishVirtualMouseTapPulse;

        TouchPadView(Activity activity) {
            super(activity);
            ViewConfiguration viewConfiguration = ViewConfiguration.get(activity);
            virtualMouseTouchSlop = viewConfiguration.getScaledTouchSlop();
            virtualMouseDoubleTapSlop = viewConfiguration.getScaledDoubleTapSlop();
            virtualMouseDoubleTapTimeoutMs = ViewConfiguration.getDoubleTapTimeout();
            if (HeimdallUi.isFreyaFamily(AssistantActivity.this)) {
                setBackground(null);
            } else {
                ThemePalette palette = HeimdallUi.resolvedTheme(
                        AssistantActivity.this).palette;
                setBackground(HeimdallUi.glass(AssistantActivity.this,
                        HeimdallUi.withAlpha(palette.surfaceControl, 0x55),
                        HeimdallUi.withAlpha(palette.surfaceInset, 0x77),
                        0x00000000, 0x00000000,
                        HeimdallUi.RADIUS_MODULE, 0));
            }
            virtualMouseFeedbackView.setClickable(false);
            virtualMouseFeedbackView.setFocusable(false);
            virtualMouseFeedbackView.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            applySystemGestureExclusion(this);
            requestAdvancedInputPreparation();
        }

        View virtualMouseFeedbackView() {
            return virtualMouseFeedbackView;
        }

        private void requestAdvancedInputPreparation() {
            String mode = TouchpadSettings.normalizeMode(touchpadSettings.mode);
            if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)
                    && ThorDirectController.isReady(AssistantActivity.this)) {
                ensureVirtualMouseDispatcher(false);
                return;
            }
            boolean shizukuControllerMode = (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)
                    || TouchpadSettings.MODE_RIGHT_STICK.equals(mode))
                    && InputBridge.advancedControlsEnabled(AssistantActivity.this);
            if (((TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(mode)
                    && !ThorDirectController.isReady(AssistantActivity.this))
                    || TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)
                    || shizukuControllerMode)
                    && InputBridge.advancedControlsEnabled(AssistantActivity.this)
                    && ShizukuNativeController.isPermissionGranted()) {
                ShizukuNativeController.requestServiceBinding(AssistantActivity.this);
                if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)) {
                    ensureVirtualMouseDispatcher(false);
                }
            }
        }

        private boolean shizukuControllerServicePrepared() {
            if (!InputBridge.advancedControlsEnabled(AssistantActivity.this)) {
                return true;
            }
            if (ShizukuNativeController.isServiceBound()) {
                return true;
            }
            boolean bindingRequested = ShizukuNativeController.requestServiceBinding(
                    AssistantActivity.this);
            if (bindingRequested && ShizukuNativeController.isServiceBinding()) {
                showAction(uiString(R.string.shizuku_controller_preparing));
            } else if (!ShizukuNativeController.isServiceBound()) {
                showErrorAction(uiString(R.string.shizuku_controller_route_required));
            }
            return ShizukuNativeController.isServiceBound();
        }

        private InputBridge.NativeStickRoute prepareNativeStickRoute(
                boolean allowAppDirect) {
            InputBridge.NativeStickRoute route = InputBridge.nativeStickRoute(
                    AssistantActivity.this, allowAppDirect);
            if (route == InputBridge.NativeStickRoute.UNAVAILABLE) {
                if (InputBridge.advancedControlsEnabled(AssistantActivity.this)
                        && ShizukuNativeController.isPermissionGranted()) {
                    shizukuControllerServicePrepared();
                } else {
                    showErrorAction(uiString(R.string.native_stick_route_required));
                }
            }
            return route;
        }

        @Override
        public void invalidate() {
            DebugPerformanceDiagnostics.countInvalidate("Touch surface");
            super.invalidate();
        }

        @Override
        public void requestLayout() {
            DebugPerformanceDiagnostics.countRequestLayout("Touch surface");
            super.requestLayout();
        }

        void recenterFromActivity() {
            String mode = TouchpadSettings.normalizeMode(touchpadSettings.mode);
            if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)) {
                cancelRelativeMousePulse(true);
                relativeMouseRoute = InputBridge.NativeStickRoute.UNAVAILABLE;
            } else if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)) {
                if (virtualMouseDispatcher != null) {
                    releaseAllVirtualMouseButtons(virtualMouseDispatcher);
                }
                clearVirtualMouseGesture();
            } else if (TouchpadSettings.MODE_RIGHT_STICK.equals(mode)) {
                uiHandler.removeCallbacks(rightStickKeepAlive);
                if (rightStickRoute != InputBridge.NativeStickRoute.UNAVAILABLE) {
                    recenterRightStick(false);
                }
                rightStickRoute = InputBridge.NativeStickRoute.UNAVAILABLE;
            } else {
                cancelTouchDragGesture(mode);
            }
            rightStickGestureStarted = false;
            rightStickGestureActive = false;
            currentStickX = 0f;
            currentStickY = 0f;
            x = -1;
            y = -1;
            lastX = -1;
            lastY = -1;
            originX = -1;
            originY = -1;
            shizukuSmoothedDx = 0f;
            shizukuSmoothedDy = 0f;
            resetSurfacePressFeedback();
            invalidate();
        }

        private void setSurfacePressed(boolean pressed) {
            float target = pressed ? 1f : 0f;
            if (surfacePressAnimator != null) {
                surfacePressAnimator.cancel();
                surfacePressAnimator = null;
            }
            if (!shouldAnimateUi() || Math.abs(surfacePressProgress - target) < 0.001f) {
                surfacePressProgress = target;
                invalidate();
                return;
            }
            ValueAnimator animator = ValueAnimator.ofFloat(surfacePressProgress, target);
            surfacePressAnimator = animator;
            animator.setDuration(pressed
                    ? TOUCH_SURFACE_PRESS_IN_MS : TOUCH_SURFACE_PRESS_OUT_MS);
            animator.setInterpolator(UI_EASE_OUT);
            animator.addUpdateListener(valueAnimator -> {
                surfacePressProgress = (float) valueAnimator.getAnimatedValue();
                invalidate();
            });
            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (surfacePressAnimator == animation) {
                        surfacePressAnimator = null;
                    }
                }
            });
            animator.start();
        }

        private void resetSurfacePressFeedback() {
            if (surfacePressAnimator != null) {
                surfacePressAnimator.cancel();
                surfacePressAnimator = null;
            }
            surfacePressProgress = 0f;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            DebugPerformanceDiagnostics.countDraw("Touch surface");
            super.onDraw(canvas);
            drawnSurfaceRadius = dp(HeimdallUi.INPUT_SURFACE_RADIUS);
            int surfaceInset = dp(HeimdallUi.INPUT_SURFACE_INSET);
            rect.set(surfaceInset, surfaceInset,
                    getWidth() - surfaceInset, getHeight() - surfaceInset);
            String mode = TouchpadSettings.normalizeMode(touchpadSettings.mode);
            boolean rightStickMode = TouchpadSettings.MODE_RIGHT_STICK.equals(mode);
            boolean shizukuTouchMode = TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(mode);
            boolean relativeMouseMode =
                    TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode);
            boolean virtualMouseMode = TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode);

            if (DebugPerformanceDiagnostics.isFlatUi()) {
                drawFlatControlSurface(canvas, rightStickMode, virtualMouseMode);
                if (virtualMouseMode) {
                    drawVirtualMouseControls(canvas);
                }
                return;
            }

            drawControlSurface(canvas, rightStickMode, shizukuTouchMode,
                    virtualMouseMode, !virtualMouseMode);

            if (rightStickMode) {
                drawRightStick(canvas);
            } else if (virtualMouseMode) {
                drawVirtualMouseControls(canvas);
            } else if (relativeMouseMode) {
                drawPrecisionAimReticle(canvas);
            } else {
                drawTouchPadDot(canvas);
            }
        }

        private void drawFlatControlSurface(Canvas canvas, boolean rightStickMode,
                boolean virtualMouseMode) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF202A34);
            canvas.drawRect(rect, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(0xFF6E7E8E);
            canvas.drawRect(rect, paint);
            if (!virtualMouseMode) {
                float centerX = rightStickMode ? stickCenterX() : rect.centerX();
                float centerY = rightStickMode ? stickCenterY() : rect.centerY();
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF9AA8B8);
                canvas.drawCircle(centerX, centerY, dp(4), paint);
            }
            if (x >= 0f && y >= 0f) {
                paint.setColor(HeimdallUi.accent(AssistantActivity.this));
                canvas.drawCircle(x, y, dp(rightStickMode ? 22 : 12), paint);
            }
        }

        private void drawPrecisionAimReticle(Canvas canvas) {
            float centerX = rect.centerX();
            float centerY = rect.centerY();
            float radius = dp(24);
            float gap = dp(7);
            float arm = dp(34);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(x >= 0 ? 2 : 1));
            ThemeComponentColors colors = HeimdallUi.componentColors(AssistantActivity.this);
            paint.setColor(x >= 0
                    ? colors.precisionReticleOuterActive
                    : colors.precisionReticleOuterIdle);
            canvas.drawCircle(centerX, centerY, radius, paint);
            paint.setColor(x >= 0
                    ? colors.precisionReticleInnerActive
                    : colors.precisionReticleInnerIdle);
            canvas.drawCircle(centerX, centerY, dp(5), paint);
            canvas.drawLine(centerX - arm, centerY, centerX - gap, centerY, paint);
            canvas.drawLine(centerX + gap, centerY, centerX + arm, centerY, paint);
            canvas.drawLine(centerX, centerY - arm, centerX, centerY - gap, paint);
            canvas.drawLine(centerX, centerY + gap, centerX, centerY + arm, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(colors.precisionReticleCenter);
            canvas.drawCircle(centerX, centerY, dp(2), paint);
            if (x >= 0 && y >= 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1));
                paint.setColor(scaleColorAlpha(
                        HeimdallUi.activeInput(AssistantActivity.this), 0.6f));
                canvas.drawCircle(x, y, dp(12), paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(scaleColorAlpha(
                        HeimdallUi.activeInput(AssistantActivity.this), 0.8f));
                canvas.drawCircle(x, y, dp(3), paint);
            }
            paint.setStrokeCap(Paint.Cap.BUTT);
        }

        private void drawControlSurface(Canvas canvas, boolean rightStickMode,
                boolean shizukuTouchMode, boolean virtualMouseMode,
                boolean showFocusCorners) {
            float pressProgress = virtualMouseMode
                    ? 0f : clampFloat(surfacePressProgress, 0f, 1f);
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            if (freya) {
                drawnSurfaceRadius = TouchSurfaceMarks.drawCncFrame(AssistantActivity.this,
                        canvas, paint, rect, dp(HeimdallUi.RADIUS_MODULE), 1f);
            }
            float radius = surfaceRadius();
            paint.setStyle(Paint.Style.FILL);
            ThemeComponentColors colors =
                    HeimdallUi.componentColors(AssistantActivity.this);
            int top = blendColor(colors.inputFaceIdleTop,
                    colors.inputFaceActiveTop, pressProgress);
            int bottom = blendColor(colors.inputFaceIdleBottom,
                    colors.inputFaceActiveBottom, pressProgress);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    top, bottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, radius, radius, paint);
            paint.setShader(null);

            drawSurfaceDepth(canvas, pressProgress);
            drawControlTexture(canvas, rightStickMode, shizukuTouchMode,
                    virtualMouseMode);
            if (!virtualMouseMode) {
                drawSurfaceGlow(canvas, pressProgress);
            }
            if (showFocusCorners) {
                drawFocusCorners(canvas, pressProgress);
            }
        }

        private float surfaceRadius() {
            return drawnSurfaceRadius > 0f
                    ? drawnSurfaceRadius : dp(HeimdallUi.INPUT_SURFACE_RADIUS);
        }

        private void drawSurfaceDepth(Canvas canvas, float pressProgress) {
            float radius = Math.max(rect.width(), rect.height()) * 0.72f;
            paint.setStyle(Paint.Style.FILL);
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            ThemeComponentColors colors = HeimdallUi.componentColors(AssistantActivity.this);
            int idleCenter = colors.inputDepthIdleCenter;
            int activeCenter = colors.inputDepthActiveCenter;
            paint.setShader(new RadialGradient(rect.centerX(), rect.centerY(), radius,
                    new int[]{blendColor(idleCenter, activeCenter, pressProgress),
                            0x00000000, colors.inputDepthOuter},
                    new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            float corner = surfaceRadius();
            canvas.drawRoundRect(rect, corner, corner, paint);
            paint.setShader(null);
        }

        private void drawSurfaceGlow(Canvas canvas, float pressProgress) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            if (freya) {
                if (pressProgress <= 0.001f) {
                    return;
                }
                float glowWidth = dp(4);
                RectF glow = new RectF(rect);
                glow.inset(glowWidth / 2f, glowWidth / 2f);
                paint.setStrokeWidth(glowWidth);
                paint.setColor(scaleColorAlpha(
                        HeimdallUi.activeInput(AssistantActivity.this),
                        pressProgress * (0x55 / 255f)));
                float glowRadius = Math.max(0f,
                        surfaceRadius() - glowWidth / 2f);
                canvas.drawRoundRect(glow, glowRadius, glowRadius, paint);

                RectF edge = new RectF(rect);
                edge.inset(dp(1) / 2f, dp(1) / 2f);
                paint.setStrokeWidth(dp(1));
                paint.setColor(blendColor(0x84657078,
                        scaleColorAlpha(HeimdallUi.activeInput(AssistantActivity.this),
                                0xD8 / 255f), pressProgress));
                canvas.drawRoundRect(edge,
                        Math.max(0f, surfaceRadius() - dp(1) / 2f),
                        Math.max(0f, surfaceRadius() - dp(1) / 2f),
                        paint);
                return;
            }
            float wideStroke = lerp(dp(7) / 2f, dp(5), pressProgress);
            RectF glowRect = new RectF(rect);
            glowRect.inset(wideStroke / 2f, wideStroke / 2f);
            paint.setStrokeWidth(wideStroke);
            paint.setColor(blendColor(
                    HeimdallUi.inputGlow(AssistantActivity.this, false),
                    HeimdallUi.inputGlow(AssistantActivity.this, true),
                    pressProgress));
            float glowRadius = Math.max(0f,
                    surfaceRadius() - wideStroke / 2f);
            canvas.drawRoundRect(glowRect, glowRadius, glowRadius, paint);

            float hairline = dp(1);
            RectF edgeRect = new RectF(rect);
            edgeRect.inset(hairline / 2f, hairline / 2f);
            paint.setStrokeWidth(hairline);
            paint.setColor(blendColor(
                    HeimdallUi.inputEdge(AssistantActivity.this, false),
                    HeimdallUi.inputEdge(AssistantActivity.this, true),
                    pressProgress));
            float edgeRadius = Math.max(0f,
                    surfaceRadius() - hairline / 2f);
            canvas.drawRoundRect(edgeRect, edgeRadius, edgeRadius, paint);
            paint.setShader(null);
        }

        private void drawFreyaVirtualMouseOuterEdge(Canvas canvas) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            float hairline = dp(1);
            RectF edge = new RectF(rect);
            edge.inset(hairline / 2f, hairline / 2f);
            paint.setStrokeWidth(hairline);
            paint.setColor(0x80616B72);
            float radius = Math.max(0f, surfaceRadius() - hairline / 2f);
            canvas.drawRoundRect(edge, radius, radius, paint);
        }

        private void drawFocusCorners(Canvas canvas, float pressProgress) {
            ThemeComponentColors colors = HeimdallUi.componentColors(AssistantActivity.this);
            int color = blendColor(colors.inputFocusCornerIdle, colors.inputFocusCornerActive,
                    pressProgress);
            TouchSurfaceMarks.drawCorners(AssistantActivity.this, canvas, paint, rect,
                    pressProgress, 1f, color);
        }

        private void drawControlTexture(Canvas canvas, boolean rightStickMode,
                boolean shizukuTouchMode, boolean virtualMouseMode) {
            canvas.save();
            surfaceClip.reset();
            float radius = surfaceRadius();
            surfaceClip.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.clipPath(surfaceClip);
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            if (virtualMouseMode) {
                canvas.clipRect(rect.left, rect.top, rect.right,
                        virtualMouseButtonTop());
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f);
            paint.setColor(freya && virtualMouseMode
                    ? 0x16818B91 : HeimdallUi.inputTexture(AssistantActivity.this));
            int step = dp(14);
            for (int xLine = -getHeight(); xLine < getWidth(); xLine += step) {
                canvas.drawLine(xLine, rect.bottom, xLine + getHeight(), rect.top, paint);
            }
            paint.setColor(virtualMouseMode && freya
                    ? 0x106E787E
                    : HeimdallUi.inputTextureAlt(AssistantActivity.this));
            int offset = dp(7);
            for (int xLine = -getHeight() + offset; xLine < getWidth(); xLine += step) {
                canvas.drawLine(xLine, rect.top, xLine + getHeight(), rect.bottom, paint);
            }
            canvas.restore();
        }

        private void drawTouchPadDot(Canvas canvas) {
            if (x < 0 || y < 0) {
                drawInputCenterPoint(canvas);
                return;
            }
            paint.setStyle(Paint.Style.FILL);
            ThemeComponentColors colors = HeimdallUi.componentColors(AssistantActivity.this);
            paint.setColor(colors.touchPointHalo);
            canvas.drawCircle(x, y, dp(44), paint);
            paint.setColor(colors.touchPointCore);
            canvas.drawCircle(x, y, dp(18), paint);
            paint.setColor(HeimdallUi.textColor(AssistantActivity.this));
            canvas.drawCircle(x, y, dp(3), paint);
        }

        private void drawInputCenterPoint(Canvas canvas) {
            TouchSurfaceMarks.drawCenter(AssistantActivity.this, canvas, paint, rect, 1f);
        }

        private void drawRightStick(Canvas canvas) {
            float centerX = stickCenterX();
            float centerY = stickCenterY();
            float radius = rightStickRadiusPixels();
            float deadRadius = radius * touchpadSettings.rightStickDeadzone;
            float capX = x >= 0 ? x : centerX;
            float capY = y >= 0 ? y : centerY;
            float dx = capX - centerX;
            float dy = capY - centerY;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            if (distance > radius && distance > 0f) {
                float scale = radius / distance;
                capX = centerX + dx * scale;
                capY = centerY + dy * scale;
            }

            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            boolean active = x >= 0 && y >= 0;
            ThemeGlassColors glass = freya
                    ? null : HeimdallUi.glassColors(AssistantActivity.this);

            if (freya) {
                paint.setShader(null);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x1E000000);
                canvas.drawCircle(centerX, centerY + dp(2), radius + dp(2), paint);
                paint.setShader(new RadialGradient(centerX - radius * 0.18f,
                        centerY - radius * 0.20f, radius * 1.15f,
                        new int[]{0xFFD4D9DC, 0xFF8F999F, 0xFF4E5961},
                        new float[]{0f, 0.70f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(centerX, centerY, radius + dp(1), paint);
                paint.setShader(null);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(
                    freya ? centerX - radius * 0.16f : centerX,
                    freya ? centerY - radius * 0.18f : centerY,
                    freya ? radius * 1.22f : radius,
                    freya
                            ? new int[]{0xFF747F87, 0xFF4B545B, 0xFF2A3136}
                            : glass.rightStickWell,
                    new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(centerX, centerY, radius, paint);
            paint.setShader(null);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(freya ? dp(1) : dp(1));
            if (freya) {
                paint.setShader(new LinearGradient(centerX - radius, centerY - radius,
                        centerX + radius, centerY + radius,
                        new int[]{0xE8FFFFFF, 0x9AAAB3B9, 0x88434C54},
                        new float[]{0f, 0.54f, 1f}, Shader.TileMode.CLAMP));
            } else {
                paint.setColor(glass.rightStickWellEdge);
            }
            canvas.drawCircle(centerX, centerY, radius, paint);
            paint.setShader(null);
            if (freya) {
                paint.setStrokeWidth(dp(1));
                paint.setColor(0x4CFFFFFF);
                canvas.drawCircle(centerX, centerY, radius * 0.78f, paint);
            }
            paint.setStrokeWidth(dp(1));
            paint.setColor(freya ? 0x668D989F : glass.rightStickDeadZone);
            canvas.drawCircle(centerX, centerY, deadRadius, paint);

            paint.setStrokeWidth(dp(2));
            paint.setColor(freya
                    ? (active ? scaleColorAlpha(
                            HeimdallUi.activeInput(AssistantActivity.this), 0xB8 / 255f)
                            : 0x4079858D)
                    : (active ? scaleColorAlpha(
                            HeimdallUi.activeInput(AssistantActivity.this), 0xB8 / 255f)
                            : glass.rightStickTrailIdle));
            if (active) {
                canvas.drawLine(centerX, centerY, capX, capY, paint);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(freya ? 0x3D000000 : 0x66000000);
            canvas.drawCircle(capX, capY + dp(3), dp(34), paint);
            paint.setShader(new RadialGradient(capX - dp(10), capY - dp(12), dp(42),
                    freya
                            ? new int[]{0xFF838E96, 0xFF434B52, 0xFF20262B}
                            : glass.rightStickCap,
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(capX, capY, dp(31), paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(freya ? dp(2) : dp(1));
            if (freya && !active) {
                paint.setShader(new LinearGradient(capX - dp(31), capY - dp(31),
                        capX + dp(31), capY + dp(31),
                        new int[]{0xE6FFFFFF, 0xAA9AA5AD, 0x88515B63},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            } else {
                paint.setColor(freya
                        ? scaleColorAlpha(HeimdallUi.activeInput(AssistantActivity.this),
                                0xD8 / 255f)
                        : (active ? glass.rightStickCapActiveEdge
                                : glass.rightStickCapIdleEdge));
            }
            canvas.drawCircle(capX, capY, dp(31), paint);
            paint.setShader(null);

        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            x = event.getX();
            y = event.getY();
            int action = event.getActionMasked();
            String mode = TouchpadSettings.normalizeMode(touchpadSettings.mode);
            boolean virtualMouseMode = TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode);
            if (virtualMouseMode && action == MotionEvent.ACTION_DOWN) {
                resetSurfacePressFeedback();
            } else if (!virtualMouseMode && action == MotionEvent.ACTION_DOWN) {
                setSurfacePressed(true);
            } else if (!virtualMouseMode
                    && (action == MotionEvent.ACTION_UP
                            || action == MotionEvent.ACTION_CANCEL)) {
                setSurfacePressed(false);
            }
            boolean shizukuTouchMode = TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(mode);
            if (TouchpadSettings.MODE_RIGHT_STICK.equals(mode)) {
                return handleRightStickTouch(event);
            }
            if (virtualMouseMode) {
                return handleVirtualMouseTouch(event);
            }
            if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)) {
                return handleRelativeMouseTouch(event);
            }
            if (!TouchpadSettings.MODE_TOUCH_DRAG.equals(mode) && !shizukuTouchMode) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            showErrorAction(uiString(R.string.touchpad_mode_route_unavailable,
                            localizedTouchpadModeLabel(touchpadSettings.mode)));
                }
                if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    x = -1;
                    y = -1;
                    lastX = -1;
                    lastY = -1;
                }
                invalidate();
                return true;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                updateTargetDisplayInfo();
                lastX = x;
                lastY = y;
                originX = x;
                originY = y;
                lastDispatchTime = 0;
                shizukuSmoothedDx = 0f;
                shizukuSmoothedDy = 0f;
                long gestureToken = ++touchDragGestureToken;
                touchDragErrorShown = false;
                touchDragCallback = createTouchDragCallback(gestureToken);
                boolean started;
                if (shizukuTouchMode) {
                    started = InputBridge.startShizukuTouchpadDrag(AssistantActivity.this,
                            targetDisplayId, targetDisplayWidth, targetDisplayHeight,
                            touchpadSettings.anchorX, touchpadSettings.anchorY, touchDragCallback);
                } else {
                    started = InputBridge.startTouchpadDrag(AssistantActivity.this,
                            targetDisplayId, targetDisplayWidth, targetDisplayHeight,
                            touchpadSettings.anchorX, touchpadSettings.anchorY, touchDragCallback);
                }
                touchDragStarted = started;
                touchDragAcceptingMoves = started;
                if (!started) {
                    clearUnavailableGestureVisual();
                }
                invalidate();
                return true;
            }

            if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                if (!touchDragAcceptingMoves) {
                    x = -1f;
                    y = -1f;
                    return true;
                }
                long now = event.getEventTime();
                float dx = x - lastX;
                float dy = y - lastY;
                if (shizukuTouchMode) {
                    if (Math.abs(dx) >= touchpadSettings.shizukuTouchMinDelta
                            || Math.abs(dy) >= touchpadSettings.shizukuTouchMinDelta) {
                        float outDx = transformShizukuTouchDelta(dx, touchpadSettings.shizukuTouchSensitivityX);
                        float outDy = transformShizukuTouchDelta(dy, touchpadSettings.shizukuTouchSensitivityY);
                        float smoothing = clampFloat(touchpadSettings.shizukuTouchSmoothing, 0f, 0.9f);
                        shizukuSmoothedDx = shizukuSmoothedDx * smoothing + outDx * (1f - smoothing);
                        shizukuSmoothedDy = shizukuSmoothedDy * smoothing + outDy * (1f - smoothing);
                        boolean moved = InputBridge.moveShizukuTouchpadDrag(AssistantActivity.this,
                                shizukuSmoothedDx, shizukuSmoothedDy, touchpadSettings.shizukuTouchFrameMs,
                                touchDragCallback);
                        if (!moved) {
                            touchDragAcceptingMoves = false;
                            clearUnavailableGestureVisual();
                        }
                        lastX = x;
                        lastY = y;
                    }
                } else if (now - lastDispatchTime >= touchpadSettings.intervalMs
                        && (Math.abs(dx) >= touchpadSettings.minDelta || Math.abs(dy) >= touchpadSettings.minDelta)) {
                    float scale = touchpadSettings.sensitivity;
                    boolean moved = InputBridge.moveTouchpadDrag(AssistantActivity.this,
                            dx * scale, dy * scale, touchpadSettings.strokeMs, touchDragCallback);
                    if (!moved) {
                        touchDragAcceptingMoves = false;
                        clearUnavailableGestureVisual();
                    }
                    lastDispatchTime = now;
                    lastX = x;
                    lastY = y;
                }
                invalidate();
                return true;
            }

            if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                boolean shouldEndDrag = touchDragStarted;
                InputBridge.Callback callback = touchDragCallback;
                if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    // Leaving the local touch surface is a normal recenter path. Release the
                    // upper-screen drag, but ignore the Accessibility cancellation callback.
                    touchDragGestureToken++;
                }
                touchDragStarted = false;
                touchDragAcceptingMoves = false;
                touchDragCallback = null;
                x = -1;
                y = -1;
                lastX = -1;
                lastY = -1;
                originX = -1;
                originY = -1;
                shizukuSmoothedDx = 0f;
                shizukuSmoothedDy = 0f;
                if (shouldEndDrag && callback != null) {
                    if (shizukuTouchMode) {
                        InputBridge.endShizukuTouchpadDrag(AssistantActivity.this,
                                touchpadSettings.strokeMs, callback);
                    } else {
                        InputBridge.endTouchpadDrag(AssistantActivity.this,
                                touchpadSettings.strokeMs, callback);
                    }
                }
            }
            invalidate();
            return true;
        }

        private InputBridge.Callback createTouchDragCallback(long gestureToken) {
            return new InputBridge.Callback() {
                @Override
                public void onStatus(String message) {
                    uiHandler.post(() -> {
                        if (gestureToken == touchDragGestureToken) {
                            inputStatusCallback.onStatus(message);
                        }
                    });
                }

                @Override
                public void onError(String message) {
                    uiHandler.post(() -> {
                        if (gestureToken != touchDragGestureToken) {
                            return;
                        }
                        touchDragAcceptingMoves = false;
                        clearUnavailableGestureVisual();
                        if (!touchDragErrorShown) {
                            touchDragErrorShown = true;
                            inputStatusCallback.onError(message);
                        }
                    });
                }

                @Override
                public void onGestureCancelled() {
                    uiHandler.post(() -> {
                        if (gestureToken != touchDragGestureToken) {
                            return;
                        }
                        touchDragAcceptingMoves = false;
                        clearUnavailableGestureVisual();
                    });
                }
            };
        }

        private void cancelTouchDragGesture(String mode) {
            boolean shouldCancel = touchDragStarted;
            InputBridge.Callback callback = touchDragCallback;
            touchDragGestureToken++;
            touchDragStarted = false;
            touchDragAcceptingMoves = false;
            touchDragCallback = null;
            if (!shouldCancel) {
                return;
            }
            if (TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(mode)) {
                InputBridge.cancelShizukuTouchpadDrag(AssistantActivity.this);
            } else if (callback != null) {
                InputBridge.endTouchpadDrag(AssistantActivity.this,
                        touchpadSettings.strokeMs, callback);
            }
        }

        private void clearUnavailableGestureVisual() {
            currentStickX = 0f;
            currentStickY = 0f;
            x = -1f;
            y = -1f;
            lastX = -1f;
            lastY = -1f;
            originX = -1f;
            originY = -1f;
            setSurfacePressed(false);
            invalidate();
        }

        private float transformShizukuTouchDelta(float delta, float sensitivity) {
            float sign = Math.signum(delta);
            float normalized = Math.abs(delta) / 24f;
            float curved = (float) Math.pow(normalized, touchpadSettings.shizukuTouchCurve) * 24f;
            return sign * curved * sensitivity;
        }

        private void drawVirtualMouseControls(Canvas canvas) {
            float buttonTop = virtualMouseButtonTop();
            float middle = rect.centerX();
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            ThemeGlassColors glass = freya
                    ? null : HeimdallUi.glassColors(AssistantActivity.this);

            if (!virtualMouseUsesButtonStrip()) {
                if (freya) {
                    drawFreyaVirtualMouseOuterEdge(canvas);
                } else {
                    drawSurfaceGlow(canvas, 0f);
                }
                if (freya && virtualMouseMotionPointerId >= 0 && x >= 0f && y >= 0f
                        && y < buttonTop) {
                    drawVirtualMouseTouchPoint(canvas);
                }
                return;
            }

            canvas.save();
            surfaceClip.reset();
            float radius = surfaceRadius();
            surfaceClip.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.clipPath(surfaceClip);

            paint.setStyle(Paint.Style.FILL);
            if (freya) {
                paint.setShader(new LinearGradient(0f, buttonTop, 0f, rect.bottom,
                        0xFF59636A, 0xFF485259, Shader.TileMode.CLAMP));
            } else {
                paint.setShader(new LinearGradient(0f, buttonTop, 0f, rect.bottom,
                        glass.virtualMouseStrip,
                        new float[]{0f, 0.46f, 1f}, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(rect.left, buttonTop, rect.right, rect.bottom, paint);
            paint.setShader(null);

            if (freya) {
                drawVirtualMousePressedState(canvas,
                        new RectF(rect.left, buttonTop, middle, rect.bottom),
                        virtualMouseLeftPressProgress, true);
                drawVirtualMousePressedState(canvas,
                        new RectF(middle, buttonTop, rect.right, rect.bottom),
                        virtualMouseRightPressProgress, true);
            }

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(freya ? 0xB04D575E : glass.virtualMouseStripEdge);
            canvas.drawLine(rect.left, buttonTop, rect.right, buttonTop, paint);
            paint.setColor(freya ? 0x52343C42 : glass.virtualMouseDivider);
            canvas.drawLine(middle, buttonTop + dp(4), middle,
                    rect.bottom - dp(4), paint);
            canvas.restore();
            if (freya) {
                drawFreyaVirtualMouseOuterEdge(canvas);
            } else {
                drawSurfaceGlow(canvas, 0f);
            }
            if (freya && virtualMouseMotionPointerId >= 0 && x >= 0f && y >= 0f
                    && y < buttonTop) {
                drawVirtualMouseTouchPoint(canvas);
            }
        }

        private void drawVirtualMouseFeedback(Canvas canvas) {
            float buttonTop = virtualMouseButtonTop();
            float middle = rect.centerX();
            boolean freya = HeimdallUi.isFreyaFamily(AssistantActivity.this);
            if (virtualMouseUsesButtonStrip()) {
                canvas.save();
                surfaceClip.reset();
                RectF feedbackClip = new RectF(rect);
                float frameGuard = dp(4);
                feedbackClip.inset(frameGuard, frameGuard);
                float radius = Math.max(0f, surfaceRadius() - frameGuard);
                surfaceClip.addRoundRect(feedbackClip, radius, radius, Path.Direction.CW);
                canvas.clipPath(surfaceClip);
                drawVirtualMousePressedState(canvas,
                        new RectF(rect.left, buttonTop, middle, rect.bottom),
                        virtualMouseLeftPressProgress, freya);
                drawVirtualMousePressedState(canvas,
                        new RectF(middle, buttonTop, rect.right, rect.bottom),
                        virtualMouseRightPressProgress, freya);
                canvas.restore();
            }
            if (virtualMouseMotionPointerId >= 0 && x >= 0f && y >= 0f
                    && y < buttonTop) {
                drawVirtualMouseTouchPoint(canvas);
            }
        }

        private void drawVirtualMousePressedState(Canvas canvas, RectF hotArea,
                float rawProgress, boolean freya) {
            float progress = clampFloat(rawProgress, 0f, 1f);
            if (progress <= 0.001f) {
                return;
            }
            paint.setShader(null);
            if (!freya) {
                ThemeGlassColors glass = HeimdallUi.glassColors(AssistantActivity.this);
                boolean left = hotArea.centerX() <= rect.centerX();
                Path buttonPath = virtualMouseButtonPath(hotArea, left, 0f);
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(0f, hotArea.top, 0f, hotArea.bottom,
                        new int[]{
                                scaleColorAlpha(glass.virtualMousePressed[0], progress),
                                scaleColorAlpha(glass.virtualMousePressed[1], progress),
                                scaleColorAlpha(glass.virtualMousePressed[2], progress)},
                        new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawPath(buttonPath, paint);
                paint.setShader(null);

                paint.setStyle(Paint.Style.STROKE);
                float glowInset = dp(4);
                Path glowPath = virtualMouseButtonPath(hotArea, left, glowInset);
                paint.setStrokeWidth(dp(2));
                paint.setColor(scaleColorAlpha(
                        HeimdallUi.inputGlow(AssistantActivity.this, true),
                        progress * 0.46f));
                canvas.drawPath(glowPath, paint);

                paint.setStrokeWidth(dp(1));
                paint.setColor(scaleColorAlpha(
                        HeimdallUi.inputEdge(AssistantActivity.this, true),
                        progress * 0.72f));
                canvas.drawPath(glowPath, paint);
                return;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(scaleColorAlpha(
                    HeimdallUi.activeInput(AssistantActivity.this),
                    progress * (0x24 / 255f)));
            canvas.drawRect(hotArea, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setColor(scaleColorAlpha(
                    0x52000000, progress));
            canvas.drawLine(hotArea.left, hotArea.top + dp(2),
                    hotArea.right, hotArea.top + dp(2), paint);

            RectF insetEdge = new RectF(hotArea);
            insetEdge.inset(dp(2), dp(2));
            paint.setStrokeWidth(dp(1));
            paint.setColor(scaleColorAlpha(
                    HeimdallUi.activeInput(AssistantActivity.this),
                    progress * (0xB8 / 255f)));
            canvas.drawRect(insetEdge, paint);
        }

        private Path virtualMouseButtonPath(RectF hotArea, boolean left, float inset) {
            RectF pathRect = new RectF(hotArea);
            pathRect.inset(inset, inset);
            float radius = Math.max(0f, surfaceRadius() - inset);
            float[] radii = left
                    ? new float[]{0f, 0f, 0f, 0f, 0f, 0f, radius, radius}
                    : new float[]{0f, 0f, 0f, 0f, radius, radius, 0f, 0f};
            Path path = new Path();
            path.addRoundRect(pathRect, radii, Path.Direction.CW);
            return path;
        }

        private void invalidateVirtualMouseFeedback() {
            if (HeimdallUi.isFreyaFamily(AssistantActivity.this)) {
                invalidate();
            } else {
                Rect dirty = new Rect();
                int cursorPadding = dp(22);
                if (virtualMouseFeedbackLastX >= 0f && virtualMouseFeedbackLastY >= 0f) {
                    dirty.set(
                            Math.round(virtualMouseFeedbackLastX) - cursorPadding,
                            Math.round(virtualMouseFeedbackLastY) - cursorPadding,
                            Math.round(virtualMouseFeedbackLastX) + cursorPadding,
                            Math.round(virtualMouseFeedbackLastY) + cursorPadding);
                }
                boolean cursorVisible = virtualMouseMotionPointerId >= 0
                        && x >= 0f && y >= 0f && y < virtualMouseButtonTop();
                if (cursorVisible) {
                    Rect currentCursor = new Rect(
                            Math.round(x) - cursorPadding,
                            Math.round(y) - cursorPadding,
                            Math.round(x) + cursorPadding,
                            Math.round(y) + cursorPadding);
                    if (dirty.isEmpty()) {
                        dirty.set(currentCursor);
                    } else {
                        dirty.union(currentCursor);
                    }
                    virtualMouseFeedbackLastX = x;
                    virtualMouseFeedbackLastY = y;
                } else {
                    virtualMouseFeedbackLastX = -1f;
                    virtualMouseFeedbackLastY = -1f;
                }
                boolean buttonsVisible = virtualMouseUsesButtonStrip()
                        && (virtualMouseLeftPressAnimator != null
                                || virtualMouseRightPressAnimator != null
                                || virtualMouseLeftPressProgress > 0.001f
                                || virtualMouseRightPressProgress > 0.001f);
                if (buttonsVisible || virtualMouseFeedbackButtonsVisible) {
                    Rect buttons = new Rect(
                            Math.round(rect.left),
                            Math.round(virtualMouseButtonTop()),
                            Math.round(rect.right),
                            Math.round(rect.bottom));
                    if (dirty.isEmpty()) {
                        dirty.set(buttons);
                    } else {
                        dirty.union(buttons);
                    }
                }
                virtualMouseFeedbackButtonsVisible = buttonsVisible;
                if (!dirty.isEmpty()) {
                    virtualMouseFeedbackView.invalidate(dirty);
                }
            }
        }

        private void setVirtualMouseButtonFeedback(int button, boolean pressed) {
            boolean left = button == LINUX_BTN_LEFT;
            ValueAnimator current = left
                    ? virtualMouseLeftPressAnimator : virtualMouseRightPressAnimator;
            if (current != null) {
                current.cancel();
            }
            float start = left
                    ? virtualMouseLeftPressProgress : virtualMouseRightPressProgress;
            float target = pressed ? 1f : 0f;
            if (!shouldAnimateUi() || Math.abs(start - target) < 0.001f) {
                if (left) {
                    virtualMouseLeftPressProgress = target;
                    virtualMouseLeftPressAnimator = null;
                } else {
                    virtualMouseRightPressProgress = target;
                    virtualMouseRightPressAnimator = null;
                }
                invalidateVirtualMouseFeedback();
                return;
            }
            ValueAnimator animator = ValueAnimator.ofFloat(start, target);
            if (left) {
                virtualMouseLeftPressAnimator = animator;
            } else {
                virtualMouseRightPressAnimator = animator;
            }
            animator.setDuration(pressed
                    ? TOUCH_SURFACE_PRESS_IN_MS : TOUCH_SURFACE_PRESS_OUT_MS);
            animator.setInterpolator(UI_EASE_OUT);
            animator.addUpdateListener(valueAnimator -> {
                float value = (float) valueAnimator.getAnimatedValue();
                if (left) {
                    virtualMouseLeftPressProgress = value;
                } else {
                    virtualMouseRightPressProgress = value;
                }
                invalidateVirtualMouseFeedback();
            });
            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (left && virtualMouseLeftPressAnimator == animation) {
                        virtualMouseLeftPressAnimator = null;
                    } else if (!left && virtualMouseRightPressAnimator == animation) {
                        virtualMouseRightPressAnimator = null;
                    }
                    invalidateVirtualMouseFeedback();
                }
            });
            animator.start();
        }

        private void resetVirtualMouseButtonFeedback() {
            if (virtualMouseLeftPressAnimator != null) {
                virtualMouseLeftPressAnimator.cancel();
                virtualMouseLeftPressAnimator = null;
            }
            if (virtualMouseRightPressAnimator != null) {
                virtualMouseRightPressAnimator.cancel();
                virtualMouseRightPressAnimator = null;
            }
            virtualMouseLeftPressProgress = 0f;
            virtualMouseRightPressProgress = 0f;
        }

        private void drawVirtualMouseTouchPoint(Canvas canvas) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(HeimdallUi.componentColors(AssistantActivity.this).touchPointCore);
            canvas.drawCircle(x, y, dp(18), paint);
            paint.setColor(HeimdallUi.textColor(AssistantActivity.this));
            canvas.drawCircle(x, y, dp(3), paint);
        }

        private float virtualMouseButtonTop() {
            return virtualMouseUsesButtonStrip()
                    ? rect.top + rect.height() * 0.76f
                    : rect.bottom;
        }

        private boolean virtualMouseUsesButtonStrip() {
            return touchpadSettings.virtualMouseGesturesEnabled
                    && !touchpadSettings.virtualMouseFullGestureArea;
        }

        private boolean handleVirtualMouseTouch(MotionEvent event) {
            int action = event.getActionMasked();
            int actionIndex = event.getActionIndex();
            int actionPointerId = event.getPointerId(actionIndex);
            if (InputBridge.virtualMouseRoute(AssistantActivity.this)
                    == InputBridge.VirtualMouseRoute.UNAVAILABLE) {
                if (action == MotionEvent.ACTION_DOWN && !virtualMouseErrorShown) {
                    virtualMouseErrorShown = true;
                    showErrorAction(uiString(R.string.virtual_mouse_unavailable));
                }
                if (virtualMouseDispatcher != null) {
                    closeVirtualMouseDispatcher();
                }
                clearVirtualMouseGesture();
                return true;
            }
            VirtualMouseDispatcher dispatcher = ensureVirtualMouseDispatcher(
                    action == MotionEvent.ACTION_DOWN);
            boolean gesturesEnabled = touchpadSettings.virtualMouseGesturesEnabled;
            if (!gesturesEnabled) {
                if (virtualMouseButton != 0 || virtualMouseGestureLeftButtonDown
                        || virtualMouseTapPulseDown) {
                    releaseAllVirtualMouseButtons(dispatcher);
                }
                cancelVirtualMouseTapCandidate();
                clearVirtualMouseTwoFingerTapCandidate();
                clearVirtualMouseThreeFingerGesture();
                virtualMouseScrolling = false;
                virtualMouseScrollAccumulator = 0f;
            }
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                float pointerX = event.getX(actionIndex);
                float pointerY = event.getY(actionIndex);
                boolean firstPointerWasTapCandidate = virtualMouseTapCandidate;
                if (action == MotionEvent.ACTION_POINTER_DOWN) {
                    cancelVirtualMouseTapCandidate();
                }
                if (virtualMouseThreeFingerGestureActive) {
                    virtualMouseThreeFingerTapCandidate = false;
                    clearVirtualMouseTwoFingerTapCandidate();
                    virtualMouseScrolling = false;
                    virtualMouseScrollAccumulator = 0f;
                    invalidateVirtualMouseFeedback();
                    return true;
                }
                if (gesturesEnabled && pointerY >= virtualMouseButtonTop()
                        && virtualMouseButtonPointerId < 0) {
                    virtualMouseButtonPointerId = actionPointerId;
                    virtualMouseButton = pointerX < rect.centerX()
                            ? LINUX_BTN_LEFT : LINUX_BTN_RIGHT;
                    setVirtualMouseButtonFeedback(virtualMouseButton, true);
                    dispatcher.button(virtualMouseButton, true);
                } else if (virtualMouseMotionPointerId < 0) {
                    virtualMouseMotionPointerId = actionPointerId;
                    virtualMouseLastX = pointerX;
                    virtualMouseLastY = pointerY;
                    x = pointerX;
                    y = pointerY;
                    if (action == MotionEvent.ACTION_DOWN && gesturesEnabled) {
                        beginVirtualMouseTapCandidate(event.getEventTime(), pointerX, pointerY);
                    }
                }
                if (gesturesEnabled && event.getPointerCount() == 2
                        && virtualMouseButtonPointerId < 0
                        && startVirtualMouseTwoFingerGesture(event, actionPointerId,
                                firstPointerWasTapCandidate)) {
                    virtualMouseScrolling = true;
                    virtualMouseScrollLastY = averagePointerY(event, -1);
                    virtualMouseScrollAccumulator = 0f;
                } else if (gesturesEnabled && event.getPointerCount() == 3
                        && startVirtualMouseThreeFingerGesture(event)) {
                    virtualMouseScrolling = false;
                    virtualMouseScrollAccumulator = 0f;
                } else if (event.getPointerCount() > 2) {
                    clearVirtualMouseTwoFingerTapCandidate();
                }
                invalidateVirtualMouseFeedback();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (virtualMouseThreeFingerGestureActive) {
                    if (virtualMouseThreeFingerTapCandidate
                            && virtualMouseThreeFingerMovedBeyondTouchSlop(event)) {
                        virtualMouseThreeFingerTapCandidate = false;
                    }
                } else if (virtualMouseScrolling && event.getPointerCount() >= 2) {
                    if (virtualMouseTwoFingerTapCandidate
                            && virtualMouseTwoFingerMovedBeyondTouchSlop(event)) {
                        virtualMouseTwoFingerTapCandidate = false;
                    }
                    float averageY = averagePointerY(event, -1);
                    virtualMouseScrollAccumulator += averageY - virtualMouseScrollLastY;
                    virtualMouseScrollLastY = averageY;
                    float step = Math.max(16f, touchpadSettings.virtualMouseScrollDistance);
                    int wheel = 0;
                    while (Math.abs(virtualMouseScrollAccumulator) >= step) {
                        int direction = virtualMouseScrollAccumulator > 0f ? -1 : 1;
                        wheel += direction;
                        virtualMouseScrollAccumulator -= Math.signum(
                                virtualMouseScrollAccumulator) * step;
                    }
                    if (wheel != 0) {
                        virtualMouseTwoFingerTapCandidate = false;
                        dispatcher.wheel(wheel);
                    }
                } else {
                    int pointerIndex = event.findPointerIndex(virtualMouseMotionPointerId);
                    if (pointerIndex >= 0) {
                        float pointerX = event.getX(pointerIndex);
                        float pointerY = event.getY(pointerIndex);
                        if (virtualMouseTapCandidate
                                && movedBeyondSlop(pointerX, pointerY,
                                        virtualMouseGestureDownX, virtualMouseGestureDownY,
                                        virtualMouseTouchSlop)) {
                            boolean startDoubleTapDrag = virtualMouseSecondTapCandidate;
                            cancelVirtualMouseTapCandidate();
                            if (startDoubleTapDrag) {
                                virtualMouseGestureLeftButtonDown = true;
                                dispatcher.button(LINUX_BTN_LEFT, true);
                            }
                        }
                        float dx = (pointerX - virtualMouseLastX)
                                * touchpadSettings.virtualMouseSensitivity;
                        float dy = (pointerY - virtualMouseLastY)
                                * touchpadSettings.virtualMouseSensitivity;
                        if (touchpadSettings.virtualMouseInvertY) {
                            dy = -dy;
                        }
                        virtualMouseLastX = pointerX;
                        virtualMouseLastY = pointerY;
                        x = pointerX;
                        y = pointerY;
                        dispatcher.move(dx, dy);
                    }
                }
                invalidateVirtualMouseFeedback();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                releaseAllVirtualMouseButtons(dispatcher);
                clearVirtualMouseGesture();
                invalidateVirtualMouseFeedback();
                return true;
            }
            if (action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_UP) {
                if (virtualMouseThreeFingerGestureActive) {
                    if (virtualMouseThreeFingerTapCandidate
                            && event.getPointerCount() == 3
                            && !virtualMouseThreeFingerMovedBeyondTouchSlop(event)) {
                        clickVirtualMouseButton(dispatcher, LINUX_BTN_MIDDLE);
                    }
                    virtualMouseThreeFingerTapCandidate = false;
                    if (action == MotionEvent.ACTION_UP) {
                        clearVirtualMouseGesture();
                    }
                    invalidateVirtualMouseFeedback();
                    return true;
                }
                boolean singleTap = action == MotionEvent.ACTION_UP
                        && actionPointerId == virtualMouseMotionPointerId
                        && virtualMouseTapCandidate
                        && !movedBeyondSlop(event.getX(actionIndex), event.getY(actionIndex),
                                virtualMouseGestureDownX, virtualMouseGestureDownY,
                                virtualMouseTouchSlop);
                boolean completedDoubleTap = singleTap && virtualMouseSecondTapCandidate;
                if (actionPointerId == virtualMouseButtonPointerId
                        || action == MotionEvent.ACTION_UP) {
                    if (virtualMouseButton != 0) {
                        setVirtualMouseButtonFeedback(virtualMouseButton, false);
                        dispatcher.button(virtualMouseButton, false);
                    }
                    virtualMouseButton = 0;
                    virtualMouseButtonPointerId = -1;
                }
                if (virtualMouseGestureLeftButtonDown
                        && (actionPointerId == virtualMouseMotionPointerId
                                || action == MotionEvent.ACTION_UP)) {
                    dispatcher.button(LINUX_BTN_LEFT, false);
                    virtualMouseGestureLeftButtonDown = false;
                }
                if (virtualMouseTwoFingerTapCandidate
                        && event.getPointerCount() - 1 < 2
                        && virtualMouseTwoFingerTapStillValid(event)) {
                    clickVirtualMouseButton(dispatcher, LINUX_BTN_RIGHT);
                }
                if (event.getPointerCount() - 1 < 2) {
                    clearVirtualMouseTwoFingerTapCandidate();
                }
                if (actionPointerId == virtualMouseMotionPointerId) {
                    virtualMouseMotionPointerId = -1;
                }
                if (singleTap) {
                    pulseVirtualMouseLeftButton(dispatcher);
                }
                if (action == MotionEvent.ACTION_UP) {
                    long tapUpTime = event.getEventTime();
                    float tapX = event.getX(actionIndex);
                    float tapY = event.getY(actionIndex);
                    clearVirtualMouseGesture();
                    if (singleTap && !completedDoubleTap) {
                        virtualMouseLastTapUpTime = tapUpTime;
                        virtualMouseLastTapX = tapX;
                        virtualMouseLastTapY = tapY;
                    }
                } else if (event.getPointerCount() - 1 < 2) {
                    virtualMouseScrolling = false;
                    virtualMouseScrollAccumulator = 0f;
                    selectRemainingMotionPointer(event, actionIndex);
                } else if (virtualMouseScrolling) {
                    virtualMouseScrollLastY = averagePointerY(event, actionPointerId);
                }
                invalidateVirtualMouseFeedback();
                return true;
            }
            return true;
        }

        private void beginVirtualMouseTapCandidate(long eventTime, float pointerX, float pointerY) {
            virtualMouseGestureDownX = pointerX;
            virtualMouseGestureDownY = pointerY;
            virtualMouseTapCandidate = true;
            long sinceLastTap = eventTime - virtualMouseLastTapUpTime;
            virtualMouseSecondTapCandidate = virtualMouseLastTapUpTime > 0L
                    && sinceLastTap >= 0L
                    && sinceLastTap <= virtualMouseDoubleTapTimeoutMs
                    && !movedBeyondSlop(pointerX, pointerY,
                            virtualMouseLastTapX, virtualMouseLastTapY,
                            virtualMouseDoubleTapSlop);
            if (!virtualMouseSecondTapCandidate
                    && sinceLastTap > virtualMouseDoubleTapTimeoutMs) {
                virtualMouseLastTapUpTime = 0L;
            }
        }

        private void cancelVirtualMouseTapCandidate() {
            virtualMouseTapCandidate = false;
            virtualMouseSecondTapCandidate = false;
            virtualMouseLastTapUpTime = 0L;
        }

        private boolean startVirtualMouseTwoFingerGesture(
                MotionEvent event, int secondPointerId, boolean tapCandidate) {
            int firstIndex = event.findPointerIndex(virtualMouseMotionPointerId);
            int secondIndex = event.findPointerIndex(secondPointerId);
            if (firstIndex < 0 || secondIndex < 0
                    || event.getY(firstIndex) >= virtualMouseButtonTop()
                    || event.getY(secondIndex) >= virtualMouseButtonTop()) {
                clearVirtualMouseTwoFingerTapCandidate();
                return false;
            }
            virtualMouseTwoFingerPointerIdA = virtualMouseMotionPointerId;
            virtualMouseTwoFingerPointerIdB = secondPointerId;
            virtualMouseTwoFingerStartAX = event.getX(firstIndex);
            virtualMouseTwoFingerStartAY = event.getY(firstIndex);
            virtualMouseTwoFingerStartBX = event.getX(secondIndex);
            virtualMouseTwoFingerStartBY = event.getY(secondIndex);
            virtualMouseTwoFingerTapCandidate = tapCandidate;
            return true;
        }

        private boolean virtualMouseTwoFingerMovedBeyondTouchSlop(MotionEvent event) {
            int firstIndex = event.findPointerIndex(virtualMouseTwoFingerPointerIdA);
            int secondIndex = event.findPointerIndex(virtualMouseTwoFingerPointerIdB);
            if (firstIndex < 0 || secondIndex < 0
                    || event.getY(firstIndex) >= virtualMouseButtonTop()
                    || event.getY(secondIndex) >= virtualMouseButtonTop()) {
                return true;
            }
            return movedBeyondSlop(event.getX(firstIndex), event.getY(firstIndex),
                    virtualMouseTwoFingerStartAX, virtualMouseTwoFingerStartAY,
                    virtualMouseTouchSlop)
                    || movedBeyondSlop(event.getX(secondIndex), event.getY(secondIndex),
                            virtualMouseTwoFingerStartBX, virtualMouseTwoFingerStartBY,
                            virtualMouseTouchSlop);
        }

        private boolean virtualMouseTwoFingerTapStillValid(MotionEvent event) {
            return !virtualMouseTwoFingerMovedBeyondTouchSlop(event);
        }

        private void clearVirtualMouseTwoFingerTapCandidate() {
            virtualMouseTwoFingerTapCandidate = false;
            virtualMouseTwoFingerPointerIdA = -1;
            virtualMouseTwoFingerPointerIdB = -1;
        }

        private boolean startVirtualMouseThreeFingerGesture(MotionEvent event) {
            if (!touchpadSettings.virtualMouseMiddleClickGestureEnabled
                    || !virtualMouseTwoFingerTapCandidate
                    || virtualMouseButtonPointerId >= 0
                    || event.getPointerCount() != 3) {
                return false;
            }
            for (int i = 0; i < 3; i++) {
                if (event.getY(i) >= virtualMouseButtonTop()) {
                    return false;
                }
            }
            virtualMouseThreeFingerGestureActive = true;
            virtualMouseThreeFingerTapCandidate = true;
            for (int i = 0; i < 3; i++) {
                virtualMouseThreeFingerPointerIds[i] = event.getPointerId(i);
                virtualMouseThreeFingerStartX[i] = event.getX(i);
                virtualMouseThreeFingerStartY[i] = event.getY(i);
            }
            clearVirtualMouseTwoFingerTapCandidate();
            return true;
        }

        private boolean virtualMouseThreeFingerMovedBeyondTouchSlop(MotionEvent event) {
            for (int i = 0; i < 3; i++) {
                int pointerIndex = event.findPointerIndex(virtualMouseThreeFingerPointerIds[i]);
                if (pointerIndex < 0
                        || event.getY(pointerIndex) >= virtualMouseButtonTop()
                        || movedBeyondSlop(event.getX(pointerIndex), event.getY(pointerIndex),
                                virtualMouseThreeFingerStartX[i],
                                virtualMouseThreeFingerStartY[i],
                                virtualMouseTouchSlop)) {
                    return true;
                }
            }
            return false;
        }

        private void clearVirtualMouseThreeFingerGesture() {
            virtualMouseThreeFingerGestureActive = false;
            virtualMouseThreeFingerTapCandidate = false;
            virtualMouseThreeFingerPointerIds[0] = -1;
            virtualMouseThreeFingerPointerIds[1] = -1;
            virtualMouseThreeFingerPointerIds[2] = -1;
        }

        private boolean movedBeyondSlop(float pointerX, float pointerY,
                float startX, float startY, int slop) {
            float dx = pointerX - startX;
            float dy = pointerY - startY;
            return dx * dx + dy * dy > (float) slop * slop;
        }

        private void clickVirtualMouseButton(
                VirtualMouseDispatcher dispatcher, int linuxButtonCode) {
            dispatcher.button(linuxButtonCode, true);
            dispatcher.button(linuxButtonCode, false);
        }

        private void pulseVirtualMouseLeftButton(VirtualMouseDispatcher dispatcher) {
            uiHandler.removeCallbacks(virtualMouseTapPulseUp);
            if (!virtualMouseTapPulseDown
                    || virtualMouseTapPulseDispatcher != dispatcher) {
                dispatcher.button(LINUX_BTN_LEFT, true);
            }
            virtualMouseTapPulseDown = true;
            virtualMouseTapPulseDispatcher = dispatcher;
            uiHandler.postDelayed(virtualMouseTapPulseUp, VIRTUAL_MOUSE_TAP_PULSE_MS);
        }

        private void finishVirtualMouseTapPulse() {
            if (!virtualMouseTapPulseDown) {
                return;
            }
            VirtualMouseDispatcher dispatcher = virtualMouseTapPulseDispatcher;
            virtualMouseTapPulseDown = false;
            virtualMouseTapPulseDispatcher = null;
            if (dispatcher != null
                    && virtualMouseButton != LINUX_BTN_LEFT
                    && !virtualMouseGestureLeftButtonDown) {
                dispatcher.button(LINUX_BTN_LEFT, false);
            }
        }

        private void cancelVirtualMouseTapPulse() {
            uiHandler.removeCallbacks(virtualMouseTapPulseUp);
            if (virtualMouseTapPulseDown && virtualMouseTapPulseDispatcher != null) {
                virtualMouseTapPulseDispatcher.button(LINUX_BTN_LEFT, false);
            }
            virtualMouseTapPulseDown = false;
            virtualMouseTapPulseDispatcher = null;
        }

        private void releaseAllVirtualMouseButtons(VirtualMouseDispatcher dispatcher) {
            cancelVirtualMouseTapPulse();
            dispatcher.button(LINUX_BTN_LEFT, false);
            dispatcher.button(LINUX_BTN_RIGHT, false);
            dispatcher.button(LINUX_BTN_MIDDLE, false);
            virtualMouseButton = 0;
            virtualMouseButtonPointerId = -1;
            virtualMouseGestureLeftButtonDown = false;
            resetVirtualMouseButtonFeedback();
        }

        private float averagePointerY(MotionEvent event, int excludedPointerId) {
            float total = 0f;
            int count = 0;
            for (int i = 0; i < event.getPointerCount(); i++) {
                if (event.getPointerId(i) == excludedPointerId) {
                    continue;
                }
                total += event.getY(i);
                count++;
            }
            return count == 0 ? 0f : total / count;
        }

        private void selectRemainingMotionPointer(MotionEvent event, int liftedIndex) {
            virtualMouseMotionPointerId = -1;
            for (int i = 0; i < event.getPointerCount(); i++) {
                if (i == liftedIndex
                        || event.getPointerId(i) == virtualMouseButtonPointerId) {
                    continue;
                }
                virtualMouseMotionPointerId = event.getPointerId(i);
                virtualMouseLastX = event.getX(i);
                virtualMouseLastY = event.getY(i);
                x = virtualMouseLastX;
                y = virtualMouseLastY;
                break;
            }
        }

        private void clearVirtualMouseGesture() {
            if (virtualMouseButton != 0) {
                setVirtualMouseButtonFeedback(virtualMouseButton, false);
            }
            virtualMouseButton = 0;
            virtualMouseButtonPointerId = -1;
            virtualMouseMotionPointerId = -1;
            virtualMouseScrolling = false;
            virtualMouseScrollAccumulator = 0f;
            virtualMouseTapCandidate = false;
            virtualMouseSecondTapCandidate = false;
            virtualMouseGestureLeftButtonDown = false;
            virtualMouseLastTapUpTime = 0L;
            clearVirtualMouseTwoFingerTapCandidate();
            clearVirtualMouseThreeFingerGesture();
            x = -1f;
            y = -1f;
            resetSurfacePressFeedback();
            invalidateVirtualMouseFeedback();
        }

        private boolean handleRelativeMouseTouch(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                uiHandler.removeCallbacks(relativeMouseNeutralReset);
                relativeMouseErrorShown = false;
                relativeMouseRoute = prepareNativeStickRoute(false);
                lastX = x;
                lastY = y;
                originX = x;
                originY = y;
                if (relativeMouseRoute == InputBridge.NativeStickRoute.UNAVAILABLE) {
                    x = -1f;
                    y = -1f;
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (relativeMouseRoute == InputBridge.NativeStickRoute.UNAVAILABLE
                        || lastX < 0f || lastY < 0f) {
                    return true;
                }
                float dx = x - lastX;
                float dy = y - lastY;
                lastX = x;
                lastY = y;
                RelativeMouseMapper.Output output =
                        RelativeMouseMapper.map(dx, dy, touchpadSettings);
                if (!output.isNeutral()) {
                    uiHandler.removeCallbacks(relativeMouseNeutralReset);
                    boolean sent = emitRelativeMouseStick(output.x, output.y);
                    if (sent) {
                        uiHandler.postDelayed(relativeMouseNeutralReset,
                                Math.max(8, touchpadSettings.relativeMousePulseDurationMs));
                    }
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                cancelRelativeMousePulse(true);
                relativeMouseRoute = InputBridge.NativeStickRoute.UNAVAILABLE;
                x = -1f;
                y = -1f;
                lastX = -1f;
                lastY = -1f;
                originX = -1f;
                originY = -1f;
                invalidate();
                return true;
            }
            return true;
        }

        private void cancelRelativeMousePulse(boolean forceNeutral) {
            uiHandler.removeCallbacks(relativeMouseNeutralReset);
            if (forceNeutral
                    && relativeMouseRoute != InputBridge.NativeStickRoute.UNAVAILABLE) {
                emitRelativeMouseStick(0f, 0f);
            }
        }

        private boolean emitRelativeMouseStick(float stickX, float stickY) {
            if (relativeMouseRoute == InputBridge.NativeStickRoute.UNAVAILABLE) {
                if (!relativeMouseErrorShown) {
                    relativeMouseErrorShown = true;
                    showErrorAction(uiString(R.string.native_stick_route_required));
                }
                return false;
            }
            try {
                NativeGamepadPath.Device device =
                        relativeMouseRoute == InputBridge.NativeStickRoute.THOR_DIRECT
                                ? null : NativeGamepadPath.requireDevice();
                String result = InputBridge.emitNativeRightStick(
                        AssistantActivity.this, relativeMouseRoute, device, stickX, stickY);
                boolean failed = !NativeGamepadPath.operationSucceeded(result);
                if (failed && !relativeMouseErrorShown) {
                    relativeMouseErrorShown = true;
                    showErrorAction(uiString(R.string.native_controller_write_failed));
                }
                return !failed;
            } catch (Throwable t) {
                if (!relativeMouseErrorShown) {
                    relativeMouseErrorShown = true;
                    showErrorAction(uiString(R.string.native_controller_write_failed));
                }
                return false;
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            resetSurfacePressFeedback();
            String mode = TouchpadSettings.normalizeMode(touchpadSettings.mode);
            if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)) {
                cancelRelativeMousePulse(true);
                relativeMouseRoute = InputBridge.NativeStickRoute.UNAVAILABLE;
            } else if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)) {
                if (virtualMouseDispatcher != null) {
                    releaseAllVirtualMouseButtons(virtualMouseDispatcher);
                }
                clearVirtualMouseGesture();
            } else if (TouchpadSettings.MODE_RIGHT_STICK.equals(mode)) {
                uiHandler.removeCallbacks(rightStickKeepAlive);
                if (rightStickGestureStarted) {
                    recenterRightStick(false);
                }
                rightStickRoute = InputBridge.NativeStickRoute.UNAVAILABLE;
            } else {
                cancelTouchDragGesture(mode);
            }
            rightStickGestureStarted = false;
            rightStickGestureActive = false;
            uiHandler.removeCallbacks(relativeMouseNeutralReset);
            super.onDetachedFromWindow();
        }

        private float clampFloat(float value, float min, float max) {
            return Math.max(min, Math.min(max, value));
        }

        private float lerp(float start, float end, float fraction) {
            return start + (end - start) * clampFloat(fraction, 0f, 1f);
        }

        private int blendColor(int start, int end, float fraction) {
            float amount = clampFloat(fraction, 0f, 1f);
            return Color.argb(
                    Math.round(lerp(Color.alpha(start), Color.alpha(end), amount)),
                    Math.round(lerp(Color.red(start), Color.red(end), amount)),
                    Math.round(lerp(Color.green(start), Color.green(end), amount)),
                    Math.round(lerp(Color.blue(start), Color.blue(end), amount)));
        }

        private int scaleColorAlpha(int color, float fraction) {
            return Color.argb(
                    Math.round(Color.alpha(color) * clampFloat(fraction, 0f, 1f)),
                    Color.red(color), Color.green(color), Color.blue(color));
        }

        private boolean handleRightStickTouch(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                rightStickErrorShown = false;
                uiHandler.removeCallbacks(rightStickKeepAlive);
                rightStickRoute = prepareNativeStickRoute(true);
                if (rightStickRoute == InputBridge.NativeStickRoute.UNAVAILABLE) {
                    rightStickGestureStarted = false;
                    rightStickGestureActive = false;
                    clearUnavailableGestureVisual();
                    return true;
                }
                rightStickGestureStarted = true;
                rightStickGestureActive = true;
                if (TouchpadSettings.RIGHT_STICK_CENTER_STATIC.equals(
                        TouchpadSettings.normalizeRightStickCenterMode(touchpadSettings.rightStickCenterMode))) {
                    originX = staticStickCenterX();
                    originY = staticStickCenterY();
                } else {
                    originX = x;
                    originY = y;
                }
                currentStickX = 0f;
                currentStickY = 0f;
                lastDispatchTime = 0;
                if (!recenterRightStick(false)
                        || !updateRightStickFromTouch(event.getEventTime(), true)) {
                    rightStickGestureActive = false;
                    clearUnavailableGestureVisual();
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (!rightStickGestureActive) {
                    x = -1f;
                    y = -1f;
                } else if (!updateRightStickFromTouch(event.getEventTime(), false)) {
                    rightStickGestureActive = false;
                    uiHandler.removeCallbacks(rightStickKeepAlive);
                    clearUnavailableGestureVisual();
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                uiHandler.removeCallbacks(rightStickKeepAlive);
                if (rightStickGestureStarted) {
                    recenterRightStick(false);
                }
                rightStickRoute = InputBridge.NativeStickRoute.UNAVAILABLE;
                rightStickGestureStarted = false;
                rightStickGestureActive = false;
                currentStickX = 0f;
                currentStickY = 0f;
                x = -1;
                y = -1;
                lastX = -1;
                lastY = -1;
                originX = -1;
                originY = -1;
                invalidate();
                return true;
            }
            return true;
        }

        private boolean updateRightStickFromTouch(long eventTime, boolean force) {
            if (!force && eventTime - lastDispatchTime < touchpadSettings.intervalMs) {
                return true;
            }
            float radius = rightStickRadiusPixels();
            float stickX = applyRightStickCurve((x - stickCenterX()) / radius);
            float stickY = applyRightStickCurve((y - stickCenterY()) / radius);
            currentStickX = stickX;
            currentStickY = stickY;
            boolean sent = emitRightStick(stickX, stickY, false);
            if (sent && rightStickRoute == InputBridge.NativeStickRoute.THOR_DIRECT) {
                uiHandler.removeCallbacks(rightStickKeepAlive);
                if (stickX != 0f || stickY != 0f) {
                    uiHandler.postDelayed(rightStickKeepAlive, 200L);
                }
            }
            lastDispatchTime = eventTime;
            return sent;
        }

        private float stickCenterX() {
            return originX >= 0 ? originX : staticStickCenterX();
        }

        private float stickCenterY() {
            return originY >= 0 ? originY : staticStickCenterY();
        }

        private float staticStickCenterX() {
            return getWidth() * 0.5f;
        }

        private float staticStickCenterY() {
            return getHeight() * 0.5f;
        }

        private float rightStickRadiusPixels() {
            return Math.max(dp(36), Math.min(getWidth(), getHeight()) * touchpadSettings.rightStickRadius);
        }

        private float applyRightStickCurve(float value) {
            float scaled = clampUnit(value * touchpadSettings.rightStickSensitivity);
            float magnitude = Math.abs(scaled);
            if (magnitude <= touchpadSettings.rightStickDeadzone) {
                return 0f;
            }
            float normalized = (magnitude - touchpadSettings.rightStickDeadzone)
                    / Math.max(0.001f, 1f - touchpadSettings.rightStickDeadzone);
            float curved = (float) Math.pow(normalized, touchpadSettings.rightStickCurve);
            return Math.signum(scaled) * clampUnit(curved * touchpadSettings.rightStickMaxOutput);
        }

        private boolean recenterRightStick(boolean showOk) {
            int count = Math.max(1, touchpadSettings.rightStickRecenterBursts);
            for (int i = 0; i < count; i++) {
                if (!emitRightStick(0f, 0f, showOk && i == count - 1)) {
                    return false;
                }
                if (i < count - 1) {
                    try {
                        Thread.sleep(4L);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
            }
            return true;
        }

        private boolean emitRightStick(float stickX, float stickY, boolean showOk) {
            try {
                NativeGamepadPath.Device device =
                        rightStickRoute == InputBridge.NativeStickRoute.THOR_DIRECT
                                ? null : NativeGamepadPath.requireDevice();
                String result = InputBridge.emitNativeRightStick(
                        AssistantActivity.this, rightStickRoute, device, stickX, stickY);
                if (!NativeGamepadPath.operationSucceeded(result)) {
                    showRightStickErrorOnce();
                    return false;
                } else if (showOk) {
                    showAction(uiString(R.string.native_controller_step_complete));
                }
                return true;
            } catch (Throwable t) {
                showRightStickErrorOnce();
                return false;
            }
        }

        private void showRightStickErrorOnce() {
            if (!rightStickErrorShown) {
                rightStickErrorShown = true;
                showErrorAction(uiString(R.string.native_controller_write_failed));
            }
        }

        private float clampUnit(float value) {
            if (value < -1f) {
                return -1f;
            }
            if (value > 1f) {
                return 1f;
            }
            return value;
        }

    }

}
