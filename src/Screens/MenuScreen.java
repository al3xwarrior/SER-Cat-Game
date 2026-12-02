package Screens;

import Engine.*;
import Game.GameState;
import Game.ScreenCoordinator;
import Level.Map;
import Maps.TitleScreenMap;
import Utils.PlayerControls;
import java.awt.*;

// This is the class for the main menu screen
// the game's name over the animated rooftop scene, with pixel-style buttons that work with the keyboard or the mouse
public class MenuScreen extends Screen {
    private static final String[] ITEMS = {"PLAY GAME", "CONTROLS", "SETTINGS", "CREDITS"};

    private static final int BUTTON_WIDTH = 280;
    private static final int BUTTON_HEIGHT = 46;
    private static final int BUTTON_GAP = 10;
    private static final int BUTTONS_TOP = 160;
    private static final int HOVER_LIFT = 3;

    private static final Font SUBTITLE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 26);
    private static final Font TITLE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 58);
    private static final Font BUTTON_FONT = new Font(Font.MONOSPACED, Font.BOLD, 24);
    private static final Color NAVY = new Color(20, 27, 79);

    protected ScreenCoordinator screenCoordinator;
    protected int currentMenuItemHovered = 0; // current menu item being "hovered" over
    protected int menuItemSelected = -1;
    protected Map background;
    protected int keyPressTimer;
    protected KeyLocker keyLocker = new KeyLocker();

    protected int lastMouseX = -1;
    protected int lastMouseY = -1;

    public MenuScreen(ScreenCoordinator screenCoordinator) {
        this.screenCoordinator = screenCoordinator;
    }

    @Override
    public void initialize() {
        background = new TitleScreenMap();
        background.setAdjustCamera(false);
        keyPressTimer = 0;
        menuItemSelected = -1;
        keyLocker.lockKey(Key.ENTER);
        Mouse.clearLeftClick(); // the click that opened this screen shouldn't also pick an item
    }

    private Rectangle getButtonBounds(int index) {
        int x = (ScreenManager.getScreenWidth() - BUTTON_WIDTH) / 2;
        return new Rectangle(x, BUTTONS_TOP + index * (BUTTON_HEIGHT + BUTTON_GAP), BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    // returns the index of the button under the given point, or -1 if there is none
    private int getMenuItemAt(int x, int y) {
        for (int i = 0; i < ITEMS.length; i++) {
            if (getButtonBounds(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    public void update() {
        // update background map (to play its animated scene)
        background.update(null);

        // up/down (the jump and crouch keys) move between buttons
        if (Keyboard.isKeyDown(PlayerControls.getCrouchControl()) && keyPressTimer == 0) {
            keyPressTimer = 14;
            currentMenuItemHovered = (currentMenuItemHovered + 1) % ITEMS.length;
        } else if (Keyboard.isKeyDown(PlayerControls.getJumpControl()) && keyPressTimer == 0) {
            keyPressTimer = 14;
            currentMenuItemHovered = (currentMenuItemHovered + ITEMS.length - 1) % ITEMS.length;
        } else if (keyPressTimer > 0) {
            keyPressTimer--;
        }

        // moving the mouse over a button hovers it, clicking a button chooses it
        int mouseX = Mouse.getX();
        int mouseY = Mouse.getY();
        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            int hovered = getMenuItemAt(mouseX, mouseY);
            if (hovered != -1) {
                currentMenuItemHovered = hovered;
            }
        }
        if (Mouse.consumeLeftClick()) {
            int clicked = getMenuItemAt(mouseX, mouseY);
            if (clicked != -1) {
                currentMenuItemHovered = clicked;
                chooseMenuItem(clicked);
                return;
            }
        }

        if (Keyboard.isKeyUp(Key.ENTER)) {
            keyLocker.unlockKey(Key.ENTER);
        }
        if (!keyLocker.isKeyLocked(Key.ENTER) && Keyboard.isKeyDown(Key.ENTER)) {
            chooseMenuItem(currentMenuItemHovered);
        }
    }

    // changes to the appropriate screen based on which button was chosen
    private void chooseMenuItem(int item) {
        menuItemSelected = item;
        if (menuItemSelected == 0) {
            // the level selector is a dev tool now, PLAY GAME starts the game from Level 1
            // screenCoordinator.setGameState(GameState.LEVEL_SELECTOR);
            screenCoordinator.setSelectedMapName("Level1Map");
            screenCoordinator.setGameState(GameState.LEVEL);
        } else if (menuItemSelected == 1) {
            screenCoordinator.setGameState(GameState.CONTROLS);
        } else if (menuItemSelected == 2) {
            screenCoordinator.setGameState(GameState.SETTINGS);
        } else if (menuItemSelected == 3) {
            screenCoordinator.setGameState(GameState.CREDITS);
        }
    }

    public void draw(GraphicsHandler graphicsHandler) {
        background.draw(graphicsHandler);

        Graphics2D g = graphicsHandler.getGraphics();
        RenderingHints oldHints = g.getRenderingHints();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        drawTitle(g);
        for (int i = 0; i < ITEMS.length; i++) {
            drawButton(g, i);
        }

        g.setRenderingHints(oldHints);
    }

    private void drawTitle(Graphics2D g) {
        drawCentered(g, "BATTLE OF", 52, SUBTITLE_FONT, LevelSelectorScreen.GOLD, 2);
        drawCentered(g, "WHITNEY AVE", 104, TITLE_FONT, Color.WHITE, 5);
    }

    // text centered on the screen with a hard navy drop shadow, centerY is the middle of the text
    private void drawCentered(Graphics2D g, String text, int centerY, Font font, Color color, int shadow) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int x = (ScreenManager.getScreenWidth() - metrics.stringWidth(text)) / 2;
        int baseline = centerY + (metrics.getAscent() - metrics.getDescent()) / 2;
        g.setColor(NAVY);
        g.drawString(text, x + shadow, baseline + shadow);
        g.setColor(color);
        g.drawString(text, x, baseline);
    }

    private void drawButton(Graphics2D g, int index) {
        boolean focused = index == currentMenuItemHovered;
        Rectangle bounds = getButtonBounds(index);
        int y = bounds.y - (focused ? HOVER_LIFT : 0);

        LevelSelectorScreen.drawPixelBox(g, bounds.x, y, bounds.width, bounds.height,
                focused ? LevelSelectorScreen.PANEL_HOVER_COLOR : LevelSelectorScreen.PANEL_COLOR,
                focused ? LevelSelectorScreen.GOLD : Color.BLACK);

        g.setFont(BUTTON_FONT);
        int labelX = bounds.x + (bounds.width - g.getFontMetrics().stringWidth(ITEMS[index])) / 2;
        LevelSelectorScreen.drawPixelText(g, ITEMS[index], labelX, y + bounds.height / 2, BUTTON_FONT,
                focused ? LevelSelectorScreen.GOLD : Color.WHITE);
    }
}
