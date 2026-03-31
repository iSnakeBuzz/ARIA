package rip.snake.ariapaper.cinematic;

import lombok.Builder;
import lombok.Data;
import rip.snake.games.model.CinematicKeyframe;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Holds the state for a player currently creating a cinematic.
 */
@Data
@Builder
public class CinematicCreationSession {

    private UUID playerUuid;
    private String cinematicId;
    @Builder.Default
    private List<CinematicKeyframe> keyframes = new ArrayList<>();
    private boolean waitingForDuration;

}
