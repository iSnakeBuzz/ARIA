package rip.snake.ariapaper.cinematic;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import rip.snake.ariapaper.bus.AriaPaperBus;
import rip.snake.games.model.CinematicKeyframe;
import rip.snake.games.packets.client.CinematicCancelPacket;
import rip.snake.games.packets.client.CinematicEnterEditPacket;
import rip.snake.games.packets.client.CinematicExitEditPacket;
import rip.snake.games.packets.client.CinematicStartPacket;
import rip.snake.games.packets.server.CinematicAddKeyframePacket;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Server-side manager for cinematic playback and creation sessions.
 */
public final class CinematicManager implements Listener {

    private static final Component PREFIX = Component.text("[ARIA] ", NamedTextColor.GOLD);
    private static final Pattern DURATION_PATTERN = Pattern.compile("^(\\d+(\\.\\d+)?)s$");

    private final CinematicStorage storage;
    private final Map<UUID, CinematicCreationSession> sessions = new ConcurrentHashMap<>();

    public CinematicManager(CinematicStorage storage) {
        this.storage = storage;
    }

    // ── Playback ──

    public static void startCinematic(Player player, String cinematicId, List<CinematicKeyframe> keyframes) {
        AriaPaperBus.sendPacket(player, new CinematicStartPacket(cinematicId, keyframes));
    }

    public static void cancelCinematic(Player player, String cinematicId) {
        AriaPaperBus.sendPacket(player, new CinematicCancelPacket(cinematicId));
    }

    public static void cancelAll(Player player) {
        AriaPaperBus.sendPacket(player, new CinematicCancelPacket("*"));
    }

    // ── Creation sessions ──

    public boolean hasSession(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    public CinematicCreationSession getSession(UUID uuid) {
        return sessions.get(uuid);
    }

    public boolean startCreation(Player player, String cinematicId) {
        if (sessions.containsKey(player.getUniqueId())) return false;
        if (storage.exists(cinematicId)) return false;

        CinematicCreationSession session = CinematicCreationSession.builder()
                .playerUuid(player.getUniqueId())
                .cinematicId(cinematicId)
                .build();
        sessions.put(player.getUniqueId(), session);

        AriaPaperBus.sendPacket(player, new CinematicEnterEditPacket(cinematicId));
        player.sendMessage(PREFIX.append(Component.text("Modo creación activado para ", NamedTextColor.GREEN))
                .append(Component.text(cinematicId, NamedTextColor.AQUA)));
        return true;
    }

    public boolean finishCreation(Player player, String cinematicId) {
        CinematicCreationSession session = sessions.get(player.getUniqueId());
        if (session == null || !session.getCinematicId().equals(cinematicId)) return false;

        storage.save(cinematicId, session.getKeyframes());
        storage.saveAll();
        sessions.remove(player.getUniqueId());
        AriaPaperBus.sendPacket(player, new CinematicExitEditPacket());

        player.sendMessage(PREFIX.append(Component.text("Cinemática ", NamedTextColor.GREEN))
                .append(Component.text(cinematicId, NamedTextColor.AQUA))
                .append(Component.text(" guardada con ", NamedTextColor.GREEN))
                .append(Component.text(session.getKeyframes().size() + " keyframes", NamedTextColor.AQUA)));
        return true;
    }

    // ── Keyframe handling (called from bus) ──

    public void handleAddKeyframe(Player player, CinematicAddKeyframePacket packet) {
        CinematicCreationSession session = sessions.get(player.getUniqueId());
        if (session == null) return;

        if (session.isWaitingForDuration()) {
            player.sendMessage(PREFIX.append(Component.text("Primero ingresa la duración del keyframe anterior.", NamedTextColor.RED)));
            return;
        }

        CinematicKeyframe keyframe = new CinematicKeyframe(
                packet.getX(), packet.getY(), packet.getZ(),
                packet.getYaw(), packet.getPitch(), packet.getFov(),
                packet.getRoll(),
                0 // durationMs set later via chat
        );
        session.getKeyframes().add(keyframe);
        session.setWaitingForDuration(true);

        int index = session.getKeyframes().size();
        player.sendMessage(PREFIX.append(Component.text("Keyframe #" + index + " capturado. ", NamedTextColor.GREEN))
                .append(Component.text("¿Duración hasta el siguiente? (ej: 0.5s, 3s, 10s)", NamedTextColor.YELLOW)));
    }

    // ── Chat interception ──

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        CinematicCreationSession session = sessions.get(player.getUniqueId());
        if (session == null || !session.isWaitingForDuration()) return;

        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Matcher matcher = DURATION_PATTERN.matcher(text);

        if (!matcher.matches()) {
            player.sendMessage(PREFIX.append(Component.text("Formato inválido. Usa algo como ", NamedTextColor.RED))
                    .append(Component.text("2.5s", NamedTextColor.AQUA))
                    .append(Component.text(" o ", NamedTextColor.RED))
                    .append(Component.text("10s", NamedTextColor.AQUA)));
            return;
        }

        double seconds = Double.parseDouble(matcher.group(1));
        long durationMs = (long) (seconds * 1000);

        CinematicKeyframe lastKeyframe = session.getKeyframes().get(session.getKeyframes().size() - 1);
        lastKeyframe.durationMs = durationMs;
        session.setWaitingForDuration(false);

        int index = session.getKeyframes().size();
        player.sendMessage(PREFIX.append(Component.text("Keyframe #" + index + " guardado ", NamedTextColor.GREEN))
                .append(Component.text("(" + durationMs + "ms)", NamedTextColor.AQUA)));
    }

    public CinematicStorage getStorage() {
        return storage;
    }

}
