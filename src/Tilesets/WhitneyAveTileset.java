package Tilesets;

import Builders.FrameBuilder;
import Builders.MapTileBuilder;
import Engine.ImageLoader;
import GameObject.Frame;
import Level.TileType;
import Level.Tileset;
import Utils.SlopeTileLayoutUtils;
import java.util.ArrayList;

// tileset for level 2 (Whitney Ave)
// 8 tiles per row in the image, same order as they're added here
public class WhitneyAveTileset extends Tileset {
    private static final int COLUMNS = 8;

    public WhitneyAveTileset() {
        super(ImageLoader.load("WhitneyAveTileset.png"), 16, 16, 3);
    }

    @Override
    public ArrayList<MapTileBuilder> defineTiles() {
        ArrayList<MapTileBuilder> mapTiles = new ArrayList<>();

        // ground
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 0 grass
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 1 dirt
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 2 sidewalk
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 3 lake bed
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 4 stone wall

        // slopes
        mapTiles.add(tile(mapTiles, TileType.SLOPE) // 5 grass slope going down to the right
                .withTileLayout(SlopeTileLayoutUtils.createRight45SlopeLayout(spriteWidth, (int) tileScale)));
        mapTiles.add(tile(mapTiles, TileType.SLOPE) // 6 grass slope going up to the right
                .withTileLayout(SlopeTileLayoutUtils.createLeft45SlopeLayout(spriteWidth, (int) tileScale)));
        mapTiles.add(tile(mapTiles, TileType.SLOPE) // 7 underwater mud slope going up to the right
                .withTileLayout(SlopeTileLayoutUtils.createLeft45SlopeLayout(spriteWidth, (int) tileScale)));

        // Lake Whitney
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 8 water top
        mapTiles.add(tile(mapTiles, TileType.WATER)); // 9 water

        // buildings
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 10 red brick wall
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 11 red brick window
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 12 dark brick wall
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 13 dark brick window
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 14 tan brick wall
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 15 tan brick window
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 16 roof cornice
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 17 storefront glass
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 18 door
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 19 chimney
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 20 rooftop AC unit
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 21 beer keg
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 22 wooden crate

        // jump through platforms
        mapTiles.add(platform(mapTiles, 2, 4)); // 23 green awning
        mapTiles.add(platform(mapTiles, 2, 4)); // 24 navy awning
        mapTiles.add(platform(mapTiles, 2, 4)); // 25 red awning
        mapTiles.add(platform(mapTiles, 5, 3)); // 26 fire escape
        mapTiles.add(platform(mapTiles, 6, 4)); // 27 dock

        // scenery
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 28 lamp post pole
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 29 lamp post top
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 30 tree trunk
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 31 tree leaves
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 32 fence
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 33 bush
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 34 sign pole
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 35 patio post
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 36 bench

        // signs (each one is a few tiles wide)
        for (int i = 0; i < 5; i++) {
            mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 37-41 WHITNEY AVE street sign
        }
        for (int i = 0; i < 5; i++) {
            mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 42-46 HAVEN BEER
        }
        for (int i = 0; i < 3; i++) {
            mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 47-49 ELI'S
        }
        for (int i = 0; i < 5; i++) {
            mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 50-54 DICKERMAN'S
        }

        mapTiles.add(tile(mapTiles, TileType.BACKGROUND)); // 55 sky

        // road
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 56 road with yellow line
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 57 road

        // street stuff
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 58 fire hydrant
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 59 trash can
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 60 mailbox
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 61 traffic light
        mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 62 QU shuttle bus stop sign
        for (int i = 0; i < 4; i++) {
            mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 63-66 NEW HAVEN
        }
        for (int i = 0; i < 4; i++) {
            mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 67-70 PUTNAM AVE
        }
        for (int i = 0; i < 4; i++) {
            mapTiles.add(tile(mapTiles, TileType.PASSABLE)); // 71-74 ELI WHITNEY MUSEUM
        }

        // haven beer (white brick)
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 75 white brick
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 76 white brick window
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 77 white roof edge
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 78 white band between floors
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 79 glass doors
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 80 cut corner
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 81 red brick pavers

        // eli's (cream top, dark brick bottom)
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 82 cream wall
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 83 cream roof edge
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 84 green lamp
        for (int i = 0; i < 4; i++) {
            mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 85-88 ELI'S sign
        }
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 89 dark brick
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 90 wall light
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 91 glass doors
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 92 dark brick window
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 93 cream overhang

        // dickerman's (old house) and the house next to it
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 94 blue siding
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 95 blue siding window
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 96 front door
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 97 shingle roof
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 98 blue siding under the roof
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 99 yellow siding
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 100 yellow siding window
        for (int i = 0; i < 4; i++) {
            mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 101-104 DICKERMAN'S sign
        }
        mapTiles.add(tile(mapTiles, TileType.NOT_PASSABLE)); // 105 yellow siding under the roof

        return mapTiles;
    }

    // makes the next tile in the image
    private MapTileBuilder tile(ArrayList<MapTileBuilder> mapTiles, TileType tileType) {
        int index = mapTiles.size();
        Frame frame = new FrameBuilder(getSubImage(index / COLUMNS, index % COLUMNS))
                .withScale(tileScale)
                .build();
        return new MapTileBuilder(frame).withTileType(tileType);
    }

    // jump through platform, top and height are in pixels
    private MapTileBuilder platform(ArrayList<MapTileBuilder> mapTiles, int top, int height) {
        int index = mapTiles.size();
        Frame frame = new FrameBuilder(getSubImage(index / COLUMNS, index % COLUMNS))
                .withScale(tileScale)
                .withBounds(0, top, 16, height)
                .build();
        return new MapTileBuilder(frame).withTileType(TileType.JUMP_THROUGH_PLATFORM);
    }
}
