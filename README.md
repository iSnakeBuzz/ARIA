# ARIA — Anomalous Relay Intrusion Agent

> *"Fue detectado por primera vez en los logs del servidor. Una entidad sin nombre,*
> *sin origen. Los archivos decían que no existía. Los jugadores decían que sí.*
> *Lo llamamos Anomalía 0. Ahora tiene nombre: Herobrine."*

**ARIA** es el nombre en clave de la Operación diseñada para derrotar a Herobrine
de una vez por todas. No es un plugin. No es un mod. Es un evento en tiempo real,
coordinado, sincronizado y vivo — donde cada acción importa y cada segundo cuenta.

Tres equipos. Una misión. Cero margen de error.

---

## El Evento

Herobrine no puede ser derrotado por un solo jugador ni por un solo equipo.
Su poder está fragmentado — distribuido en tres frentes simultáneos que deben
ser neutralizados al mismo tiempo.

ARIA divide a los jugadores en **tres equipos independientes**, cada uno con su
propio set de minijuegos, objetivos y mecánicas. Ningún equipo puede ver lo que
hace el otro. Pero todos afectan lo mismo: **la vida de Herobrine**.

Cada tarea completada le quita vida. Cada fallo se la devuelve.
Todo ocurre en tiempo real. Todo es sincronizado.

    [ EQUIPO ALFA ]      [ EQUIPO BETA ]      [ EQUIPO GAMMA ]
      Minijuego 1          Minijuego A           Tarea I
      Minijuego 2          Minijuego B           Tarea II
      Minijuego 3          Minijuego C           Tarea III
           │                    │                    │
           └────────────────────┴────────────────────┘
                                │
                        [ HEROBRINE HP ]
                        ████████░░░░░░░░

---

## Arquitectura Técnica

ARIA como sistema es la infraestructura de comunicación que hace posible
que el evento sea sincrónico entre servidor (Paper) y cliente (Fabric).

### aria-shared

El núcleo compartido. Contiene todas las definiciones de paquetes, el registro
y el codec para serialización dinámica de JSON con Gson. Sin dependencias de
Paper ni Fabric — Java puro.

- AriaPacket — interfaz base para todos los paquetes
- AriaPacketRegistry — mapea identificadores de tipo a clases Java
- AriaPacketCodec — serializa/deserializa con el envelope pattern
- packets/ — SyncHudPacket, PlayerRankPacket, ClientActionPacket...

### aria-paper

Lado servidor. Plugin de Paper que actúa como transmisor y receptor de paquetes
ARIA sobre plugin messaging channels. Orquesta el estado del evento en tiempo real.

- AriaPlugin — entry point, inicializa el bus y registra canales
- AriaIncomingHandler — escucha aria:packets y enruta paquetes decodificados
- AriaPacketBus — API para enviar paquetes a jugadores específicos

### aria-fabric

Lado cliente. Mod de Fabric que intercepta custom payload packets mediante un
Mixin, decodifica los envelopes ARIA y los despacha localmente en el cliente.

- AriaEnvelopePayload — wrapper del canal aria:packets en Fabric
- AriaClientSender — envía paquetes del cliente al servidor
- AriaClientPacketBus — bus de eventos client-side
- mixin/CustomPayloadMixin — intercepta payloads antes de que Fabric los descarte

---

## Protocolo

Todos los paquetes viajan por un único canal (aria:packets) como envelope JSON:

{ "type": "aria:sync_hud", "data": { "herobrine_hp": 340, "team": "ALFA" } }

Paper (Servidor)                     Fabric (Cliente)
────────────────                     ─────────────────
AriaPacketBus                        AriaClientPacketBus
└─ encode(packet)    ──────►         CustomPayloadMixin
aria:packets                      └─ decode(envelope)
└─ dispatch(packet)

AriaIncomingHandler  ◄──────         AriaClientSender
└─ decode(envelope)                  └─ encode(packet)

---

## Contexto

ARIA fue desarrollado como el backbone del evento principal de la red HyCraft.
Este repositorio es de uso interno del equipo de desarrollo.

*"No estábamos seguros de poder detenerlo. Pero lo intentamos de todas formas."*