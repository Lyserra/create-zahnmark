package de.lyserra.zahnmark.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ZmTags {
    private ZmTags() {
    }

    public static TagKey<Item> commonItem(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    public static TagKey<Block> commonBlock(String path) {
        return BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    public static TagKey<Item> ingots(Metal metal) {
        return commonItem("ingots/" + metal.id());
    }

    public static TagKey<Item> ores(Metal metal) {
        return commonItem("ores/" + metal.id());
    }
}
