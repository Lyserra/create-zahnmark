package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.DeviceRequestPayload;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** A dialog that shows what the server last sent for one device and asks the server to do things. */
public abstract class DeviceScreen extends PanelScreen {
    protected final BlockPos pos;
    protected CompoundTag data;

    protected DeviceScreen(DeviceViewPayload view, Component title, int panelWidth, int panelHeight) {
        super(title, panelWidth, panelHeight);
        this.pos = view.pos();
        this.data = view.data();
    }

    public BlockPos pos() {
        return pos;
    }

    public void update(CompoundTag data) {
        this.data = data;
        rebuildWidgets();
    }

    protected void request(String action, String text, long number) {
        DeviceRequestPayload.send(pos, action, text, number);
    }

    protected void request(String action) {
        request(action, "", 0);
    }
}
