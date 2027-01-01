package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.safe.SafeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SafeScreen extends AbstractContainerScreen<SafeMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private Button pageButton;

    public SafeScreen(SafeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 114 + menu.visibleRows() * 18;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        if (menu.pages() > 1) {
            pageButton = addRenderableWidget(Button.builder(Component.empty(), pressed -> {
                int next = (menu.page() + 1) % menu.pages();
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, next);
                }
            }).bounds(leftPos + imageWidth - 40, topPos + 3, 33, 12).build());
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int top = menu.visibleRows() * 18 + 17;
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, top);
        graphics.blit(TEXTURE, leftPos, topPos + top, 0, 126, imageWidth, 96);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (pageButton != null) {
            pageButton.setMessage(Component.literal((menu.page() + 1) + "/" + menu.pages()));
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
