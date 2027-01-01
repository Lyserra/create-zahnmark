package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.check.CheckData;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.network.OpenWalletPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@Mod(value = Zahnmark.ID, dist = Dist.CLIENT)
public final class ZahnmarkClient {
    public static final ResourceLocation MOTIF_PROPERTY = Zahnmark.id("motif");
    public static final ResourceLocation STACK_PROPERTY = Zahnmark.id("stack");

    public static final KeyMapping OPEN_WALLET = new KeyMapping("key.zahnmark.open_wallet", GLFW.GLFW_KEY_B,
            "key.categories.zahnmark");

    public ZahnmarkClient(IEventBus modEventBus) {
        modEventBus.addListener(ZahnmarkClient::setup);
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> event.register(OPEN_WALLET));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            while (OPEN_WALLET.consumeClick()) {
                PacketDistributor.sendToServer(OpenWalletPayload.INSTANCE);
            }
        });
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ZmItems.COINS.values().forEach(coin -> {
            ItemProperties.register(coin.get(), MOTIF_PROPERTY, (stack, level, entity, seed) -> {
                Minting minting = stack.get(ZmDataComponents.MINTING);
                return minting == null ? 0f : minting.motif().modelIndex();
            });
            ItemProperties.register(coin.get(), STACK_PROPERTY, (stack, level, entity, seed) ->
                    CoinItem.StackLook.of(stack.getCount()).modelIndex());
            ItemProperties.register(ZmItems.CHECK.get(), Zahnmark.id("bounced"), (stack, level, entity, seed) -> {
                CheckData check = stack.get(ZmDataComponents.CHECK);
                return check != null && check.bounced() ? 1f : 0f;
            });
            java.util.stream.Stream.concat(ZmItems.NOTES.values().stream(), ZmItems.RAW_NOTES.values().stream())
                    .forEach(note -> ItemProperties.register(note.get(), MOTIF_PROPERTY, (stack, level, entity, seed) -> {
                        Motif motif = stack.get(ZmDataComponents.MOTIF);
                        return motif == null ? 0f : motif.modelIndex();
                    }));
        }));
    }
}
