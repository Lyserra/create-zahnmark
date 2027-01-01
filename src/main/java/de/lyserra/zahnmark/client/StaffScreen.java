package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.bank.Account;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.AccountView;
import de.lyserra.zahnmark.network.BankActionPayload;
import de.lyserra.zahnmark.network.BankActionPayload.Action;
import java.util.OptionalLong;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Employees of a company account: who may do what, and what they earn per day. */
public class StaffScreen extends PanelScreen {
    private final String iban;
    private int selected;
    private EditBox name;
    private EditBox wage;

    public StaffScreen(String iban) {
        super(Component.translatable("zahnmark.staff.title"), 200, 150);
        this.iban = iban;
    }

    private AccountView account() {
        return BankClientState.accounts().stream().filter(view -> view.iban().equals(iban)).findFirst().orElse(null);
    }

    private AccountView.Staff employee() {
        AccountView account = account();
        if (account == null || account.staff().isEmpty()) {
            return null;
        }
        selected = Math.floorMod(selected, account.staff().size());
        return account.staff().get(selected);
    }

    private void send(Action action, String text, long amount) {
        PacketDistributor.sendToServer(new BankActionPayload(action, iban, text, amount, ""));
    }

    private void toggle(int right) {
        AccountView.Staff employee = employee();
        if (employee != null) {
            send(Action.SET_RIGHTS, employee.name(), employee.rights() ^ right);
        }
    }

    @Override
    protected void init() {
        super.init();
        name = box(10, 22, 120, 16, Component.translatable("zahnmark.bank.member_hint"));
        button(Component.literal("+"), 134, 22, 26, () -> send(Action.ADD_MEMBER, name.getValue(), 0));
        button(Component.literal("-"), 164, 22, 26, () -> {
            AccountView.Staff employee = employee();
            send(Action.REMOVE_MEMBER, name.getValue().isBlank() && employee != null ? employee.name() : name.getValue(), 0);
        });
        button(Component.literal("<"), 10, 46, 16, () -> selected--);
        button(Component.literal(">"), 174, 46, 16, () -> selected++);
        button(Component.translatable("zahnmark.staff.collect"), 10, 82, 58, () -> toggle(Account.COLLECT));
        button(Component.translatable("zahnmark.staff.withdraw"), 71, 82, 58, () -> toggle(Account.WITHDRAW));
        button(Component.translatable("zahnmark.staff.manage"), 132, 82, 58, () -> toggle(Account.MANAGE));
        wage = box(10, 104, 110, 24, Component.translatable("zahnmark.staff.wage_hint"));
        button(Component.translatable("zahnmark.staff.set_wage"), 124, 104, 66, () -> {
            AccountView.Staff employee = employee();
            OptionalLong parsed = Money.parse(wage.getValue());
            if (employee != null && (parsed.isPresent() || wage.getValue().isBlank())) {
                send(Action.SET_WAGE, employee.name(), parsed.orElse(0));
            }
        });
    }

    private static String mark(AccountView.Staff employee, int right) {
        return (employee.rights() & right) != 0 ? "✔" : "–";
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        AccountView.Staff employee = employee();
        if (employee == null) {
            centered(graphics, Component.translatable("zahnmark.staff.none"), 50, TEXT);
        } else {
            centered(graphics, Component.literal(employee.name()), 50, TEXT);
            centered(graphics, Component.translatable("zahnmark.staff.wage", Money.format(employee.wage()),
                    Money.format(employee.owed())), 62, 0x606060);
            label(graphics, mark(employee, Account.COLLECT), 36, 72, TEXT);
            label(graphics, mark(employee, Account.WITHDRAW), 97, 72, TEXT);
            label(graphics, mark(employee, Account.MANAGE), 158, 72, TEXT);
        }
        String key = BankClientState.messageKey();
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 132, 0x8A3A14);
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.closeContainer();
        }
    }
}
