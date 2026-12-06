package com.orimind.arcadebox;

import java.util.List;
import java.util.Locale;

import com.orimind.arcadebox.client.ui.Easing;
import com.orimind.arcadebox.client.ui.UITheme;
import com.orimind.arcadebox.game.durak.DurakGame;
import com.orimind.arcadebox.game.plinko.PlinkoSim;
import com.orimind.arcadebox.game.uno.UnoGame;
import com.orimind.arcadebox.game.upgrader.UpgraderLogic;
import com.orimind.arcadebox.game.upgrader.UpgraderMath;
import com.orimind.arcadebox.net.UpgradePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@Mod(value = ArcadeBox.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ArcadeBox.MODID, value = Dist.CLIENT)
public final class ArcadeBoxClient {

    public ArcadeBoxClient(ModContainer container) {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen)) {
            return;
        }

        int x = event.getScreen().width / 2 + 90;
        int y = event.getScreen().height / 2 - 22;

        Button button = Button.builder(
                Component.translatable("arcadebox.menu.button"),
                pressed -> Minecraft.getInstance().setScreenAndShow(new MenuScreen(event.getScreen())))
                .bounds(x, y, 62, 20)
                .build();

        event.addListener(button);
    }

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + w
                    && mouseY >= y && mouseY < y + h;
        }
    }

    private static final class UI {

        private UI() {
        }

        static void panel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
            graphics.fill(x, y, x + w, y + h, UITheme.PANEL);
            graphics.outline(x, y, w, h, UITheme.STROKE);
        }

        static void accentPanel(
                GuiGraphicsExtractor graphics,
                int x,
                int y,
                int w,
                int h,
                int accent,
                boolean hovered) {

            int background = hovered ? UITheme.PANEL_HOVER : UITheme.PANEL;

            graphics.fill(x, y, x + w, y + h, background);
            graphics.fill(x, y, x + 3, y + h, accent);
            graphics.outline(
                    x,
                    y,
                    w,
                    h,
                    hovered ? UITheme.withAlpha(accent, 0.85f) : UITheme.STROKE);
        }

        static void button(
                GuiGraphicsExtractor graphics,
                Screen screen,
                Component text,
                Rect rect,
                int accent,
                int mouseX,
                int mouseY,
                boolean active) {

            boolean hovered = active && rect.contains(mouseX, mouseY);
            int background;

            if (!active) {
                background = 0xFF101013;
            } else if (hovered) {
                background = UITheme.blend(UITheme.PANEL_HOVER, accent, 0.24f);
            } else {
                background = UITheme.PANEL;
            }

            graphics.fill(
                    rect.x(),
                    rect.y(),
                    rect.x() + rect.w(),
                    rect.y() + rect.h(),
                    background);

            graphics.outline(
                    rect.x(),
                    rect.y(),
                    rect.w(),
                    rect.h(),
                    active
                            ? (hovered ? accent : UITheme.STROKE)
                            : UITheme.STROKE_SOFT);

            graphics.centeredText(
                    screen.getFont(),
                    text,
                    rect.x() + rect.w() / 2,
                    rect.y() + (rect.h() - 8) / 2,
                    active ? UITheme.TEXT : UITheme.TEXT_FAINT);
        }

        static void card(
                GuiGraphicsExtractor graphics,
                Screen screen,
                int x,
                int y,
                int w,
                int h,
                String label,
                boolean red,
                boolean hovered) {

            int background = hovered ? 0xFFFFFFFF : 0xFFF0F0F3;

            graphics.fill(x, y, x + w, y + h, background);
            graphics.outline(
                    x,
                    y,
                    w,
                    h,
                    hovered ? UITheme.ACCENT : 0xFF77777F);

            graphics.text(
                    screen.getFont(),
                    label,
                    x + 4,
                    y + 4,
                    red ? 0xFFCC2020 : 0xFF151519,
                    false);
        }

        static void cardBack(
                GuiGraphicsExtractor graphics,
                int x,
                int y,
                int w,
                int h,
                int accent) {

            graphics.fill(x, y, x + w, y + h, 0xFF090B11);
            graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, accent);
            graphics.fill(x + 6, y + 6, x + w - 6, y + h - 6, 0xFF090B11);
            graphics.outline(x, y, w, h, 0xFF454552);
        }

        static String multiplier(float value) {
            if (value == Math.round(value)) {
                return Math.round(value) + "x";
            }
            return String.format(Locale.ROOT, "%.1fx", value);
        }
    }

    private abstract static class BaseArcadeScreen extends Screen {

        protected final Screen parent;
        protected int age;

        protected BaseArcadeScreen(Screen parent, Component title) {
            super(title);
            this.parent = parent;
        }

        @Override
        public void tick() {
            age++;
        }

        @Override
        public void extractRenderState(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick) {

            graphics.fillGradient(
                    0,
                    0,
                    width,
                    height,
                    UITheme.BG,
                    0xFF03050A);

            float open = Easing.outCubic(
                    Math.min(1f, (age + partialTick) / 8f));

            int offset = Math.round((1f - open) * 14f);

            graphics.text(
                    font,
                    getTitle(),
                    76,
                    17 + offset,
                    UITheme.TEXT,
                    true);

            Rect back = backRect();

            UI.button(
                    graphics,
                    this,
                    Component.translatable("arcadebox.common.back"),
                    back,
                    UITheme.ACCENT,
                    mouseX,
                    mouseY,
                    true);

            graphics.fill(
                    12,
                    43 + offset,
                    width - 12,
                    44 + offset,
                    UITheme.STROKE);

            extractArcadeContents(
                    graphics,
                    mouseX,
                    mouseY,
                    partialTick,
                    offset);
        }

        protected abstract void extractArcadeContents(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick,
                int offset);

        protected boolean handleArcadeClick(
                double mouseX,
                double mouseY,
                int button) {

            return false;
        }

        @Override
        public boolean mouseClicked(
                MouseButtonEvent event,
                boolean doubleClick) {

            if (event.button() == 0) {
                if (backRect().contains(event.x(), event.y())) {
                    onClose();
                    return true;
                }

                if (handleArcadeClick(
                        event.x(),
                        event.y(),
                        event.button())) {

                    return true;
                }
            }

            return super.mouseClicked(event, doubleClick);
        }

        private Rect backRect() {
            return new Rect(12, 10, 56, 24);
        }

        @Override
        public void onClose() {
            minecraft.setScreenAndShow(parent);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    private static final class MenuScreen extends BaseArcadeScreen {

        private MenuScreen(Screen parent) {
            super(parent, Component.translatable("arcadebox.menu.title"));
        }

        @Override
        protected void extractArcadeContents(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick,
                int offset) {

            int panelWidth = Math.min(420, width - 28);
            int panelX = (width - panelWidth) / 2;
            int panelY = 54 + offset;

            graphics.centeredText(
                    font,
                    Component.translatable("arcadebox.menu.subtitle"),
                    width / 2,
                    panelY,
                    UITheme.TEXT_DIM);

            List<Rect> cards = menuCards();

            menuCard(
                    graphics,
                    cards.get(0),
                    Component.translatable("arcadebox.game.durak"),
                    Component.translatable("arcadebox.game.durak.desc"),
                    UITheme.ACCENT_DURAK,
                    mouseX,
                    mouseY);

            menuCard(
                    graphics,
                    cards.get(1),
                    Component.translatable("arcadebox.game.uno"),
                    Component.translatable("arcadebox.game.uno.desc"),
                    UITheme.ACCENT_UNO,
                    mouseX,
                    mouseY);

            menuCard(
                    graphics,
                    cards.get(2),
                    Component.translatable("arcadebox.game.plinko"),
                    Component.translatable("arcadebox.game.plinko.desc"),
                    UITheme.ACCENT_PLINKO,
                    mouseX,
                    mouseY);

            menuCard(
                    graphics,
                    cards.get(3),
                    Component.translatable("arcadebox.game.upgrader"),
                    Component.translatable("arcadebox.game.upgrader.desc"),
                    UITheme.ACCENT_UPGRADER,
                    mouseX,
                    mouseY);
        }

        private List<Rect> menuCards() {
            int available = Math.min(420, width - 28);
            int gap = 10;
            int cardWidth = (available - gap) / 2;
            int cardHeight = Math.max(54, Math.min(72, (height - 92) / 2));
            int x = (width - available) / 2;
            int y = 72;

            return List.of(
                    new Rect(x, y, cardWidth, cardHeight),
                    new Rect(x + cardWidth + gap, y, cardWidth, cardHeight),
                    new Rect(x, y + cardHeight + gap, cardWidth, cardHeight),
                    new Rect(
                            x + cardWidth + gap,
                            y + cardHeight + gap,
                            cardWidth,
                            cardHeight));
        }

        private void menuCard(
                GuiGraphicsExtractor graphics,
                Rect rect,
                Component title,
                Component description,
                int accent,
                int mouseX,
                int mouseY) {

            boolean hovered = rect.contains(mouseX, mouseY);

            UI.accentPanel(
                    graphics,
                    rect.x(),
                    rect.y(),
                    rect.w(),
                    rect.h(),
                    accent,
                    hovered);

            graphics.text(
                    font,
                    title,
                    rect.x() + 13,
                    rect.y() + 13,
                    UITheme.TEXT,
                    true);

            graphics.text(
                    font,
                    description,
                    rect.x() + 13,
                    rect.y() + 31,
                    UITheme.TEXT_DIM,
                    false);
        }

        @Override
        protected boolean handleArcadeClick(
                double mouseX,
                double mouseY,
                int button) {

            List<Rect> cards = menuCards();

            if (cards.get(0).contains(mouseX, mouseY)) {
                minecraft.setScreenAndShow(new DurakScreen(this));
                return true;
            }

            if (cards.get(1).contains(mouseX, mouseY)) {
                minecraft.setScreenAndShow(new UnoScreen(this));
                return true;
            }

            if (cards.get(2).contains(mouseX, mouseY)) {
                minecraft.setScreenAndShow(new PlinkoScreen(this));
                return true;
            }

            if (cards.get(3).contains(mouseX, mouseY)) {
                minecraft.setScreenAndShow(new UpgraderScreen(this));
                return true;
            }

            return false;
        }
    }

    private static final class DurakScreen extends BaseArcadeScreen {

        private final DurakGame game = new DurakGame();

        private DurakScreen(Screen parent) {
            super(parent, Component.translatable("arcadebox.game.durak"));
        }

        @Override
        protected void extractArcadeContents(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick,
                int offset) {

            graphics.text(
                    font,
                    Component.translatable(
                            "arcadebox.durak.deck",
                            game.deckLeft()),
                    14,
                    51,
                    UITheme.TEXT_DIM,
                    false);

            graphics.text(
                    font,
                    Component.translatable("arcadebox.durak.trump")
                            .append(": ")
                            .append(game.trumpCard.label()),
                    14,
                    65,
                    game.trumpCard.red() ? 0xFFFF6B6B : UITheme.TEXT,
                    false);

            drawBotHand(graphics);
            drawTable(graphics);

            if (game.isFinished()) {
                Component result = switch (game.result) {
                    case PLAYER_WON ->
                            Component.translatable("arcadebox.durak.win");
                    case BOT_WON ->
                            Component.translatable("arcadebox.durak.lose");
                    default ->
                            Component.translatable("arcadebox.durak.draw");
                };

                graphics.centeredText(
                        font,
                        result,
                        width / 2,
                        height / 2 - 7,
                        UITheme.ACCENT_DURAK);

                UI.button(
                        graphics,
                        this,
                        Component.translatable("arcadebox.common.restart"),
                        restartRect(),
                        UITheme.ACCENT_DURAK,
                        mouseX,
                        mouseY,
                        true);
            } else {
                graphics.centeredText(
                        font,
                        Component.translatable(
                                game.phase == DurakGame.Phase.PLAYER_ATTACK
                                        ? "arcadebox.durak.attack"
                                        : "arcadebox.durak.defend"),
                        width / 2,
                        50,
                        UITheme.TEXT);

                if (game.phase == DurakGame.Phase.PLAYER_ATTACK) {
                    UI.button(
                            graphics,
                            this,
                            Component.translatable("arcadebox.durak.done"),
                            actionRect(),
                            UITheme.ACCENT_DURAK,
                            mouseX,
                            mouseY,
                            !game.attackCards.isEmpty()
                                    && game.attackCards.size()
                                    == game.defenceCards.size());
                } else {
                    UI.button(
                            graphics,
                            this,
                            Component.translatable("arcadebox.durak.take"),
                            actionRect(),
                            UITheme.BAD,
                            mouseX,
                            mouseY,
                            true);
                }
            }

            drawPlayerHand(graphics, mouseX, mouseY);
        }

        private void drawBotHand(GuiGraphicsExtractor graphics) {
            int count = game.botHand.size();
            int spacing = Math.min(18, Math.max(8, 180 / Math.max(1, count)));
            int total = count == 0 ? 0 : 32 + (count - 1) * spacing;
            int startX = (width - total) / 2;

            for (int i = 0; i < count; i++) {
                UI.cardBack(
                        graphics,
                        startX + i * spacing,
                        61,
                        32,
                        42,
                        UITheme.ACCENT_DURAK);
            }
        }

        private void drawTable(GuiGraphicsExtractor graphics) {
            int pairs = game.attackCards.size();
            int spacing = 48;
            int total = Math.max(1, pairs) * spacing;
            int startX = (width - total) / 2 + 7;
            int y = Math.max(108, height / 2 - 29);

            for (int i = 0; i < pairs; i++) {
                DurakGame.Card attack = game.attackCards.get(i);

                UI.card(
                        graphics,
                        this,
                        startX + i * spacing,
                        y,
                        32,
                        44,
                        attack.label(),
                        attack.red(),
                        false);

                if (i < game.defenceCards.size()) {
                    DurakGame.Card defence = game.defenceCards.get(i);

                    UI.card(
                            graphics,
                            this,
                            startX + i * spacing + 12,
                            y - 13,
                            32,
                            44,
                            defence.label(),
                            defence.red(),
                            false);
                }
            }
        }

        private void drawPlayerHand(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY) {

            int count = game.playerHand.size();
            int cardW = 34;
            int cardH = 48;
            int spacing = handSpacing(count, cardW);
            int total = count == 0 ? 0 : cardW + (count - 1) * spacing;
            int startX = (width - total) / 2;
            int y = height - cardH - 10;

            for (int i = 0; i < count; i++) {
                DurakGame.Card card = game.playerHand.get(i);
                Rect rect = new Rect(
                        startX + i * spacing,
                        y,
                        cardW,
                        cardH);

                boolean hovered = rect.contains(mouseX, mouseY);

                UI.card(
                        graphics,
                        this,
                        rect.x(),
                        hovered ? rect.y() - 5 : rect.y(),
                        rect.w(),
                        rect.h(),
                        card.label(),
                        card.red(),
                        hovered);
            }
        }

        private int handSpacing(int count, int cardWidth) {
            if (count <= 1) {
                return cardWidth;
            }

            int available = Math.max(80, width - 24);
            return Math.max(
                    13,
                    Math.min(
                            38,
                            (available - cardWidth) / (count - 1)));
        }

        private Rect actionRect() {
            return new Rect(width - 84, 51, 70, 22);
        }

        private Rect restartRect() {
            return new Rect(width / 2 - 48, height / 2 + 12, 96, 23);
        }

        @Override
        protected boolean handleArcadeClick(
                double mouseX,
                double mouseY,
                int button) {

            if (game.isFinished()) {
                if (restartRect().contains(mouseX, mouseY)) {
                    game.reset();
                    return true;
                }

                return false;
            }

            if (actionRect().contains(mouseX, mouseY)) {
                if (game.phase == DurakGame.Phase.PLAYER_ATTACK) {
                    return game.playerDone();
                }

                return game.playerTake();
            }

            int count = game.playerHand.size();
            int cardW = 34;
            int spacing = handSpacing(count, cardW);
            int total = count == 0 ? 0 : cardW + (count - 1) * spacing;
            int startX = (width - total) / 2;
            int y = height - 58;

            for (int i = count - 1; i >= 0; i--) {
                Rect rect = new Rect(
                        startX + i * spacing,
                        y - 6,
                        cardW,
                        54);

                if (!rect.contains(mouseX, mouseY)) {
                    continue;
                }

                DurakGame.Card card = game.playerHand.get(i);

                if (game.phase == DurakGame.Phase.PLAYER_ATTACK) {
                    return game.playerAttack(card);
                }

                return game.playerDefend(card);
            }

            return false;
        }
    }

    private static final class UnoScreen extends BaseArcadeScreen {

        private final UnoGame game = new UnoGame();

        private UnoScreen(Screen parent) {
            super(parent, Component.translatable("arcadebox.game.uno"));
        }

        @Override
        protected void extractArcadeContents(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick,
                int offset) {

            drawBots(graphics);

            UnoGame.Card top = game.top();

            UI.card(
                    graphics,
                    this,
                    width / 2 - 22,
                    height / 2 - 35,
                    44,
                    60,
                    top.label(),
                    top.color() == UnoGame.Color.RED
                            || top.color() == UnoGame.Color.YELLOW,
                    false);

            graphics.centeredText(
                    font,
                    game.activeColor.name(),
                    width / 2,
                    height / 2 + 32,
                    game.activeColor.argb);

            if (game.finished) {
                Component result = game.winner == 0
                        ? Component.translatable("arcadebox.uno.win")
                        : Component.translatable(
                                "arcadebox.uno.lose",
                                game.winner);

                graphics.centeredText(
                        font,
                        result,
                        width / 2,
                        50,
                        game.winner == 0 ? UITheme.GOOD : UITheme.BAD);

                UI.button(
                        graphics,
                        this,
                        Component.translatable("arcadebox.common.restart"),
                        restartRect(),
                        UITheme.ACCENT_UNO,
                        mouseX,
                        mouseY,
                        true);
            } else if (game.awaitColor) {
                graphics.centeredText(
                        font,
                        Component.translatable("arcadebox.uno.color"),
                        width / 2,
                        50,
                        UITheme.TEXT);

                drawColorChoices(graphics, mouseX, mouseY);
            } else {
                graphics.centeredText(
                        font,
                        Component.translatable("arcadebox.uno.turn"),
                        width / 2,
                        50,
                        game.playerTurn()
                                ? UITheme.ACCENT_UNO
                                : UITheme.TEXT_DIM);

                UI.button(
                        graphics,
                        this,
                        Component.translatable("arcadebox.uno.draw"),
                        drawRect(),
                        UITheme.ACCENT_UNO,
                        mouseX,
                        mouseY,
                        game.playerTurn());
            }

            drawPlayerCards(graphics, mouseX, mouseY);
        }

        private void drawBots(GuiGraphicsExtractor graphics) {
            int[] xs = {width / 2, 48, width - 48};
            int[] ys = {62, height / 2, height / 2};

            for (int bot = 1; bot <= 3; bot++) {
                int x = xs[bot - 1];
                int y = ys[bot - 1];

                graphics.centeredText(
                        font,
                        Component.translatable("arcadebox.uno.bot", bot)
                                .append(": " + game.hands.get(bot).size()),
                        x,
                        y,
                        game.current == bot
                                ? UITheme.ACCENT_UNO
                                : UITheme.TEXT_DIM);
            }
        }

        private void drawColorChoices(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY) {

            UnoGame.Color[] colors = UnoGame.Color.playable();
            List<Rect> choices = colorRects();

            for (int i = 0; i < colors.length; i++) {
                UnoGame.Color color = colors[i];
                Rect rect = choices.get(i);
                boolean hovered = rect.contains(mouseX, mouseY);

                graphics.fill(
                        rect.x(),
                        rect.y(),
                        rect.x() + rect.w(),
                        rect.y() + rect.h(),
                        color.argb);

                graphics.outline(
                        rect.x(),
                        rect.y(),
                        rect.w(),
                        rect.h(),
                        hovered ? UITheme.TEXT : UITheme.STROKE);
            }
        }

        private List<Rect> colorRects() {
            int size = 22;
            int gap = 5;
            int total = size * 4 + gap * 3;
            int x = (width - total) / 2;
            int y = 65;

            return List.of(
                    new Rect(x, y, size, size),
                    new Rect(x + size + gap, y, size, size),
                    new Rect(x + (size + gap) * 2, y, size, size),
                    new Rect(x + (size + gap) * 3, y, size, size));
        }

        private void drawPlayerCards(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY) {

            List<UnoGame.Card> hand = game.playerHand();
            int count = hand.size();
            int cardW = 34;
            int cardH = 48;
            int spacing = count <= 1
                    ? cardW
                    : Math.max(
                            12,
                            Math.min(37, (width - 58) / (count - 1)));

            int total = count == 0 ? 0 : cardW + (count - 1) * spacing;
            int startX = (width - total) / 2;
            int y = height - 58;

            for (int i = 0; i < count; i++) {
                UnoGame.Card card = hand.get(i);
                Rect rect = new Rect(
                        startX + i * spacing,
                        y,
                        cardW,
                        cardH);

                boolean hovered = rect.contains(mouseX, mouseY);
                int color = card.wild() ? UITheme.ACCENT_UPGRADER : card.color().argb;

                graphics.fill(
                        rect.x(),
                        hovered ? rect.y() - 5 : rect.y(),
                        rect.x() + rect.w(),
                        (hovered ? rect.y() - 5 : rect.y()) + rect.h(),
                        color);

                graphics.outline(
                        rect.x(),
                        hovered ? rect.y() - 5 : rect.y(),
                        rect.w(),
                        rect.h(),
                        hovered ? UITheme.TEXT : UITheme.STROKE);

                graphics.centeredText(
                        font,
                        card.label(),
                        rect.x() + rect.w() / 2,
                        (hovered ? rect.y() - 5 : rect.y()) + 19,
                        UITheme.TEXT);
            }
        }

        private Rect drawRect() {
            return new Rect(width / 2 + 34, height / 2 - 9, 82, 23);
        }

        private Rect restartRect() {
            return new Rect(width - 108, 50, 94, 23);
        }

        @Override
        protected boolean handleArcadeClick(
                double mouseX,
                double mouseY,
                int button) {

            if (game.finished) {
                if (restartRect().contains(mouseX, mouseY)) {
                    game.reset();
                    return true;
                }

                return false;
            }

            if (game.awaitColor) {
                List<Rect> rects = colorRects();
                UnoGame.Color[] colors = UnoGame.Color.playable();

                for (int i = 0; i < rects.size(); i++) {
                    if (rects.get(i).contains(mouseX, mouseY)) {
                        game.chooseColor(colors[i]);
                        return true;
                    }
                }

                return false;
            }

            if (drawRect().contains(mouseX, mouseY)) {
                if (game.playerTurn()) {
                    game.playerDraw();
                    return true;
                }

                return false;
            }

            List<UnoGame.Card> hand = game.playerHand();
            int count = hand.size();
            int cardW = 34;
            int spacing = count <= 1
                    ? cardW
                    : Math.max(
                            12,
                            Math.min(37, (width - 58) / (count - 1)));

            int total = count == 0 ? 0 : cardW + (count - 1) * spacing;
            int startX = (width - total) / 2;
            int y = height - 64;

            for (int i = count - 1; i >= 0; i--) {
                Rect rect = new Rect(
                        startX + i * spacing,
                        y,
                        cardW,
                        55);

                if (rect.contains(mouseX, mouseY)) {
                    return game.playerPlay(hand.get(i));
                }
            }

            return false;
        }
    }

    private static final class PlinkoScreen extends BaseArcadeScreen {

        private final PlinkoSim simulation = new PlinkoSim();

        private PlinkoScreen(Screen parent) {
            super(parent, Component.translatable("arcadebox.game.plinko"));
        }

        @Override
        public void tick() {
            super.tick();
            simulation.update(0.05f);
        }

        @Override
        protected void extractArcadeContents(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick,
                int offset) {

            Rect board = boardRect();

            UI.panel(
                    graphics,
                    board.x(),
                    board.y(),
                    board.w(),
                    board.h());

            graphics.text(
                    font,
                    Component.translatable(
                            "arcadebox.plinko.balance",
                            simulation.balance),
                    14,
                    51,
                    UITheme.TEXT,
                    false);

            if (simulation.lastWin > 0) {
                graphics.text(
                        font,
                        Component.translatable(
                                "arcadebox.plinko.win",
                                simulation.lastWin),
                        14,
                        65,
                        simulation.lastMultiplier >= 1f
                                ? UITheme.GOOD
                                : UITheme.BAD,
                        false);
            }

            drawPegs(graphics, board);
            drawSlots(graphics, board);
            drawBalls(graphics, board);

            UI.button(
                    graphics,
                    this,
                    Component.translatable("arcadebox.plinko.drop"),
                    dropRect(),
                    UITheme.ACCENT_PLINKO,
                    mouseX,
                    mouseY,
                    simulation.canDrop());
        }

        private Rect boardRect() {
            int boardWidth = Math.min(330, width - 130);
            int boardHeight = Math.max(100, height - 62);
            return new Rect(
                    (width - boardWidth) / 2,
                    49,
                    boardWidth,
                    boardHeight);
        }

        private Rect dropRect() {
            return new Rect(width - 111, 50, 97, 23);
        }

        private void drawPegs(
                GuiGraphicsExtractor graphics,
                Rect board) {

            for (int row = 0; row < PlinkoSim.ROWS; row++) {
                int count = PlinkoSim.pegsInRow(row);
                int y = board.y()
                        + Math.round(PlinkoSim.rowY(row) * (board.h() - 20));

                for (int peg = 0; peg < count; peg++) {
                    float ratio = count <= 1
                            ? 0.5f
                            : peg / (float) (count - 1);

                    int x = board.x() + 12
                            + Math.round(ratio * (board.w() - 24));

                    graphics.fill(
                            x - 1,
                            y - 1,
                            x + 2,
                            y + 2,
                            UITheme.ACCENT_PLINKO);
                }
            }
        }

        private void drawSlots(
                GuiGraphicsExtractor graphics,
                Rect board) {

            int slotWidth = Math.max(
                    1,
                    board.w() / PlinkoSim.SLOTS);

            int y = board.y() + board.h() - 18;

            for (int i = 0; i < PlinkoSim.SLOTS; i++) {
                int x = board.x() + i * slotWidth;
                boolean last = i == simulation.balls.stream()
                        .filter(ball -> ball.slot >= 0)
                        .mapToInt(ball -> ball.slot)
                        .findFirst()
                        .orElse(-1);

                int color = PlinkoSim.MULTIPLIERS[i] >= 1f
                        ? UITheme.withAlpha(UITheme.GOOD, last ? 0.70f : 0.32f)
                        : UITheme.withAlpha(UITheme.BAD, last ? 0.62f : 0.28f);

                graphics.fill(
                        x,
                        y,
                        x + slotWidth - 1,
                        board.y() + board.h() - 1,
                        color);

                graphics.centeredText(
                        font,
                        UI.multiplier(PlinkoSim.MULTIPLIERS[i]),
                        x + slotWidth / 2,
                        y + 5,
                        UITheme.TEXT);
            }
        }

        private void drawBalls(
                GuiGraphicsExtractor graphics,
                Rect board) {

            for (PlinkoSim.Ball ball : simulation.balls) {
                int x = board.x()
                        + Math.round(ball.x * board.w());

                int y = board.y()
                        + Math.round(ball.y * (board.h() - 19));

                int color = UITheme.withAlpha(
                        UITheme.ACCENT,
                        Math.max(0f, ball.fade));

                graphics.fill(
                        x - 3,
                        y - 3,
                        x + 4,
                        y + 4,
                        color);
            }
        }

        @Override
        protected boolean handleArcadeClick(
                double mouseX,
                double mouseY,
                int button) {

            if (dropRect().contains(mouseX, mouseY)) {
                return simulation.drop();
            }

            return false;
        }
    }

    private static final class UpgraderScreen extends BaseArcadeScreen {

        private int cooldown;
        private float needle;

        private UpgraderScreen(Screen parent) {
            super(parent, Component.translatable("arcadebox.game.upgrader"));
        }

        @Override
        public void tick() {
            super.tick();

            if (cooldown > 0) {
                cooldown--;
                needle += 0.63f;
            }
        }

        @Override
        protected void extractArcadeContents(
                GuiGraphicsExtractor graphics,
                int mouseX,
                int mouseY,
                float partialTick,
                int offset) {

            ItemStack stack = heldItem();

            if (stack.isEmpty()) {
                graphics.centeredText(
                        font,
                        Component.translatable("arcadebox.upgrader.empty"),
                        width / 2,
                        height / 2,
                        UITheme.TEXT_DIM);

                return;
            }

            int level = UpgraderLogic.level(stack);
            int chance = UpgraderMath.successPercent(level);
            int centerX = width / 2;

            UI.panel(
                    graphics,
                    centerX - 120,
                    58,
                    240,
                    Math.max(112, height - 78));

            graphics.item(stack, centerX - 8, 72);
            graphics.itemDecorations(font, stack, centerX - 8, 72);

            graphics.centeredText(
                    font,
                    stack.getItemName(),
                    centerX,
                    94,
                    UITheme.TEXT);

            graphics.centeredText(
                    font,
                    Component.translatable(
                            "arcadebox.upgrader.level",
                            level),
                    centerX,
                    111,
                    UITheme.ACCENT_UPGRADER);

            graphics.centeredText(
                    font,
                    Component.translatable(
                            "arcadebox.upgrader.chance",
                            chance),
                    centerX,
                    126,
                    chance >= 50 ? UITheme.GOOD : UITheme.WARN);

            drawRiskBar(graphics, chance, centerX);

            boolean active = cooldown == 0
                    && UpgraderMath.canUpgrade(level);

            UI.button(
                    graphics,
                    this,
                    Component.translatable(
                            UpgraderMath.canUpgrade(level)
                                    ? "arcadebox.upgrader.button"
                                    : "arcadebox.upgrader.max"),
                    upgradeRect(),
                    UITheme.ACCENT_UPGRADER,
                    mouseX,
                    mouseY,
                    active);

            graphics.centeredText(
                    font,
                    Component.translatable("arcadebox.upgrader.hint"),
                    centerX,
                    Math.min(height - 18, 184),
                    UITheme.TEXT_DIM);
        }

        private void drawRiskBar(
                GuiGraphicsExtractor graphics,
                int chance,
                int centerX) {

            int x = centerX - 90;
            int y = 143;
            int w = 180;
            int successWidth = Math.round(w * chance / 100f);

            graphics.fill(x, y, x + w, y + 12, UITheme.BAD);
            graphics.fill(x, y, x + successWidth, y + 12, UITheme.GOOD);
            graphics.outline(x, y, w, 12, UITheme.STROKE);

            float position;

            if (cooldown > 0) {
                position = 0.5f
                        + 0.48f * (float) Math.sin(needle);
            } else {
                position = 0.5f;
            }

            int needleX = x + Math.round(position * w);

            graphics.fill(
                    needleX - 1,
                    y - 4,
                    needleX + 2,
                    y + 16,
                    UITheme.TEXT);
        }

        private ItemStack heldItem() {
            if (minecraft.player == null) {
                return ItemStack.EMPTY;
            }

            return minecraft.player.getItemInHand(
                    InteractionHand.MAIN_HAND);
        }

        private Rect upgradeRect() {
            return new Rect(width / 2 - 55, 163, 110, 24);
        }

        @Override
        protected boolean handleArcadeClick(
                double mouseX,
                double mouseY,
                int button) {

            if (!upgradeRect().contains(mouseX, mouseY)
                    || cooldown > 0) {

                return false;
            }

            ItemStack stack = heldItem();

            if (stack.isEmpty()) {
                return false;
            }

            int level = UpgraderLogic.level(stack);

            if (!UpgraderMath.canUpgrade(level)) {
                return false;
            }

            cooldown = 20;
            needle = 0f;

            ClientPacketDistributor.sendToServer(
                    new UpgradePayload(false, 0));

            return true;
        }
    }
}
