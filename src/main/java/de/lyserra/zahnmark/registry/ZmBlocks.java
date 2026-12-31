package de.lyserra.zahnmark.registry;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import de.lyserra.zahnmark.Zahnmark;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;

public final class ZmBlocks {
    private static final CreateRegistrate REGISTRATE = Zahnmark.REGISTRATE;

    public static final Map<Metal, BlockEntry<DropExperienceBlock>> ORES = new EnumMap<>(Metal.class);
    public static final Map<Metal, BlockEntry<DropExperienceBlock>> DEEPSLATE_ORES = new EnumMap<>(Metal.class);
    public static final Map<Metal, BlockEntry<Block>> RAW_BLOCKS = new EnumMap<>(Metal.class);
    public static final Map<Metal, BlockEntry<Block>> STORAGE_BLOCKS = new EnumMap<>(Metal.class);

    private ZmBlocks() {
    }

    public static void register() {
        for (Metal metal : new Metal[]{Metal.TIN, Metal.SILVER}) {
            ORES.put(metal, ore(metal, "", "stone", Blocks.IRON_ORE));
            DEEPSLATE_ORES.put(metal, ore(metal, "deepslate_", "deepslate", Blocks.DEEPSLATE_IRON_ORE));
        }
        for (Metal metal : new Metal[]{Metal.TIN, Metal.SILVER}) {
            RAW_BLOCKS.put(metal, REGISTRATE.block("raw_" + metal.id() + "_block", Block::new)
                    .transform(b -> storage(b, "raw_" + metal.id(), metal, Blocks.RAW_IRON_BLOCK))
                    .register());
        }
        for (Metal metal : Metal.values()) {
            STORAGE_BLOCKS.put(metal, REGISTRATE.block(metal.id() + "_block", Block::new)
                    .transform(b -> storage(b, metal.id(), metal, Blocks.IRON_BLOCK))
                    .tag(BlockTags.BEACON_BASE_BLOCKS)
                    .register());
        }
    }

    private static BlockEntry<DropExperienceBlock> ore(Metal metal, String prefix, String ground, Block template) {
        return REGISTRATE.block(prefix + metal.id() + "_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p))
                .initialProperties(() -> template)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, metal.toolTier(),
                        ZmTags.commonBlock("ores"),
                        ZmTags.commonBlock("ores/" + metal.id()),
                        ZmTags.commonBlock("ores_in_ground/" + ground))
                .loot((tables, block) -> tables.add(block,
                        tables.createOreDrop(block, ZmItems.RAW_MATERIALS.get(metal).get())))
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(), prov.models()
                        .withExistingParent(ctx.getName(), prov.modLoc("block/layered_ore"))
                        .texture("base", prov.mcLoc("block/" + ground))
                        .texture("overlay", prov.modLoc("block/" + metal.id() + "_ore_overlay"))))
                .item()
                .tag(ZmTags.commonItem("ores"), ZmTags.ores(metal), ZmTags.commonItem("ores_in_ground/" + ground))
                .build()
                .register();
    }

    private static <P> BlockBuilder<Block, P> storage(BlockBuilder<Block, P> builder, String material, Metal metal, Block template) {
        return builder
                .initialProperties(() -> template)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, metal.toolTier(),
                        ZmTags.commonBlock("storage_blocks"),
                        ZmTags.commonBlock("storage_blocks/" + material))
                .item()
                .tag(ZmTags.commonItem("storage_blocks"), ZmTags.commonItem("storage_blocks/" + material))
                .build();
    }
}
