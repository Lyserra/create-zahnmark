package de.lyserra.zahnmark.registry;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.CreateRegistrate;
import de.lyserra.zahnmark.mint.office.MintOfficeBlock;
import de.lyserra.zahnmark.note.PrintingPressBlock;
import de.lyserra.zahnmark.post.PostBlock;
import de.lyserra.zahnmark.tube.PneumaticTubeBlock;
import de.lyserra.zahnmark.tube.TubeStationBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.PipeBlock;
import de.lyserra.zahnmark.slot.CoinSlotBlock;
import net.minecraft.tags.TagKey;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import de.lyserra.zahnmark.bank.BankCounterBlock;
import de.lyserra.zahnmark.commerce.CashRegisterBlock;
import de.lyserra.zahnmark.commerce.MoneyCounterBlock;
import de.lyserra.zahnmark.safe.SafeBlock;
import de.lyserra.zahnmark.safe.SafeTier;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.material.MapColor;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import de.lyserra.zahnmark.Zahnmark;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;

public final class ZmBlocks {
    private static final CreateRegistrate REGISTRATE = Zahnmark.REGISTRATE;

    public static final BlockEntry<DropExperienceBlock> SILVER_ORE =
            ore("silver_ore", "stone", Blocks.GOLD_ORE);
    public static final BlockEntry<DropExperienceBlock> DEEPSLATE_SILVER_ORE =
            ore("deepslate_silver_ore", "deepslate", Blocks.DEEPSLATE_GOLD_ORE);
    public static final BlockEntry<Block> RAW_SILVER_BLOCK =
            storage(REGISTRATE.block("raw_silver_block", Block::new), "raw_silver", Blocks.RAW_GOLD_BLOCK).register();
    public static final BlockEntry<Block> SILVER_BLOCK =
            storage(REGISTRATE.block("silver_block", Block::new), "silver", Blocks.GOLD_BLOCK)
                    .tag(BlockTags.BEACON_BASE_BLOCKS)
                    .register();

    /** Nothing but the rightful player moves or breaks these: not withers, dragons, contraptions or drills. */
    @SuppressWarnings("unchecked")
    private static final TagKey<Block>[] PROTECTED = new TagKey[] {
            BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE,
            BlockTags.create(ResourceLocation.fromNamespaceAndPath("create", "non_movable")),
            BlockTags.create(ResourceLocation.fromNamespaceAndPath("create", "non_breakable"))};

    public static final BlockEntry<BankCounterBlock> BANK_COUNTER = REGISTRATE
            .block("bank_counter", BankCounterBlock::new)
            .initialProperties(SharedProperties::wooden)
            .transform(TagGen.axeOrPickaxe())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .simpleItem()
            .register();

    public static final BlockEntry<CashRegisterBlock> CASH_REGISTER = REGISTRATE
            .block("cash_register", CashRegisterBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .simpleItem()
            .register();

    public static final BlockEntry<MoneyCounterBlock> MONEY_COUNTER = REGISTRATE
            .block("money_counter", MoneyCounterBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .simpleItem()
            .register();

    public static final BlockEntry<MintOfficeBlock> MINT_OFFICE = REGISTRATE
            .block("mint_office", MintOfficeBlock::new)
            .initialProperties(SharedProperties::netheriteMetal)
            .properties(p -> p.strength(-1, 3_600_000).pushReaction(PushReaction.BLOCK).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .tag(PROTECTED)
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> 4.0))
            .simpleItem()
            .register();

    public static final BlockEntry<PrintingPressBlock> PRINTING_PRESS = REGISTRATE
            .block("printing_press", PrintingPressBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> 4.0))
            .simpleItem()
            .register();

    public static final BlockEntry<CoinSlotBlock> COIN_SLOT = REGISTRATE
            .block("coin_slot", CoinSlotBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .simpleItem()
            .register();

    public static final BlockEntry<PostBlock> MAILBOX = post("mailbox", true);
    public static final BlockEntry<PostBlock> POST_OFFICE = post("post_office", false);

    private static BlockEntry<PostBlock> post(String name, boolean mailbox) {
        return REGISTRATE.block(name, p -> new PostBlock(mailbox, p))
                .initialProperties(SharedProperties::stone)
                .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
                .transform(TagGen.pickaxeOnly())
                .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                        prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
                .simpleItem()
                .register();
    }

    public static final BlockEntry<PneumaticTubeBlock> PNEUMATIC_TUBE = REGISTRATE
            .block("pneumatic_tube", PneumaticTubeBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((ctx, prov) -> {
                var builder = prov.getMultipartBuilder(ctx.get());
                builder.part().modelFile(prov.models().getExistingFile(prov.modLoc("block/pneumatic_tube_core"))).addModel().end();
                var arm = prov.models().getExistingFile(prov.modLoc("block/pneumatic_tube_arm"));
                for (Direction direction : Direction.values()) {
                    int x = direction == Direction.UP ? 270 : direction == Direction.DOWN ? 90 : 0;
                    int y = direction.getAxis().isVertical() ? 0 : ((int) direction.toYRot() + 180) % 360;
                    builder.part().modelFile(arm).rotationX(x).rotationY(y).addModel()
                            .condition(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), true).end();
                }
            })
            .item()
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), prov.modLoc("block/pneumatic_tube_core")))
            .build()
            .register();

    public static final BlockEntry<TubeStationBlock> TUBE_STATION = REGISTRATE
            .block("tube_station", TubeStationBlock::new)
            .initialProperties(SharedProperties::softMetal)
            .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .simpleItem()
            .register();

    public static final Map<SafeTier, BlockEntry<SafeBlock>> SAFES = new EnumMap<>(SafeTier.class);

    static {
        for (SafeTier tier : SafeTier.values()) {
            SAFES.put(tier, REGISTRATE.block(tier.id(), p -> new SafeBlock(tier, p))
                    .initialProperties(SharedProperties::netheriteMetal)
                    .properties(p -> p.strength(-1, 3_600_000).pushReaction(PushReaction.BLOCK).noOcclusion())
                    .transform(TagGen.pickaxeOnly())
                    .tag(PROTECTED)
                    .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.get(),
                            prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
                    .simpleItem()
                    .register());
        }
    }

    private ZmBlocks() {
    }

    public static void register() {
    }

    private static BlockEntry<DropExperienceBlock> ore(String name, String ground, Block template) {
        return REGISTRATE.block(name, p -> new DropExperienceBlock(ConstantInt.of(0), p))
                .initialProperties(() -> template)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL,
                        ZmTags.commonBlock("ores"),
                        ZmTags.commonBlock("ores/silver"),
                        ZmTags.commonBlock("ores_in_ground/" + ground))
                .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ZmItems.RAW_SILVER.get())))
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(), prov.models()
                        .withExistingParent(ctx.getName(), prov.modLoc("block/layered_ore"))
                        .texture("base", prov.mcLoc("block/" + ground))
                        .texture("overlay", prov.modLoc("block/silver_ore_overlay"))))
                .item()
                .tag(ZmTags.commonItem("ores"), ZmTags.SILVER_ORES, ZmTags.commonItem("ores_in_ground/" + ground))
                .build()
                .register();
    }

    private static BlockBuilder<Block, CreateRegistrate> storage(
            BlockBuilder<Block, CreateRegistrate> builder, String material, Block template) {
        return builder
                .initialProperties(() -> template)
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL,
                        ZmTags.commonBlock("storage_blocks"),
                        ZmTags.commonBlock("storage_blocks/" + material))
                .item()
                .tag(ZmTags.commonItem("storage_blocks"), ZmTags.commonItem("storage_blocks/" + material))
                .build();
    }
}
