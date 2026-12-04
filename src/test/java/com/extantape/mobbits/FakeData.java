package com.extantape.mobbits;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Stand-ins for a plugin and a data container, enough for the key rules to be tested without a server. */
public final class FakeData {
    private FakeData() {}

    /** A plugin that answers only its name. */
    public static Plugin plugin(String name) {
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[] {Plugin.class}, (p, m, a) -> switch (m.getName()) {
            case "getName" -> name;
            case "namespace" -> name.toLowerCase(java.util.Locale.ROOT);
            case "hashCode" -> name.hashCode();
            case "equals" -> p == a[0];
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    /** A data container kept in a map; {@code values} shows what's in it. */
    public static PersistentDataContainer container(Map<NamespacedKey, Object> values) {
        return (PersistentDataContainer) Proxy.newProxyInstance(PersistentDataContainer.class.getClassLoader(), new Class<?>[] {PersistentDataContainer.class}, (p, m, a) -> switch (m.getName()) {
            case "has" -> a.length == 1 ? values.containsKey(a[0])
                : values.containsKey(a[0]) && ((PersistentDataType<?, ?>) a[1]).getComplexType().isInstance(values.get(a[0]));
            case "get" -> {
                Object v = values.get(a[0]);
                yield v != null && ((PersistentDataType<?, ?>) a[1]).getComplexType().isInstance(v) ? v : null;
            }
            case "set" -> { values.put((NamespacedKey) a[0], a[2]); yield null; }
            case "remove" -> { values.remove(a[0]); yield null; }
            case "isEmpty" -> values.isEmpty();
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    public static Map<NamespacedKey, Object> map() {
        return new HashMap<>();
    }
}
