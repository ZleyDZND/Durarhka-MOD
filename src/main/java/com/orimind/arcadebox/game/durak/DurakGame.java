package com.orimind.arcadebox.game.durak;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Подкидной дурак 1 на 1 против бота, колода 36 карт.
 * Упрощение: когда бот защищается и не может отбиться, он забирает карты сразу,
 * без дополнительного круга подкидывания.
 */
public final class DurakGame {

    public enum Suit { SPADES, HEARTS, DIAMONDS, CLUBS }

    public enum Phase { PLAYER_ATTACK, PLAYER_DEFEND, FINISHED }

    public enum Result { NONE, PLAYER_WON, BOT_WON, DRAW }

    public record Card(int rank, Suit suit) {

        public String rankLabel() {
            return switch (rank) {
                case 11 -> "J";
                case 12 -> "Q";
                case 13 -> "K";
                case 14 -> "A";
                default -> Integer.toString(rank);
            };
        }

        public String suitSymbol() {
            return switch (suit) {
                case SPADES -> "\u2660";
                case HEARTS -> "\u2665";
                case DIAMONDS -> "\u2666";
                case CLUBS -> "\u2663";
            };
        }

        public boolean red() {
            return suit == Suit.HEARTS || suit == Suit.DIAMONDS;
        }

        public String label() {
            return rankLabel() + suitSymbol();
        }
    }

    public static final int HAND_SIZE = 6;
    public static final int MAX_ATTACK = 6;

    private final Random random = new Random();

    public final List<Card> deck = new ArrayList<>();
    public final List<Card> playerHand = new ArrayList<>();
    public final List<Card> botHand = new ArrayList<>();
    public final List<Card> attackCards = new ArrayList<>();
    public final List<Card> defenceCards = new ArrayList<>();
    public final List<Card> discardPile = new ArrayList<>();

    public Card trumpCard;
    public Suit trump;
    public boolean playerAttacks;
    public Phase phase = Phase.PLAYER_ATTACK;
    public Result result = Result.NONE;

    public DurakGame() {
        reset();
    }

    public void reset() {
        deck.clear();
        playerHand.clear();
        botHand.clear();
        attackCards.clear();
        defenceCards.clear();
        discardPile.clear();
        result = Result.NONE;

        for (Suit suit : Suit.values()) {
            for (int rank = 6; rank <= 14; rank++) {
                deck.add(new Card(rank, suit));
            }
        }
        Collections.shuffle(deck, random);

        trumpCard = deck.get(deck.size() - 1);
        trump = trumpCard.suit();

        for (int i = 0; i < HAND_SIZE; i++) {
            playerHand.add(deck.remove(0));
            botHand.add(deck.remove(0));
        }

        playerAttacks = true;
        phase = Phase.PLAYER_ATTACK;
        sortPlayerHand();
    }

    public boolean isFinished() {
        return phase == Phase.FINISHED;
    }

    public int deckLeft() {
        return deck.size();
    }

    public boolean beats(Card defence, Card attack) {
        if (defence.suit() == attack.suit()) {
            return defence.rank() > attack.rank();
        }
        return defence.suit() == trump && attack.suit() != trump;
    }

    /** Можно ли сейчас положить эту карту в атаку. */
    public boolean canAdd(Card card) {
        if (phase == Phase.FINISHED || !playerAttacks) {
            return false;
        }
        if (attackCards.size() >= MAX_ATTACK) {
            return false;
        }
        if (attackCards.size() != defenceCards.size()) {
            return false;
        }
        if (attackCards.isEmpty()) {
            return true;
        }
        if (botHand.isEmpty()) {
            return false;
        }
        return rankOnTable(card.rank());
    }

    /** Может ли эта карта побить текущую непокрытую карту атаки. */
    public boolean canDefendWith(Card card) {
        if (phase != Phase.PLAYER_DEFEND || playerAttacks) {
            return false;
        }
        if (defenceCards.size() >= attackCards.size()) {
            return false;
        }
        return beats(card, attackCards.get(defenceCards.size()));
    }

    public boolean playerAttack(Card card) {
        if (phase != Phase.PLAYER_ATTACK || !playerAttacks) {
            return false;
        }
        if (!playerHand.contains(card) || !canAdd(card)) {
            return false;
        }
        playerHand.remove(card);
        attackCards.add(card);
        botDefend();
        return true;
    }

    public boolean playerDefend(Card card) {
        if (!canDefendWith(card) || !playerHand.contains(card)) {
            return false;
        }
        playerHand.remove(card);
        defenceCards.add(card);
        botContinueAttack();
        return true;
    }

