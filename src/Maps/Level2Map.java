package Maps;

import Enemies.BearEnemy;
import Enemies.BirdEnemy;
import Enemies.CarEnemy;
import Enemies.FishEnemy;
import Enemies.SquirrelEnemy;
import Engine.ImageLoader;
import GameObject.ParallaxLayer;
import EnhancedMapTiles.EndLevelBox;
import EnhancedMapTiles.HorizontalMovingPlatform;
import GameObject.Rectangle;
import Level.Enemy;
import Level.EnhancedMapTile;
import Level.Map;
import Level.TileType;
import Tilesets.WhitneyAveTileset;
import Utils.Direction;
import java.util.ArrayList;

// Level 2: Whitney Ave in Hamden, from the bottom of Sleeping Giant down to Lake Whitney
// the map layout is in level2_map.txt, all the numbers here are tile positions
public class Level2Map extends Map {
    public Level2Map() {
        super("level2_map.txt", "Level 2", new WhitneyAveTileset());
        playerStartPosition = getMapTile(3, 8).getLocation();

        // background: east rock in the back, then houses, then trees
        parallaxLayers.add(new ParallaxLayer(ImageLoader.load("WhitneyAveParallaxLayer3.png")));
        parallaxLayers.add(new ParallaxLayer(ImageLoader.load("WhitneyAveParallaxLayer2.png")));
        parallaxLayers.add(new ParallaxLayer(ImageLoader.load("WhitneyAveParallaxLayer1.png")));
    }

    @Override
    public ArrayList<Enemy> loadEnemies() {
        ArrayList<Enemy> enemies = new ArrayList<>();
        // squirrels and bears only on the grass, never on the road
        // {left edge, right edge, row}
        int[][] squirrelPatrols = {
                {8, 20, 9},     // trailhead, before the slide
                {146, 154, 6},  // top of the hill before the lake
                {191, 200, 12}, // grass after the lake
                {283, 296, 12}, // park between the two roads
                {378, 398, 12}  // grass at the end
        };
        for (int[] patrol : squirrelPatrols) {
            enemies.add(new SquirrelEnemy(
                    getMapTile(patrol[0], patrol[2]).getLocation(),
                    getMapTile(patrol[1], patrol[2]).getLocation(),
                    Direction.LEFT,
                    3.0f));
        }

        // {left edge, right edge, row, speed}
        float[][] birdLanes = {
                {29, 38, 14, 3.5f},    // above the bear at the bottom of the slide
                {62, 82, 8, 3.0f},     // over the moving platforms between Haven Beer and Eli's
                {96, 104, 11, 3.0f},   // across the Dickerman's fire escape
                {105, 116, 4, 3.5f},   // over Dickerman's roof
                {205, 240, 10, 4.0f},  // over the first long road
                {240, 278, 9, 4.5f},
                {299, 335, 10, 4.0f},  // over the second long road
                {335, 374, 9, 4.5f}
        };
        for (int i = 0; i < birdLanes.length; i++) {
            float[] lane = birdLanes[i];
            enemies.add(new BirdEnemy(
                    getMapTile((int) lane[0], (int) lane[2]).getLocation(),
                    getMapTile((int) lane[1], (int) lane[2]).getLocation(),
                    i % 2 == 0 ? Direction.LEFT : Direction.RIGHT,
                    lane[3]));
        }

        // bird storm over Lake Whitney, same idea as level 1 but you also have to land on the moving platforms
        // {left edge, right edge, row, speed}
        float[][] birdStorm = {
                {162, 189, 12, 8.5f}, {162, 189, 11, 10f}, {164, 187, 10, 9f}, {162, 189, 9, 7.5f}, {170, 182, 11, 9.5f}
        };
        for (int i = 0; i < birdStorm.length; i++) {
            float[] bird = birdStorm[i];
            enemies.add(new BirdEnemy(
                    getMapTile((int) bird[0], (int) bird[2]).getLocation(),
                    getMapTile((int) bird[1], (int) bird[2]).getLocation(),
                    i % 2 == 0 ? Direction.RIGHT : Direction.LEFT,
                    bird[3]));
        }

        // traffic on Whitney Ave after the lake, the first road goes right and the second one comes at you
        // {first road tile, last road tile, row the car drives on, direction (1 = right, -1 = left), speed, color, frames before the first car}
        int[][] traffic = {
                {201, 279, 13, 1, 7, 0, 0},
                {201, 279, 13, 1, 7, 1, 45},
                {201, 279, 13, 1, 7, 2, 100},
                {201, 279, 13, 1, 7, 0, 160},
                {298, 375, 13, -1, 8, 1, 0},
                {298, 375, 13, -1, 8, 2, 50},
                {298, 375, 13, -1, 8, 0, 110},
                {298, 375, 13, -1, 8, 1, 170}
        };
        for (int[] car : traffic) {
            enemies.add(new CarEnemy(
                    getMapTile(car[0], car[2]).getLocation(),
                    getMapTile(car[1], car[2]).getLocation(),
                    car[3] == 1 ? Direction.RIGHT : Direction.LEFT,
                    car[4],
                    car[5],
                    car[6]));
        }

        // fish in Lake Whitney, they chase you if you go in the water so you can't just swim under the birds
        // {left edge, right edge, row}
        int[][] fishPatrols = {{161, 170, 16}, {170, 179, 16}, {179, 188, 16}};
        for (int[] patrol : fishPatrols) {
            enemies.add(new FishEnemy(
                    getMapTile(patrol[0], patrol[2]).getLocation(),
                    getMapTile(patrol[1], patrol[2]).getLocation(),
                    2.6f));
        }

        // {left edge, right edge, row}
        int[][] bearPatrols = {
                {281, 296, 13}, // park between the two roads
                {377, 390, 13}  // grass at the end
        };
        for (int[] patrol : bearPatrols) {
            enemies.add(new BearEnemy(
                    getMapTile(patrol[0], patrol[2]).getLocation(),
                    getMapTile(patrol[1], patrol[2]).getLocation(),
                    Direction.RIGHT,
                    2.0f));
        }

        return enemies;
    }

