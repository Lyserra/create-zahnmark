package de.lyserra.zahnmark.colony;

import com.simibubi.create.AllItems;
import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.registry.ZmRecipes;
import de.lyserra.zahnmark.registry.ZmTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Certificate, brass ingot and andesite alloy become the currency stamp of the certificate's colony. */
public class SealStampRecipe extends CustomRecipe {
    public SealStampRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !assemble(input, level.registryAccess()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Seal seal = null;
        int certificates = 0;
        int brass = 0;
        int alloy = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ZmItems.COLONY_CERTIFICATE.get())) {
                certificates++;
                seal = stack.get(ZmDataComponents.SEAL);
            } else if (stack.is(ZmTags.commonItem("ingots/brass"))) {
                brass++;
            } else if (stack.is(AllItems.ANDESITE_ALLOY.get())) {
                alloy++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (certificates != 1 || brass != 1 || alloy != 1 || seal == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stamp = new ItemStack(ZmItems.SEAL_STAMP.get());
        stamp.set(ZmDataComponents.SEAL, seal);
        return stamp;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ZmRecipes.SEAL_STAMP.get();
    }
}
