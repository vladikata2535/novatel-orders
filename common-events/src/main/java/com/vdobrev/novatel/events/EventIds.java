package com.vdobrev.novatel.events;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class EventIds {

    private EventIds() {
    }

    public static UUID derivedFrom(UUID sourceEventId, Class<? extends NovatelEvent> resultType) {
        var seed = sourceEventId + ":" + resultType.getSimpleName();
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }
}
