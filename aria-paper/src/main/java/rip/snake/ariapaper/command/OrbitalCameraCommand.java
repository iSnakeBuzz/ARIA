package rip.snake.ariapaper.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import rip.snake.ariapaper.orbital.OrbitalCameraManager;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class OrbitalCameraCommand extends Command {

    private static final Component PREFIX = Component.text("[ARIA] ", NamedTextColor.GOLD);

    private final OrbitalCameraManager manager;

    public OrbitalCameraCommand(OrbitalCameraManager manager) {
        super("orbit", "Manage ARIA orbital cameras", "/orbit <entity|begin|add|start|stop|cancel>", List.of());
        this.manager = manager;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "entity" -> handleEntity(sender, args);
            case "begin" -> handleBegin(sender, args);
            case "add" -> handleAdd(sender, args);
            case "start" -> handleStart(sender);
            case "stop" -> handleStop(sender);
            case "cancel" -> handleCancel(sender, args);
            default -> sendUsage(sender);
        }

        return true;
    }

    // ── Subcommands ──

    private void handleEntity(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(PREFIX.append(Component.text("Uso: /orbit entity <username|everyone> <targetPlayerName> [radius] [height] [speed] [fov] [fovVariation]", NamedTextColor.RED)));
            return;
        }

        String targetName = args[1];
        String entityName = args[2];

        double radius = args.length > 3 ? parseDouble(args[3], 8.0) : 8.0;
        double height = args.length > 4 ? parseDouble(args[4], 3.0) : 3.0;
        float speed = args.length > 5 ? parseFloat(args[5], 3.0f) : 3.0f;
        float fov = args.length > 6 ? parseFloat(args[6], 70.0f) : 70.0f;
        float fovVariation = args.length > 7 ? parseFloat(args[7], 25.0f) : 25.0f;

        Player entityPlayer = Bukkit.getPlayerExact(entityName);
        if (entityPlayer == null) {
            sender.sendMessage(PREFIX.append(Component.text("Jugador no encontrado: ", NamedTextColor.RED))
                    .append(Component.text(entityName, NamedTextColor.AQUA)));
            return;
        }

        UUID entityUuid = entityPlayer.getUniqueId();
        String cameraId = "orbital_" + entityName + "_" + System.currentTimeMillis();

        for (Player target : resolveTargets(sender, targetName)) {
            manager.startEntity(target, cameraId, entityUuid, radius, height, speed, fov, fovVariation);
        }

        if (targetName.equalsIgnoreCase("everyone")) {
            sender.sendMessage(PREFIX.append(Component.text("Cámara orbital activada para todos sobre ", NamedTextColor.GREEN))
                    .append(Component.text(entityName, NamedTextColor.AQUA)));
        } else {
            sender.sendMessage(PREFIX.append(Component.text("Cámara orbital activada para ", NamedTextColor.GREEN))
                    .append(Component.text(targetName, NamedTextColor.AQUA))
                    .append(Component.text(" sobre ", NamedTextColor.GREEN))
                    .append(Component.text(entityName, NamedTextColor.AQUA)));
        }
    }

    private void handleBegin(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX.append(Component.text("Uso: /orbit begin <username|everyone> [radius] [height] [speed] [fov] [fovVariation] [loop]", NamedTextColor.RED)));
            return;
        }

        String targetName = args[1];
        double radius = args.length > 2 ? parseDouble(args[2], 8.0) : 8.0;
        double height = args.length > 3 ? parseDouble(args[3], 3.0) : 3.0;
        float speed = args.length > 4 ? parseFloat(args[4], 3.0f) : 3.0f;
        float fov = args.length > 5 ? parseFloat(args[5], 70.0f) : 70.0f;
        float fovVariation = args.length > 6 ? parseFloat(args[6], 25.0f) : 25.0f;
        boolean loop = args.length > 7 ? Boolean.parseBoolean(args[7]) : true;

        String cameraId = "orbital_coords_" + System.currentTimeMillis();

        for (Player target : resolveTargets(sender, targetName)) {
            manager.beginWaypointCreation(target, cameraId, radius, height, speed, fov, fovVariation, loop);
        }
    }

    private void handleAdd(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX.append(Component.text("Solo jugadores pueden usar este comando.", NamedTextColor.RED)));
            return;
        }

        if (args.length < 4) {
            sender.sendMessage(PREFIX.append(Component.text("Uso: /orbit add <x> <y> <z> [orbitDurationSeg]", NamedTextColor.RED)));
            return;
        }

        if (!manager.isCreatingWaypoints(player.getUniqueId())) {
            sender.sendMessage(PREFIX.append(Component.text("No estás en modo creación de waypoints. Usa /orbit begin primero.", NamedTextColor.RED)));
            return;
        }

        try {
            double x = parseCoordinate(args[1], player.getLocation().getX());
            double y = parseCoordinate(args[2], player.getLocation().getY());
            double z = parseCoordinate(args[3], player.getLocation().getZ());
            long orbitDurationMs = args.length > 4 ? (long) (Double.parseDouble(args[4]) * 1000) : 5000L;

            manager.addWaypoint(player, x, y, z, orbitDurationMs);
        } catch (NumberFormatException e) {
            sender.sendMessage(PREFIX.append(Component.text("Coordenadas inválidas.", NamedTextColor.RED)));
        }
    }

    private void handleStart(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX.append(Component.text("Solo jugadores pueden usar este comando.", NamedTextColor.RED)));
            return;
        }

        if (!manager.isCreatingWaypoints(player.getUniqueId())) {
            sender.sendMessage(PREFIX.append(Component.text("No estás en modo creación de waypoints.", NamedTextColor.RED)));
            return;
        }

        manager.startFromWaypoints(player);
    }

    private void handleStop(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX.append(Component.text("Solo jugadores pueden usar este comando.", NamedTextColor.RED)));
            return;
        }

        if (manager.isCreatingWaypoints(player.getUniqueId())) {
            manager.stopWaypointCreation(player);
        } else if (manager.hasSession(player.getUniqueId())) {
            manager.cancel(player, "*");
        } else {
            sender.sendMessage(PREFIX.append(Component.text("No tienes una sesión orbital activa.", NamedTextColor.RED)));
        }
    }

    private void handleCancel(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX.append(Component.text("Uso: /orbit cancel <username|everyone>", NamedTextColor.RED)));
            return;
        }

        String targetName = args[1];

        for (Player target : resolveTargets(sender, targetName)) {
            manager.cancel(target, "*");
        }

        if (targetName.equalsIgnoreCase("everyone")) {
            sender.sendMessage(PREFIX.append(Component.text("Cámaras orbitales canceladas para todos.", NamedTextColor.GREEN)));
        } else {
            sender.sendMessage(PREFIX.append(Component.text("Cámara orbital cancelada para ", NamedTextColor.GREEN))
                    .append(Component.text(targetName, NamedTextColor.AQUA)));
        }
    }

    // ── Helpers ──

    private List<Player> resolveTargets(CommandSender sender, String targetName) {
        if (targetName.equalsIgnoreCase("everyone")) {
            return new ArrayList<>(Bukkit.getOnlinePlayers());
        }
        Player target = Bukkit.getPlayerExact(targetName);
        List<Player> list = new ArrayList<>();
        if (target != null) list.add(target);
        return list;
    }

    private double parseDouble(String s, double def) {
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return def; }
    }

    private float parseFloat(String s, float def) {
        try { return Float.parseFloat(s); } catch (NumberFormatException e) { return def; }
    }

    private double parseCoordinate(String arg, double playerPos) {
        if (arg.equals("~")) return playerPos;
        if (arg.startsWith("~")) return playerPos + Double.parseDouble(arg.substring(1));
        return Double.parseDouble(arg);
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(PREFIX.append(Component.text("Uso: /orbit <entity|begin|add|start|stop|cancel>", NamedTextColor.YELLOW)));
        sender.sendMessage(Component.text("  /orbit entity <username|everyone> <targetPlayer> [radius] [height] [speed] [fov] [fovVariation]", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("  /orbit begin <username|everyone> [radius] [height] [speed] [fov] [fovVariation] [loop]", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("  /orbit add <x> <y> <z> [orbitDurationSeg]", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("  /orbit start — inicia la cámara con los waypoints", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("  /orbit stop — cancela creación o cámara activa", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("  /orbit cancel <username|everyone>", NamedTextColor.GRAY));
    }

    // ── Tab Completion ──

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return filter(List.of("entity", "begin", "add", "start", "stop", "cancel"), args[0]);
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "entity" -> {
                if (args.length == 2) return filter(playerAndEveryone(), args[1]);
                if (args.length == 3) return filter(playerNames(), args[2]);
            }
            case "begin" -> {
                if (args.length == 2) return filter(playerAndEveryone(), args[1]);
            }
            case "add" -> {
                if (args.length >= 2 && args.length <= 4) return List.of("~", "~ ~", "~ ~ ~");
            }
            case "cancel" -> {
                if (args.length == 2) return filter(playerAndEveryone(), args[1]);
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

    private List<String> playerNames() {
        List<String> list = new ArrayList<>();
        Bukkit.getOnlinePlayers().forEach(p -> list.add(p.getName()));
        return list;
    }

    private List<String> filter(List<String> options, String input) {
        String lower = input.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(lower)).collect(Collectors.toList());
    }

}
