package com.waylays.arcanes.client.metier;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The scenes behind the trades' minigames and stations, built from the game's own block textures (so they follow the
 * resource pack): a little piece of the world seen from the side, 22 blocks across and 10 high. A back wall, darkened;
 * the blocks in front, lit by the torches, lanterns, lava and furnaces in them (their light flickers); a few blocks
 * drawn whole as items (an anvil, a grindstone, a brewing stand). One per trade, in {@code MetierDefs.Game} order (the two
 * cooking games share the kitchen).
 */
final class PixelScene {
    static final int COLS = 22, ROWS = 10;

    /** A kind of block in the scene: its texture, a tint (grass, leaves), whether it is a plant drawn over the back, and the light it gives. */
    private record Tile(String texture, int tint, boolean cross, float light, int lightColor) {
        static Tile block(String texture) {
            return new Tile(texture, 0xFFFFFF, false, 0, 0);
        }

        static Tile tinted(String texture, int tint) {
            return new Tile(texture, tint, false, 0, 0);
        }

        static Tile plant(String texture) {
            return new Tile(texture, 0xFFFFFF, true, 0, 0);
        }

        static Tile lamp(String texture, boolean cross, float light, int color) {
            return new Tile(texture, 0xFFFFFF, cross, light, color);
        }
    }

    private static final int WARM = 0xFFD8A0, LAVA = 0xFF8A40, SOUL = 0x90D8FF;
    private static final Map<Character, Tile> LEGEND = new HashMap<>();

    static {
        LEGEND.put('s', Tile.block("block/stone"));
        LEGEND.put('d', Tile.block("block/deepslate"));
        LEGEND.put('c', Tile.block("block/coal_ore"));
        LEGEND.put('i', Tile.block("block/iron_ore"));
        LEGEND.put('o', Tile.block("block/gold_ore"));
        LEGEND.put('e', Tile.block("block/deepslate_iron_ore"));
        LEGEND.put('b', Tile.block("block/cobblestone"));
        LEGEND.put('B', Tile.block("block/stone_bricks"));
        LEGEND.put('k', Tile.block("block/bricks"));
        LEGEND.put('p', Tile.block("block/oak_planks"));
        LEGEND.put('P', Tile.block("block/spruce_planks"));
        // Earth gathering and the kitchen
        LEGEND.put('g', Tile.block("block/gravel"));
        LEGEND.put('C', Tile.block("block/clay"));
        LEGEND.put('x', Tile.block("block/coarse_dirt"));
        LEGEND.put('R', Tile.block("block/rooted_dirt"));
        LEGEND.put('S', Tile.block("block/mud_bricks"));
        LEGEND.put('V', Tile.block("block/hay_block_side"));
        LEGEND.put('M', Tile.lamp("block/smoker_front_on", false, .8f, WARM));
        LEGEND.put('H', Tile.lamp("block/campfire_fire", true, 1f, WARM));
        LEGEND.put('q', Tile.block("block/dark_oak_planks"));
        LEGEND.put('K', Tile.block("block/birch_planks"));
        LEGEND.put('l', Tile.block("block/oak_log"));
        LEGEND.put('L', Tile.block("block/oak_log_top"));
        LEGEND.put('w', Tile.block("block/stripped_oak_log"));
        LEGEND.put('f', Tile.block("block/farmland_moist"));
        LEGEND.put('h', Tile.block("block/dirt"));
        LEGEND.put('m', Tile.block("block/grass_block_side"));
        LEGEND.put('v', Tile.tinted("block/oak_leaves", 0x59AE30));
        LEGEND.put('u', Tile.block("block/bookshelf"));
        LEGEND.put('t', Tile.block("block/crafting_table_front"));
        LEGEND.put('a', Tile.block("block/barrel_side"));
        LEGEND.put('F', Tile.lamp("block/furnace_front_on", false, .8f, WARM));
        LEGEND.put('Z', Tile.lamp("block/blast_furnace_front_on", false, .8f, WARM));
        LEGEND.put('n', Tile.lamp("block/lava_still", false, 1.1f, LAVA));
        LEGEND.put('z', Tile.block("block/smooth_stone"));
        LEGEND.put('y', Tile.block("block/polished_blackstone_bricks"));
        LEGEND.put('Y', Tile.block("block/deepslate_tiles"));
        LEGEND.put('Q', Tile.block("block/quartz_block_side"));
        LEGEND.put('O', Tile.block("block/white_wool"));
        LEGEND.put('G', Tile.block("block/glass"));
        LEGEND.put('*', Tile.lamp("block/torch", true, 1f, WARM));
        LEGEND.put('+', Tile.lamp("item/lantern", true, 1f, WARM));
        LEGEND.put('!', Tile.lamp("item/soul_lantern", true, .9f, SOUL));
        LEGEND.put('~', Tile.plant("block/cobweb"));
        LEGEND.put('1', Tile.plant("block/dandelion"));
        LEGEND.put('2', Tile.plant("block/poppy"));
        LEGEND.put('3', Tile.plant("block/oxeye_daisy"));
        LEGEND.put('4', Tile.plant("block/cornflower"));
        LEGEND.put('5', Tile.plant("block/allium"));
    }

