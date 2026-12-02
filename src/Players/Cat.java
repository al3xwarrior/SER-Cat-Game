package Players;

import Builders.FrameBuilder;
import Engine.Config;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import Engine.Key;
import Engine.Keyboard;
import Engine.KeyLocker;
import Engine.ScreenManager;
import GameObject.Frame;
import GameObject.ImageEffect;
import GameObject.SpriteSheet;
import Level.Player;
import Utils.ImageUtils;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;

// This is the class for the Cat player character
// basically just sets some values for physics and then defines animations
public class Cat extends Player {

        // stamina mechenic that is used to do enhanced movements as well as stop time
        protected float stamina = 100f;
        protected final float maxStamina = 100f;
        protected final float staminaCostPercent = 25f;

// stamina regen
        protected final float staminaRegenSeconds = 8f;
        protected final float staminaRegenPerFrame = maxStamina / (staminaRegenSeconds * Config.TARGET_FPS);
        protected final int staminaRegenDelayFrames = Config.TARGET_FPS; // 1 second
        protected final int timeWarpRegenDelayFrames = Config.TARGET_FPS * 3; // 3 seconds after time warp ends
        protected int regenDelayFramesRemaining = 0;

// key to activate the stamina ability
        protected final Key abilityKey = Key.SHIFT;

        protected KeyLocker keyLocker = new KeyLocker();

// Time warping ability, will allow the cat to slow down the entire stage
        protected final int timeWarpDuration = 420; // last around 7 seconds if ran at 60 fps

        protected int timeWarpFramesRemaining = 0;

// time warp tint and stamina bar flash
        protected final int timeWarpFadeFrames = 15; // frames for the tint to fade in/out
        protected final int timeWarpWarningFrames = 90; // flickers in the last 1.5 seconds
        protected int timeWarpOverlayFrames = 0;
        protected final Color timeWarpTintColor = new Color(90, 60, 200);
        protected final int timeWarpTintMaxAlpha = 70;

        protected final int staminaFailFlashDuration = 20;

// health bar
        protected final int healthTrailDelayFrames = 30;
        protected final float healthTrailDrainPerFrame = 1f;
        protected final float lowHealthPercent = 0.3f; // low health warning starts here
        protected final float criticalHealthPercent = 0.15f; // warning goes faster here
        protected float healthTrail = 100f;
        protected int healthTrailDelayRemaining = 0;
        protected int healthPulseFrames = 0;
        protected int staminaFailFlashFramesRemaining = 0;


          //hockey stick animation
        protected HashMap<String, Frame[]> normalAnimations;
        protected HashMap<String, Frame[]> hockeyStickAnimations;
        protected boolean holdingHockeyStick = false; //true if boomer has the stick
        protected int hockeyFramesRemaining = 0;

// hockey stick look: gold outline around boomer and gold afterimages behind him
        protected final Color hockeyGold = new Color(255, 196, 40);
        protected final Color hockeyGoldLight = new Color(255, 236, 140);
        protected final int outlineSize = 2;
        protected final int afterimageEveryFrames = 3;
        protected final int afterimageCount = 4;
        protected final int hockeyWarningFrames = 90; // outline pulses faster in the last 1.5 seconds
        protected ArrayList<Afterimage> afterimages = new ArrayList<>();
        protected int hockeyEffectFrames = 0;
        protected int lastAfterimageFrame = -1;


    public Cat(float x, float y) {
        super(new SpriteSheet(ImageLoader.load("Test_hires.png"), 64, 64), x, y, "STAND_RIGHT");
        gravity = .5f;
        baseFriction = 1.2f;
        terminalVelocityY = 15f;
        terminalVelocityX = 5f;
        jumpHeight = 11.5f; // one unit is euqal to 7.3f
        jumpDegrade = .5f;
        walkSpeed = 1f;
        momentumYIncrease = .5f;
        airJumps = 1;

        normalAnimations = animations;
        hockeyStickAnimations = loadAnimations(new SpriteSheet(ImageLoader.load("Test_hockey.png"), 64, 64));
    }

    public void update() {
        super.update();
        updateStaminaAbilityInput();
        updateTimeWarpTimer();
        updateStaminaRegen();
        updateVisualFeedbackTimers();
        updateHockeyMode();
        updateHockeyLook();
    }

