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
        return matchesArchiveAccount(archived, id, nick) ? archived : null;
    }

    static boolean matchesArchiveAccount(JSONObject archived, String id, String nick) {
        if (archived == null) return false;
        String archivedId = PresenceRepository.identity(archived, "uniqueId", "habboUniqueId", "id", "habboId");
        if (archivedId.isEmpty()) return false;
        return id.isEmpty()
                ? !nick.isEmpty() && nick.equalsIgnoreCase(PresenceRepository.identity(archived, "name", "username", "habboName"))
                : id.equalsIgnoreCase(archivedId);
    }
}
