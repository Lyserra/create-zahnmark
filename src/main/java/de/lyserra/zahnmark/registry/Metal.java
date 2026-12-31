package de.lyserra.zahnmark.registry;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public enum Metal {
    TIN("tin", BlockTags.NEEDS_STONE_TOOL),
    SILVER("silver", BlockTags.NEEDS_IRON_TOOL),
    BRONZE("bronze", BlockTags.NEEDS_STONE_TOOL);

    private final String id;
    private final TagKey<Block> toolTier;

    Metal(String id, TagKey<Block> toolTier) {
        this.id = id;
        this.toolTier = toolTier;
    }

    public String id() {
        return id;
    }

    public TagKey<Block> toolTier() {
        return toolTier;
    }
}