    // with the hockey stick boomer knocks out anything he runs into
    @Override
    public boolean isKnockingOutEnemies() {
        return holdingHockeyStick;
    }

    public void updateHockeyLook() {
        if (!holdingHockeyStick) {
            afterimages.clear();
            hockeyEffectFrames = 0;
            lastAfterimageFrame = -1;
            return;
        }
        // no blue tint while holding the stick, the gold outline shows it instead
        setTintColor(null);
        hockeyEffectFrames++;
    }

    @Override
    protected void drawBehindPlayer(GraphicsHandler graphicsHandler, BufferedImage image, int x, int y, int width, int height, ImageEffect imageEffect) {
        if (!holdingHockeyStick) {
            return;
        }
        float cameraX = map.getCamera().getX();
        float cameraY = map.getCamera().getY();

        // afterimages, the older ones are more see through
        for (int i = 0; i < afterimages.size(); i++) {
            Afterimage afterimage = afterimages.get(i);
            float opacity = 0.1f + 0.4f * (i + 1) / afterimages.size();
            graphicsHandler.drawImage(ImageUtils.tintImage(afterimage.image, hockeyGold),
                    Math.round(afterimage.x - cameraX), Math.round(afterimage.y - cameraY),
                    afterimage.width, afterimage.height, afterimage.imageEffect, opacity);
        }

        // save where boomer is every few frames
        if (hockeyEffectFrames % afterimageEveryFrames == 0 && lastAfterimageFrame != hockeyEffectFrames) {
            lastAfterimageFrame = hockeyEffectFrames;
            afterimages.add(new Afterimage(image, x + cameraX, y + cameraY, width, height, imageEffect));
            if (afterimages.size() > afterimageCount) {
                afterimages.remove(0);
            }
        }

        // gold outline, draws a gold copy of boomer moved a bit in every direction so only the edge shows
        int pulseFrames = hockeyFramesRemaining < hockeyWarningFrames ? 4 : 10;
        Color outlineColor = (hockeyEffectFrames / pulseFrames) % 2 == 0 ? hockeyGold : hockeyGoldLight;
        BufferedImage silhouette = ImageUtils.tintImage(image, outlineColor);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    graphicsHandler.drawImage(silhouette, x + dx * outlineSize, y + dy * outlineSize, width, height, imageEffect);
                }
            }
        }
    }

    // a saved spot boomer was at, for the afterimages
    protected static class Afterimage {
        BufferedImage image;
        float x, y;
        int width, height;
        ImageEffect imageEffect;

        Afterimage(BufferedImage image, float x, float y, int width, int height, ImageEffect imageEffect) {
            this.image = image;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.imageEffect = imageEffect;
        }
    }


    public void startHockeyMode(int frames) {
        hockeyFramesRemaining = frames;
        setHoldingHockeyStick(true);
    }

    public void setHoldingHockeyStick(boolean holding){
        holdingHockeyStick = holding;
        animations = holding ? hockeyStickAnimations : normalAnimations;
    }

    public boolean isHoldingHockeyStick() {
        return holdingHockeyStick;
    }

    public void updateHockeyMode(){
        if(holdingHockeyStick && --hockeyFramesRemaining <=0){
                setHoldingHockeyStick(false);
        }
    }

    public void updateVisualFeedbackTimers() {
        if (isTimeWarping()) {
            timeWarpOverlayFrames = Math.min(timeWarpFadeFrames, timeWarpOverlayFrames + 1);
        } else {
            timeWarpOverlayFrames = Math.max(0, timeWarpOverlayFrames - 1);
        }

        if (staminaFailFlashFramesRemaining > 0) {
            staminaFailFlashFramesRemaining--;
        }

        updateHealthTrail();
        healthPulseFrames++;
    }

    public void updateHealthTrail() {
        if (healthTrail < health) {
            healthTrail = health;
        } else if (healthTrail > health) {
            if (hurtFramesRemaining == HURT_INVINCIBILITY_FRAMES - 1) {
                // just got hit, wait a bit before the trail goes down
                healthTrailDelayRemaining = healthTrailDelayFrames;
            }

            if (healthTrailDelayRemaining > 0) {
                healthTrailDelayRemaining--;
            } else {
                healthTrail = Math.max(health, healthTrail - healthTrailDrainPerFrame);
            }
        }
    }

    public void drawHealthBar(GraphicsHandler graphicsHandler) {
        int barX = 35;
        int barY = 25;
        int barWidth = 150;
        int barHeight = 14;

        int filledWidth = (int) (barWidth * getHealthPercent());
        int trailWidth = (int) (barWidth * (healthTrail / maxHealth));

        Color fillColor = new Color(220, 40, 40);
        Color borderColor = Color.black;

        // flash the bar when health is low
        if (isLowHealth() && (healthPulseFrames / getLowHealthFlashFrames()) % 2 == 0) {
            fillColor = new Color(255, 110, 110);
            borderColor = Color.white;
        }

        graphicsHandler.drawFilledRectangle(barX, barY, barWidth, barHeight, new Color(60, 60, 60, 200));

        if (trailWidth > filledWidth) {
            graphicsHandler.drawFilledRectangle(barX, barY, trailWidth, barHeight, new Color(255, 200, 200));
        }

        if (filledWidth > 0) {
            graphicsHandler.drawFilledRectangle(barX, barY, filledWidth, barHeight, fillColor);
        }

        graphicsHandler.drawRectangle(barX, barY, barWidth, barHeight, borderColor, 2);
    }

    public boolean isLowHealth() {
        return health > 0 && getHealthPercent() <= lowHealthPercent;
    }

    // flashes faster when health is really low
    protected int getLowHealthFlashFrames() {
        return getHealthPercent() <= criticalHealthPercent ? 8 : 15;
    }

    // red glow around the screen when health is low
    public void drawLowHealthWarning(GraphicsHandler graphicsHandler) {
        if (!isLowHealth()) {
            return;
        }

        // goes between 0 and 1 so the glow pulses
        double pulse = (Math.sin(healthPulseFrames * Math.PI / getLowHealthFlashFrames()) + 1) / 2;
        int maxAlpha = (int) (40 + 50 * pulse);

        // draws a few red bands that get lighter towards the middle
        int layers = 6;
        int layerThickness = 6;
        int width = ScreenManager.getScreenWidth();
        int height = ScreenManager.getScreenHeight();

        for (int i = 0; i < layers; i++) {
            int alpha = maxAlpha * (layers - i) / layers / 2;
            Color glow = new Color(220, 30, 30, alpha);
            int inset = i * layerThickness;

            graphicsHandler.drawFilledRectangle(inset, inset, width - inset * 2, layerThickness, glow); // top
            graphicsHandler.drawFilledRectangle(inset, height - inset - layerThickness, width - inset * 2, layerThickness, glow); // bottom
            graphicsHandler.drawFilledRectangle(inset, inset + layerThickness, layerThickness, height - (inset + layerThickness) * 2, glow); // left
            graphicsHandler.drawFilledRectangle(width - inset - layerThickness, inset + layerThickness, layerThickness, height - (inset + layerThickness) * 2, glow); // right
        }
    }

    @Override
    protected boolean consumeStamina(float amount) {
        return useStamina(amount);
    }

    public void updateTimeWarpTimer() {
        if (isTimeWarping()) {
            timeWarpFramesRemaining--;
            if (timeWarpFramesRemaining <= 0) {
                setTimeWarping(false);
                regenDelayFramesRemaining = timeWarpRegenDelayFrames;
            }
        }
    }

    // no stamina regen while time warping
    public void updateStaminaRegen() {
        if (isTimeWarping()) {
            return;
        }

        if (regenDelayFramesRemaining > 0) {
            regenDelayFramesRemaining--;
        } else {
            gainStamina(staminaRegenPerFrame);
        }
    }

    public void updateStaminaAbilityInput() {
        if (Keyboard.isKeyDown(abilityKey) && !keyLocker.isKeyLocked(abilityKey)) {
            if (timeWarpFramesRemaining <= 0 && useStamina(staminaCostPercent)) {
                setTimeWarping(true);
                timeWarpFramesRemaining = timeWarpDuration;
                keyLocker.lockKey(abilityKey);
            }
        }

        if (Keyboard.isKeyUp(abilityKey)) {
            keyLocker.unlockKey(abilityKey);
        }
    }

    public void updatePlayerFriction(float amount) {
        super.appliedFriction = amount;
    }

        public boolean useStamina(float amount) {
                if (stamina - amount < 0f) {
                        staminaFailFlashFramesRemaining = staminaFailFlashDuration;
                        return false;
                }

                stamina = Math.max(0f, stamina - amount);
                regenDelayFramesRemaining = Math.max(regenDelayFramesRemaining, staminaRegenDelayFrames);
                return true;
        }

        public void gainStamina(float amount){
                stamina = Math.min(maxStamina, stamina + amount);
        }

        public float getStamina(){
                return stamina;
        }

        public float getMaxStamina(){
                return maxStamina;
        }
        public float getStaminaPercent(){
                return stamina / maxStamina;
        }

    public void draw(GraphicsHandler graphicsHandler) {
        super.draw(graphicsHandler);
        // drawBounds(graphicsHandler, new Color(255, 0, 0, 170));
    }

    public void drawStaminaBar(GraphicsHandler graphicsHandler) {
        int barX = 35;
        int barY = 47; // under the health bar
        int barWidth = 100;
        int barHeight = 10;

        int filledWidth = (int) (barWidth * getStaminaPercent());

        Color fillColor = new Color(80, 200, 225);
        Color borderColor = Color.black;

        // not enough stamina, shake the bar and flash it red
        if (staminaFailFlashFramesRemaining > 0) {
                barX += (staminaFailFlashFramesRemaining % 4 < 2) ? 3 : -3;
                if (staminaFailFlashFramesRemaining % 8 < 4) {
                        fillColor = new Color(230, 60, 60);
                        borderColor = new Color(230, 60, 60);
                }
        }

        graphicsHandler.drawFilledRectangle(barX, barY, barWidth, barHeight, new Color(60,60,60,200));

        if (filledWidth > 0) {
                graphicsHandler.drawFilledRectangle(barX, barY, filledWidth, barHeight, fillColor);
        }

        graphicsHandler.drawRectangle(barX, barY, barWidth, barHeight, borderColor, 2);

        // small bar for how much time warp is left
        if (isTimeWarping()) {
                int warpWidth = (int) (barWidth * ((float) timeWarpFramesRemaining / timeWarpDuration));
                graphicsHandler.drawFilledRectangle(barX, barY + barHeight + 4, warpWidth, 4, timeWarpTintColor.brighter());
        }
}

    // tints the screen while time warping (drawn before the cat so the cat isn't tinted)
    public void drawTimeWarpOverlay(GraphicsHandler graphicsHandler) {
        if (timeWarpOverlayFrames <= 0) {
            return;
        }

        int alpha = timeWarpTintMaxAlpha * timeWarpOverlayFrames / timeWarpFadeFrames;

        // flicker when the time warp is almost over
        if (isTimeWarping() && timeWarpFramesRemaining < timeWarpWarningFrames && (timeWarpFramesRemaining / 6) % 2 == 0) {
            alpha /= 2;
        }

        Color tint = new Color(timeWarpTintColor.getRed(), timeWarpTintColor.getGreen(), timeWarpTintColor.getBlue(), alpha);
        graphicsHandler.drawFilledRectangle(0, 0, ScreenManager.getScreenWidth(), ScreenManager.getScreenHeight(), tint);
    }



    

    @Override
    public HashMap<String, Frame[]> loadAnimations(SpriteSheet spriteSheet) {
        return new HashMap<String, Frame[]>() {{
            put("STAND_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(0, 0))
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("STAND_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(0, 0))
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("WALK_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(1, 0), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 1), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 2), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 3), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 4), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 5), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build(),
            });

            put("WALK_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(1, 0), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 1), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 2), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 3), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 4), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(1, 5), 5)
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
            });

            put("JUMP_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(2, 0))
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("JUMP_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(2, 0))
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("FALL_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(3, 0))
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("FALL_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(3, 0))
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("CROUCH_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(4, 0))
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("CROUCH_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(4, 0))
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("DEATH_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(5, 0), 8)
                            .withScale(1)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(5, 1), 8)
                            .withScale(1)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(5, 2), -1)
                            .withScale(1)
                            .build()
            });

            put("DEATH_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(5, 0), 8)
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(5, 1), 8)
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(5, 2), -1)
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .build()
            });

            put("SWIM_STAND_RIGHT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(6, 0))
                            .withScale(1)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });

            put("SWIM_STAND_LEFT", new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(6, 0))
                            .withScale(1)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(23, 29, 24, 27)
                            .build()
            });
        }};
    }
}
