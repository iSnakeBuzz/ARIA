# ARIA — Asynchronous Relay for Interactive Adventures

> A lightweight developer toolkit for building synchronized, cross-platform Minecraft events on Paper and Fabric.

**ARIA** is an event-development API built by **Snake Studios**. It lets you create real-time, server-driven Minecraft experiences that span both Paper servers and Fabric clients through a single shared packet protocol.

## What is ARIA?

- **Cross-platform event toolkit**: one API for Paper server plugins and Fabric client mods.
- **Type-safe packet bus**: define packets as Java records or classes, register them once, and send/receive on both sides.
- **Built-in cinematic system**: program smooth camera sequences from the server and play them back on the Fabric client.
- **Lightweight**: the shared core is pure Java and only depends on Gson. Server and client modules add minimal overhead.

## Use cases

- Multi-phase server events with synchronized HUD/state across players.
- Cinematic cutscenes triggered from the server.
- Real-time minigame coordination between server logic and client visuals.
- Custom client-side effects driven by Paper commands or game state.

## Quick start

Include the modules in your Gradle project:

```kotlin
// Packet definitions (required on both sides)
implementation(project(":aria-shared"))

// Paper plugin side
implementation(project(":aria-paper"))

// Fabric mod side
implementation(project(":aria-fabric"))
```

Register the default packets on startup (already done in `AriaPlugin` and `AriaClient`):

```java
AriaPacketRegistry.init();
```

Both sides communicate over the single channel `aria:packets`.

## Architecture

### `aria-shared`

Pure Java library containing packet definitions, the packet registry, and the JSON codec.

- `rip.snake.games.packets.AriaPacket` — marker interface for every packet.
- `rip.snake.games.packets.AriaPacketType` — annotation that assigns a packet type id.
- `rip.snake.games.registry.AriaPacketRegistry` — maps packet ids to classes.
- `rip.snake.games.codec.AriaPacketCodec` — encodes and decodes envelope JSON.
- `rip.snake.games.bus.AriaPacketBus<S>` — generic bus for registering packet handlers.

### `aria-paper`

Paper plugin side.

- `rip.snake.ariapaper.AriaPlugin` — entry point; registers the `aria:packets` plugin channel.
- `rip.snake.ariapaper.bus.AriaPaperBus` — sends packets to players.
- `rip.snake.ariapaper.listeners.AriaIncomingHandler` — routes incoming packets into the bus.

### `aria-fabric`

Fabric client mod side.

- `rip.snake.aria.client.AriaClient` — client mod initializer.
- `rip.snake.aria.client.bus.AriaFabricBus` — sends packets to the server.
- `rip.snake.aria.client.payloads.AriaEnvelopePayload` — Fabric custom payload wrapper for `aria:packets`.

## Defining a packet

```java
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

@AriaPacketType("aria:ping")
public record PingPacket() implements AriaPacket {
}
```

Or with fields:

```java
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

@Data
@NoArgsConstructor
@AllArgsConstructor
@AriaPacketType("aria:cinematic_add_keyframe")
public class CinematicAddKeyframePacket implements AriaPacket {
    private double x, y, z;
    private float yaw, pitch, fov;
    private float roll;
}
```

Register it alongside the defaults:

```java
AriaPacketRegistry.registerAll(
    MyPacket.class
);
```

The wire format is a single JSON envelope:

```json
{
  "type": "aria:ping",
  "data": {}
}
```

## Sending & receiving

### Paper → Fabric

```java
// Server side
AriaPaperBus.BUS.on(CinematicStartPacket.class, (player, packet) -> {
    player.sendMessage("Cinematic started: " + packet.cinematicId);
});

AriaPaperBus.sendPacket(player, new CinematicStartPacket("intro", keyframes));
```

### Fabric → Paper

```java
// Client side
AriaFabricBus.BUS.on(CinematicAddKeyframePacket.class, (player, packet) -> {
    // handle incoming keyframe
});

AriaFabricBus.sendPacket(new PingPacket());
```

## Built-in cinematic system

ARIA ships with a cinematic camera workflow out of the box:

- `CinematicStartPacket` — server tells the client to play a sequence of keyframes.
- `CinematicAddKeyframePacket` — client sends the server a keyframe while in edit mode.
- `CinematicEnterEditPacket` / `CinematicExitEditPacket` — toggle client editing mode.
- `CinematicCancelPacket` — cancel playback.

The Fabric client includes Catmull-Rom and natural cubic spline interpolators, so camera paths stay smooth.

## Development

Build all modules:

```bash
./gradlew build
```

Run a Paper test server:

```bash
./gradlew :aria-paper:runServer
```

Run a Fabric client:

```bash
./gradlew :aria-fabric:runClient
```

## Contributing

ARIA is developed by **Snake Studios**. Issues and pull requests are welcome.