    @Override
    public ArrayList<EnhancedMapTile> loadEnhancedMapTiles() {
        ArrayList<EnhancedMapTile> tiles = new ArrayList<>();
        // platforms across Lake Whitney {left edge, right edge, row}
        int[][] crossings = {{161, 166, 13}, {169, 174, 13}, {178, 185, 13}};
        Direction direction = Direction.RIGHT;
        for (int[] crossing : crossings) {
            tiles.add(new HorizontalMovingPlatform(
                    ImageLoader.load("GreenPlatform.png"),
                    getMapTile(crossing[0], crossing[2]).getLocation(),
                    getMapTile(crossing[1], crossing[2]).getLocation(),
                    TileType.JUMP_THROUGH_PLATFORM,
                    3,
                    new Rectangle(0, 6, 16, 4),
                    direction));
            // switch directions so they don't all move together
            direction = direction == Direction.RIGHT ? Direction.LEFT : Direction.RIGHT;
        }

        // moving platforms from the Haven Beer roof to Eli's so you can skip the street
        // {left edge, right edge, row}
        int[][] highRoute = {{63, 70, 10}, {73, 81, 10}};
        direction = Direction.LEFT;
        for (int[] platform : highRoute) {
            tiles.add(new HorizontalMovingPlatform(
                    ImageLoader.load("GreenPlatform.png"),
                    getMapTile(platform[0], platform[2]).getLocation(),
                    getMapTile(platform[1], platform[2]).getLocation(),
                    TileType.JUMP_THROUGH_PLATFORM,
                    3,
                    new Rectangle(0, 6, 16, 4),
                    direction));
            direction = direction == Direction.RIGHT ? Direction.LEFT : Direction.RIGHT;
        }

        // end of the level
        tiles.add(new EndLevelBox(getMapTile(392, 13).getLocation()));
        return tiles;
    }
}
