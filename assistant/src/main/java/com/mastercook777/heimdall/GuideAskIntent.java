package com.mastercook777.heimdall;

import java.util.regex.Pattern;

final class GuideAskIntent {
    private static final Pattern SCREEN_REFERENCE = Pattern.compile(
            "\u8fd9[\u91cc\u8fb9\u6247\u4e2a\u9053\u9898]|\u9019[\u88e1\u908a\u6247\u500b\u9053\u984c]"
            + "|\u753b\u9762[\u4e0a\u91cc\u4e2d]|\u87a2\u5e55[\u4e0a\u88e1\u4e2d]"
            + "|\\b(?:here|on (?:the )?screen|this (?:door|option|room|enemy|platform|screen|puzzle))\\b");
    private static final Pattern VAGUE_QUESTION = Pattern.compile(
            "(?:\u4e0b\u4e00\u6b65(?:\u53bb\u54ea)?|\u600e\u4e48\u8fc7|\u600e\u4e48\u529e"
            + "|\u8a72\u600e\u9ebc\u8fa6|\u600e\u9ebc\u904e|\u600e\u9ebc\u8fa6"
            + "|what next|what now|what do i do next|how do i proceed)");
    final boolean playerLed;
    final String nativePrimary;
    final String englishPrimary;
    final String nativeContext;
    final String englishContext;

    private GuideAskIntent(boolean playerLed, String nativePrimary, String englishPrimary,
            String nativeContext, String englishContext) {
        this.playerLed = playerLed;
        this.nativePrimary = nativePrimary;
        this.englishPrimary = englishPrimary;
        this.nativeContext = nativeContext;
        this.englishContext = englishContext;
    }

    static boolean usesScreen(String playerQuestion, boolean confirmed, GuideAskCloud.Scene textAnalysis) {
        return playerQuestion.isEmpty() || confirmed
                || (!hasSpecificQuestion(textAnalysis)
                    && GuideAskSearch.searchKeywords(playerQuestion).isEmpty())
                || referencesScreen(playerQuestion) || textAnalysis.requiresScreen;
    }

    static GuideAskIntent resolve(String playerQuestion, boolean confirmed,
            GuideAskCloud.Scene textAnalysis, GuideAskCloud.Scene scene) {
        if (!playerQuestion.isEmpty()) {
            GuideAskCloud.Scene question = confirmed ? scene : textAnalysis;
            String written = GuideAskSearch.canonicalWording(playerQuestion);
            boolean visualReference = !hasSpecificQuestion(question) && scene.screenIdentifiesQuestion
                    && usesScreen(playerQuestion, confirmed, textAnalysis);
            String nativeAnchor = visualReference ? scene.objective : question.questionAnchor;
            String englishAnchor = visualReference ? scene.englishObjective : question.englishQuestionAnchor;
            return new GuideAskIntent(true, join(written, nativeAnchor),
                    englishAnchor.isEmpty() ? written : englishAnchor,
                    join(scene.objective, scene.originalClues),
                    join(scene.englishObjective, scene.englishClues));
        }
        String nativeAnchor = scene.objective.isEmpty() ? scene.originalClues : scene.objective;
        String englishAnchor = scene.englishObjective.isEmpty() ? scene.englishClues
                : scene.englishObjective;
        return new GuideAskIntent(false, nativeAnchor, englishAnchor,
                scene.originalClues, scene.englishClues);
    }

    static boolean hasSpecificQuestion(GuideAskCloud.Scene text) {
        return text.specificQuestion || !text.questionAnchor.isEmpty()
                || !text.englishQuestionAnchor.isEmpty();
    }

    private static boolean referencesScreen(String question) {
        return needsFreshScreen(question, false);
    }

    static boolean needsFreshScreen(String question, boolean hasTask) {
        String normalized = GuideAskSearch.normalize(question);
        return SCREEN_REFERENCE.matcher(normalized).find()
                || (!hasTask && VAGUE_QUESTION.matcher(GuideAskWebSources.words(normalized)).matches());
    }

    String primary() {
        return join(nativePrimary, englishPrimary);
    }

    String context() {
        return join(nativeContext, englishContext);
    }

    private static String join(String first, String second) {
        return first.equals(second) ? first : (first + " " + second).trim();
    }
}
