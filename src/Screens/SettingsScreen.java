package Screens;

import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyLocker;
import Engine.Keyboard;
import Engine.Screen;
import Engine.ScreenManager;
import Game.GameState;
import Game.ScreenCoordinator;
import Music.AudioSettings;
import Music.SoundEffectPlayer;
import SpriteFont.SpriteFont;

import java.awt.Color;

/*
 * Settings screen: UP/DOWN selects a row, LEFT/RIGHT changes the volume,
 * ESC (or SPACE on the Back row) returns to the menu.
 */
public class SettingsScreen extends Screen {
    private static final int ROW_MUSIC = 0;
    private static final int ROW_SFX = 1;
    private static final int ROW_BACK = 2;
    private static final float STEP = 0.1f;

    // path of a short sound used to preview the SFX volume (change/remove as you like)
    private static final String SFX_PREVIEW = "SoundLibrary/select.wav";

    protected ScreenCoordinator screenCoordinator;
    protected KeyLocker keyLocker = new KeyLocker();

    protected SpriteFont titleLabel;
    protected SpriteFont musicLabel;
    protected SpriteFont sfxLabel;
    protected SpriteFont backLabel;
    protected SpriteFont musicPercent;
    protected SpriteFont sfxPercent;
    protected SpriteFont helpLabel;

    protected int selectedRow = ROW_MUSIC;

    public SettingsScreen(ScreenCoordinator screenCoordinator) {
        this.screenCoordinator = screenCoordinator;
    }

    @Override
    public void initialize() {
        titleLabel = makeLabel("Settings", 280, 40, 36);
        musicLabel = makeLabel("Music", 120, 150, 26);
        sfxLabel = makeLabel("Sound Effects", 120, 230, 26);
        backLabel = makeLabel("Back", 120, 320, 26);
        musicPercent = makeLabel("", 560, 150, 26);
        sfxPercent = makeLabel("", 560, 230, 26);
        helpLabel = makeLabel("UP/DOWN: select    LEFT/RIGHT: adjust    ESC: back", 120, 400, 16);

        // lock keys so the press that opened this screen isn't read again
        keyLocker.lockKey(Key.ESC);
        keyLocker.lockKey(Key.SPACE);
        keyLocker.lockKey(Key.UP);
        keyLocker.lockKey(Key.DOWN);
        keyLocker.lockKey(Key.LEFT);
        keyLocker.lockKey(Key.RIGHT);
    }

    private SpriteFont makeLabel(String text, int x, int y, int size) {
        SpriteFont font = new SpriteFont(text, x, y, "Arial", size, Color.white);
        font.setOutlineColor(Color.black);
        font.setOutlineThickness(3);
        return font;
    }

    @Override
    public void update() {
        // unlock keys once released so each press only counts once
        unlockIfUp(Key.ESC);
        unlockIfUp(Key.SPACE);
        unlockIfUp(Key.UP);
        unlockIfUp(Key.DOWN);
        unlockIfUp(Key.LEFT);
        unlockIfUp(Key.RIGHT);

        if (pressed(Key.UP)) {
            selectedRow = (selectedRow + 2) % 3;
        } else if (pressed(Key.DOWN)) {
            selectedRow = (selectedRow + 1) % 3;
        }

        if (pressed(Key.LEFT)) {
            adjust(-STEP);
        } else if (pressed(Key.RIGHT)) {
            adjust(STEP);
        }

        if (pressed(Key.ESC) || (selectedRow == ROW_BACK && pressed(Key.SPACE))) {
            screenCoordinator.setGameState(GameState.MENU);
            return;
        }

        // highlight the selected row
        musicLabel.setColor(selectedRow == ROW_MUSIC ? Color.yellow : Color.white);
        sfxLabel.setColor(selectedRow == ROW_SFX ? Color.yellow : Color.white);
        backLabel.setColor(selectedRow == ROW_BACK ? Color.yellow : Color.white);

        musicPercent.setText(Math.round(AudioSettings.getMusicVolume() * 100) + "%");
        sfxPercent.setText(Math.round(AudioSettings.getSfxVolume() * 100) + "%");
    }

    private void adjust(float delta) {
        if (selectedRow == ROW_MUSIC) {
            AudioSettings.setMusicVolume(snap(AudioSettings.getMusicVolume() + delta));
        } else if (selectedRow == ROW_SFX) {
            AudioSettings.setSfxVolume(snap(AudioSettings.getSfxVolume() + delta));
            SoundEffectPlayer.play(SFX_PREVIEW); // let the player hear the new level
        }
    }

    // avoids float drift like 0.30000001 after repeated steps
    private float snap(float v) {
        return Math.round(v * 10f) / 10f;
    }

    private boolean pressed(Key key) {
        if (Keyboard.isKeyDown(key) && !keyLocker.isKeyLocked(key)) {
            keyLocker.lockKey(key);
            return true;
        }
        return false;
    }

    private void unlockIfUp(Key key) {
        if (Keyboard.isKeyUp(key)) {
            keyLocker.unlockKey(key);
        }
    }

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        graphicsHandler.drawFilledRectangle(0, 0,
                ScreenManager.getScreenWidth(), ScreenManager.getScreenHeight(),
                new Color(40, 40, 60));

        titleLabel.draw(graphicsHandler);
        musicLabel.draw(graphicsHandler);
        sfxLabel.draw(graphicsHandler);
        backLabel.draw(graphicsHandler);
        musicPercent.draw(graphicsHandler);
        sfxPercent.draw(graphicsHandler);
        helpLabel.draw(graphicsHandler);

        drawSlider(graphicsHandler, 340, 158, AudioSettings.getMusicVolume(), selectedRow == ROW_MUSIC);
        drawSlider(graphicsHandler, 340, 238, AudioSettings.getSfxVolume(), selectedRow == ROW_SFX);
    }

    private void drawSlider(GraphicsHandler g, int x, int y, float value, boolean selected) {
        int width = 200;
        int height = 18;
        // border, empty track, filled portion
        g.drawFilledRectangle(x - 2, y - 2, width + 4, height + 4, selected ? Color.yellow : Color.black);
        g.drawFilledRectangle(x, y, width, height, Color.darkGray);
        g.drawFilledRectangle(x, y, Math.round(width * value), height, selected ? Color.yellow : Color.lightGray);
    }
}