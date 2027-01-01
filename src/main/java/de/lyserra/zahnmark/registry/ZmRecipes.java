package de.lyserra.zahnmark.registry;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.colony.SealStampRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ZmRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Zahnmark.ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SealStampRecipe>> SEAL_STAMP =
            SERIALIZERS.register("seal_stamp", () -> new SimpleCraftingRecipeSerializer<>(SealStampRecipe::new));

    private ZmRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
