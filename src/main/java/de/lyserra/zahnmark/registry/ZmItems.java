package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.ItemEntry;
import de.lyserra.zahnmark.Zahnmark;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ZmItems {
    public static final Map<Metal, ItemEntry<Item>> RAW_MATERIALS = new EnumMap<>(Metal.class);
    public static final Map<Metal, ItemEntry<Item>> INGOTS = new EnumMap<>(Metal.class);
    public static final Map<Metal, ItemEntry<Item>> NUGGETS = new EnumMap<>(Metal.class);
    public static final Map<Metal, ItemEntry<Item>> SHEETS = new EnumMap<>(Metal.class);

    private ZmItems() {
    }

    public static void register() {
        RAW_MATERIALS.put(Metal.TIN, material("raw_tin", "raw_materials", Metal.TIN));
        RAW_MATERIALS.put(Metal.SILVER, material("raw_silver", "raw_materials", Metal.SILVER));
        for (Metal metal : Metal.values()) {
            INGOTS.put(metal, material(metal.id() + "_ingot", "ingots", metal, ItemTags.BEACON_PAYMENT_ITEMS));
        }
        for (Metal metal : Metal.values()) {
            NUGGETS.put(metal, material(metal.id() + "_nugget", "nuggets", metal));
        }
        for (Metal metal : Metal.values()) {
            SHEETS.put(metal, material(metal.id() + "_sheet", "plates", metal));
        }
    }

    @SafeVarargs
    private static ItemEntry<Item> material(String name, String category, Metal metal, TagKey<Item>... extraTags) {
        return Zahnmark.REGISTRATE.item(name, Item::new)
                .tag(ZmTags.commonItem(category), ZmTags.commonItem(category + "/" + metal.id()))
                .tag(extraTags)
                .register();
    }
}