    /** A block drawn whole, as the game draws it in an inventory, standing on the floor at a column (its middle) and a row. */
    private record Prop(Item item, float col, float row, float size) {}

    /** A scene: the back wall, the blocks in front, its props, whether it is outdoors (a sky, and full daylight). */
    private record Scene(String[] back, String[] front, List<Prop> props, boolean outdoors) {}

    private static final Scene[] SCENES = {
            // Mining: a cave in the stone, deepslate below, ores in the walls, two torches, a pool of lava
            new Scene(new String[] {
                    "ssssssssssssssssssssss",
                    "sssscsssssssssisssssss",
                    "ssssssssssssssssssssss",
                    "ssisssssssscssssssssos",
                    "ssssssssssssssssssssss",
                    "sssssssssssssssssissss",
                    "dddddddddddddddddddddd",
                    "ddddddeddddddddddddddd",
                    "dddddddddddddddddddddd",
                    "dddddddddddddddddddddd"}, new String[] {
                    "ssssss..sssssss...ssss",
                    "scs.............~..sis",
                    "ss.*...............*ss",
                    "s....................s",
                    "s....................o",
                    "si...................s",
                    "d....................d",
                    "dd..................dd",
                    "ddddddddddddnnnnnddddd",
                    "dddddddddddddddddddddd"}, List.of(), false),
            // Harvest: a field under the sky, trees at its edges, flowers, the farmland the crops grow in
            new Scene(new String[] {
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......vv.........vvv..",
                    "..vvvvvvvv....vvvvvvvv",
                    "vvvvvvvvvvvvvvvvvvvvvv",
                    "mmmmmmmmmmmmmmmmmmmmmm",
                    "hhhhhhhhhhhhhhhhhhhhhh",
                    "hhhhhhhhhhhhhhhhhhhhhh"}, new String[] {
                    "......................",
                    ".vvv..................",
                    "vvvvv.............vvv.",
                    "vvvvv............vvvvv",
                    ".vlv.............vvvvv",
                    "..l...............vlv.",
                    "..l................l..",
                    "2.l1...............l35",
                    "mmmmffffffffffffffmmmm",
                    "hhhhhhhhhhhhhhhhhhhhhh"}, List.of(), true),
            // Crafting: a workshop of oak, a window, a beam overhead, bookshelves, the crafting table and barrels
            new Scene(new String[] {
                    "pppppppppppppppppppppp",
                    "lppppppplpGGGGpplppppl",
                    "lppppppplpGGGGpplppppl",
                    "lppppppplpGGGGpplppppl",
                    "lppppppplppppppplppppl",
                    "lppppppplppppppplppppl",
                    "lppppppplppppppplppppl",
                    "lppppppplppppppplppppl",
                    "pppppppppppppppppppppp",
                    "pppppppppppppppppppppp"}, new String[] {
                    "qqqqqqqqqqqqqqqqqqqqqq",
                    "....+............+....",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "uu....................",
                    "uu.................taa",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP"}, List.of(), false),
            // Forging: a smithy of stone bricks, its brick hearth full of lava, a blast furnace and a furnace, the anvil
            new Scene(new String[] {
                    "BBBBBBBBBBBBBBBBkkkkkB",
                    "BBBBBBBBBBBBBBBBkkkkkB",
                    "BBBBBBBBBBBBBBBBkkkkkB",
                    "BBBBBBBBBBBBBBBBkkkkkB",
                    "BBBBBBBBBBBBBBBBkkkkkB",
                    "BBBBBBBBBBBBBBBBBBBBBB",
                    "BBBBBBBBBBBBBBBBBBBBBB",
                    "BBBBBBBBBBBBBBBBBBBBBB",
                    "zzzzzzzzzzzzzzzzzzzzzz",
                    "bbbbbbbbbbbbbbbbbbbbbb"}, new String[] {
                    "bbbbbbbbbbbbbbbbbbbbbb",
                    ".......*.........kkkk.",
                    ".................kkkk.",
                    ".................kkkk.",
                    "................kkkkkk",
                    "................knnnkk",
                    "................knnnkk",
                    "..............ZFkkkkkk",
                    "zzzzzzzzzzzzzzzzzzzzzz",
                    "bbbbbbbbbbbbbbbbbbbbbb"}, List.of(new Prop(Items.ANVIL, 2.5f, 7, 26)), false),
            // Distilling: an alchemist's cellar of deepslate tiles, bookshelves, soul lanterns, a brewing stand and a cauldron
            new Scene(new String[] {
                    "YYYYYYYYYYYYYYYYYYYYYY",
                    "YuuuuuYYYYYYYYYYuuuuuY",
                    "YuuuuuYYYYYYYYYYuuuuuY",
                    "YYYYYYYYYYYYYYYYYYYYYY",
                    "YYYYYYYYYYYYYYYYYYYYYY",
                    "YYYYYYYYYYYYYYYYYYYYYY",
                    "YYYYYYYYYYYYYYYYYYYYYY",
                    "YYYYYYYYYYYYYYYYYYYYYY",
                    "yyyyyyyyyyyyyyyyyyyyyy",
                    "yyyyyyyyyyyyyyyyyyyyyy"}, new String[] {
                    "qqqqqqqqqqqqqqqqqqqqqq",
                    "...!..............!...",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "yyyyyyyyyyyyyyyyyyyyyy",
                    "yyyyyyyyyyyyyyyyyyyyyy"}, List.of(new Prop(Items.BREWING_STAND, 3, 7, 24), new Prop(Items.CAULDRON, 18.5f, 7, 24)), false),
            // Sharpening: a workshop of spruce over cobblestone, the grindstone, a barrel, the smithing table
            new Scene(new String[] {
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "bbbbbbbbbbbbbbbbbbbbbb",
                    "bbbbbbbbbbbbbbbbbbbbbb",
                    "bbbbbbbbbbbbbbbbbbbbbb",
                    "bbbbbbbbbbbbbbbbbbbbbb",
                    "bbbbbbbbbbbbbbbbbbbbbb",
                    "bbbbbbbbbbbbbbbbbbbbbb"}, new String[] {
                    "qqqqqqqqqqqqqqqqqqqqqq",
                    "..*................*..",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "...................a..",
                    "zzzzzzzzzzzzzzzzzzzzzz",
                    "bbbbbbbbbbbbbbbbbbbbbb"}, List.of(new Prop(Items.GRINDSTONE, 2.5f, 7, 26), new Prop(Items.SMITHING_TABLE, 21, 7, 20)), false),
            // Carpentry: a sawmill of oak planks between log pillars, a pile of logs, stacked planks
            new Scene(new String[] {
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "wppppppwppppppwppppppw",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP"}, new String[] {
                    "qqqqqqqqqqqqqqqqqqqqqq",
                    "....+...........+.....",
                    "......................",
                    "......................",
                    "......................",
                    ".L....................",
                    "LL..................pp",
                    "LLL................ppp",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP"}, List.of(), false),
            // Medicine: an infirmary of quartz and birch, two windows, a lantern, the brewing stand for the remedies
            new Scene(new String[] {
                    "QQQQQQQQQQQQQQQQQQQQQQ",
                    "QQGGQQQQQQQQQQQQQQGGQQ",
                    "QQGGQQQQQQQQQQQQQQGGQQ",
                    "QQGGQQQQQQQQQQQQQQGGQQ",
                    "QQQQQQQQQQQQQQQQQQQQQQ",
                    "QQQQQQQQQQQQQQQQQQQQQQ",
                    "KKKKKKKKKKKKKKKKKKKKKK",
                    "KKKKKKKKKKKKKKKKKKKKKK",
                    "KKKKKKKKKKKKKKKKKKKKKK",
                    "KKKKKKKKKKKKKKKKKKKKKK"}, new String[] {
                    "KKKKKKKKKKKKKKKKKKKKKK",
                    "..........+...........",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "O.....................",
                    "KKKKKKKKKKKKKKKKKKKKKK",
                    "KKKKKKKKKKKKKKKKKKKKKK"}, List.of(new Prop(Items.BREWING_STAND, 21, 7, 20)), true),
            // Earth gathering: a dig in a field under the sky, clay and gravel in its walls, the spoil heaped beside it
            new Scene(new String[] {
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "...vv.............vvv.",
                    "..vvvv...........vvvvv",
                    "mmmmmmmmmmmmmmmmmmmmmm",
                    "hhhhhhhhhhhhhhhhhhhhhh",
                    "hhhhhhhhhhhhhhhhhhhhhh",
                    "hhhhhhhhhhhhhhhhhhhhhh"}, new String[] {
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "2.4..x...........1..5.",
                    "mmmmxx............mmmm",
                    "hxhhg..............Rxh",
                    "hhgCCxhhgggxxhhCChhhgh",
                    "xhhhhCChhhhhxhhhhgghhh"}, List.of(), true),
            // The kitchen: brick walls, two windows, a smoker and a campfire, barrels and hay, lanterns
            new Scene(new String[] {
                    "kkkkkkkkkkkkkkkkkkkkkk",
                    "kkkkGGkkkkkkkkkkGGkkkk",
                    "kkkkGGkkkkkkkkkkGGkkkk",
                    "kkkkkkkkkkkkkkkkkkkkkk",
                    "SSSSSSSSSSSSSSSSSSSSSS",
                    "SSSSSSSSSSSSSSSSSSSSSS",
                    "SSSSSSSSSSSSSSSSSSSSSS",
                    "SSSSSSSSSSSSSSSSSSSSSS",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP"}, new String[] {
                    "qqqqqqqqqqqqqqqqqqqqqq",
                    "...+..............+...",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "kM..................aV",
                    "kkH.................aV",
                    "PPPPPPPPPPPPPPPPPPPPPP",
                    "PPPPPPPPPPPPPPPPPPPPPP"}, List.of(new Prop(Items.CAULDRON, 18.5f, 7, 22)), false),
            // Making fire: a clearing under the trees, logs cut and piled, bare earth where the fire will be
            new Scene(new String[] {
                    "......................",
                    "......................",
                    "vvv................vvv",
                    "vvvv..............vvvv",
                    "vvvvv............vvvvv",
                    "vvlvv...vvv.......lvvv",
                    "..l....vvvvv......l...",
                    "mmmmmmmmmmmmmmmmmmmmmm",
                    "hhhhhhhhhhhhhhhhhhhhhh",
                    "hhhhhhhhhhhhhhhhhhhhhh"}, new String[] {
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "......................",
                    "3.LL.............1..L.",
                    "mmmmmxxxxxxxxxxxxmmmmm",
                    "hhhhhhxxxxhhxxxxhhhhhh",
                    "hshhhhhhhhhhhhhhhhshhh"}, List.of(), true)
    };

    /** The material the frame of each trade's window is made of. */
    private static final String[] FRAME = {"block/deepslate_bricks", "block/spruce_planks", "block/oak_planks", "block/polished_blackstone_bricks",
            "block/deepslate_tiles", "block/cobblestone", "block/stripped_oak_log", "block/birch_planks", "block/coarse_dirt", "block/bricks", "block/spruce_log"};

    private PixelScene() {}

    static int count() {
        return SCENES.length;
    }

    /** A texture of the block sheet (looked up each time: a resource pack reloaded moves them). */
    static TextureAtlasSprite sprite(String texture) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace(texture));
    }

    /** One block texture over x..x+w, y..y+h (window units), tinted r, g, b. */
    static void tile(GuiGraphics g, TextureAtlasSprite s, float x, float y, float w, float h, float r, float gr, float b, float a) {
        g.setColor(r, gr, b, a);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / 16f, h / 16f, 1);
        g.blit(0, 0, 0, 16, 16, s);
        g.pose().popPose();
    }

    /** A block texture repeated over a box, {@code size} a tile, darkened to {@code light}. The box is cut to whole tiles. */
    static void tiles(GuiGraphics g, String texture, float x0, float y0, float x1, float y1, float size, float light) {
        TextureAtlasSprite s = sprite(texture);
        int nx = Math.max(1, Math.round((x1 - x0) / size)), ny = Math.max(1, Math.round((y1 - y0) / size));
        float w = (x1 - x0) / nx, h = (y1 - y0) / ny;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int j = 0; j < ny; j++) {
            for (int i = 0; i < nx; i++) {
                tile(g, s, x0 + i * w, y0 + j * h, w, h, light, light, light, 1);
            }
        }
        g.setColor(1, 1, 1, 1);
    }

