package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import de.lyserra.zahnmark.bank.BankCardItem;
import de.lyserra.zahnmark.commerce.InvoiceFormItem;
import de.lyserra.zahnmark.commerce.InvoiceItem;
import de.lyserra.zahnmark.commerce.ReceiptItem;
import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.colony.ColonyCertificateItem;
import de.lyserra.zahnmark.check.CheckItem;
import de.lyserra.zahnmark.check.CheckbookItem;
import de.lyserra.zahnmark.item.HintItem;
import de.lyserra.zahnmark.post.LetterItem;
import de.lyserra.zahnmark.post.MailTier;
import de.lyserra.zahnmark.post.ParcelItem;
import de.lyserra.zahnmark.post.ParcelSize;
import de.lyserra.zahnmark.mint.LoupeItem;
import de.lyserra.zahnmark.mint.office.MintLinkItem;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.note.NoteValue;
import de.lyserra.zahnmark.mint.MotifStampItem;
import de.lyserra.zahnmark.mint.SealStampItem;
import de.lyserra.zahnmark.wallet.WalletItem;
import de.lyserra.zahnmark.wallet.WalletTier;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import de.lyserra.zahnmark.Zahnmark;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ZmItems {
    public static final ItemEntry<Item> RAW_SILVER = material("raw_silver", "raw_materials");
    public static final ItemEntry<Item> SILVER_INGOT = material("silver_ingot", "ingots", ItemTags.BEACON_PAYMENT_ITEMS);
    public static final ItemEntry<Item> SILVER_NUGGET = material("silver_nugget", "nuggets");
    public static final ItemEntry<Item> SILVER_SHEET = material("silver_sheet", "plates");

    public static final Map<Denomination, ItemEntry<Item>> BLANKS = new EnumMap<>(Denomination.class);
    public static final Map<Denomination, ItemEntry<CoinItem>> COINS = new EnumMap<>(Denomination.class);

    static {
        for (Denomination denomination : Denomination.values()) {
            BLANKS.put(denomination, Zahnmark.REGISTRATE.item(denomination.id() + "_blank", Item::new)
                    .lang(displayName(denomination) + " Blank")
                    .register());
        }
        for (Denomination denomination : Denomination.values()) {
            COINS.put(denomination, coin(denomination));
        }
    }

    public static final ItemEntry<Item> PUNCH_STAMP = tool("punch_stamp", Item::new);
    public static final ItemEntry<MotifStampItem> MOTIF_STAMP = tool("motif_stamp", MotifStampItem::new);
    public static final ItemEntry<SealStampItem> SEAL_STAMP = tool("seal_stamp", SealStampItem::new);
    public static final ItemEntry<ColonyCertificateItem> COLONY_CERTIFICATE = Zahnmark.REGISTRATE
            .item("colony_certificate", ColonyCertificateItem::new)
            .properties(p -> p.stacksTo(1))
            .register();
    public static final ItemEntry<LoupeItem> LOUPE = tool("loupe", LoupeItem::new);

    public static final ItemEntry<HintItem> FORGED_SEAL_STAMP = tool("forged_seal_stamp",
            p -> new HintItem(p, "zahnmark.forged_stamp.hint"));
    public static final ItemEntry<HintItem> VERIFIER_UPGRADE = Zahnmark.REGISTRATE
            .item("verifier_upgrade", p -> new HintItem(p, "zahnmark.verifier.hint")).register();
    public static final ItemEntry<CheckbookItem> CHECKBOOK = tool("checkbook", CheckbookItem::new);
    public static final ItemEntry<CheckItem> CHECK = Zahnmark.REGISTRATE.item("check", CheckItem::new)
            .properties(p -> p.stacksTo(1))
            .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("item/check_signed")).override()
                    .predicate(Zahnmark.id("bounced"), 1f)
                    .model(prov.withExistingParent("item/check_bounced", "item/generated")
                            .texture("layer0", prov.modLoc("item/check_bounced"))).end())
            .register();
    public static final ItemEntry<LetterItem> LETTER_PAPER = Zahnmark.REGISTRATE
            .item("letter_paper", p -> new LetterItem(LetterItem.Stage.PAPER, p)).register();
    public static final ItemEntry<LetterItem> SEALED_LETTER = tool("sealed_letter", p -> new LetterItem(LetterItem.Stage.SEALED, p));
    public static final ItemEntry<LetterItem> OPENED_LETTER = tool("opened_letter", p -> new LetterItem(LetterItem.Stage.OPENED, p));
    public static final ItemEntry<Item> STAMP_PAPER = simple("stamp_paper");
    public static final Map<MailTier, ItemEntry<Item>> STAMP_INKS = new EnumMap<>(MailTier.class);
    public static final Map<MailTier, ItemEntry<Item>> STAMP_PLATES = new EnumMap<>(MailTier.class);
    public static final Map<MailTier, ItemEntry<Item>> STAMP_SHEETS = new EnumMap<>(MailTier.class);
    public static final Map<MailTier, ItemEntry<Item>> STAMPS = new EnumMap<>(MailTier.class);

    static {
        for (MailTier tier : MailTier.values()) {
            String prefix = tier == MailTier.NORMAL ? "" : tier.id() + "_";
            String english = tier == MailTier.NORMAL ? "" : tier == MailTier.FAST ? "Priority " : "Express ";
            STAMP_PLATES.put(tier, Zahnmark.REGISTRATE.item("stamp_plate_" + tier.id(), Item::new)
                    .properties(p -> p.stacksTo(1)).lang(english + "Stamp Printing Plate").register());
            STAMP_SHEETS.put(tier, Zahnmark.REGISTRATE.item("stamp_sheet_" + tier.id(), Item::new)
                    .lang(english + "Stamp Sheet").register());
            STAMPS.put(tier, Zahnmark.REGISTRATE.item(prefix + "postage_stamp", Item::new)
                    .lang(english + "Postage Stamp").register());
        }
    }
    public static final Map<ParcelSize, ItemEntry<ParcelItem>> PARCELS = new EnumMap<>(ParcelSize.class);

    static {
        for (ParcelSize size : ParcelSize.values()) {
            PARCELS.put(size, Zahnmark.REGISTRATE.item(size.name().toLowerCase(java.util.Locale.ROOT) + "_parcel",
                    p -> new ParcelItem(size, p)).properties(p -> p.stacksTo(16)).register());
        }
    }

    public static final ItemEntry<Item> SECURITY_PULP = simple("security_pulp");
    public static final ItemEntry<Item> SECURITY_PAPER = simple("security_paper");
    public static final ItemEntry<Item> PRINTING_INK = simple("printing_ink");

    static {
        STAMP_INKS.put(MailTier.NORMAL, PRINTING_INK);
        STAMP_INKS.put(MailTier.FAST, simple("red_printing_ink"));
        STAMP_INKS.put(MailTier.EXPRESS, simple("gold_printing_ink"));
    }
    public static final ItemEntry<MintLinkItem> MINT_LINK = Zahnmark.REGISTRATE.item("mint_link", MintLinkItem::new)
            .properties(p -> p.stacksTo(1)).lang("Office Key").register();
    public static final Map<NoteValue, ItemEntry<Item>> NOTE_PLATES = new EnumMap<>(NoteValue.class);
    public static final Map<NoteValue, ItemEntry<NoteItem>> RAW_NOTES = new EnumMap<>(NoteValue.class);
    public static final Map<NoteValue, ItemEntry<NoteItem>> NOTES = new EnumMap<>(NoteValue.class);

    static {
        for (NoteValue value : NoteValue.values()) {
            NOTE_PLATES.put(value, Zahnmark.REGISTRATE.item("note_plate_" + value.suffix(), Item::new)
                    .properties(p -> p.stacksTo(1)).lang("Printing Plate (" + value.suffix() + " Dukat)").register());
            RAW_NOTES.put(value, note("raw_note_" + value.suffix(), "Raw Note (" + value.suffix() + " Dukat)", value, false));
            NOTES.put(value, note("note_" + value.suffix(), value.suffix() + " Dukat Note", value, true));
        }
    }

    private static ItemEntry<Item> simple(String name) {
        return Zahnmark.REGISTRATE.item(name, Item::new).register();
    }

    private static ItemEntry<NoteItem> note(String name, String english, NoteValue value, boolean sealed) {
        return Zahnmark.REGISTRATE.item(name, p -> new NoteItem(value, sealed, p))
                .lang(english)
                .model((ctx, prov) -> {
                    ItemModelBuilder base = prov.generated(ctx, prov.modLoc("item/" + ctx.getName()));
                    for (Motif motif : Motif.values()) {
                        ModelFile variant = prov.withExistingParent(
                                        "item/" + ctx.getName() + "_" + motif.getSerializedName(), "item/generated")
                                .texture("layer0", prov.modLoc("item/" + ctx.getName()))
                                .texture("layer1", prov.modLoc("item/note_motif/" + motif.getSerializedName()));
                        base.override().predicate(Zahnmark.id("motif"), motif.modelIndex()).model(variant).end();
                    }
                })
                .register();
    }

    public static final Map<WalletTier, ItemEntry<WalletItem>> WALLETS = new EnumMap<>(WalletTier.class);

    static {
        for (WalletTier tier : WalletTier.values()) {
            WALLETS.put(tier, Zahnmark.REGISTRATE.item(tier.id(), p -> new WalletItem(tier, p))
                    .properties(p -> p.stacksTo(1))
                    .tag(ZmTags.WALLETS, ZmTags.CURIOS_WALLET)
                    .register());
        }
    }

    public static final ItemEntry<Item> BLANK_CARD = Zahnmark.REGISTRATE.item("blank_card", Item::new).register();
    public static final ItemEntry<BankCardItem> BANK_CARD = tool("bank_card", BankCardItem::new);

    public static final ItemEntry<ReceiptItem> RECEIPT = tool("receipt", ReceiptItem::new);

    public static final ItemEntry<InvoiceFormItem> INVOICE_FORM = Zahnmark.REGISTRATE
            .item("invoice_form", InvoiceFormItem::new).register();
    public static final ItemEntry<InvoiceItem> INVOICE = tool("invoice", InvoiceItem::new);

    private ZmItems() {
    }

    public static void register() {
    }

    private static String displayName(Denomination denomination) {
        return denomination == Denomination.STUEBER ? "Stüber"
                : Character.toUpperCase(denomination.id().charAt(0)) + denomination.id().substring(1);
    }

    private static ItemEntry<CoinItem> coin(Denomination denomination) {
        return Zahnmark.REGISTRATE.item(denomination.id(), p -> new CoinItem(denomination, p))
                .lang(displayName(denomination))
                .tag(ZmTags.COINS)
                .model((ctx, prov) -> {
                    ItemModelBuilder base = prov.generated(ctx, prov.modLoc("item/" + ctx.getName()));
                    for (Motif motif : Motif.values()) {
                        ModelFile variant = prov.withExistingParent(
                                        "item/" + ctx.getName() + "_" + motif.getSerializedName(), "item/generated")
                                .texture("layer0", prov.modLoc("item/" + ctx.getName()))
                                .texture("layer1", prov.modLoc("item/motif/" + motif.getSerializedName()));
                        base.override().predicate(Zahnmark.id("motif"), motif.modelIndex()).model(variant).end();
                    }
                    for (CoinItem.StackLook look : CoinItem.StackLook.values()) {
                        if (look == CoinItem.StackLook.SINGLE) {
                            continue;
                        }
                        String variantName = ctx.getName() + "_" + look.suffix();
                        ModelFile variant = prov.withExistingParent("item/" + variantName, "item/generated")
                                .texture("layer0", prov.modLoc("item/" + variantName));
                        base.override().predicate(Zahnmark.id("stack"), look.modelIndex()).model(variant).end();
                    }
                })
                .register();
    }

    private static <T extends Item> ItemEntry<T> tool(String name, NonNullFunction<Item.Properties, T> factory) {
        return Zahnmark.REGISTRATE.item(name, factory).properties(p -> p.stacksTo(1)).register();
    }

    @SafeVarargs
    private static ItemEntry<Item> material(String name, String category, TagKey<Item>... extraTags) {
        return Zahnmark.REGISTRATE.item(name, Item::new)
                .tag(ZmTags.commonItem(category), ZmTags.commonItem(category + "/silver"))
                .tag(extraTags)
                .register();
    }
}
