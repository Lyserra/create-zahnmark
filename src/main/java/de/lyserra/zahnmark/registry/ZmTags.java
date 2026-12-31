package de.lyserra.zahnmark.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ZmTags {
    public static final TagKey<Item> SILVER_INGOTS = commonItem("ingots/silver");
    public static final TagKey<Item> SILVER_ORES = commonItem("ores/silver");

    public static final TagKey<Item> COINS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("zahnmark", "coins"));

    private ZmTags() {
    }

    public static TagKey<Item> commonItem(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    public static TagKey<Block> commonBlock(String path) {
        return BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
