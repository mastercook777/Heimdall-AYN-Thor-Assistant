package com.mastercook777.heimdall;

import java.util.ArrayList;
import java.util.List;

/** The current Guide conversation. Only the explicit Save action writes to the archive. */
final class GuideAskSession {
    private static final int MAX_TURNS = 8;
    private static final int MAX_CONTEXT_TURNS = 3;

    static final class Turn {
        final String question;
        final String prompt;
        final String answer;
        final String status;
        final String clarification;
        final String scene;
        final List<GuideAskSearch.Source> sources;
        final long time;
        final int topic;
        final boolean verified;
        boolean saved;

        Turn(String question, String prompt, String answer, String status, String clarification,
                String scene, List<GuideAskSearch.Source> sources, long time, int topic,
                boolean verified) {
            this.question = question;
            this.prompt = prompt;
            this.answer = answer;
            this.status = status;
            this.clarification = clarification;
            this.scene = scene;
            this.sources = new ArrayList<>(sources);
            this.time = time;
            this.topic = topic;
            this.verified = verified;
        }
    }

    final List<Turn> turns = new ArrayList<>();
    String game = "";
    GuideRomObservation observation;
    boolean confirmedManually;
    String draft = "";
    int scrollY;
    private int topic;

    void confirm(String title, GuideRomObservation confirmed) {
        if (!GuideWork.key(game).equals(GuideWork.key(title)) || conflictsWith(confirmed)) {
            clearConversation();
        }
        game = title;
        observation = confirmed;
    }

    void confirmManually(String title, GuideRomObservation confirmed) {
        confirm(title, confirmed);
        confirmedManually = true;
    }

    boolean conflictsWith(GuideRomObservation current) {
        return observation != null && current != null && current.conflictsWithConfirmed(observation, game);
    }

    boolean canReuseGame(GuideRomObservation current) {
        return !game.isEmpty() && observation != null && !conflictsWith(current);
    }

    void clearConversation() {
        turns.clear();
        newTopic();
        game = "";
        observation = null;
        confirmedManually = false;
        scrollY = 0;
    }

    void append(Turn turn) {
        if (turns.size() == MAX_TURNS) turns.remove(0);
        turns.add(turn);
    }

    void forgetSaved(long time, String question) {
        for (Turn turn : turns) {
            if (turn.time == time && question.equals(GuideAskSearch.bounded(turn.prompt, 350))) {
                turn.saved = false;
            }
        }
    }

    void newTopic() {
        topic++;
        scrollY = 0;
    }

    int activeTopic() {
        return topic;
    }

    Turn latest() {
        if (turns.isEmpty()) return null;
        Turn last = turns.get(turns.size() - 1);
        return last.topic == topic ? last : null;
    }

    List<Turn> context() {
        List<Turn> recent = new ArrayList<>(MAX_CONTEXT_TURNS);
        for (Turn turn : turns.subList(Math.max(0, turns.size() - MAX_CONTEXT_TURNS), turns.size())) {
            if (turn.topic == topic) recent.add(turn);
        }
        return recent;
    }
}
