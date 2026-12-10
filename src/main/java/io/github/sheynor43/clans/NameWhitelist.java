package io.github.sheynor43.clans;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.entity.player.PlayerNegotiationEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Whitelist по нику, как плагин SimpleWhitelist в 1-м сезоне: работает и для лицензии, и для пиратов
 * (у них разные UUID, поэтому ванильный whitelist не подходит). Список — config/sector43clans/whitelist.txt,
 * по одному нику в строке, регистр не важен. Операторов пускает всегда.
 */
public final class NameWhitelist {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("sector43clans").resolve("whitelist.txt");
    private static final Set<String> NAMES = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    private NameWhitelist() {}

    public static void load() {
        NAMES.clear();
        try {
            if (Files.exists(FILE)) {
                for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                    String name = line.strip();
                    if (!name.isEmpty() && !name.startsWith("#")) {
                        NAMES.add(name);
                    }
                }
            } else {
                save();
            }
        } catch (IOException e) {
            Sector43Clans.LOGGER.error("Не удалось прочитать {}", FILE, e);
        }
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            List<String> lines = new ArrayList<>(NAMES);
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Sector43Clans.LOGGER.error("Не удалось сохранить {}", FILE, e);
        }
    }

    /** Отключает игрока ещё на этапе входа, до того как он появится в мире и в чате. */
    public static void onNegotiation(PlayerNegotiationEvent event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !ClanConfig.WHITELIST.getAsBoolean()) {
            return;
        }
        String name = event.getProfile().name();
        if (NAMES.contains(name) || server.getPlayerList().isOp(new NameAndId(event.getProfile()))) {
            return;
        }
        Sector43Clans.LOGGER.info("Whitelist: не пущен {}", name);
        event.getConnection().disconnect(Component.literal("Вас нет в вайтлисте!").withStyle(ChatFormatting.RED));
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = dispatcher.register(Commands.literal("swl")
                .requires(NameWhitelist::canManage)
                .executes(NameWhitelist::help)
                .then(Commands.literal("add").then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> add(ctx, StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("remove").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            NAMES.forEach(b::suggest);
                            return b.buildFuture();
                        })
                        .executes(ctx -> remove(ctx, StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("list").executes(NameWhitelist::list))
                .then(Commands.literal("enable").executes(ctx -> toggle(ctx, true)))
                .then(Commands.literal("disable").executes(ctx -> toggle(ctx, false)))
                .then(Commands.literal("reload").executes(ctx -> {
                    load();
                    ctx.getSource().sendSuccess(() -> green("Перезагрузка успешна!"), true);
                    return 1;
                })));
        dispatcher.register(Commands.literal("simplewhitelist").requires(NameWhitelist::canManage).redirect(root));
    }

    private static boolean canManage(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player == null || ClanPermissions.has(player, ClanPermissions.WHITELIST);
    }

    private static Component green(String text) {
        return Component.literal(text).withStyle(ChatFormatting.GREEN);
    }

    private static int add(CommandContext<CommandSourceStack> ctx, String name) {
        if (!NAMES.add(name)) {
            ctx.getSource().sendFailure(Component.literal(name + " уже в вайтлисте!"));
            return 0;
        }
        save();
        ctx.getSource().sendSuccess(() -> green(name + " добавлен в вайтлист!"), true);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> ctx, String name) {
        if (!NAMES.remove(name)) {
            ctx.getSource().sendFailure(Component.literal(name + " нет в вайтлисте"));
            return 0;
        }
        save();
        ctx.getSource().sendSuccess(() -> green(name + " удалён из вайтлиста!"), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        String names = NAMES.isEmpty() ? "Пусто" : String.join(", ", NAMES);
        ctx.getSource().sendSuccess(() -> Component.literal("В вайтлисте (" + NAMES.size() + "): ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(names).withStyle(ChatFormatting.YELLOW)), false);
        return NAMES.size();
    }

    private static int toggle(CommandContext<CommandSourceStack> ctx, boolean enabled) {
        ClanConfig.WHITELIST.set(enabled);
        ClanConfig.WHITELIST.save();
        ctx.getSource().sendSuccess(() -> enabled ? green("Вайтлист включён!")
                : Component.literal("Вайтлист выключен!").withStyle(ChatFormatting.RED), true);
        return 1;
    }

    private static int help(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "/swl add <ник>, /swl remove <ник>, /swl list, /swl enable, /swl disable, /swl reload\nСейчас вайтлист "
                        + (ClanConfig.WHITELIST.getAsBoolean() ? "включён" : "выключен")).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
