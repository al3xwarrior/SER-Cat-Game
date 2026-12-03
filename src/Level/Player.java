package Level;

import Engine.GraphicsHandler;
import Engine.Key;
import Engine.KeyLocker;
import Engine.Keyboard;
import GameObject.GameObject;
import GameObject.ImageEffect;
import GameObject.Rectangle;
import GameObject.SpriteSheet;
import Utils.AirGroundState;
import Utils.Direction;
import Utils.PlayerControls;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

public abstract class Player extends GameObject {
    // values that affect player movement
    // these should be set in a subclass
    protected float walkSpeed = 0;
    protected float gravity = 0;
    protected float baseFriction = 0;
    protected float jumpHeight = 0;
    protected float jumpDegrade = 0;
    protected float terminalVelocityY = 0;
    protected float terminalVelocityX = 0;
    protected float momentumYIncrease = 0;
    protected int airJumps = 0;

    // values used to handle player movement
    protected float jumpForce = 0;
    protected float momentumY = 0;
    protected float momentumX = 0;
    protected float appliedFriction = 1.2f;
    protected float stateFrames = 0;
    protected float moveAmountX, moveAmountY;
    protected float lastAmountMovedX, lastAmountMovedY;
    protected int jumpsLeft = 0;

    // flags
    protected boolean canDive = true;
    protected boolean registerDoubleJump = false;

    // values that are used when drawing player
    protected int squash = 0;
    protected int stretch = 0;
    protected double squashOffset = 0;
    protected double stretchOffset = 0;

    // values used to keep track of player's current state
    protected PlayerState playerState;
    protected PlayerState previousPlayerState;
    protected Direction facingDirection;
    protected AirGroundState airGroundState;
    protected AirGroundState previousAirGroundState;
    protected LevelState levelState;

    // classes that listen to player events can be added to this list
    protected ArrayList<PlayerListener> listeners = new ArrayList<>();

    // define keys
    protected KeyLocker keyLocker = new KeyLocker();
    protected Key JUMP_KEY = PlayerControls.getJumpControl();
    protected Key MOVE_LEFT_KEY = PlayerControls.getLeftControl();
    protected Key MOVE_RIGHT_KEY = PlayerControls.getRightControl();
    protected Key CROUCH_KEY = PlayerControls.getCrouchControl();

    protected Key DASH_KEY = PlayerControls.getDashControl();
    protected Key POUNCE_KEY = PlayerControls.getPounceControl();
    protected Key DIVE_KEY = PlayerControls.getDiveControl();

    // flags
    protected boolean isInvincible = false; // if true, player cannot be hurt by enemies (good for testing)
    protected boolean isTimeWarping = false; // if true, player is currently warping time

    // values for the invincibility power-up
    protected static final Color INVINCIBILITY_TINT_COLOR = new Color(130, 220, 255, 150);
    protected static final int INVINCIBILITY_FLICKER_WARNING_FRAMES = 90; // starts flickering 1.5 seconds before it ends
    protected int invincibilityFramesRemaining = 0;

    // player health
    protected final int maxHealth = 100;
    protected int health = maxHealth;

    // knockback and i-frames after getting hit (not the same as the hockey stick invincibility)
    protected static final int HURT_INVINCIBILITY_FRAMES = 30; // 0.5 seconds
    protected static final int KNOCKBACK_STUN_FRAMES = 12; // frames you can't move after getting knocked back
    protected static final float KNOCKBACK_SPEED_X = 7f;
    protected static final float KNOCKBACK_JUMP_FORCE = 6f;
    protected int hurtFramesRemaining = 0;
    protected int knockbackStunFramesRemaining = 0;

    // swimming values, the cat is slower in water and sinks slowly, jump swims up
    protected static final float SWIM_SPEED = 3f;
    protected static final float SWIM_ACCELERATION = 0.15f;
    protected static final float SWIM_SINK_SPEED = 1.5f;
    protected static final float SWIM_SINK_ACCELERATION = 0.12f;
    protected static final float SWIM_STROKE = 5f;

    // under water the pounce is a quick lunge forward instead (so you can hit fish)
    protected static final float SWIM_LUNGE_SPEED = 7f;
    protected static final int SWIM_LUNGE_FRAMES = 20;
    protected int swimLungeFramesRemaining = 0;

    // item the player is holding (like the hockey stick), null if nothing
    protected BufferedImage equippedItemImage = null;

