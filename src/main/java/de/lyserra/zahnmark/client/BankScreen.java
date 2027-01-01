package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.BankMenu;
import de.lyserra.zahnmark.bank.CardData;
import de.lyserra.zahnmark.bank.Iban;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.bank.Transaction;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.AccountView;
import de.lyserra.zahnmark.network.BankActionPayload;
import de.lyserra.zahnmark.network.BankActionPayload.Action;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class BankScreen extends AbstractContainerScreen<BankMenu> {
    private enum Tab {
        CASH, TRANSFER, HISTORY, ACCOUNT, CARDS
    }

    private static final ResourceLocation TEXTURE = Zahnmark.id("textures/gui/bank.png");
    private static final int ROW_1 = 50;
    private static final int ROW_2 = 70;
    private static final int ROW_3 = 90;
    private static final int HISTORY_LINES = 6;
    private static final int TEXT = 0x404040;

    private final Map<Tab, List<AbstractWidget>> tabWidgets = new EnumMap<>(Tab.class);
    private Tab tab = Tab.CASH;
    private int selected;
    private int selectedCard;
    private int scroll;
    private EditBox withdrawAmount;
    private EditBox targetIban;
    private EditBox transferAmount;
    private EditBox note;
    private EditBox accountName;
    private EditBox memberName;
    private EditBox pin;
    private Button lockButton;
    private Button closeButton;
    private Button staffButton;
    private final List<AbstractWidget> memberWidgets = new ArrayList<>();

    public BankScreen(BankMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageHeight = 222;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        tabWidgets.clear();
        addRenderableWidget(button("<", 8, 4, 12, 12, () -> select(selected - 1)));
        addRenderableWidget(button(">", 156, 4, 12, 12, () -> select(selected + 1)));
        for (Tab value : Tab.values()) {
            addRenderableWidget(button(text("tab." + value.name().toLowerCase(Locale.ROOT)),
                    8 + value.ordinal() * 32, 30, 32, 14, () -> show(value)));
        }

        add(Tab.CASH, button(text("deposit"), 8, ROW_2, 78, 16, () -> send(Action.DEPOSIT, "", 0, "")));
        withdrawAmount = add(Tab.CASH, box(90, ROW_2, 78, 24, "amount_hint"));
        add(Tab.CASH, button(text("withdraw"), 90, ROW_3, 38, 16, () -> sendAmount(Action.WITHDRAW, "", withdrawAmount, "")));
        add(Tab.CASH, button(text("withdraw_notes"), 130, ROW_3, 38, 16, () -> sendAmount(Action.WITHDRAW_NOTES, "", withdrawAmount, "")));

        targetIban = add(Tab.TRANSFER, box(8, ROW_1, 160, 16, "iban_hint"));
        transferAmount = add(Tab.TRANSFER, box(8, ROW_2, 78, 24, "amount_hint"));
        note = add(Tab.TRANSFER, box(90, ROW_2, 78, Ledger.MAX_NOTE_LENGTH, "note_hint"));
        add(Tab.TRANSFER, button(text("checkbook"), 90, ROW_3, 78, 16, () -> send(Action.ISSUE_CHECKBOOK, "", 0, "")));
        add(Tab.TRANSFER, button(text("transfer"), 8, ROW_3, 78, 16,
                () -> sendAmount(Action.TRANSFER, targetIban.getValue(), transferAmount, note.getValue())));

        accountName = add(Tab.ACCOUNT, box(8, ROW_1, 78, Ledger.MAX_NAME_LENGTH, "name_hint"));
        add(Tab.ACCOUNT, button(text("open_company"), 130, ROW_1, 38, 16, () -> {
            send(Action.OPEN_COMPANY, accountName.getValue(), 0, "");
            accountName.setValue("");
        }));
        staffButton = addRenderableWidget(button(text("staff"), 8, ROW_2, 160, 16, () -> {
            AccountView account = account();
            if (account != null && minecraft != null) {
                minecraft.setScreen(new StaffScreen(account.iban()));
            }
        }));
        add(Tab.ACCOUNT, button(text("open"), 90, ROW_1, 38, 16, () -> {
            PacketDistributor.sendToServer(new BankActionPayload(Action.OPEN, "", accountName.getValue(), 0, ""));
            accountName.setValue("");
        }));
        memberName = add(Tab.ACCOUNT, box(8, ROW_2, 98, 16, "member_hint"));
        memberWidgets.clear();
        memberWidgets.add(memberName);
        memberWidgets.add(add(Tab.ACCOUNT, button("+", 110, ROW_2, 28, 16, () -> send(Action.ADD_MEMBER, memberName.getValue(), 0, ""))));
        memberWidgets.add(add(Tab.ACCOUNT, button("-", 140, ROW_2, 28, 16, () -> send(Action.REMOVE_MEMBER, memberName.getValue(), 0, ""))));
        closeButton = add(Tab.ACCOUNT, button(text("close"), 110, ROW_3, 58, 16, () -> {
            AccountView account = account();
            send(account != null && !account.owner() ? Action.LEAVE : Action.CLOSE, "", 0, "");
        }));

        pin = add(Tab.CARDS, box(8, ROW_1, 40, Ledger.PIN_LENGTH, "pin_hint"));
        pin.setFilter(value -> value.chars().allMatch(c -> c >= '0' && c <= '9'));
        add(Tab.CARDS, button(text("issue_card"), 52, ROW_1, 116, 16, () -> {
            send(Action.ISSUE_CARD, pin.getValue(), 0, "");
            pin.setValue("");
        }));
        add(Tab.CARDS, button("<", 8, ROW_2, 14, 16, () -> selectedCard--));
        add(Tab.CARDS, button(">", 154, ROW_2, 14, 16, () -> selectedCard++));
        lockButton = add(Tab.CARDS, button(text("lock"), 8, ROW_3, 78, 16, () -> {
            AccountView.Card card = card();
            if (card != null) {
                send(card.locked() ? Action.UNLOCK_CARD : Action.LOCK_CARD, card.id().toString(), 0, "");
            }
        }));
        add(Tab.CARDS, button(text("remove_card"), 90, ROW_3, 78, 16, () -> {
            AccountView.Card card = card();
            if (card != null) {
                send(Action.REMOVE_CARD, card.id().toString(), 0, "");
            }
        }));
        show(tab);
    }

    private static Component text(String key) {
        return Component.translatable("zahnmark.bank." + key);
    }

    private Button button(String label, int x, int y, int width, int height, Runnable action) {
        return button(Component.literal(label), x, y, width, height, action);
    }

    private Button button(Component label, int x, int y, int width, int height, Runnable action) {
        return Button.builder(label, pressed -> action.run()).bounds(leftPos + x, topPos + y, width, height).build();
    }

    private EditBox box(int x, int y, int width, int maxLength, String hint) {
        EditBox box = new EditBox(font, leftPos + x, topPos + y, width, 16, text(hint));
        box.setMaxLength(maxLength);
        box.setHint(text(hint).copy().withStyle(ChatFormatting.DARK_GRAY));
        return box;
    }

    private <T extends AbstractWidget> T add(Tab owner, T widget) {
        tabWidgets.computeIfAbsent(owner, key -> new ArrayList<>()).add(widget);
        return addRenderableWidget(widget);
    }

    private void show(Tab value) {
        tab = value;
        scroll = 0;
        tabWidgets.forEach((owner, widgets) -> widgets.forEach(widget -> widget.visible = owner == value));
        menu.setDepositVisible(value == Tab.CASH);
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, value == Tab.CASH ? 1 : 0);
        }
        setFocused(null);
    }

    private void select(int index) {
        int count = BankClientState.accounts().size();
        selected = count == 0 ? 0 : Math.floorMod(index, count);
        selectedCard = 0;
        scroll = 0;
    }

    private AccountView account() {
        List<AccountView> accounts = BankClientState.accounts();
        if (accounts.isEmpty()) {
            return null;
        }
        selected = Math.clamp(selected, 0, accounts.size() - 1);
        return accounts.get(selected);
    }

    private AccountView.Card card() {
        AccountView account = account();
        if (account == null || account.cards().isEmpty()) {
            return null;
        }
        selectedCard = Math.floorMod(selectedCard, account.cards().size());
        return account.cards().get(selectedCard);
    }

    private void send(Action action, String value, long amount, String extra) {
        AccountView account = account();
        PacketDistributor.sendToServer(new BankActionPayload(action, account == null ? "" : account.iban(),
                value.strip(), amount, extra.strip()));
    }

    private void sendAmount(Action action, String value, EditBox amountBox, String extra) {
        OptionalLong amount = Money.parse(amountBox.getValue());
        if (amount.isEmpty() || amount.getAsLong() <= 0) {
            BankClientState.setMessageKey(Result.INVALID_AMOUNT.translationKey());
            return;
        }
        send(action, value, amount.getAsLong(), extra);
        amountBox.setValue("");
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key != GLFW.GLFW_KEY_ESCAPE && getFocused() instanceof EditBox box && box.canConsumeInput()) {
            box.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        AccountView account = account();
        if (tab == Tab.HISTORY && account != null) {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, account.history().size() - HISTORY_LINES));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (tab == Tab.CASH) {
            for (int slot = 0; slot < BankMenu.DEPOSIT_SLOTS; slot++) {
                graphics.blit(TEXTURE, leftPos + 7 + slot * 18, topPos + ROW_1 - 1, 176, 0, 18, 18);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        AccountView account = account();
        if (account == null) {
            staffButton.visible = false;
            centered(graphics, text("no_account"), 6, TEXT);
            centered(graphics, text("no_account_hint"), 18, 0x707070);
        } else {
            centered(graphics, Component.literal(account.name()), 6, TEXT);
            centered(graphics, Component.literal(Iban.format(account.iban()) + "  " + Money.format(account.balance())), 18, 0x206020);
            closeButton.setMessage(text(account.owner() ? "close" : "leave"));
            staffButton.visible = tab == Tab.ACCOUNT && account.company() && account.manage();
            memberWidgets.forEach(widget -> widget.visible = tab == Tab.ACCOUNT && !account.company());
            switch (tab) {
                case HISTORY -> history(graphics, account);
                case ACCOUNT -> graphics.drawString(font, font.plainSubstrByWidth(
                        Component.translatable("zahnmark.bank.members", account.ownerName(),
                                String.join(", ", account.members())).getString(), 98), 8, ROW_3 + 4, TEXT, false);
                case CARDS -> {
                    AccountView.Card card = card();
                    centered(graphics, card == null ? text("no_cards") : Component.translatable(
                            card.locked() ? "zahnmark.bank.card_locked" : "zahnmark.bank.card_active",
                            selectedCard + 1, account.cards().size(), CardData.shortId(card.id())), ROW_2 + 4, TEXT);
                    lockButton.setMessage(text(card != null && card.locked() ? "unlock" : "lock"));
                }
                default -> {
                }
            }
        }
        String key = BankClientState.messageKey();
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 116, key.equals(Result.OK.translationKey()) ? 0x206020 : 0xA02020);
        }
    }

    private void history(GuiGraphics graphics, AccountView account) {
        if (account.history().isEmpty()) {
            centered(graphics, text("no_history"), ROW_2 + 4, TEXT);
        }
        for (int line = 0; line < HISTORY_LINES && scroll + line < account.history().size(); line++) {
            Transaction entry = account.history().get(scroll + line);
            int y = ROW_1 + line * 10;
            String amount = (entry.amount() > 0 ? "+" : "") + Money.format(entry.amount());
            graphics.drawString(font, amount, 8, y, entry.amount() < 0 ? 0xA02020 : 0x206020, false);
            String type = Component.translatable("zahnmark.bank.type." + entry.type().name().toLowerCase(Locale.ROOT)).getString();
            graphics.drawString(font, type, 168 - font.width(type), y, 0x707070, false);
        }
    }

    private void centered(GuiGraphics graphics, Component text, int y, int colour) {
        graphics.drawString(font, text, (imageWidth - font.width(text)) / 2, y, colour, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        AccountView account = account();
        int line = (mouseY - topPos - ROW_1) / 10;
        boolean inside = mouseX >= leftPos + 8 && mouseX < leftPos + 168 && mouseY >= topPos + ROW_1;
        if (tab == Tab.HISTORY && account != null && inside && line < HISTORY_LINES && scroll + line < account.history().size()) {
            Transaction entry = account.history().get(scroll + line);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(new Date(entry.time()))));
            if (!entry.counterparty().isEmpty()) {
                lines.add(Component.literal(Iban.format(entry.counterparty())).withStyle(ChatFormatting.GRAY));
            }
            if (!entry.actor().isEmpty()) {
                lines.add(Component.translatable("zahnmark.bank.by", entry.actor()).withStyle(ChatFormatting.GRAY));
            }
            if (!entry.note().isEmpty()) {
                lines.add(Component.literal(entry.note()).withStyle(ChatFormatting.ITALIC));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }
}
