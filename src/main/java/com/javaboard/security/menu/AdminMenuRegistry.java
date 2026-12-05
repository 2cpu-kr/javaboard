package com.javaboard.security.menu;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.util.ClassUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * The admin menus, collected from the {@link AdminMenu} annotations of the controllers at startup: each key with
 * its label, the menus open to every administrator, and each controller's menu (for {@link AdminMenuInterceptor}).
 * Startup fails when a menu has no label or two.
 */
@Component
public class AdminMenuRegistry implements SmartInitializingSingleton {

    /** A menu whose access is granted per administrator. */
    public record Menu(String key, String label) {
    }

    private final ApplicationContext context;
    private Map<String, String> labels = Map.of();
    private Set<String> openToEveryAdmin = Set.of();
    private Map<Class<?>, AdminMenu> byController = Map.of();

    public AdminMenuRegistry(ApplicationContext context) {
        this.context = context;
    }

    @Override
    public void afterSingletonsInstantiated() {
        var found = new TreeMap<String, String>();
        var open = new HashSet<String>();
        var keys = new HashSet<String>();
        var controllers = new HashMap<Class<?>, AdminMenu>();
        for (var bean : context.getBeansWithAnnotation(Controller.class).values()) {
            var type = ClassUtils.getUserClass(bean);
            var menu = AnnotatedElementUtils.findMergedAnnotation(type, AdminMenu.class);
            if (menu == null) {
                continue;
            }
            controllers.put(type, menu);
            if (AdminMenu.CHECKED_BY_SERVICE.equals(menu.value())) {
                continue;
            }
            keys.add(menu.value());
            if (menu.everyAdmin()) {
                open.add(menu.value());
            }
            if (!menu.label().isEmpty() && found.put(menu.value(), menu.label()) != null) {
                throw new IllegalStateException("Admin menu '" + menu.value() + "' has more than one label");
            }
        }
        keys.removeAll(found.keySet());
        if (!keys.isEmpty()) {
            throw new IllegalStateException("Admin menus without a label: " + keys);
        }
        this.labels = Collections.unmodifiableMap(new LinkedHashMap<>(found));
        this.openToEveryAdmin = Set.copyOf(open);
        this.byController = Map.copyOf(controllers);
    }

    /** The menu a controller declares, or empty when it declares none. */
    public Optional<AdminMenu> menuOf(Class<?> controller) {
        return Optional.ofNullable(byController.get(controller));
    }

    /** A menu's label; fails for a key no controller declares (e.g. a typo in the sidebar). */
    public String label(String key) {
        return require(key).label();
    }

    /** The menu with this key; fails for a key no controller declares, so a typo is not mistaken for "no access". */
    public Menu require(String key) {
        return find(key).orElseThrow(() -> new IllegalArgumentException("Unknown admin menu: " + key));
    }

    /** The menus granted per administrator (not those open to every administrator), by key. */
    public List<Menu> grantable() {
        return labels.entrySet().stream().filter(entry -> !openToEveryAdmin.contains(entry.getKey()))
                .map(entry -> new Menu(entry.getKey(), entry.getValue())).toList();
    }

    public Optional<Menu> find(String key) {
        return Optional.ofNullable(labels.get(key)).map(label -> new Menu(key, label));
    }

    public boolean openToEveryAdmin(String key) {
        return openToEveryAdmin.contains(key);
    }
}
