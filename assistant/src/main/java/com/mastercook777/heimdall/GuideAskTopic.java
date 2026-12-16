package com.mastercook777.heimdall;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

final class GuideAskTopic {
    enum Lookup { AUTOMATIC, SOURCES, LOCAL, WEB }
    private static final Pattern FOLLOW_UP = Pattern.compile(
            "^(?:why[\\s?]*$|why (?:this step|that step|that one|is it|is that|do that)|"
            + "what (?:next|now|about (?:it|that)|do you mean)|where is (?:it|that)|"
            + "how (?:so|do i do (?:it|that))|and then|"
            + "\u4e3a\u4ec0\u4e48[\\s?]*$|\u70ba\u4ec0\u9ebc[\\s?]*$|"
            + "(?:\u4e3a\u4ec0\u4e48|\u70ba\u4ec0\u9ebc)(?:\u662f\u5b83|\u5148\u53bb\u90a3|\u662f\u9019|\u662f\u8fd9)|"
            + "\u7136\u540e\u5462|\u7136\u5f8c\u5462|\u63a5\u4e0b[\u6765\u4f86]|"
            + "\u4e0b\u4e00\u6b65(?:\u5462|\u600e\u4e48|\u600e\u9ebc|[\\s?]*$)|"
            + "(?:\u90a3\u4e48|\u90a3\u9ebc|\u90a3)(?:\u6211|\u8fd9|\u9019|\u5b83|\u600e|\u53bb|\u7b2c)|"
            + "(?:\u600e[\u4e48\u9ebc\u6837\u6a23]|\u5982\u4f55).{0,16}[\u5b83\u7260]"
            + "(?:\u7684|\u5417|\u55ce|\u5462|[\\s?]*$)|"
            + "\u5b83\u5728\u54ea|\u8fd9\u4e00\u6b65|\u9019\u4e00\u6b65)");
    private static final Pattern PROGRESS = Pattern.compile(
            "^(?:i (?:already |just )?(?:got|tried|reached|opened|unlocked|defeated|used|found|did)\\b|"
            + "i(?:'m| am) (?:here|there|at|in)\\b|(?:\u6211)?(?:\u5df2\u7ecf|\u5df2\u7d93|\u521a|\u525b)?"
            + "(?:\u62ff\u5230|\u5230\u4e86|\u6253\u5f00\u4e86|\u6253\u958b\u4e86|\u627e\u5230|\u89e3\u9501\u4e86|\u89e3\u9396\u4e86|"
            + "\u8bd5\u4e86|\u8a66\u4e86|\u6253\u8d62\u4e86|\u6253\u8d0f\u4e86|\u7528\u4e86|\u6309\u4f60\u8bf4\u7684|\u6309\u4f60\u8aaa\u7684))");
    private static final Pattern CONTINUATION = Pattern.compile(
            "\\b(?:then|still|but|now|next)\\b|\u7136\u540e|\u7136\u5f8c|\u8fd8\u662f|\u9084\u662f|\u4f46|"
            + "\u4e0b\u4e00\u6b65|\u63a5\u4e0b|\u73b0\u5728|\u73fe\u5728|\u600e\u4e48\u529e|\u600e\u9ebc\u8fa6");
    private static final Pattern VERIFY = Pattern.compile(
            "\\b(?:verify|cite|cite your sources|look it up|search online|sources? please)\\b|"
            + "\u67e5[\u8bc1\u8b49]|[\u67e5\u627e]\u51fa[\u5904\u8655]|\u51fa\u5904\u662f|\u51fa\u8655\u662f|\u7f51\u4e0a\u67e5|\u7db2\u4e0a\u67e5|"
            + "\u8054\u7f51\u67e5|\u806f\u7db2\u67e5|\u653b\u7565\u539f\u6587");
    private static final Pattern LOCAL = Pattern.compile(
            "\\b(?:local guide|imported guide)\\b|\u672c[\u5730\u673a\u6a5f]\u653b\u7565|\u5df2\u5bfc\u5165\u7684\u653b\u7565|\u5df2\u532f\u5165\u7684\u653b\u7565");
    private static final Pattern WEB = Pattern.compile(
            "\\b(?:search (?:the web|online)|look (?:online|on the web))\\b|"
            + "\u8054\u7f51|\u806f\u7db2|\u7f51\u4e0a\u67e5|\u7db2\u4e0a\u67e5|\u4e0a\u7f51\u67e5|\u4e0a\u7db2\u67e5");
    private static final Pattern SOURCE_FOLLOW_UP = Pattern.compile(
            "^(?:sources?\\s*(?:please)?|(?:what(?:'s| is) the )?source|cite your sources?|"
            + "\u6709\u51fa[\u5904\u8655](?:\u5417|\u55ce)?|\u51fa[\u5904\u8655]\u5728\u54ea|"
            + "(?:\u5e2e\u6211|\u5e6b\u6211|\u8bf7|\u8acb)?(?:\u8054\u7f51|\u806f\u7db2)?"
            + "(?:\u67e5\u4e00\u4e0b|\u67e5|\u627e)(?:\u67e5|\u627e)?"
            + "(?:\u51fa[\u5904\u8655]|(?:\u672c[\u5730\u673a\u6a5f])?\u653b\u7565)?)"
            + "[\\s?!.\\u3002]*$");
    private static final Pattern WALKTHROUGH = Pattern.compile(
            "\\b(?:where|how (?:do|can|to)|route|walkthrough|unlock|boss|next objective)\\b|"
            + "\u5728\u54ea|\u53bb\u54ea|\u4e0b\u4e00\u6b65|\u600e\u4e48|\u600e\u9ebc|\u5982\u4f55|"
            + "\u653b\u7565|\u89e3\u9501|\u89e3\u9396");

    private GuideAskTopic() {}

    static boolean continues(String question) {
        String text = normalize(question);
        return FOLLOW_UP.matcher(text).find()
                || (PROGRESS.matcher(text).find() && CONTINUATION.matcher(text).find());
    }

    static Lookup lookup(String question) {
        String text = normalize(question);
        if (WEB.matcher(text).find()) return Lookup.WEB;
        if (LOCAL.matcher(text).find()) return Lookup.LOCAL;
        return VERIFY.matcher(text).find() || SOURCE_FOLLOW_UP.matcher(text).matches()
                ? Lookup.SOURCES : Lookup.AUTOMATIC;
    }

    static boolean isSourceFollowUp(String question) {
        return SOURCE_FOLLOW_UP.matcher(normalize(question)).matches();
    }

    static boolean benefitsFromWebGuide(String question) {
        return WALKTHROUGH.matcher(normalize(question)).find();
    }

    static boolean isClarificationReply(String text) {
        String normalized = normalize(text);
        return normalized.length() <= 70 && !normalized.contains("?")
                && lookup(normalized) == Lookup.AUTOMATIC && !benefitsFromWebGuide(normalized);
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).trim().toLowerCase(Locale.ROOT);
    }
}