    public Player(SpriteSheet spriteSheet, float x, float y, String startingAnimationName) {
        super(spriteSheet, x, y, startingAnimationName);
        facingDirection = Direction.RIGHT;
        airGroundState = AirGroundState.AIR;
        previousAirGroundState = airGroundState;
        playerState = PlayerState.STANDING;
        previousPlayerState = playerState;
        levelState = LevelState.RUNNING;
    }

    public boolean isTimeWarping() {
       return isTimeWarping;
    }

    public void setTimeWarping(boolean timeWarping) {
        isTimeWarping = timeWarping;
    }

    public void update() {
        // if the player is grounded and they are not dashing, then we apply friction
        // we check for the dash because we want the beginning of the dash to be more smooth and snappy, applying friction to
        // the start of the dash will make it feel more sluggish
        if (getAirGroundState() == AirGroundState.GROUND && playerState != PlayerState.DASHING && playerState != PlayerState.SWIMMING) {
            stateFrames = 0f;
            momentumX /= appliedFriction;
        }

        if (squash > 0) {
            squash -= 1;
        }
        
        if (stretch < 0) {
            stretch += 1;
        }

        //if (Math.abs(momentumX) > terminalVelocityX) {
        //    momentumX = terminalVelocityX * Math.signum(momentumX);
        //}

        moveAmountX = momentumX;
        moveAmountY = 0;

        // if player is currently playing through level (has not won or lost)
        if (levelState == LevelState.RUNNING) {
            updateInvincibility();
            updateHurtTimers();

            applyGravity();

            // start swimming when the player gets in the water (a pounce keeps going until it hits something)
            if (isInWater() && playerState != PlayerState.SWIMMING && playerState != PlayerState.POUNCING) {
                playerState = PlayerState.SWIMMING;
                swimLungeFramesRemaining = 0;
                momentumY *= 0.3f;
                jumpForce = 0f;
                stateFrames = 0f;
            }

            // update player's state and current actions, which includes things like determining how much it should move each frame and if its walking or jumping
            do {
                previousPlayerState = playerState;
                handlePlayerState();
            } while (previousPlayerState != playerState);

            previousAirGroundState = airGroundState;

            // move player with respect to map collisions based on how much player needs to move this frame
            lastAmountMovedX = super.moveXHandleCollision(moveAmountX);
            lastAmountMovedY = super.moveYHandleCollision(moveAmountY);

            handlePlayerAnimation();

            updateLockedKeys();

            // update player's animation
            super.update();
        }

        // if player has beaten level
        else if (levelState == LevelState.LEVEL_COMPLETED) {
            updateLevelCompleted();
        }

        // if player has lost level
        else if (levelState == LevelState.PLAYER_DEAD) {
            updatePlayerDead();
        }
    }

    // add gravity to player, which is a downward force
    protected void applyGravity() {
        moveAmountY += gravity + momentumY;
    }

    // based on player's current state, call appropriate player state handling method
    protected void handlePlayerState() {
        switch (playerState) {
            case STANDING:
                playerStanding();
                break;
            case WALKING:
                playerWalking();
                break;
            case CROUCHING:
                playerCrouching();
                break;
            case JUMPING:
                playerJumping();
                break;
            case SLIDING:
                playerSliding();
                break;
            case DASHING:
                playerDashing();
                break;
            case POUNCING:
                playerPouncing();
                break;
            case DIVING:
                playerDiving();
                break;
            case SWIMMING:
                playerSwimming();
                break;
        }
    }

