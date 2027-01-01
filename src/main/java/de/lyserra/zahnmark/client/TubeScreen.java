package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.tube.TubeStationBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

public class TubeScreen extends DeviceScreen {
    private static final int ROWS = 4;
    private EditBox name;

    public TubeScreen(DeviceViewPayload view) {
        super(view, Component.translatable("block.zahnmark.tube_station"), 220, 172);
    }

    @Override
    protected void init() {
        super.init();
        if (data.getBoolean("owner")) {
            name = box(10, 22, 110, TubeStationBlockEntity.MAX_NAME, Component.translatable("zahnmark.tube.name_hint"));
            name.setValue(data.getString("name"));
            button(Component.translatable("zahnmark.coin_slot.save"), 124, 22, 42, () -> request("name", name.getValue(), 0));
            if (data.getInt("waiting") > 0) {
                button(Component.translatable("zahnmark.tube.take"), 170, 22, 40, () -> request("take"));
            }
        }
        ListTag stations = data.getList("stations", Tag.TAG_COMPOUND);
        for (int i = 0; i < stations.size() && i < ROWS * 2; i++) {
            CompoundTag station = stations.getCompound(i);
            String label = station.getString("name").isEmpty()
                    ? Component.translatable("zahnmark.tube.unnamed", station.getInt("distance")).getString()
                    : station.getString("name");
            long target = station.getLong("pos");
            button(Component.literal(font.plainSubstrByWidth(label, 90)), 10 + (i % 2) * 102, 62 + (i / 2) * 20, 98,
                    () -> request("send", "", target)).active = data.getBoolean("cargo");
        }
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!data.getBoolean("owner")) {
            label(graphics, data.getString("name"), 10, 26, TEXT);
        }
        boolean none = data.getList("stations", Tag.TAG_COMPOUND).isEmpty();
        label(graphics, Component.translatable(none ? "zahnmark.tube.no_stations"
                : data.getBoolean("cargo") ? "zahnmark.tube.choose" : "zahnmark.tube.hold_cargo").getString(), 10, 48, 0x606060);
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 150, 0x8A3A14);
        }
    }
}
