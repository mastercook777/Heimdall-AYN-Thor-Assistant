package com.mastercook777.heimdall;

import android.view.Display;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

final class GuideRomObservation {
    final ForegroundAppTracker.Snapshot upper;
    final GameContextSnapshot game;
    private final GameContextSnapshot previous;
    private final ForegroundAppTracker.Snapshot candidateScope;
    private final String historyTitle;
    final List<String> boundTitles;
    final GuideNativeGame nativeApp;
    final UpperGameActivity privilegedActivity;
    private final boolean matchesRomBinding;
    private final GameProfile uniqueBoundProfile;
    private final List<GameProfile> profiles;

    GuideRomObservation(ForegroundAppTracker.Snapshot upper, GameContextSnapshot game,
            GameContextSnapshot previous) {
        this(upper, upper, game, previous, "", java.util.Collections.emptyList());
    }

    GuideRomObservation(ForegroundAppTracker.Snapshot upper,
            ForegroundAppTracker.Snapshot candidateScope, GameContextSnapshot game,
            GameContextSnapshot previous, String historyTitle, List<GameProfile> profiles) {
        this(upper, candidateScope, game, previous, historyTitle, profiles, null);
    }

    GuideRomObservation(ForegroundAppTracker.Snapshot upper,
            ForegroundAppTracker.Snapshot candidateScope, GameContextSnapshot game,
            GameContextSnapshot previous, String historyTitle, List<GameProfile> profiles,
            GuideNativeGame nativeApp) {
        this(upper, candidateScope, game, previous, historyTitle, profiles, nativeApp, null);
    }

    GuideRomObservation(ForegroundAppTracker.Snapshot upper,
            ForegroundAppTracker.Snapshot candidateScope, GameContextSnapshot game,
            GameContextSnapshot previous, String historyTitle, List<GameProfile> profiles,
            GuideNativeGame nativeApp, UpperGameActivity privilegedActivity) {
        this.upper = upper;
        this.privilegedActivity = privilegedActivity;
        this.game = game;
        this.previous = previous;
        this.nativeApp = nativeApp;
        this.profiles = new ArrayList<>(profiles);
        this.historyTitle = historyTitle;
        this.candidateScope = candidateScope != null
                && candidateScope.displayId == Display.DEFAULT_DISPLAY ? candidateScope : null;
        LinkedHashSet<String> choices = new LinkedHashSet<>();
        int matches = 0;
        GameProfile exactProfile = null;
        if (this.candidateScope != null) {
            for (GameProfile profile : profiles) {
                if (!this.candidateScope.packageName.equals(profile.packageHint)) continue;
                GameContextBinding binding = profile.safeGameContextBinding();
                if (binding.isBound() && !binding.isPlatformBinding()) {
                    if (binding.kind.equals(game.kind) && binding.identityKey.equals(game.identityKey)) {
                        matches++;
                        exactProfile = profile;
                    }
                    String label = GuideAskSearch.bounded(binding.label, 100);
                    if (!label.isEmpty()) choices.add(label);
                }
            }
        }
        boundTitles = new ArrayList<>(choices);
        matchesRomBinding = matches != 0;
        uniqueBoundProfile = matches == 1 ? exactProfile : null;
    }

    String boundGuideName(GameProfile activeProfile, String title, boolean manual) {
        if (activeProfile == null) return "";
        String work = GuideWork.key(title);
        if (work.isEmpty()) return "";
        if (game.state == GameContextSnapshot.State.ACTIVE) {
            if (activeProfile != uniqueBoundProfile || upper == null
                    || !upper.packageName.equals(game.packageName)
                    || !GuideWork.key(game.label).equals(work)) return "";
        } else if (!manual || !isUniqueConfirmedBinding(activeProfile, work)) {
            return "";
        }
        return GuideAskSearch.bounded(activeProfile.name, 100);
    }

