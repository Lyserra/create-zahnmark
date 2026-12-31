package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.ItemEntry;
import de.lyserra.zahnmark.Zahnmark;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ZmItems {
    public static final ItemEntry<Item> RAW_SILVER = material("raw_silver", "raw_materials");
    public static final ItemEntry<Item> SILVER_INGOT = material("silver_ingot", "ingots", ItemTags.BEACON_PAYMENT_ITEMS);
    public static final ItemEntry<Item> SILVER_NUGGET = material("silver_nugget", "nuggets");
    public static final ItemEntry<Item> SILVER_SHEET = material("silver_sheet", "plates");

    private ZmItems() {
    }

    public static void register() {
    }

    @SafeVarargs
    private static ItemEntry<Item> material(String name, String category, TagKey<Item>... extraTags) {
        return Zahnmark.REGISTRATE.item(name, Item::new)
                .tag(ZmTags.commonItem(category), ZmTags.commonItem(category + "/silver"))
                .tag(extraTags)
                .register();
    }
}
