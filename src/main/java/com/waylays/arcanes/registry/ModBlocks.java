package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.ritual.AltarOfRitesBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The addon's blocks. */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ArcanesOublies.MODID);

    /** The Altar of Rites: opens the book of rites; the altar's own rituals are prepared round it. */
    public static final DeferredHolder<Block, Block> ALTAR_OF_RITES = BLOCKS.register("altar_of_rites",
            () -> new AltarOfRitesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f, 9).sound(SoundType.DEEPSLATE_TILES)
                    .lightLevel(state -> 7).noOcclusion()));

    /** The Alembic: the alchemists' and healers' station (its recipes set in the trades' editor). */
    public static final DeferredHolder<Block, Block> ALEMBIC = BLOCKS.register("alembic",
            () -> new com.waylays.arcanes.metier.AlembicBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5f, 6)
                    .sound(SoundType.COPPER).lightLevel(state -> 5).noOcclusion()));

    /** The Medical Table: the healers' station (its recipes set in the trades' editor). */
    public static final DeferredHolder<Block, Block> MEDICAL_TABLE = BLOCKS.register("medical_table",
            () -> new com.waylays.arcanes.metier.MedicalTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2f, 3)
                    .sound(SoundType.WOOD).lightLevel(state -> 9).noOcclusion().ignitedByLava()));

    /** What the Abyssal Forge's bridges and walls are made of: there for a time only (see ReflectScene), and worth nothing. */
    public static final DeferredHolder<Block, Block> VOID_MATTER = BLOCKS.register("void_matter",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3, 12).sound(SoundType.SCULK_SHRIEKER).noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    /** What the Iron Wall is made of: there for a time only (see MagnetScene), and worth nothing. */
    public static final DeferredHolder<Block, Block> IRON_PLATING = BLOCKS.register("iron_plating",
            () -> new com.waylays.arcanes.entity.magnet.PlatingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4, 30).sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion().noLootTable().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    /** What Sketch of the Impossible draws and makes solid: there for a time only (see NightmareScene), and worth nothing. */
    public static final DeferredHolder<Block, Block> SKETCH = BLOCKS.register("sketch",
            () -> new com.waylays.arcanes.entity.nightmare.SketchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(2, 12).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 7).noOcclusion().noLootTable().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    /** The light of the arcane prosthesis's lamp: neither seen nor felt, gone with its lamp. */
    public static final DeferredHolder<Block, Block> LAMPLIGHT = BLOCKS.register("lamplight",
            () -> new com.waylays.arcanes.entity.steam.LamplightBlock(BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().noLootTable()
                    .strength(-1, 3600000).lightLevel(net.minecraft.world.level.block.LightBlock.LIGHT_EMISSION).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ArcanesOublies.MODID);

    private ModBlocks() {}
}