    private boolean isUniqueConfirmedBinding(GameProfile activeProfile, String work) {
        GameContextBinding binding = activeProfile.safeGameContextBinding();
        if (!binding.isBound() || binding.isPlatformBinding() || activeProfile.packageHint.isEmpty()
                || !canSuggestBinding(activeProfile.packageHint)
                || !GuideWork.key(binding.label).equals(work)) return false;
        if (game.state == GameContextSnapshot.State.UNKNOWN && inScope(previous)
                && (!previous.kind.equals(binding.kind)
                    || !previous.identityKey.equals(binding.identityKey))) return false;
        int matches = 0;
        for (GameProfile profile : profiles) {
            if (!activeProfile.packageHint.equals(profile.packageHint)) continue;
            GameContextBinding candidate = profile.safeGameContextBinding();
            if (!candidate.isBound() || candidate.isPlatformBinding()) continue;
            if (GuideWork.key(candidate.label).equals(work)
                    || (candidate.kind.equals(binding.kind)
                        && candidate.identityKey.equals(binding.identityKey))) matches++;
        }
        return matches == 1;
    }

    String detectedCandidate() {
        if (game.state == GameContextSnapshot.State.NONE) return "";
        if (inScope(game) && !displayTitle(game).isEmpty()) return displayTitle(game);
        return inScope(previous) ? displayTitle(previous) : usesHistory() ? historyTitle : "";
    }

    boolean usesHistory() {
        return candidateScope != null && game.state == GameContextSnapshot.State.UNKNOWN
                && !inScope(previous) && !historyTitle.isEmpty();
    }

    private boolean inScope(GameContextSnapshot snapshot) {
        return candidateScope != null && snapshot.state == GameContextSnapshot.State.ACTIVE
                && candidateScope.packageName.equals(snapshot.packageName)
                && !snapshot.label.isEmpty();
    }

    boolean canSuggestBinding(String packageName) {
        return candidateScope == null || candidateScope.packageName.equals(packageName);
    }

    boolean hasCurrentGame() {
        return game.state == GameContextSnapshot.State.ACTIVE && !game.label.isEmpty()
                && upper != null && game.packageName.equals(upper.packageName)
                && (AetherSx2GameContext.DETECTOR_ID.equals(game.detectorId)
                || EdenGameContext.DETECTOR_ID.equals(game.detectorId)
                || GameNativeGameContext.DETECTOR_ID.equals(game.detectorId)
                || (matchesRomBinding && RetroArchGameContext.DETECTOR_ID.equals(game.detectorId)));
    }

    boolean hasFreshLaunchTitle() {
        return upper != null && game.state == GameContextSnapshot.State.ACTIVE
                && game.pid > 0 && !game.label.isEmpty() && !game.identityKey.isEmpty()
                && upper.packageName.equals(game.packageName)
                && RetroArchGameContext.DETECTOR_ID.equals(game.detectorId);
    }

    String verifiedTitle() {
        if (nativeApp != null && nativeApp.confirmed) return nativeApp.title;
        return hasCurrentGame() || hasFreshLaunchTitle() ? displayTitle(game) : "";
    }

    private static String displayTitle(GameContextSnapshot snapshot) {
        // Some Eden launches expose a structured ID before the matching title arrives.
        return EdenGameContext.DETECTOR_ID.equals(snapshot.detectorId)
                && snapshot.label.matches("(?i)[0-9a-f]{16}") ? "" : snapshot.label;
    }

    boolean matchesFreshRead(ShizukuGameContextController.GuideRead reading, String title) {
        if (privilegedActivity == null || reading == null || reading.upper == null) return false;
        if (!privilegedActivity.foreground.packageName.equals(reading.upper.foreground.packageName)) {
            return false;
        }
        if (game.state == GameContextSnapshot.State.ACTIVE) {
            return reading.game.state == GameContextSnapshot.State.ACTIVE
                    && sameLaunch(game, reading.game);
        }
        if (reading.game.state == GameContextSnapshot.State.ACTIVE) {
            return !reading.game.label.isEmpty() && GuideWork.key(title).equals(
                    GuideWork.key(reading.game.label));
        }
        return game.state == reading.game.state && privilegedActivity.sameRecord(reading.upper);
    }

