package rip.snake.ariapaper.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import rip.snake.ariapaper.cinematic.CinematicManager;
import rip.snake.ariapaper.cinematic.CinematicStorage;
import rip.snake.games.model.CinematicKeyframe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CinematicCommand extends Command {

    private static final Component PREFIX = Component.text("[ARIA] ", NamedTextColor.GOLD);

    private final CinematicManager manager;

    public CinematicCommand(CinematicManager manager) {
        super("cinematic", "Manage ARIA cinematics", "/cinematic <create|finish|play|cancel|delete|list>", List.of());
        this.manager = manager;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX.append(Component.text("Solo jugadores pueden usar este comando.", NamedTextColor.RED)));
            return true;
        }

        if (args.length == 0) {
            sendUsage(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "create" -> handleCreate(player, args);
            case "finish" -> handleFinish(player, args);
            case "play" -> handlePlay(player, args);
            case "cancel" -> handleCancel(player, args);
            case "delete" -> handleDelete(player, args);
            case "list" -> handleList(player);
            default -> sendUsage(player);
        }

        return true;
    }

    // ── Subcommands ──

    private void handleCreate(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(PREFIX.append(Component.text("Uso: /cinematic create <id>", NamedTextColor.RED)));
            return;
        }
        String id = args[1];

        if (manager.getStorage().exists(id)) {
            player.sendMessage(PREFIX.append(Component.text("Ya existe una cinemática con ID ", NamedTextColor.RED))
                    .append(Component.text(id, NamedTextColor.AQUA)));
            return;
        }

        if (manager.hasSession(player.getUniqueId())) {
            player.sendMessage(PREFIX.append(Component.text("Ya estás en modo creación.", NamedTextColor.RED)));
            return;
        }

        manager.startCreation(player, id);
    }

    private void handleFinish(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(PREFIX.append(Component.text("Uso: /cinematic finish <id>", NamedTextColor.RED)));
            return;
        }
        String id = args[1];

        if (!manager.finishCreation(player, id)) {
            player.sendMessage(PREFIX.append(Component.text("No tienes una sesión de creación activa con ID ", NamedTextColor.RED))
                    .append(Component.text(id, NamedTextColor.AQUA)));
        }
    }

    private void handlePlay(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(PREFIX.append(Component.text("Uso: /cinematic play <username|everyone> <id>", NamedTextColor.RED)));
            return;
        }
        String target = args[1];
        String id = args[2];
        CinematicStorage storage = manager.getStorage();

        if (!storage.exists(id)) {
            player.sendMessage(PREFIX.append(Component.text("No existe la cinemática ", NamedTextColor.RED))
                    .append(Component.text(id, NamedTextColor.AQUA)));
            return;
        }

        List<CinematicKeyframe> keyframes = storage.get(id);

        if ("everyone".equalsIgnoreCase(target)) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                CinematicManager.startCinematic(online, id, keyframes);
            }
            player.sendMessage(PREFIX.append(Component.text("Reproduciendo ", NamedTextColor.GREEN))
                    .append(Component.text(id, NamedTextColor.AQUA))
                    .append(Component.text(" para todos.", NamedTextColor.GREEN)));
        } else {
            Player targetPlayer = Bukkit.getPlayerExact(target);
            if (targetPlayer == null) {
                player.sendMessage(PREFIX.append(Component.text("Jugador no encontrado: ", NamedTextColor.RED))
                        .append(Component.text(target, NamedTextColor.AQUA)));
                return;
            }
            CinematicManager.startCinematic(targetPlayer, id, keyframes);
            player.sendMessage(PREFIX.append(Component.text("Reproduciendo ", NamedTextColor.GREEN))
                    .append(Component.text(id, NamedTextColor.AQUA))
                    .append(Component.text(" para ", NamedTextColor.GREEN))
                    .append(Component.text(targetPlayer.getName(), NamedTextColor.AQUA)));
        }
    }

    private void handleCancel(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(PREFIX.append(Component.text("Uso: /cinematic cancel <username|everyone>", NamedTextColor.RED)));
            return;
        }
        String target = args[1];

        if ("everyone".equalsIgnoreCase(target)) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                CinematicManager.cancelAll(online);
            }
            player.sendMessage(PREFIX.append(Component.text("Cinemáticas canceladas para todos.", NamedTextColor.GREEN)));
        } else {
            Player targetPlayer = Bukkit.getPlayerExact(target);
            if (targetPlayer == null) {
                player.sendMessage(PREFIX.append(Component.text("Jugador no encontrado: ", NamedTextColor.RED))
                        .append(Component.text(target, NamedTextColor.AQUA)));
                return;
            }
            CinematicManager.cancelAll(targetPlayer);
            player.sendMessage(PREFIX.append(Component.text("Cinemática cancelada para ", NamedTextColor.GREEN))
                    .append(Component.text(targetPlayer.getName(), NamedTextColor.AQUA)));
        }
    }

    private void handleDelete(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(PREFIX.append(Component.text("Uso: /cinematic delete <id>", NamedTextColor.RED)));
            return;
        }
        String id = args[1];

        if (!manager.getStorage().delete(id)) {
            player.sendMessage(PREFIX.append(Component.text("No existe la cinemática ", NamedTextColor.RED))
                    .append(Component.text(id, NamedTextColor.AQUA)));
            return;
        }
        manager.getStorage().saveAll();
        player.sendMessage(PREFIX.append(Component.text("Cinemática ", NamedTextColor.GREEN))
                .append(Component.text(id, NamedTextColor.AQUA))
                .append(Component.text(" eliminada.", NamedTextColor.GREEN)));
    }

    private void handleList(Player player) {
        Map<String, List<CinematicKeyframe>> all = manager.getStorage().getAll();
        if (all.isEmpty()) {
            player.sendMessage(PREFIX.append(Component.text("No hay cinemáticas guardadas.", NamedTextColor.YELLOW)));
            return;
        }

        player.sendMessage(PREFIX.append(Component.text("Cinemáticas guardadas:", NamedTextColor.GREEN)));
        for (Map.Entry<String, List<CinematicKeyframe>> entry : all.entrySet()) {
            player.sendMessage(Component.text(" - ", NamedTextColor.GRAY)
                    .append(Component.text(entry.getKey(), NamedTextColor.AQUA))
                    .append(Component.text(" (" + entry.getValue().size() + " keyframes)", NamedTextColor.GRAY)));
        }
    }

    private void sendUsage(Player player) {
        player.sendMessage(PREFIX.append(Component.text("Uso: /cinematic <create|finish|play|cancel|delete|list>", NamedTextColor.YELLOW)));
    }

    // ── Tab Completion ──

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return filter(List.of("create", "finish", "play", "cancel", "delete", "list"), args[0]);
        }

        String sub = args[0].toLowerCase();
        CinematicStorage storage = manager.getStorage();

        switch (sub) {
            case "create" -> {
                if (args.length == 2) return List.of("<id>");
            }
            case "finish" -> {
                if (args.length == 2) {
                    if (sender instanceof Player player) {
                        var session = manager.getSession(player.getUniqueId());
                        if (session != null) return filter(List.of(session.getCinematicId()), args[1]);
                    }
                    return List.of();
                }
            }
            case "play" -> {
                if (args.length == 2) return filter(playerAndEveryone(), args[1]);
                if (args.length == 3) return filter(new ArrayList<>(storage.getAll().keySet()), args[2]);
            }
            case "cancel" -> {
                if (args.length == 2) return filter(playerAndEveryone(), args[1]);
            }
            case "delete" -> {
                if (args.length == 2) return filter(new ArrayList<>(storage.getAll().keySet()), args[1]);
            }
        }
        return List.of();
    }

    private List<String> playerAndEveryone() {
        List<String> list = new ArrayList<>();
        list.add("everyone");
        Bukkit.getOnlinePlayers().forEach(p -> list.add(p.getName()));
        return list;
    }

    private List<String> filter(List<String> options, String input) {
        String lower = input.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(lower)).collect(Collectors.toList());
    }

}
