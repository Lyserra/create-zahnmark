package de.lyserra.zahnmark.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.mint.SealStampItem;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ZmCommands {
    private static final int ADMIN = 2;

    private static final SuggestionProvider<CommandSourceStack> CITIES = (context, builder) ->
            SharedSuggestionProvider.suggest(MintRegistry.get(context.getSource().getServer()).all().stream()
                    .map(mint -> StringArgumentType.escapeIfRequired(mint.city())), builder);

    private ZmCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> mint = Commands.literal("mint")
                .requires(source -> source.hasPermission(ADMIN))
                .then(Commands.literal("issue")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("city", StringArgumentType.string())
                                        .executes(ZmCommands::issue))))
                .then(Commands.literal("reissue")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(city().executes(ZmCommands::reissue))))
                .then(Commands.literal("verify").then(city().executes(context -> setVerified(context, true))))
                .then(Commands.literal("revoke").then(city().executes(context -> setVerified(context, false))))
                .then(Commands.literal("remove").then(city().executes(ZmCommands::remove)))
                .then(Commands.literal("list").executes(ZmCommands::list));
        event.getDispatcher().register(Commands.literal(Zahnmark.ID).then(mint));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> city() {
        return Commands.argument("city", StringArgumentType.string()).suggests(CITIES);
    }

    private static int issue(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        String city = StringArgumentType.getString(context, "city").strip();
        if (city.isEmpty() || city.length() > Seal.MAX_CITY_LENGTH) {
            source.sendFailure(Component.translatable("zahnmark.command.mint.unknown", city));
            return 0;
        }
        Optional<MintRegistry.Mint> mint = MintRegistry.get(source.getServer()).create(city, player.getUUID());
        if (mint.isEmpty()) {
            source.sendFailure(Component.translatable("zahnmark.command.mint.exists", city));
            return 0;
        }
        player.getInventory().placeItemBackInInventory(SealStampItem.create(mint.get()));
        source.sendSuccess(() -> Component.translatable("zahnmark.command.mint.issued", city, player.getDisplayName()), true);
        return 1;
    }

    private static int reissue(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        String city = StringArgumentType.getString(context, "city");
        Optional<MintRegistry.Mint> mint = MintRegistry.get(source.getServer()).byCity(city);
        if (mint.isEmpty()) {
            source.sendFailure(Component.translatable("zahnmark.command.mint.unknown", city));
            return 0;
        }
        player.getInventory().placeItemBackInInventory(SealStampItem.create(mint.get()));
        source.sendSuccess(() -> Component.translatable("zahnmark.command.mint.issued", mint.get().city(),
                player.getDisplayName()), true);
        return 1;
    }

    private static int setVerified(CommandContext<CommandSourceStack> context, boolean verified) {
        CommandSourceStack source = context.getSource();
        String city = StringArgumentType.getString(context, "city");
        MintRegistry registry = MintRegistry.get(source.getServer());
        Optional<MintRegistry.Mint> mint = registry.byCity(city);
        if (mint.isEmpty()) {
            source.sendFailure(Component.translatable("zahnmark.command.mint.unknown", city));
            return 0;
        }
        if (!registry.setVerified(mint.get().id(), verified)) {
            source.sendFailure(Component.translatable("zahnmark.command.mint.unchanged", mint.get().city()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(
                verified ? "zahnmark.command.mint.verified" : "zahnmark.command.mint.revoked", mint.get().city()), true);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String city = StringArgumentType.getString(context, "city");
        MintRegistry registry = MintRegistry.get(source.getServer());
        Optional<MintRegistry.Mint> mint = registry.byCity(city);
        if (mint.isEmpty() || !registry.remove(mint.get().id())) {
            source.sendFailure(Component.translatable("zahnmark.command.mint.unknown", city));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("zahnmark.command.mint.removed", mint.get().city()), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        var mints = MintRegistry.get(source.getServer()).all();
        if (mints.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("zahnmark.command.mint.list.empty"), false);
            return 0;
        }
        for (MintRegistry.Mint mint : mints) {
            source.sendSuccess(() -> Component.translatable("zahnmark.command.mint.list.entry", mint.city(),
                    Component.translatable(mint.verified()
                            ? "zahnmark.command.mint.state.verified"
                            : "zahnmark.command.mint.state.pending")), false);
        }
        return mints.size();
    }
}
