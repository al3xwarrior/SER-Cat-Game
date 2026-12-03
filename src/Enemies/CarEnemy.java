package Enemies;

import Builders.FrameBuilder;
import Engine.GraphicsHandler;
import Engine.ImageLoader;
import GameObject.Frame;
import GameObject.ImageEffect;
import GameObject.SpriteSheet;
import Level.Enemy;
import Level.Player;
import Utils.Direction;
import Utils.Point;

import java.util.HashMap;
import java.util.Random;

// car driving down the street, it hurts if it hits you and it can't be killed
// it drives to the end of its road, disappears, and comes back from the start after a little while
public class CarEnemy extends Enemy {
    private static final int COLORS = 3; // red, blue, yellow
    private static final float FADE_DISTANCE = 40f; // pixels it takes to fade in and out at the ends of the road
    private static final int MIN_WAIT = 60;
    private static final int MAX_WAIT = 180;
    private static final Random random = new Random();

    private final float roadStartX;
    private final float roadEndX;
    private final Direction direction;
    private final float speed;
    private final int color;
    private int waitFrames;

    // roadStart and roadEnd are the first and last tile of the road, the car drives on top of them
    public CarEnemy(Point roadStart, Point roadEnd, Direction direction, float speed, int color, int firstWait) {
        super(roadStart.x, roadStart.y, 1, new SpriteSheet(ImageLoader.load("CarEnemy.png"), 32, 16), "DRIVE_RIGHT_0");
        this.roadStartX = roadStart.x;
        this.roadEndX = roadEnd.x + 48;
        this.direction = direction;
        this.speed = speed;
        this.color = color % COLORS;
        this.contactDamage = 30;
        this.killHealAmount = 0;
        this.hockeyStickDropChance = 0f;
        this.initialize();
        backToStart();
        this.waitFrames = firstWait;
        // keep driving even when it's off the screen so the whole road always has traffic
        setIsUpdateOffScreen(true);
    }

    @Override
    public void initialize() {
        super.initialize();
        currentAnimationName = (direction == Direction.RIGHT ? "DRIVE_RIGHT_" : "DRIVE_LEFT_") + color;
    }

    private void backToStart() {
        waitFrames = MIN_WAIT + random.nextInt(MAX_WAIT - MIN_WAIT);
        setX(direction == Direction.RIGHT ? roadStartX : roadEndX - getWidth());
    }

    @Override
    public void update(Player player) {
        // not on the road right now
        if (waitFrames > 0) {
            waitFrames--;
            // wait a bit more if another car on this road just left so they don't drive on top of each other
            if (waitFrames == 0 && carNearStart()) {
                waitFrames = 20;
            }
            return;
        }

        setX(getX() + (direction == Direction.RIGHT ? speed : -speed));
        if ((direction == Direction.RIGHT && getX() + getWidth() >= roadEndX) || (direction == Direction.LEFT && getX() <= roadStartX)) {
            backToStart();
            return;
        }

        super.update(player);
    }

    private boolean carNearStart() {
        if (map == null) {
            return false;
        }
        float startX = direction == Direction.RIGHT ? roadStartX : roadEndX - getWidth();
        for (Enemy enemy : map.getEnemies()) {
            if (enemy != this && enemy instanceof CarEnemy) {
                CarEnemy other = (CarEnemy) enemy;
                if (other.roadStartX == roadStartX && other.waitFrames == 0 && Math.abs(other.getX() - startX) < getWidth() * 2) {
                    return true;
                }
            }
        }
        return false;
    }

    // cars always hurt, even when pouncing on them (you're only safe with the hockey stick)
    @Override
    public void touchedPlayer(Player player) {
        if (waitFrames > 0 || player.isKnockingOutEnemies()) {
            return;
        }
        player.hurtPlayer(this);
    }

    // throws the player up and backwards over the car so it doesn't keep hitting them
    @Override
    public float getKnockbackDirection(Player player) {
        return direction == Direction.RIGHT ? -1f : 1f;
    }

    @Override
    public float getKnockbackJumpForce() {
        return 12f;
    }

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        if (waitFrames > 0) {
            return;
        }
        // fade in and out at the ends of the road
        float fromStart = getX() - roadStartX;
        float toEnd = roadEndX - (getX() + getWidth());
        float opacity = Math.max(0f, Math.min(1f, Math.min(fromStart, toEnd) / FADE_DISTANCE));
        graphicsHandler.drawImage(currentFrame.getImage(), Math.round(getCalibratedXLocation()), Math.round(getCalibratedYLocation()),
                currentFrame.getWidth(), currentFrame.getHeight(), currentFrame.getImageEffect(), opacity);
    }

    @Override
    public HashMap<String, Frame[]> loadAnimations(SpriteSheet spriteSheet) {
        HashMap<String, Frame[]> animations = new HashMap<>();
        // one row in the image per color, two frames each for the wheels turning
        for (int c = 0; c < COLORS; c++) {
            animations.put("DRIVE_RIGHT_" + c, new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(c, 0), 6)
                            .withScale(3)
                            .withBounds(2, 3, 28, 12)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(c, 1), 6)
                            .withScale(3)
                            .withBounds(2, 3, 28, 12)
                            .build()
            });
            animations.put("DRIVE_LEFT_" + c, new Frame[] {
                    new FrameBuilder(spriteSheet.getSprite(c, 0), 6)
                            .withScale(3)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(2, 3, 28, 12)
                            .build(),
                    new FrameBuilder(spriteSheet.getSprite(c, 1), 6)
                            .withScale(3)
                            .withImageEffect(ImageEffect.FLIP_HORIZONTAL)
                            .withBounds(2, 3, 28, 12)
                            .build()
            });
        }
        return animations;
    }
}
