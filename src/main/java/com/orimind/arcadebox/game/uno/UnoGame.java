package com.orimind.arcadebox.game.uno;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** UNO: игрок (индекс 0) против трёх ботов. */
public final class UnoGame {

    public enum Color {
        RED(0xFFFF4D4D),
        YELLOW(0xFFFFC83D),
        GREEN(0xFF34D17A),
        BLUE(0xFF3D8BFF),
        WILD(0xFFB06BFF);

        public final int argb;

        Color(int argb) {
            this.argb = argb;
        }

        public static Color[] playable() {
            return new Color[] { RED, YELLOW, GREEN, BLUE };
        }
    }

    public enum Kind { NUMBER, SKIP, REVERSE, DRAW2, WILD, WILD4 }

    public record Card(Color color, Kind kind, int number) {

        public String label() {
            return switch (kind) {
                case NUMBER -> Integer.toString(number);
                case SKIP -> "X";
                case REVERSE -> "R";
                case DRAW2 -> "+2";
                case WILD -> "W";
                case WILD4 -> "+4";
            };
        }

        public boolean wild() {
            return color == Color.WILD;
        }
    }

    public static final int PLAYERS = 4;
    public static final int START_CARDS = 7;

    private final Random random = new Random();
    private final List<Card> deck = new ArrayList<>();
    private final List<Card> discard = new ArrayList<>();

    public final List<List<Card>> hands = new ArrayList<>();
    public Color activeColor = Color.RED;
    public int current;
    public int direction = 1;
    public boolean awaitColor;
    public boolean finished;
    public int winner = -1;

    private Card lastPlayed;

    public UnoGame() {
        reset();
    }

    public void reset() {
        deck.clear();
        discard.clear();
        hands.clear();
        direction = 1;
        current = 0;
        awaitColor = false;
        finished = false;
        winner = -1;
        lastPlayed = null;

        for (Color color : Color.playable()) {
            deck.add(new Card(color, Kind.NUMBER, 0));
            for (int n = 1; n <= 9; n++) {
                deck.add(new Card(color, Kind.NUMBER, n));
                deck.add(new Card(color, Kind.NUMBER, n));
            }
            for (int i = 0; i < 2; i++) {
                deck.add(new Card(color, Kind.SKIP, -1));
                deck.add(new Card(color, Kind.REVERSE, -1));
                deck.add(new Card(color, Kind.DRAW2, -1));
            }
        }
        for (int i = 0; i < 4; i++) {
            deck.add(new Card(Color.WILD, Kind.WILD, -1));
            deck.add(new Card(Color.WILD, Kind.WILD4, -1));
        }
        Collections.shuffle(deck, random);

        for (int p = 0; p < PLAYERS; p++) {
            List<Card> hand = new ArrayList<>();
            for (int i = 0; i < START_CARDS; i++) {
                hand.add(deck.remove(0));
            }
            hands.add(hand);
        }

        Card first = deck.remove(0);
        while (first.wild()) {
            deck.add(first);
            first = deck.remove(0);
        }
        discard.add(first);
        activeColor = first.color();
    }

    public Card top() {
        return discard.get(discard.size() - 1);
    }

    public int deckLeft() {
        return deck.size();
    }

    public List<Card> playerHand() {
        return hands.get(0);
    }

    public boolean playerTurn() {
        return !finished && current == 0 && !awaitColor;
    }

    public boolean playable(Card card) {
        if (card.wild()) {
            return true;
        }
        if (card.color() == activeColor) {
            return true;
        }
        Card top = top();
        if (card.kind() == Kind.NUMBER && top.kind() == Kind.NUMBER) {
            return card.number() == top.number();
        }
        return card.kind() == top.kind() && card.kind() != Kind.NUMBER;
    }

    public boolean playerPlay(Card card) {
        if (!playerTurn()) {
            return false;
        }
        List<Card> hand = hands.get(0);
        if (!hand.contains(card) || !playable(card)) {
            return false;
        }
        hand.remove(card);
        discard.add(card);
        lastPlayed = card;

        if (card.wild()) {
            if (hand.isEmpty()) {
                activeColor = Color.RED;
                applyAndAdvance(card, 0);
                runBots();
                return true;
            }
            awaitColor = true;
            return true;
        }

        activeColor = card.color();
        applyAndAdvance(card, 0);
        runBots();
        return true;
    }

    public void chooseColor(Color color) {
        if (!awaitColor || color == Color.WILD || lastPlayed == null) {
            return;
        }
        activeColor = color;
        awaitColor = false;
        applyAndAdvance(lastPlayed, 0);
        runBots();
    }

    public void playerDraw() {
        if (!playerTurn()) {
            return;
        }
        Card card = drawCard();
        if (card != null) {
            hands.get(0).add(card);
        }
        advance(1);
        runBots();
    }

    private void runBots() {
        int guard = 0;
        while (!finished && !awaitColor && current != 0 && guard < 64) {
            guard++;
            botTurn();
        }
    }

    private void botTurn() {
        List<Card> hand = hands.get(current);
        Card pick = null;
        for (Card card : hand) {
            if (playable(card)) {
                pick = card;
                break;
            }
        }
        if (pick == null) {
            Card drawn = drawCard();
            if (drawn != null) {
                hand.add(drawn);
                if (playable(drawn)) {
                    pick = drawn;
                }
            }
        }
        if (pick == null) {
            advance(1);
            return;
        }
        hand.remove(pick);
        discard.add(pick);
        lastPlayed = pick;
        activeColor = pick.wild() ? bestColor(hand) : pick.color();
        applyAndAdvance(pick, current);
    }

    private void applyAndAdvance(Card card, int who) {
        if (hands.get(who).isEmpty()) {
            finished = true;
            winner = who;
            return;
        }
        switch (card.kind()) {
            case SKIP -> advance(2);
            case REVERSE -> {
                direction = -direction;
                advance(1);
            }
            case DRAW2 -> {
                drawTo(offset(1), 2);
                advance(2);
            }
            case WILD4 -> {
                drawTo(offset(1), 4);
                advance(2);
            }
            default -> advance(1);
        }
    }

    private void drawTo(int player, int count) {
        for (int i = 0; i < count; i++) {
            Card card = drawCard();
            if (card != null) {
                hands.get(player).add(card);
            }
        }
    }

    private Card drawCard() {
        if (deck.isEmpty()) {
            if (discard.size() <= 1) {
                return null;
            }
            Card keep = discard.remove(discard.size() - 1);
            deck.addAll(discard);
            discard.clear();
            discard.add(keep);
            Collections.shuffle(deck, random);
        }
        return deck.isEmpty() ? null : deck.remove(0);
    }

    private Color bestColor(List<Card> hand) {
        Color[] colors = Color.playable();
        int[] counts = new int[colors.length];
        for (Card card : hand) {
            for (int i = 0; i < colors.length; i++) {
                if (card.color() == colors[i]) {
                    counts[i]++;
                }
            }
        }
        int best = 0;
        for (int i = 1; i < colors.length; i++) {
            if (counts[i] > counts[best]) {
                best = i;
            }
        }
        return colors[best];
    }

    private int offset(int steps) {
        return ((current + direction * steps) % PLAYERS + PLAYERS) % PLAYERS;
    }

    private void advance(int steps) {
        current = offset(steps);
    }
}
