package com.toxic.search;

import java.util.function.Function;
import org.json.JSONObject;

final class MiniProfileLookup {
    static JSONObject find(PresenceRepository official, String hotel, String id, String nick,
                           Function<String, JSONObject> archivedByName) {
        PresenceRepository.Result current = official.fetch(hotel, id, nick);
        if (!current.notFound || nick.isEmpty() || Thread.currentThread().isInterrupted()) {
            return current.profile;
        }

        JSONObject archived = archivedByName.apply(nick);
        if (archived == null) return null;
        String archivedId = PresenceRepository.identity(archived, "uniqueId", "habboUniqueId", "id", "habboId");
        if (archivedId.isEmpty()) return null;
        boolean matches = id.isEmpty()
                ? nick.equalsIgnoreCase(PresenceRepository.identity(archived, "name", "username", "habboName"))
                : id.equalsIgnoreCase(archivedId);
        return matches ? archived : null;
    }
}
