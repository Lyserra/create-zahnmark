package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = Zahnmark.ID, dist = Dist.CLIENT)
public final class ZahnmarkClient {
    public static final ResourceLocation MOTIF_PROPERTY = Zahnmark.id("motif");
    public static final ResourceLocation STACK_PROPERTY = Zahnmark.id("stack");

    public ZahnmarkClient(IEventBus modEventBus) {
        modEventBus.addListener(ZahnmarkClient::setup);
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ZmItems.COINS.values().forEach(coin -> {
            ItemProperties.register(coin.get(), MOTIF_PROPERTY, (stack, level, entity, seed) -> {
                Minting minting = stack.get(ZmDataComponents.MINTING);
                return minting == null ? 0f : minting.motif().modelIndex();
            });
            ItemProperties.register(coin.get(), STACK_PROPERTY, (stack, level, entity, seed) ->
                    CoinItem.StackLook.of(stack.getCount()).modelIndex());
        }));
    }
}