    private static boolean sameLaunch(GameContextSnapshot first, GameContextSnapshot second) {
        return first.pid > 0 && first.pid == second.pid
                && first.packageName.equals(second.packageName) && first.kind.equals(second.kind)
                && !first.identityKey.isEmpty() && first.identityKey.equals(second.identityKey);
    }

    boolean conflictsWithConfirmed(GuideRomObservation confirmed, String title) {
        String originalPackage = confirmed.candidateScope != null
                ? confirmed.candidateScope.packageName : confirmed.game.packageName;
        String observedPackage = candidateScope != null ? candidateScope.packageName : game.packageName;
        if (!originalPackage.isEmpty() && !observedPackage.isEmpty()
                && !originalPackage.equals(observedPackage)) return true;
        if (nativeApp != null && nativeApp.confirmed && originalPackage.isEmpty()) {
            return !GuideWork.key(title).equals(GuideWork.key(nativeApp.title));
        }
        if (confirmed.nativeApp != null && originalPackage.equals(observedPackage)) return false;
        if (game.state == GameContextSnapshot.State.UNKNOWN && privilegedActivity != null
                && confirmed.privilegedActivity != null
                && !privilegedActivity.sameRecord(confirmed.privilegedActivity)) return true;
        if (game.state == GameContextSnapshot.State.NONE) {
            // A title confirmed while the library is idle can be reused in that same
            // observed emulator process. Exiting a running ROM still ends its context.
            return confirmed.game.state != GameContextSnapshot.State.NONE
                    || game.pid <= 0 || game.pid != confirmed.game.pid
                    || game.packageName.isEmpty()
                    || !game.packageName.equals(confirmed.game.packageName);
        }

        GameContextSnapshot evidence = game.state == GameContextSnapshot.State.ACTIVE ? game : previous;
        if (game.state == GameContextSnapshot.State.UNKNOWN
                && (confirmed.previous.sameIdentity(evidence)
                || evidence.observedAt < Math.max(confirmed.game.observedAt, confirmed.previous.observedAt)
                || (!observedPackage.isEmpty() && !observedPackage.equals(evidence.packageName)))) {
            return false;
        }
        if (evidence.state == GameContextSnapshot.State.NONE) return true;
        if (evidence.state != GameContextSnapshot.State.ACTIVE) return false;
        GameContextSnapshot first = confirmed.game;
        if (first.state == GameContextSnapshot.State.ACTIVE) {
            return !sameLaunch(first, evidence);
        }
        return !evidence.label.isEmpty() && !GuideWork.key(title).equals(GuideWork.key(evidence.label));
    }

    boolean changed(ForegroundAppTracker.Snapshot current, GameContextSnapshot latest,
            String confirmedTitle) {
        String scope = candidateScope != null ? candidateScope.packageName : game.packageName;
        if (!scope.isEmpty() && current != null && current.displayId == Display.DEFAULT_DISPLAY
                && !current.packageName.isEmpty() && !scope.equals(current.packageName)) {
            return true;
        }
        if (nativeApp != null) return false;
        if (previous.sameIdentity(latest) || latest.state == GameContextSnapshot.State.UNKNOWN
                || (!scope.isEmpty() && !scope.equals(latest.packageName))) return false;
        if (latest.observedAt < Math.max(game.observedAt, previous.observedAt)) return false;
        if (latest.state == GameContextSnapshot.State.NONE) {
            return !scope.isEmpty() && game.state != GameContextSnapshot.State.NONE;
        }
        if (game.state != GameContextSnapshot.State.ACTIVE) {
            return confirmedTitle.isEmpty() || latest.label.isEmpty()
                    || !GuideWork.key(confirmedTitle).equals(GuideWork.key(latest.label));
        }
        return game.pid != latest.pid || !game.kind.equals(latest.kind)
                || !game.identityKey.equals(latest.identityKey);
    }
}