    /** Атакующий игрок говорит «бито». */
    public boolean playerDone() {
        if (phase != Phase.PLAYER_ATTACK || !playerAttacks) {
            return false;
        }
        if (attackCards.isEmpty() || attackCards.size() != defenceCards.size()) {
            return false;
        }
        moveTableToDiscard();
        refill(true);
        beginBotAttack();
        return true;
    }

    /** Защищающийся игрок берёт карты. */
    public boolean playerTake() {
        if (phase != Phase.PLAYER_DEFEND || playerAttacks) {
            return false;
        }
        playerHand.addAll(attackCards);
        playerHand.addAll(defenceCards);
        clearTable();
        refill(false);
        beginBotAttack();
        return true;
    }

    private void botDefend() {
        Card target = attackCards.get(defenceCards.size());
        Card best = null;
        for (Card card : botHand) {
            if (beats(card, target) && (best == null || weight(card) < weight(best))) {
                best = card;
            }
        }
        if (best == null) {
            botHand.addAll(attackCards);
            botHand.addAll(defenceCards);
            clearTable();
            refill(true);
            beginPlayerAttack();
            return;
        }
        botHand.remove(best);
        defenceCards.add(best);
        phase = Phase.PLAYER_ATTACK;
    }

    private void botContinueAttack() {
        if (attackCards.size() < MAX_ATTACK && !playerHand.isEmpty()) {
            Card add = null;
            for (Card card : botHand) {
                if (rankOnTable(card.rank()) && (add == null || weight(card) < weight(add))) {
                    add = card;
                }
            }
            if (add != null) {
                botHand.remove(add);
                attackCards.add(add);
                phase = Phase.PLAYER_DEFEND;
                return;
            }
        }
        moveTableToDiscard();
        refill(false);
        beginPlayerAttack();
    }

    private void beginPlayerAttack() {
        playerAttacks = true;
        sortPlayerHand();
        if (checkEnd()) {
            return;
        }
        phase = Phase.PLAYER_ATTACK;
    }

    private void beginBotAttack() {
        playerAttacks = false;
        sortPlayerHand();
        if (checkEnd()) {
            return;
        }
        Card lowest = null;
        for (Card card : botHand) {
            if (lowest == null || weight(card) < weight(lowest)) {
                lowest = card;
            }
        }
        if (lowest == null) {
            phase = Phase.FINISHED;
            result = Result.BOT_WON;
            return;
        }
        botHand.remove(lowest);
        attackCards.add(lowest);
        phase = Phase.PLAYER_DEFEND;
    }

    private boolean rankOnTable(int rank) {
        for (Card card : attackCards) {
            if (card.rank() == rank) {
                return true;
            }
        }
        for (Card card : defenceCards) {
            if (card.rank() == rank) {
                return true;
            }
        }
        return false;
    }

    private void moveTableToDiscard() {
        discardPile.addAll(attackCards);
        discardPile.addAll(defenceCards);
        clearTable();
    }

    private void clearTable() {
        attackCards.clear();
        defenceCards.clear();
    }

    private void refill(boolean playerFirst) {
        drawUp(playerFirst ? playerHand : botHand);
        drawUp(playerFirst ? botHand : playerHand);
        sortPlayerHand();
    }

    private void drawUp(List<Card> hand) {
        while (hand.size() < HAND_SIZE && !deck.isEmpty()) {
            hand.add(deck.remove(0));
        }
    }

    private boolean checkEnd() {
        if (!deck.isEmpty()) {
            return false;
        }
        boolean playerEmpty = playerHand.isEmpty();
        boolean botEmpty = botHand.isEmpty();
        if (!playerEmpty && !botEmpty) {
            return false;
        }
        phase = Phase.FINISHED;
        if (playerEmpty && botEmpty) {
            result = Result.DRAW;
        } else if (playerEmpty) {
            result = Result.PLAYER_WON;
        } else {
            result = Result.BOT_WON;
        }
        return true;
    }

    private int weight(Card card) {
        return (card.suit() == trump ? 100 : 0) + card.rank();
    }

    private void sortPlayerHand() {
        playerHand.sort((a, b) -> {
            boolean ta = a.suit() == trump;
            boolean tb = b.suit() == trump;
            if (ta != tb) {
                return ta ? 1 : -1;
            }
            if (a.suit() != b.suit()) {
                return a.suit().ordinal() - b.suit().ordinal();
            }
            return a.rank() - b.rank();
        });
    }
}