    // player STANDING state logic
    protected void playerStanding() {
        // double check that the friction is set back to normal
        appliedFriction = baseFriction;

        // set remaining jumps back to normal
        if (jumpsLeft < airJumps) jumpsLeft = airJumps;

        if (previousAirGroundState == AirGroundState.AIR) { 
            squash = 15;
            stretch = -15;
            squashOffset = 0.5;
            stretchOffset = 1;
        }

        // if walk left or walk right key is pressed, player enters WALKING state
        if (Keyboard.isKeyDown(MOVE_LEFT_KEY) || Keyboard.isKeyDown(MOVE_RIGHT_KEY)) {
            playerState = PlayerState.WALKING;
        }

        // if jump key is pressed, player enters JUMPING state
        else if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY)) {
            keyLocker.lockKey(JUMP_KEY);
            playerState = PlayerState.JUMPING;
        }

        // if crouch key is pressed, player enters CROUCHING state
        else if (Keyboard.isKeyDown(CROUCH_KEY)) {
            playerState = PlayerState.CROUCHING;
        }
    }

    // player WALKING state logic
    protected void playerWalking() {
        // if walk left key is pressed, move player to the left
        if (Keyboard.isKeyDown(MOVE_LEFT_KEY)) {
            momentumX -= walkSpeed;
            facingDirection = Direction.LEFT;
        }

        // if walk right key is pressed, move player to the right
        else if (Keyboard.isKeyDown(MOVE_RIGHT_KEY)) {
            momentumX += walkSpeed; 
            facingDirection = Direction.RIGHT;
        } else if (Keyboard.isKeyUp(MOVE_LEFT_KEY) && Keyboard.isKeyUp(MOVE_RIGHT_KEY)) {
            playerState = PlayerState.STANDING;
        }

        // if jump key is pressed, player enters JUMPING state
        if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY)) {
            keyLocker.lockKey(JUMP_KEY);
            playerState = PlayerState.JUMPING;
        }

        // if crouch key is pressed,
        else if (Keyboard.isKeyDown(CROUCH_KEY)) {
            playerState = PlayerState.CROUCHING;
        }
    }

    // player CROUCHING state logic
    protected void playerCrouching() {
        // if the player's x velocity is above a certain threshold, player enters SLIDING state
        if (Math.abs(momentumX) > 2) {
            playerState = PlayerState.SLIDING;
        }

        // if crouch key is released, player enters STANDING state
        if (Keyboard.isKeyUp(CROUCH_KEY)) {
            playerState = PlayerState.STANDING;
        }

        // if jump key is pressed, player enters JUMPING state
        if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY)) {
            keyLocker.lockKey(JUMP_KEY);
            playerState = PlayerState.JUMPING;
        }
    }

    // player SLIDING state logic
    protected void playerSliding() {
        // some of the lines below are taken from GameObject.java
        Direction direction = moveAmountX < 0 ? Direction.LEFT : Direction.RIGHT;

        SlopeProximityStatus slopeProximityStatus = MapCollisionHandler.getCurrentSlopeProximityStatus(this, map, direction);

        // tells us if we are moving down or up hill respectively    

        appliedFriction = (float) (baseFriction / 1.18);

        MapCollisionCheckResult slopeCollisionMovingUpCheckResult = MapCollisionHandler.getAdjustedPositionAfterCollisionSlopeCheckY(this, map);
        if (slopeCollisionMovingUpCheckResult.getAdjustedLocation() != null) {
            appliedFriction = (float) (baseFriction / 1.09);
        } 

        // checks if we're sliding downhill
        MapCollisionCheckResult slopeCollisionMovingDownCheckResult = MapCollisionHandler.getAdjustedPositionAfterCollisionSlopeCheckX(this, map, slopeProximityStatus);
        if (slopeCollisionMovingDownCheckResult.getAdjustedLocation() != null) {
            appliedFriction = (float) (baseFriction / 1.25);
        } 

        // if crouch key is released, player enters STANDING state
        if (Keyboard.isKeyUp(CROUCH_KEY)) {
            playerState = PlayerState.STANDING;
            appliedFriction = baseFriction;
        }

        // if jump key is pressed, player enters JUMPING state
        if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY)) {
            keyLocker.lockKey(JUMP_KEY);
            playerState = PlayerState.JUMPING;
            appliedFriction = baseFriction;
        }
        
        // additionally, if the player's x momentum is too slow and they are still crouching, player enters CROUCHING state
        if (Math.abs(momentumX) < 1 && Keyboard.isKeyDown(CROUCH_KEY)) {
            playerState = PlayerState.CROUCHING;
            appliedFriction = baseFriction;
        }

        // if we leave the ground during a slide, player enters JUMPING state
        else if (previousAirGroundState == AirGroundState.GROUND && airGroundState == AirGroundState.AIR) {
            playerState = PlayerState.JUMPING;
            appliedFriction = baseFriction;
        }
    }

    // player JUMPING state logic
    protected void playerJumping() {
        // if last frame player was on ground and this frame player is still on ground, the jump needs to be setup
        if ((previousAirGroundState == AirGroundState.GROUND && airGroundState == AirGroundState.GROUND) || (airGroundState == AirGroundState.AIR && registerDoubleJump)) {
            if (registerDoubleJump == true) {
                registerDoubleJump = false;
                momentumY = 0f;
            }
            
            // sets animation to a JUMP animation based on which way player is facing
            currentAnimationName = facingDirection == Direction.RIGHT ? "JUMP_RIGHT" : "JUMP_LEFT";

            // player is set to be in air and then player is sent into the air
            airGroundState = AirGroundState.AIR;
            jumpForce = jumpHeight;
            if (jumpForce > 0) {
                moveAmountY -= jumpForce;
                jumpForce -= jumpDegrade;
                if (jumpForce < 0) {
                    jumpForce = 0;
                }
            }
        }

        // if player is in air (currently in a jump) and has more jumpForce, continue sending player upwards
        else if (airGroundState == AirGroundState.AIR) {
            if (jumpForce > 0) {
                moveAmountY -= jumpForce;
                jumpForce -= jumpDegrade;
                if (jumpForce < 0) {
                    jumpForce = 0;
                }
            }

            // allows you to move left and right while in the air
            if (knockbackStunFramesRemaining > 0) {
                // can't move while getting knocked back
            } else if (Keyboard.isKeyDown(MOVE_LEFT_KEY)) {
                // if you're trying moving in the same direction as your momentum
                if (momentumX < 0) {
                    // if your momentum is lower than what it would be if you tried to move in that direction
                    if (Math.abs(momentumX) < 5f) {
                        momentumX = (momentumX - walkSpeed) / baseFriction;
                    }
                } else {
                    momentumX = (momentumX - walkSpeed) / baseFriction;
                }
            } else if (Keyboard.isKeyDown(MOVE_RIGHT_KEY)) {
                if (momentumX > 0) {
                    if (Math.abs(momentumX) < 5f) {
                        momentumX = (momentumX + walkSpeed) / baseFriction;
                    }
                } else {
                    momentumX = (momentumX + walkSpeed) / baseFriction;
                }
            }

            // if player is falling, increases momentum as player falls so it falls faster over time
            if (moveAmountY > 0) {
                increaseMomentum();
            }
        }

        // if player last frame was in air and this frame is now on ground, player enters STANDING state
        else if (previousAirGroundState == AirGroundState.AIR && airGroundState == AirGroundState.GROUND) {
            // ...UNLESS they're holding the jump button, which we will allow them to jump
            if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY)) {
                keyLocker.lockKey(JUMP_KEY);
                playerState = PlayerState.JUMPING;
            } else {
                playerState = PlayerState.STANDING;
                canDive = true;
            }
        }

        // if, at any moment that the player is airborne, player presses the dash key, player enters DASHING state
        if (Keyboard.isKeyDown(DASH_KEY) && !keyLocker.isKeyLocked(DASH_KEY) && stateFrames == 0f) {
            if (consumeStamina(5f)) {
                keyLocker.lockKey(DASH_KEY);
                playerState = PlayerState.DASHING;
            }
        }

        // if, at any moment that the player is airborne, player presses the pounce key, player enters POUNCING state
        if (Keyboard.isKeyDown(POUNCE_KEY) && !keyLocker.isKeyLocked(POUNCE_KEY)) {
            if (consumeStamina(10f)) {
                keyLocker.lockKey(POUNCE_KEY);
                playerState = PlayerState.POUNCING;
            }
        }

        // if the player presses the dive key, player enters DIVING state
        if (Keyboard.isKeyDown(DIVE_KEY) && !keyLocker.isKeyLocked(DIVE_KEY) && canDive) {
            if (consumeStamina(10f)) {
                keyLocker.lockKey(DIVE_KEY);
                playerState = PlayerState.DIVING;
            }
        }

        // if jump key is pressed, set registerDoubleJump flag to true
        if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY) && jumpsLeft > 0) {
            keyLocker.lockKey(JUMP_KEY);
            registerDoubleJump = true;
            jumpsLeft--;
        }
    }

    // player POUNCING logic
    protected void playerPouncing() {
        float modifier = facingDirection == Direction.RIGHT ? 1 : -1;

        // swimming lunge
        if (swimLungeFramesRemaining > 0) {
            jumpForce = 0f;
            momentumX = SWIM_LUNGE_SPEED * modifier;
            momentumY = 0f;
            moveAmountX = momentumX;
            moveAmountY = 0f;
            swimLungeFramesRemaining--;
            if (swimLungeFramesRemaining == 0 || !isInWater()) {
                swimLungeFramesRemaining = 0;
                playerState = PlayerState.SWIMMING;
            }
            return;
        }

        jumpForce = 0f;
        momentumX = 10f * modifier;
        momentumY = 10f;

        if (airGroundState == AirGroundState.GROUND) {
            playerState = PlayerState.STANDING;
        }
    }

    // player SWIMMING logic
    protected void playerSwimming() {
        // got out of the water, if the player was swimming up they jump out
        if (!isInWater()) {
            playerState = PlayerState.JUMPING;
            airGroundState = AirGroundState.AIR;
            jumpsLeft = airJumps;
            if (momentumY < 0) {
                jumpForce = jumpHeight;
            }
            momentumY = 0f;
            return;
        }

        // moving left and right is slower in water
        float targetSpeed = 0f;
        if (Keyboard.isKeyDown(MOVE_LEFT_KEY)) {
            targetSpeed = -SWIM_SPEED;
            facingDirection = Direction.LEFT;
        } else if (Keyboard.isKeyDown(MOVE_RIGHT_KEY)) {
            targetSpeed = SWIM_SPEED;
            facingDirection = Direction.RIGHT;
        }
        momentumX += (targetSpeed - momentumX) * SWIM_ACCELERATION;

        // press jump to swim up, otherwise sink slowly
        if (Keyboard.isKeyDown(JUMP_KEY) && !keyLocker.isKeyLocked(JUMP_KEY)) {
            keyLocker.lockKey(JUMP_KEY);
            momentumY = -SWIM_STROKE;
        }
        momentumY = Math.min(SWIM_SINK_SPEED, momentumY + SWIM_SINK_ACCELERATION);

        moveAmountX = momentumX;
        moveAmountY = momentumY;

        // pounce under water is a lunge forward so you can hit the fish
        if (Keyboard.isKeyDown(POUNCE_KEY) && !keyLocker.isKeyLocked(POUNCE_KEY)) {
            if (consumeStamina(10f)) {
                keyLocker.lockKey(POUNCE_KEY);
                swimLungeFramesRemaining = SWIM_LUNGE_FRAMES;
                playerState = PlayerState.POUNCING;
            }
        }
    }

    // checks if the middle of the player is in a water tile
    public boolean isInWater() {
        if (map == null) {
            return false;
        }
        int centerX = Math.round(getBounds().getX1()) + Math.round(getBounds().getWidth() / 2f);
        int centerY = Math.round(getBounds().getY1()) + Math.round(getBounds().getHeight() / 2f);
        MapTile currentMapTile = map.getTileByPosition(centerX, centerY);
        return currentMapTile != null && currentMapTile.getTileType() == TileType.WATER;
    }

    // player DIVING logic
    protected void playerDiving() {
        if (canDive == true) {
            stateFrames = 0f;
            canDive = false;

            airGroundState = AirGroundState.AIR;

            float modifier = facingDirection == Direction.RIGHT ? 1 : -1;

            momentumX += 3f * modifier;
            momentumY = 0f;
            jumpForce = 10f;

            playerState = PlayerState.JUMPING;
        }
    }

    // player DASHNG logic
    protected void playerDashing() {
        // if this is true, then we still need to apply the dash
        if (stateFrames == 0f) {
            airGroundState = AirGroundState.AIR;
            jumpForce = 0f;

            int xDir;
            int yDir;

            xDir = (Keyboard.isKeyDown(MOVE_LEFT_KEY) ? -1 : 0) + (Keyboard.isKeyDown(MOVE_RIGHT_KEY) ? 1 : 0);
            yDir = (Keyboard.isKeyDown(CROUCH_KEY) ? -1 : 0) + (Keyboard.isKeyDown(JUMP_KEY) ? 1 : 0);
            
            momentumX = 15f * xDir;
            momentumY = -15f * yDir;

            stateFrames = 10f;

            jumpsLeft = Math.clamp(jumpsLeft + 1, 0, airJumps);
        }

        else if (airGroundState == AirGroundState.GROUND) {
            stateFrames = 0f;
            momentumY = 0f;
            playerState = PlayerState.STANDING;
        }

        else if (Keyboard.isKeyDown(POUNCE_KEY) && !keyLocker.isKeyLocked(POUNCE_KEY)) {
            keyLocker.lockKey(POUNCE_KEY);
            playerState = PlayerState.POUNCING;
        }

        else if (stateFrames > 1f) {
            stateFrames--;
        }

        else if (stateFrames == 1f) {
            jumpForce = (momentumY < 0) ? momentumY * -0.5f : 1f;
            momentumY = 0f;
            momentumX *= 0.5f;
            playerState = PlayerState.JUMPING;
        }
    }

    // while player is in air, this is called, and will increase momentumY by a set amount until player reaches terminal velocity
    protected void increaseMomentum() {
        momentumY += momentumYIncrease;
        if (momentumY > terminalVelocityY) {
            momentumY = terminalVelocityY;
        }
    }

    protected void updateLockedKeys() {
        if (Keyboard.isKeyUp(DASH_KEY)) {
            keyLocker.unlockKey(DASH_KEY);
        }
        
        if (Keyboard.isKeyUp(JUMP_KEY)) {
            keyLocker.unlockKey(JUMP_KEY);
        }

        if (Keyboard.isKeyUp(POUNCE_KEY)) {
            keyLocker.unlockKey(POUNCE_KEY);
        }

        if (Keyboard.isKeyUp(DIVE_KEY)) {
            keyLocker.unlockKey(DIVE_KEY);
        }
    }

    public void bouncePlayer(float force) {
        playerState = PlayerState.JUMPING;
        jumpForce = force;
    }

    // anything extra the player should do based on interactions can be handled here
    protected void handlePlayerAnimation() {
        if (playerState == PlayerState.STANDING) {
            // sets animation to a STAND animation based on which way player is facing
            this.currentAnimationName = facingDirection == Direction.RIGHT ? "STAND_RIGHT" : "STAND_LEFT";

            // handles putting goggles on when standing in water
            // checks if the center of the player is currently touching a water tile
            int centerX = Math.round(getBounds().getX1()) + Math.round(getBounds().getWidth() / 2f);
            int centerY = Math.round(getBounds().getY1()) + Math.round(getBounds().getHeight() / 2f);
            MapTile currentMapTile = map.getTileByPosition(centerX, centerY);
            if (currentMapTile != null && currentMapTile.getTileType() == TileType.WATER) {
                this.currentAnimationName = facingDirection == Direction.RIGHT ? "SWIM_STAND_RIGHT" : "SWIM_STAND_LEFT";
            }
        }
        else if (playerState == PlayerState.WALKING) {
            // sets animation to a WALK animation based on which way player is facing
            this.currentAnimationName = facingDirection == Direction.RIGHT ? "WALK_RIGHT" : "WALK_LEFT";
        }
        else if (playerState == PlayerState.CROUCHING) {
            // sets animation to a CROUCH animation based on which way player is facing
            this.currentAnimationName = facingDirection == Direction.RIGHT ? "CROUCH_RIGHT" : "CROUCH_LEFT";
        }
        else if (playerState == PlayerState.SWIMMING) {
            this.currentAnimationName = facingDirection == Direction.RIGHT ? "SWIM_STAND_RIGHT" : "SWIM_STAND_LEFT";
        }
        else if (playerState == PlayerState.JUMPING) {
            // if player is moving upwards, set player's animation to jump. if player moving downwards, set player's animation to fall
            if (lastAmountMovedY <= 0) {
                this.currentAnimationName = facingDirection == Direction.RIGHT ? "JUMP_RIGHT" : "JUMP_LEFT";
            } else {
                this.currentAnimationName = facingDirection == Direction.RIGHT ? "FALL_RIGHT" : "FALL_LEFT";
            }
        }
    }

    @Override
    public void onEndCollisionCheckX(boolean hasCollided, Direction direction, MapEntity entityCollidedWith) { }

    @Override
    public void onEndCollisionCheckY(boolean hasCollided, Direction direction, MapEntity entityCollidedWith) {
        // if player collides with a map tile below it, it is now on the ground
        // if player does not collide with a map tile below, it is in air
        if (direction == Direction.DOWN) {
            if (hasCollided) {
                momentumY = 0;
                airGroundState = AirGroundState.GROUND;
            } else if (stateFrames == 0 && playerState != PlayerState.POUNCING && playerState != PlayerState.DIVING && playerState != PlayerState.SWIMMING) {
                playerState = PlayerState.JUMPING;
                airGroundState = AirGroundState.AIR;
            }
        }

        // if player collides with map tile upwards, it means it was jumping and then hit into a ceiling -- immediately stop upwards jump velocity
        else if (direction == Direction.UP) {
            if (hasCollided) {
                jumpForce = 0;
            }
        }
    }

    // other entities can call this method to hurt the player
    public void hurtPlayer(MapEntity mapEntity) {
        if (isInvincible || hurtFramesRemaining > 0) {
            return;
        }

        // if map entity is an enemy, player takes damage and gets knocked back. only dies when health hits 0
        if (mapEntity instanceof Enemy) {
            health = Math.max(0, health - ((Enemy) mapEntity).getContactDamage());

            if (health <= 0) {
                setLevelState(LevelState.PLAYER_DEAD);
                return;
            }

            hurtFramesRemaining = HURT_INVINCIBILITY_FRAMES;
            knockBackFrom(mapEntity);
        }
    }

    // knocks the player up and away from what hit them
    protected void knockBackFrom(MapEntity mapEntity) {
        float playerCenterX = getX() + getWidth() / 2f;
        float entityCenterX = mapEntity.getX() + mapEntity.getWidth() / 2f;
        float awayDirection = playerCenterX < entityCenterX ? -1f : 1f;
        float knockbackJump = KNOCKBACK_JUMP_FORCE;

        // enemies can change which way and how high they knock you (cars throw you over them)
        if (mapEntity instanceof Enemy) {
            awayDirection = ((Enemy) mapEntity).getKnockbackDirection(this);
            knockbackJump = ((Enemy) mapEntity).getKnockbackJumpForce();
        }

        playerState = PlayerState.JUMPING;
        airGroundState = AirGroundState.AIR;
        stateFrames = 0f;

        momentumX = KNOCKBACK_SPEED_X * awayDirection;
        momentumY = 0f;
        jumpForce = knockbackJump;

        knockbackStunFramesRemaining = KNOCKBACK_STUN_FRAMES;
    }

    protected void updateHurtTimers() {
        if (hurtFramesRemaining > 0) {
            hurtFramesRemaining--;
        }

        if (knockbackStunFramesRemaining > 0) {
            knockbackStunFramesRemaining--;
        }
    }

    public void healPlayer(int amount) {
        health = Math.min(maxHealth, health + amount);
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public float getHealthPercent() {
        return (float) health / maxHealth;
    }

    // this is called by other entities if the player hurts the entity
    public void hitEnemy(MapEntity mapEntity) {
        playerState = PlayerState.JUMPING;

        stateFrames = 0f;

        consumeStamina(-10f);

        momentumX = 0f;
        momentumY = 0f;
        jumpForce = 10f;

        makeInvincible(invincibilityFramesRemaining + 30);
    }

    // makes the player invincible for some frames and gives them the glow
    public void makeInvincible(int frames) {
        isInvincible = true;
        invincibilityFramesRemaining = frames;
        setTintColor(INVINCIBILITY_TINT_COLOR);
    }

    // counts down the invincibility, the glow flickers right before it runs out
    protected void updateInvincibility() {
        if (!isInvincible) {
            return;
        }

        invincibilityFramesRemaining--;
        if (invincibilityFramesRemaining <= 0) {
            isInvincible = false;
            setTintColor(null);
            unequipItem();
        } else if (invincibilityFramesRemaining < INVINCIBILITY_FLICKER_WARNING_FRAMES) {
            boolean flickerOn = (invincibilityFramesRemaining / 6) % 2 == 0;
            setTintColor(flickerOn ? INVINCIBILITY_TINT_COLOR : null);
        }
    }

    // gives the player an item to hold (only visual)
    public void equipItem(BufferedImage itemImage) {
        this.equippedItemImage = itemImage;
    }

    public void unequipItem() {
        this.equippedItemImage = null;
    }

    // this exists to be overridden by the Cat class in order to let movement abilities use stamina
    protected boolean consumeStamina(float amount) { return false; }

    // other entities can call this to tell the player they beat a level
    public void completeLevel() {
        if (levelState != LevelState.PLAYER_DEAD) {
            levelState = LevelState.LEVEL_COMPLETED;
        }
    }

    // if player has beaten level, this will be the update cycle
    public void updateLevelCompleted() {
        // if player is not on ground, player should fall until it touches the ground
        if (airGroundState != AirGroundState.GROUND && map.getCamera().containsDraw(this)) {
            currentAnimationName = "FALL_RIGHT";
            applyGravity();
            increaseMomentum();
            super.update();
            moveYHandleCollision(moveAmountY);
        }
        // move player to the right until it walks off screen
        else if (map.getCamera().containsDraw(this)) {
            squash = 0;
            stretch = 0;
            currentAnimationName = "WALK_RIGHT";
            super.update();
            moveXHandleCollision(walkSpeed * 3);
        } else {
            // tell all player listeners that the player has finished the level
            for (PlayerListener listener : listeners) {
                listener.onLevelCompleted();
            }
        }
    }

    // if player has died, this will be the update cycle
    public void updatePlayerDead() {
        // change player animation to DEATH
        if (!currentAnimationName.startsWith("DEATH")) {
            if (facingDirection == Direction.RIGHT) {
                currentAnimationName = "DEATH_RIGHT";
            } else {
                currentAnimationName = "DEATH_LEFT";
            }
            super.update();
        }
        // if death animation not on last frame yet, continue to play out death animation
        else if (currentFrameIndex != getCurrentAnimation().length - 1) {
          super.update();
        }
        // Once the death animation finishes, fall out of the frozen camera's
        // viewport and then show the lose screen.
        else if (currentFrameIndex == getCurrentAnimation().length - 1) {
            if (getY() < map.getCamera().getEndBoundY()) {
                moveY(3);
            } else {
                // tell all player listeners that the player has died in the level
                for (PlayerListener listener : listeners) {
                    listener.onDeath();
                }
            }
        }
    }

    public PlayerState getPlayerState() {
        return playerState;
    }

    // Separate from the body bounds so pouncing does not change terrain collision.
    public Rectangle getPounceAttackBounds() {
        Rectangle body = getBounds();
        int reach = 16;
        int verticalPadding = 4;
        float left = facingDirection == Direction.LEFT ? body.getX1() - reach : body.getX1();
        return new Rectangle(left, body.getY1() - verticalPadding,
                body.getWidth() + reach, body.getHeight() + verticalPadding * 2);
    }

    public void setPlayerState(PlayerState playerState) {
        this.playerState = playerState;
    }

    public AirGroundState getAirGroundState() {
        return airGroundState;
    }

    public Direction getFacingDirection() {
        return facingDirection;
    }

    public void setFacingDirection(Direction facingDirection) {
        this.facingDirection = facingDirection;
    }

    public void setLevelState(LevelState levelState) {
        this.levelState = levelState;
        if (map != null && levelState == LevelState.PLAYER_DEAD) {
            map.setAdjustCamera(false);
        }
    }

    public void addListener(PlayerListener listener) {
        listeners.add(listener);
    }

    @Override
    public void draw(GraphicsHandler graphicsHandler) {
        if (airGroundState == AirGroundState.AIR) {
            squashOffset = 0.5;
            stretchOffset = 0.5;
            squash = -(int) Math.abs(moveAmountY);
            stretch = (int) Math.abs(moveAmountY) - ((int) Math.abs(moveAmountX));
        }

        if (levelState == LevelState.PLAYER_DEAD) {
            squash = 0;
            stretch = 0;
        }

        // player blinks after getting hit
        if (hurtFramesRemaining > 0 && (hurtFramesRemaining / 3) % 2 == 0) {
            return;
        }

        int spriteX = Math.round(getCalibratedXLocation() - (long) (squash * squashOffset));
        int spriteY = Math.round(getCalibratedYLocation() - (long) (stretch * stretchOffset));
        drawBehindPlayer(graphicsHandler, currentFrame.getImage(), spriteX, spriteY, currentFrame.getWidth() + squash, currentFrame.getHeight() + stretch, currentFrame.getImageEffect());

        super.drawSquashStretch(graphicsHandler, squash, stretch, squashOffset, stretchOffset);

        // draws the item the player is holding (like the hockey stick)
        if (equippedItemImage != null) {
            int itemSize = Math.round(getHeight() * .6f);
            int overlap = Math.round(itemSize * .3f); // so it looks like the cat is holding it
            int drawX = Math.round(getCalibratedXLocation()) + (facingDirection == Direction.RIGHT ? getWidth() - overlap : overlap - itemSize);
            int drawY = Math.round(getCalibratedYLocation()) + Math.round(getHeight() * .2f);
            // ImageEffect imageEffect = facingDirection == Direction.RIGHT ? ImageEffect.NONE : ImageEffect.FLIP_HORIZONTAL; 
            // ^^ this line breaks the game

            // vv this is a longer version of the line above (which breaks the game), just to ensure this works on all devices
            if (facingDirection == Direction.RIGHT) {
                graphicsHandler.drawImage(equippedItemImage, drawX, drawY, itemSize, itemSize,ImageEffect.NONE);
            } else {
                graphicsHandler.drawImage(equippedItemImage, drawX, drawY, itemSize, itemSize,ImageEffect.FLIP_HORIZONTAL);
            }
            
        }
    }

    // if true, touching an enemy knocks it out (the cat overrides this while holding the hockey stick)
    public boolean isKnockingOutEnemies() {
        return false;
    }

    // a player subclass can override this to draw stuff behind the player, gets the same spot and size the player is drawn at
    protected void drawBehindPlayer(GraphicsHandler graphicsHandler, BufferedImage image, int x, int y, int width, int height, ImageEffect imageEffect) {
    }

    // Uncomment this to have game draw player's bounds to make it easier to visualize
    /*
    public void draw(GraphicsHandler graphicsHandler) {
        super.draw(graphicsHandler);
        drawBounds(graphicsHandler, new Color(255, 0, 0, 100));
    }
    */
}