    /** The material of a trade's window frame. */
    static String frame(int game) {
        return FRAME[Mth.clamp(game, 0, FRAME.length - 1)];
    }

    /**
     * Scene {@code game} over x0..x1 (its blocks square, {@code (x1 - x0) / 22} across), from y0 down 10 blocks;
     * {@code time} in seconds makes the lights flicker.
     */
    static void draw(GuiGraphics g, int game, float x0, float y0, float x1, float time) {
        Scene scene = SCENES[Mth.clamp(game, 0, SCENES.length - 1)];
        float t = (x1 - x0) / COLS;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (scene.outdoors()) {
            Draw.vgrad(g, x0, y0, x1, y0 + t * 7, 0xFF6FA8FF, 0xFFBFDFFF);
            // A square sun, high on the left, and a couple of flat clouds
            Draw.rect(g, x0 + t * 5, y0 + t * .6f, x0 + t * 6.4f, y0 + t * 2, 0xFFFFF4C0);
            Draw.rect(g, x0 + t * 5.2f, y0 + t * .8f, x0 + t * 6.2f, y0 + t * 1.8f, 0xFFFFFFE8);
            float drift = (time * .4f) % (COLS + 6);
            for (float[] c : new float[][] {{8, 1.2f, 4}, {15, .6f, 3}, {2, 2.6f, 3}}) {
                float cx = x0 + ((c[0] + drift) % (COLS + 6) - 3) * t;
                Draw.rect(g, cx, y0 + c[1] * t, cx + c[2] * t, y0 + (c[1] + .6f) * t, 0xE0FFFFFF);
            }
        } else {
            Draw.rect(g, x0, y0, x1, y0 + t * ROWS, 0xFF000000);
        }
        // The lights, and how far each block is lit
        float[][] light = new float[ROWS][COLS * 3];
        float ambientBack = scene.outdoors() ? .78f : .30f, ambientFront = scene.outdoors() ? 1f : .5f;
        for (int row = 0; row < ROWS; row++) {
            String line = scene.front()[row];
            for (int col = 0; col < Math.min(COLS, line.length()); col++) {
                Tile tile = LEGEND.get(line.charAt(col));
                if (tile == null || tile.light() <= 0) {
                    continue;
                }
                float flicker = tile.cross() ? .88f + .12f * Mth.sin(time * 9 + col * 3.1f) * Mth.sin(time * 5.3f + row) : .92f + .08f * Mth.sin(time * 2 + col);
                float strength = tile.light() * flicker;
                for (int r = 0; r < ROWS; r++) {
                    for (int c = 0; c < COLS; c++) {
                        float d = Mth.sqrt((r - row) * (r - row) + (c - col) * (c - col));
                        float f = Math.max(0, 1 - d / 6.5f) * strength;
                        if (f > 0) {
                            light[r][c * 3] += f * (tile.lightColor() >> 16 & 255) / 255f;
                            light[r][c * 3 + 1] += f * (tile.lightColor() >> 8 & 255) / 255f;
                            light[r][c * 3 + 2] += f * (tile.lightColor() & 255) / 255f;
                        }
                    }
                }
            }
        }
        layer(g, scene.back(), x0, y0, t, ambientBack, light, .55f, false);
        layer(g, scene.front(), x0, y0, t, ambientFront, light, 1f, true);
        g.setColor(1, 1, 1, 1);
        for (Prop p : scene.props()) {
            Draw.itemAt(g, new ItemStack(p.item()), x0 + p.col() * t, y0 + (p.row() + 1) * t - p.size() * .5f * t / 18f, p.size() * t / 18f);
        }
    }

    private static void layer(GuiGraphics g, String[] rows, float x0, float y0, float t, float ambient, float[][] light, float lit, boolean front) {
        for (int row = 0; row < ROWS && row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < COLS && col < line.length(); col++) {
                char ch = line.charAt(col);
                Tile tile = LEGEND.get(ch);
                if (tile == null) {
                    continue;
                }
                float r = Math.min(1, ambient + light[row][col * 3] * lit), gr = Math.min(1, ambient + light[row][col * 3 + 1] * lit),
                        b = Math.min(1, ambient + light[row][col * 3 + 2] * lit);
                if (tile.light() > 0) {
                    r = gr = b = 1;
                }
                float x = x0 + col * t, y = y0 + row * t;
                if (ch == 'G') {
                    // A window: the sky behind its glass
                    Draw.vgrad(g, x, y, x + t, y + t, 0xFF8FBFFF, 0xFFCFE6FF);
                }
                int tint = tile.tint();
                tile(g, sprite(tile.texture()), x, y, t, t, r * (tint >> 16 & 255) / 255f, gr * (tint >> 8 & 255) / 255f, b * (tint & 255) / 255f, 1);
            }
        }
    }
}
