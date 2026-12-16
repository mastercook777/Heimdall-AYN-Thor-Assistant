package com.mastercook777.heimdall;

import android.view.Display;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class GuideRetrievalChecks {
    private GuideRetrievalChecks() {}

    static void run() throws JSONException, InterruptedException, IOException {
        testReleaseLabels();
        testProfileAndLibraryAlias();
        testProfileBindingScope();
        testManualGameRetentionAtIdle();
        testUpperActivityScope();
        testGuideSwitchAndFreshRead();
        testChinesePublisherEvidence();
        testGroundedAnswerUsesOriginalPassages();
    }

    private static void testReleaseLabels() {
        check(GuideWork.key("PS2 \u6076\u9b54\u57ce \u6697\u9ed1\u7684\u8bc5\u5492 \u6c49\u5316\u7248.chd")
                .equals(GuideWork.key("\u6076\u9b54\u57ce\uff1a\u6697\u9ed1\u7684\u8bc5\u5492")),
                "Strip ROM metadata while keeping the complete subtitle");
        check(GuideWork.key("GBA \u585e\u5c14\u8fbe\u4f20\u8bf4 \u7f29\u5c0f\u5e3d\u6c49\u5316\u7248 (USA).gba")
                .equals(GuideWork.key("\u585e\u5c14\u8fbe\u4f20\u8bf4 \u7f29\u5c0f\u5e3d")),
                "Strip chained release qualifiers");
        check(!GuideWork.key("Dark Souls II Scholar of the First Sin")
                .equals(GuideWork.key("Dark Souls II")), "Keep a named edition");
        check(!GuideWork.key("\u4ed9\u5251\u5947\u4fa0\u4f20 4\u7e41\u9ad4\u4e2d\u6587\u7248.iso")
                .equals(GuideWork.key("\u4ed9\u5251\u5947\u4fa0\u4f20 3")),
                "Keep sequel numbers");
    }

    private static void testProfileAndLibraryAlias() {
        String observed = "\u585e\u5c14\u8fbe\u4f20\u8bf4 \u7f29\u5c0f\u5e3d \u6f22\u5316\u7248.gba";
        String profile = "The Legend of Zelda: The Minish Cap";
        String document = profile + " - Guide and Walkthrough - GameFAQs";
        GuideEntry matching = new GuideEntry(document, GuideEntry.TYPE_FILE, "");
        GuideEntry different = new GuideEntry(
                "The Legend of Zelda: A Link to the Past - Walkthrough", GuideEntry.TYPE_FILE, "");
        GuideWork work = GuideWork.forProfile(observed, profile, Arrays.asList(matching, different));
        check(work.title.equals(observed), "Keep the observed display identity");
        check(work.matchesPage(document, ""), "Read the corresponding translated guide offline");
        check(!work.matchesPage(different.title, ""), "Reject other entries in the same series");
        check(work.chineseSearchTitle(Locale.SIMPLIFIED_CHINESE)
                .equals("\u585e\u5c14\u8fbe\u4f20\u8bf4 \u7f29\u5c0f\u5e3d"),
                "Use a cleaned Chinese title for the domestic publisher");
        check(!GuideWork.forProfile(observed, profile, Collections.singletonList(different))
                .matchesName(profile), "Require an independently named imported guide");
        check(!GuideWork.forProfile("Dark Souls III", "Dark Souls II",
                Collections.singletonList(new GuideEntry("Dark Souls II - Walkthrough",
                        GuideEntry.TYPE_FILE, ""))).matchesName("Dark Souls II"),
                "Do not reinterpret a conflicting same-language title");
    }

    private static void testProfileBindingScope() {
        GameProfile active = profile("The Minish Cap", "rom-a");
        GameProfile other = profile("A Link to the Past", "rom-b");
        ForegroundAppTracker.Snapshot upper = upper("emulator");
        GameContextSnapshot rom = new GameContextSnapshot(GameContextSnapshot.State.ACTIVE,
                "emulator", 42, GameContextBinding.KIND_SAF_DOCUMENT, "rom-a",
                "\u7f29\u5c0f\u5e3d.gba", 42L, "");
        GuideRomObservation observation = new GuideRomObservation(upper, upper, rom,
                GameContextSnapshot.UNKNOWN, "", Arrays.asList(active, other));
        check(observation.boundGuideName(active, rom.label, false).equals(active.name),
                "Allow an exact, unique, current ROM binding");
        check(observation.boundGuideName(other, rom.label, false).isEmpty(), "Reject another Profile");
        check(observation.boundGuideName(active, "Other manually chosen game", true).isEmpty(),
                "A manual selection cannot inherit another ROM's alias");
        GuideRomObservation duplicate = new GuideRomObservation(upper, upper, rom,
                GameContextSnapshot.UNKNOWN, "", Arrays.asList(active, profile("Duplicate", "rom-a")));
        check(duplicate.boundGuideName(active, rom.label, false).isEmpty(), "Reject duplicate bindings");
        active.gameContextBinding.label = rom.label;
        GuideRomObservation unknown = new GuideRomObservation(upper, upper, GameContextSnapshot.UNKNOWN,
                GameContextSnapshot.UNKNOWN, "", Arrays.asList(active, other));
        check(unknown.boundGuideName(active, rom.label, true).equals(active.name),
                "A manual confirmation can use its exact saved binding label when detection is unknown");
        check(unknown.boundGuideName(active, rom.label, false).isEmpty(),
                "An unconfirmed label cannot stand in for ROM identity");
        other.gameContextBinding.label = rom.label;
        check(unknown.boundGuideName(active, rom.label, true).isEmpty(),
                "Reject a manual title when several bindings share the same label");
    }

    private static void testManualGameRetentionAtIdle() {
        ForegroundAppTracker.Snapshot upper = upper("emulator");
        GuideRomObservation idle = new GuideRomObservation(upper,
                GameContextSnapshot.none("emulator", 42, ""), GameContextSnapshot.UNKNOWN);
        GuideAskSession manual = new GuideAskSession();
        manual.confirm("Dark Souls II", idle);
        check(manual.canReuseGame(new GuideRomObservation(upper,
                GameContextSnapshot.none("emulator", 42, ""), GameContextSnapshot.UNKNOWN)),
                "Retain a manual selection while the same library stays idle");
        check(!manual.canReuseGame(new GuideRomObservation(upper,
                GameContextSnapshot.none("emulator", 43, ""), GameContextSnapshot.UNKNOWN)),
                "Drop the selection after process replacement");
        GameContextSnapshot running = new GameContextSnapshot(GameContextSnapshot.State.ACTIVE,
                "emulator", 42, GameContextBinding.KIND_SAF_DOCUMENT, "rom-b",
                "Dark Souls III", 44L, "");
        GuideRomObservation newGame = new GuideRomObservation(upper, running, GameContextSnapshot.UNKNOWN);
        check(!manual.canReuseGame(newGame), "Drop a manual title when another ROM starts");
        manual.confirm("Dark Souls III", newGame);
        check(!manual.canReuseGame(idle), "Exiting a running ROM ends the session");
    }

    private static void testUpperActivityScope() throws IOException {
        String upper = "Display #0 (activities from top to bottom):\n"
                + "    topResumedActivity=ActivityRecord{4eca u0 dev.eden.eden_emulator/"
                + "org.yuzu.yuzu_emu.activities.EmulationActivity} t10\n"
                + "    Resumed: ActivityRecord{4eca u0 dev.eden.eden_emulator/"
                + "org.yuzu.yuzu_emu.activities.EmulationActivity} t10\n";
        String lower = "Display #4 (activities from top to bottom):\n"
                + "    topResumedActivity=ActivityRecord{cafe u0 xyz.aethersx2.android/.MainActivity} t12\n";
        UpperGameActivity observation = parseUpper(lower + upper);
        check(observation != null && observation.foreground.displayId == Display.DEFAULT_DISPLAY
                    && observation.foreground.packageName.equals(EdenGameContext.PACKAGE_MAIN)
                    && observation.recordId.equals("4eca"),
                "Read only a unique resumed record from display zero");
        check(parseUpper(lower) == null, "Ignore a matching lower-display app");
        check(parseUpper(upper + "    Resumed: ActivityRecord{beef u0 xyz.aethersx2.android/"
                    + ".MainActivity} t12\n" + lower) == null, "Reject ambiguous upper records");
        check(parseUpper(upper.replace("topResumedActivity=", "topActivity=")
                    .replace("Resumed:", "Recent:")) == null,
                "Ignore recent or visible-but-not-resumed records");
    }

    private static UpperGameActivity parseUpper(String dump) throws IOException {
        return UpperGameActivity.parse(new BufferedReader(new StringReader(dump)), 150L);
    }

    private static void testGuideSwitchAndFreshRead() {
        String pkg = EdenGameContext.PACKAGE_MAIN;
        UpperGameActivity first = new UpperGameActivity(pkg, "EmulationActivity", "ca11", 50L);
        UpperGameActivity next = new UpperGameActivity(pkg, "EmulationActivity", "ca12", 75L);
        GameContextSnapshot a = EdenGameContext.snapshot(pkg, 42,
                "0100000000000011", "Diablo III: Eternal Collection", 35L);
        GameContextSnapshot b = EdenGameContext.snapshot(pkg, 42,
                "0100000000000022", "Diablo II: Resurrected", 68L);
        GuideRomObservation firstRead = new GuideRomObservation(first.foreground, first.foreground,
                a, GameContextSnapshot.UNKNOWN, "", Collections.emptyList(), null, first);
        GuideRomObservation nextRead = new GuideRomObservation(next.foreground, next.foreground,
                b, GameContextSnapshot.UNKNOWN, "", Collections.emptyList(), null, next);
        GuideAskSession session = new GuideAskSession();
        session.confirm(a.label, firstRead);
        check(firstRead.matchesFreshRead(new ShizukuGameContextController.GuideRead(first, a), a.label),
                "A fresh observation of the same game can show the answer");
        check(!firstRead.matchesFreshRead(new ShizukuGameContextController.GuideRead(next, b), a.label),
                "Drop an answer after a same-process work change");
        check(session.conflictsWith(nextRead) && nextRead.verifiedTitle().equals(b.label),
                "A trustworthy new ROM can replace the previous game without manual confirmation");
        GuideRomObservation delayed = new GuideRomObservation(first.foreground, first.foreground,
                GameContextSnapshot.UNKNOWN, GameContextSnapshot.UNKNOWN, "",
                Collections.emptyList(), null, first);
        GuideRomObservation changedWhileDelayed = new GuideRomObservation(next.foreground, next.foreground,
                GameContextSnapshot.UNKNOWN, GameContextSnapshot.UNKNOWN, "",
                Collections.emptyList(), null, next);
        check(session.canReuseGame(delayed) && !session.canReuseGame(changedWhileDelayed),
                "Preserve context only through a read gap in the same observed launch");
        check(!firstRead.matchesFreshRead(
                    new ShizukuGameContextController.GuideRead(first, GameContextSnapshot.UNKNOWN), a.label),
                "An unverified result cannot be delivered as a current-game answer");
        GameContextSnapshot idOnly = EdenGameContext.snapshot(pkg, 42,
                "0100000000000033", "", 69L);
        GuideRomObservation opaque = new GuideRomObservation(next.foreground, idOnly, GameContextSnapshot.UNKNOWN);
        check(opaque.verifiedTitle().isEmpty() && opaque.detectedCandidate().isEmpty(),
                "A valid opaque ID cannot be used as a human title");
    }

    private static void testChinesePublisherEvidence() throws InterruptedException {
        GuideWork game = new GuideWork("\u6697\u9ed1\u7834\u574f\u795e3");
        String html = "<a href=\"https://www.gamersky.com/handbook/202401/12345.shtml\">"
                + "\u300a\u6697\u9ed1\u7834\u574f\u795e<em>3</em>\u300b\u6280\u80fd\u653b\u7565</a>"
                + "<a href='//www.gamersky.com/handbook/202401/12346.shtml'>"
                + "\u300a\u6697\u9ed1\u7834\u574f\u795e4\u300b\u653b\u7565</a>"
                + "<a href='https://www.gamersky.com.example/handbook/202401/12347.shtml'>"
                + "\u300a\u6697\u9ed1\u7834\u574f\u795e3\u300b\u653b\u7565</a>";
        Map<String, String> links = GuideAskPublicWeb.chineseArticles(html, game, false);
        check(links.size() == 1 && links.keySet().iterator().next().contains("12345.shtml"),
                "Keep only the exact work from the allowed publisher");
        String article = "<div class='Mid2L_con'><div><p>First shrine route</p></div>"
                + "<p>Second checkpoint</p></div><aside>Another game's spoilers</aside>";
        String body = GuideAskPublicWeb.chineseArticleBody(article);
        check(body.contains("First shrine route") && body.contains("Second checkpoint")
                && !body.contains("spoilers"), "Read the bounded article body only");
        check(GuideAskPublicWeb.chineseArticleBody("<div class='Mid2L_con'>Incomplete").isEmpty(),
                "Skip an incomplete publisher body");

        String topic = "https://ol.gamersky.com/z/diablo3/201512/692054.shtml";
        String heading = "\u6697\u9ed13 2.4\u7248\u672c\u5957\u88c5\u5730\u4e0b\u57ce\u5165\u53e3";
        GuideWork english = new GuideWork("Diablo III: Eternal Collection");
        check("diablo 3".equals(english.chinesePublisherQuery(Locale.SIMPLIFIED_CHINESE))
                        && "\u6697\u9ed1\u7834\u574f\u795e3".equals(
                                game.chinesePublisherQuery(Locale.SIMPLIFIED_CHINESE)),
                "Search number variants and keep the original Chinese name");
        check("dark souls 2".equals(new GuideWork("Dark Souls II")
                        .chinesePublisherQuery(Locale.SIMPLIFIED_CHINESE)),
                "Roman numeral conversion applies to other sequels");
        check(GuideAskWebSources.allowsShared(topic)
                        && GuideAskPublicWeb.chineseArticles(
                            "<a href='" + topic + "'>" + heading + "</a>", english, false).containsKey(topic),
                "The publisher's topic and numbered heading agree");
        check(GuideAskSearch.findWebPassages(heading,
                        "Enter the set dungeon portal at the west gate of the ruins.",
                        topic, "set dungeon west gate", "", "", english).size() == 1,
                "A verified topic heading passes into the evidence pipeline");
        check(!english.matchesPage("\u6697\u9ed14\u5957\u88c5\u653b\u7565", topic)
                        && !english.matchesPage("\u6697\u9ed130\u653b\u7565", topic)
                        && !english.matchesPage("\u6697\u9ed13\u91cd\u5236\u7248\u653b\u7565", topic)
                        && !english.matchesPage(heading, topic.replace("diablo3", "diablo4"))
                        && !english.matchesPage("\u300a\u6697\u9ed14\u300b\u6697\u9ed13", topic),
                "Reject a neighboring sequel, named edition, wrong topic or conflicting work");
        check(!GuideAskWebSources.allowsShared(topic.replace("/z/diablo3", "/news"))
                        && !GuideAskWebSources.allowsShared(topic.replace("ol.gamersky.com", "ol.gamersky.com.example"))
                        && !GuideAskWebSources.allowsShared(topic + "?ref=other"),
                "Accept only known public article URLs");
        String island = "https://www.gamersky.com/handbook/202212/1549072.shtml";
        GuideWork ff = new GuideWork("\u6700\u7ec8\u5e7b\u60f314");
        check(GuideAskPublicWeb.chineseArticles(
                        "<a href='" + island + "'>\u300a\u6700\u7ec8\u5e7b\u60f314\u300b\u65e0\u4eba\u5c9b\u653b\u7565</a>",
                        ff, false).containsKey(island)
                        && !GuideAskPublicWeb.chineseArticles(
                            "<a href='" + island + "'>\u300a\u6700\u7ec8\u5e7b\u60f316\u300b\u653b\u7565</a>",
                            ff, false).containsKey(island), "Preserve the same-work handbook gate");
    }

    private static void testGroundedAnswerUsesOriginalPassages() throws JSONException {
        GuideEntry file = new GuideEntry("Example walkthrough", GuideEntry.TYPE_FILE, "");
        GuideAskSearch.Source first = new GuideAskSearch.Source(file, file.title,
                "The first entrance requires a key.", "fingerprint", 12, "");
        GuideAskSearch.Source second = new GuideAskSearch.Source(file, file.title,
                "The west gate leads to the Clock Tower.", "fingerprint", 90, "");
        List<GuideAskSearch.Source> choices = GuideAskPanel.uniqueSources(
                Arrays.asList(first, second, first));
        check(choices.equals(Arrays.asList(first, second)), "Keep distinct excerpts in one file");
        JSONObject step = new JSONObject().put("text", "\u4ece\u897f\u95e8\u8fdb\u5165\u949f\u697c\u3002")
                .put("source", 2);
        JSONObject response = new JSONObject().put("steps", new JSONArray().put(step));
        GuideAskCloud.Answer answer = GuideAskCloud.validatedAnswer(response, choices,
                Locale.SIMPLIFIED_CHINESE, null);
        check(answer != null && answer.sources.equals(Collections.singletonList(second))
                        && answer.sources.get(0).anchor == 90
                        && answer.sources.get(0).excerpt.equals("The west gate leads to the Clock Tower."),
                "Resolve the citation and anchor from the exact passage already held by the app");
        step.put("source", 0);
        check(GuideAskCloud.validatedAnswer(response, choices, Locale.SIMPLIFIED_CHINESE, null) == null,
                "Reject missing or invented evidence IDs");
        step.put("source", 2).put("text", "Go west to the Clock Tower.");
        check(GuideAskCloud.validatedAnswer(response, choices, Locale.SIMPLIFIED_CHINESE, null) == null,
                "Keep the answer language gate");
        check(GuideAskTopic.continues("\u600e\u4e48\u8865\u5145\u5b83\u7684\u80fd\u91cf")
                        && GuideAskTopic.continues("\u5982\u4f55\u6062\u5fa9\u7260\u7684\u9ad4\u529b\uff1f")
                        && !GuideAskTopic.continues("\u600e\u4e48\u8865\u5145\u836f\u6c34"),
                "A Chinese question with a prior item reference stays in the active task");
    }

    private static ForegroundAppTracker.Snapshot upper(String name) {
        return new ForegroundAppTracker.Snapshot(name, "", "", Display.DEFAULT_DISPLAY, 42L);
    }

    private static GameProfile profile(String name, String key) {
        GameProfile profile = new GameProfile(name, "", "emulator", Collections.emptyList());
        profile.gameContextBinding = new GameContextBinding();
        profile.gameContextBinding.kind = GameContextBinding.KIND_SAF_DOCUMENT;
        profile.gameContextBinding.identityKey = key;
        return profile;
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
