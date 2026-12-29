package fr.drvm.cityalive.npc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

class RoleplayTest {

    private final Map<Object, Object> data = new HashMap<>();
    private final Set<String> permissions = new HashSet<>(List.of(Roleplay.SEE, Roleplay.CHOOSE));
    private final Player player = player();
    private boolean shownByDefault = true;
    private final Roleplay roleplay = new Roleplay(plugin(), () -> shownByDefault);

    @Test
    void theServerDecidesUntilThePlayerChooses() {
        assertTrue(roleplay.includes(player));
        shownByDefault = false;
        assertFalse(roleplay.includes(player));
        assertTrue(roleplay.toggle(player));
        assertTrue(roleplay.includes(player));
    }

    @Test
    void theChoiceOutlivesTheServerSetting() {
        assertFalse(roleplay.toggle(player));
        shownByDefault = false;
        assertTrue(roleplay.toggle(player));
        shownByDefault = true;
        assertFalse(roleplay.toggle(player));
        assertFalse(roleplay.includes(player));
    }

    @Test
    void nobodySeesCitizensWithoutThePermission() {
        roleplay.toggle(player);
        roleplay.toggle(player);
        permissions.remove(Roleplay.SEE);
        assertFalse(roleplay.includes(player));
    }

    @Test
    void whoeverMayNotChooseFollowsTheServer() {
        assertFalse(roleplay.toggle(player));
        permissions.remove(Roleplay.CHOOSE);
        assertTrue(roleplay.includes(player));
    }

    private Player player() {
        PersistentDataContainer container = fake(PersistentDataContainer.class, (method, arguments) -> switch (method) {
            case "get" -> data.get(arguments[0]);
            case "set" -> data.put(arguments[0], arguments[2]);
            default -> throw new UnsupportedOperationException(method);
        });
        return fake(Player.class, (method, arguments) -> switch (method) {
            case "hasPermission" -> permissions.contains(arguments[0]);
            case "getPersistentDataContainer" -> container;
            default -> throw new UnsupportedOperationException(method);
        });
    }

    private static Plugin plugin() {
        return fake(Plugin.class, (method, arguments) -> switch (method) {
            case "getName", "namespace" -> "cityalive";
            default -> throw new UnsupportedOperationException(method);
        });
    }

    private interface Answers {
        Object to(String method, Object[] arguments);
    }

    private static <T> T fake(Class<T> type, Answers answers) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, arguments) -> {
            Object answer = answers.to(method.getName(), arguments);
            return method.getReturnType() == void.class ? null : answer;
        }));
    }
}
