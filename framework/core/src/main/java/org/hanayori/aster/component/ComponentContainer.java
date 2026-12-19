package org.hanayori.aster.component;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.Aster;
import org.hanayori.aster.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Level;

/**
 * Creates, injects and owns a plugin's components. Each plugin's container falls back to Aster's for types it
 * doesn't define.
 */
public final class ComponentContainer {

    private static final List<Class<? extends java.lang.annotation.Annotation>> SCANNED =
        List.of(Service.class, Bean.class, Singleton.class, Factory.class, Configuration.class);

    @Getter
    private final Plugin plugin;
    private final @Nullable ComponentContainer parent;
    private final List<Definition> definitions;
    private final List<Class<?>> staticTargets;
    private final List<Definition> created = new ArrayList<>();
    private final Set<Definition> creating = new HashSet<>();
    // Folia and Canvas enable plugins on the server thread, before the global region exists
    private final Thread enablingThread = Thread.currentThread();
    private boolean started;

    /**
     * Scans the plugin's package for components. Nothing is created until {@link #start()}.
     *
     * @param plugin the owning plugin
     * @param parent the container to fall back to, or {@code null} for Aster's own
     */
    public ComponentContainer(@NotNull Plugin plugin, @Nullable ComponentContainer parent) {
        this(plugin, parent, parent == null ? scan(plugin, Aster.class, plugin.getClass()) : scan(plugin, plugin.getClass()));
    }

    // plugin is null only in tests
    ComponentContainer(Plugin plugin, @Nullable ComponentContainer parent, List<Class<?>> types) {
        this(plugin, parent, new ScanResult(
            types.stream().filter(type -> SCANNED.stream().anyMatch(type::isAnnotationPresent)).toList(),
            types.stream().filter(ComponentContainer::hasStaticInject).toList()));
    }

    private ComponentContainer(Plugin plugin, @Nullable ComponentContainer parent, ScanResult scanned) {
        this.plugin = plugin;
        this.parent = parent;
        this.definitions = definitions(scanned.components());
        this.staticTargets = scanned.staticTargets();
    }

    /**
     * @param type the requested type
     * @param <T>  the requested type
     * @return the component assignable to {@code type}, creating it if needed (only on the main thread)
     * @throws IllegalStateException if there is none, several without one {@link Primary}, or it cannot be created
     */
    public <T> @NotNull T get(@NotNull Class<T> type) {
        return this.get(type, null);
    }

    /**
     * Like {@link #get(Class)}, restricted to the component of the given name.
     *
     * @param type the requested type
     * @param name the {@link Qualifier} of the component, or {@code null} for any
     * @param <T>  the requested type
     * @return the matching component
     */
    public synchronized <T> @NotNull T get(@NotNull Class<T> type, @Nullable String name) {
        return this.find(type, name).orElseThrow(() ->
            new IllegalStateException("No component of type " + type.getName() + (name == null ? "" : " named " + name)));
    }

    /**
     * Like {@link #get(Class, String)}, but empty instead of throwing when there is no such component, such as one
     * skipped by {@link PluginDepend}.
     *
     * @param type the requested type
     * @param name the {@link Qualifier} of the component, or {@code null} for any
     * @param <T>  the requested type
     * @return the matching component, if any
     */
    public synchronized <T> @NotNull Optional<T> find(@NotNull Class<T> type, @Nullable String name) {
        if (name == null) {
            if (type.isInstance(this.plugin)) {
                return Optional.of(type.cast(this.plugin));
            }
            if (type == ComponentContainer.class) {
                return Optional.of(type.cast(this));
            }
        }

        Definition definition = this.definition(type, name);
        if (definition != null) {
            return Optional.of(type.cast(this.instance(definition)));
        }
        return this.parent == null ? Optional.empty() : this.parent.find(type, name);
    }

    /**
     * @param type the requested type
     * @param <T>  the requested type
     * @return every created component assignable to {@code type}, Aster's first
     */
    public synchronized <T> @NotNull List<T> getAll(@NotNull Class<T> type) {
        List<T> result = this.parent == null ? new ArrayList<>() : this.parent.getAll(type);
        for (Definition definition : this.definitions) {
            if (type.isInstance(definition.instance)) {
                result.add(type.cast(definition.instance));
            }
        }
        return result;
    }

    /**
     * Like {@link #getAll(Class)}, but first creates every singleton of {@code type} not created yet, skipping ones
     * mid-creation.
     *
     * @param type the requested type
     * @param <T>  the requested type
     * @return every component assignable to {@code type}
     */
    public synchronized <T> @NotNull List<T> createAll(@NotNull Class<T> type) {
        if (this.parent != null) {
            this.parent.createAll(type);
        }
        for (Definition definition : this.definitions) {
            if (!definition.factory && definition.instance == null && type.isAssignableFrom(definition.type)
                && !this.creating.contains(definition)) {
                this.create(definition);
            }
        }
        return this.getAll(type);
    }

    /**
     * Creates every {@link Service}, injects the plugin, then processes and sets up every component created so far.
     */
    public synchronized void start() {
        for (Definition definition : this.definitions) {
            if (definition.eager && definition.instance == null) {
                this.create(definition);
            }
        }
        if (this.plugin != null) {
            this.injectFields(this.plugin);
        }
        for (Class<?> target : this.staticTargets) {
            this.injectStaticFields(target);
        }

        List<Object> instances = this.created.stream().map(definition -> definition.instance).toList();
        if (this.plugin != null) {
            this.plugin.getLogger().fine(() -> "Component creation order: " + this.created);
        }
        // components created from here on are processed and set up as they are created
        this.started = true;
        instances.forEach(this::process);
        instances.forEach(instance -> lifecycle(instance, PostInit.class));
    }

    /**
     * Destroys and tears down every created component in reverse creation order, and unregisters listeners.
     */
    public synchronized void stop() {
        List<Definition> created = new ArrayList<>(this.created);
        Collections.reverse(created);

        List<ComponentProcessor> processors = this.getAll(ComponentProcessor.class);
        for (Definition definition : created) {
            Object instance = definition.instance;
            try {
                lifecycle(instance, PreDestroy.class);
                for (ComponentProcessor processor : processors) {
                    processor.destroy(this, instance);
                }
            } catch (RuntimeException e) {
                this.plugin.getLogger().log(Level.SEVERE, "Failed to destroy component " + instance.getClass().getName(), e);
            }
            if (instance instanceof Listener listener) {
                HandlerList.unregisterAll(listener);
            }
            try {
                lifecycle(instance, PostDestroy.class);
            } catch (RuntimeException e) {
                this.plugin.getLogger().log(Level.SEVERE, "Failed to destroy component " + instance.getClass().getName(), e);
            }
        }

        for (Class<?> target : this.staticTargets) {
            clearStaticFields(target);
        }
        this.created.forEach(definition -> definition.instance = null);
        this.created.clear();
        this.started = false;
    }

    /**
     * Fills the {@code @Inject} fields of an object Aster didn't create (one made with {@code new}). Without a
     * container at hand, use {@link org.hanayori.aster.Aster#inject(Object)}.
     *
     * @param instance the object to inject
     * @param <T>      the object type
     * @return {@code instance}
     */
    public synchronized <T> @NotNull T injectFields(@NotNull T instance) {
        for (Class<?> current = instance.getClass(); current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !field.isAnnotationPresent(Inject.class)) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    field.set(instance, this.get(field.getType(), qualifier(field)));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException("Failed to inject " + field, e);
                }
            }
        }
        return instance;
    }

    /**
     * Fills the static {@code @Inject} fields declared on {@code type}. Without a container at hand, use
     * {@link org.hanayori.aster.Aster#inject(Class)}.
     *
     * @param type the class whose static {@code @Inject} fields to fill
     */
    public synchronized void injectStaticFields(@NotNull Class<?> type) {
        for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || !field.isAnnotationPresent(Inject.class)) {
                continue;
            }
            try {
                field.setAccessible(true);
                field.set(null, this.get(field.getType(), qualifier(field)));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Failed to inject " + field, e);
            }
        }
    }

    private static void clearStaticFields(Class<?> type) {
        for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || !field.isAnnotationPresent(Inject.class)) {
                continue;
            }
            try {
                field.setAccessible(true);
                field.set(null, null);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Failed to clear " + field, e);
            }
        }
    }

    private @Nullable Definition definition(Class<?> type, @Nullable String name) {
        List<Definition> found = this.definitions.stream().filter(definition -> definition.matches(type, name)).toList();
        if (found.size() <= 1) {
            return found.isEmpty() ? null : found.getFirst();
        }

        List<Definition> primary = found.stream().filter(definition -> definition.primary).toList();
        if (primary.size() == 1) {
            return primary.getFirst();
        }
        throw new IllegalStateException("Multiple components of type " + type.getName() + ": " + found);
    }

    private Object instance(Definition definition) {
        return definition.instance != null ? definition.instance : this.create(definition);
    }

    private Object create(Definition definition) {
        // @PostInit and listener registration must not run on an async or region thread
        if (this.plugin != null && !definition.factory && !Bukkit.isGlobalTickThread()
            && Thread.currentThread() != this.enablingThread) {
            throw new IllegalStateException("Component " + definition + " must be created on the main thread, "
                + "get it there first or make it a @Service");
        }
        if (!this.creating.add(definition)) {
            throw new IllegalStateException("Circular dependency on component " + definition);
        }

        try {
            Object instance;
            if (definition.method == null) {
                DependsOn dependsOn = definition.type.getAnnotation(DependsOn.class);
                if (dependsOn != null) {
                    for (Class<?> dependency : dependsOn.value()) {
                        this.get(dependency);
                    }
                }

                Constructor<?> constructor = constructor(definition.type);
                constructor.setAccessible(true);
                instance = constructor.newInstance(this.arguments(constructor.getParameters()));
                if (!definition.factory) {
                    // published before field injection so circular @Inject fields resolve to it
                    definition.instance = instance;
                }
                this.injectFields(instance);
            } else {
                Method method = definition.method;
                Object owner = Modifier.isStatic(method.getModifiers()) ? null : this.instance(definition.owner);
                method.setAccessible(true);
                instance = method.invoke(owner, this.arguments(method.getParameters()));
                if (instance == null) {
                    throw new IllegalStateException(method + " returned null");
                }
            }

            if (definition.factory) {
                return instance;
            }

            definition.instance = instance;
            this.created.add(definition);
            lifecycle(instance, PreInit.class);
            for (ComponentProcessor processor : this.createAll(ComponentProcessor.class)) {
                processor.init(this, instance);
            }
            if (this.started) {
                this.process(instance);
                lifecycle(instance, PostInit.class);
            }
            return instance;
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Failed to create component " + definition, e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to create component " + definition, e);
        } finally {
            this.creating.remove(definition);
            if (!this.created.contains(definition)) {
                definition.instance = null;
            }
        }
    }

    private Object[] arguments(Parameter[] parameters) {
        Object[] arguments = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            arguments[i] = this.get(parameters[i].getType(), qualifier(parameters[i]));
        }
        return arguments;
    }


    private void process(Object instance) {
        if (instance instanceof Listener listener) {
            this.plugin.getServer().getPluginManager().registerEvents(listener, this.plugin);
        }
        for (ComponentProcessor processor : this.getAll(ComponentProcessor.class)) {
            processor.process(this, instance);
        }
    }

    // runs every no-argument method annotated with annotation, superclass methods first, overrides once
    private static void lifecycle(Object instance, Class<? extends Annotation> annotation) {
        List<Method> methods = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Class<?> current = instance.getClass(); current != null && current != Object.class; current = current.getSuperclass()) {
            List<Method> declared = new ArrayList<>();
            for (Method method : current.getDeclaredMethods()) {
                if (method.isAnnotationPresent(annotation)
                    && (Modifier.isPrivate(method.getModifiers()) || seen.add(method.getName() + Arrays.toString(method.getParameterTypes())))) {
                    declared.add(method);
                }
            }
            methods.addAll(0, declared);
        }

        for (Method method : methods) {
            if (method.getParameterCount() != 0) {
                throw new IllegalStateException("@" + annotation.getSimpleName() + " method " + method + " must take no arguments");
            }
            try {
                method.setAccessible(true);
                method.invoke(instance);
            } catch (InvocationTargetException e) {
                throw new IllegalStateException("@" + annotation.getSimpleName() + " method " + method + " failed", e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Failed to call " + method, e);
            }
        }
    }

    private static Constructor<?> constructor(Class<?> type) throws NoSuchMethodException {
        Constructor<?>[] constructors = type.getDeclaredConstructors();
        return constructors.length == 1 ? constructors[0] : type.getDeclaredConstructor();
    }

    private static @Nullable String qualifier(AnnotatedElement element) {
        Qualifier qualifier = element.getAnnotation(Qualifier.class);
        return qualifier == null ? null : qualifier.value();
    }

    private static List<Definition> definitions(List<Class<?>> types) {
        List<Definition> definitions = new ArrayList<>();
        for (Class<?> type : types) {
            Definition definition = definition(type, type, null, null);
            definitions.add(definition);
            if (!type.isAnnotationPresent(Configuration.class)) {
                continue;
            }

            List<Method> methods = new ArrayList<>(List.of(type.getDeclaredMethods()));
            methods.sort(Comparator.comparing(Method::getName));
            for (Method method : methods) {
                if (method.isAnnotationPresent(Bean.class) || method.isAnnotationPresent(Singleton.class) || method.isAnnotationPresent(Factory.class)) {
                    definitions.add(definition(method, method.getReturnType(), method, definition));
                }
            }
        }
        return List.copyOf(definitions);
    }

    private static Definition definition(AnnotatedElement element, Class<?> type, @Nullable Method method, @Nullable Definition owner) {
        Singleton singleton = element.getAnnotation(Singleton.class);
        Factory factory = element.getAnnotation(Factory.class);
        Class<?>[] binds = singleton != null ? singleton.binds() : factory != null ? factory.binds() : new Class<?>[0];
        return new Definition(type, binds, qualifier(element), element.isAnnotationPresent(Primary.class),
            element.isAnnotationPresent(Service.class), factory != null, method, owner);
    }

    private record ScanResult(List<Class<?>> components, List<Class<?>> staticTargets) {
    }

    /**
     * @return the component classes and classes with static {@code @Inject} fields in the package of each anchor and
     * below, in its jar, anchor by anchor, minus those whose {@link PluginDepend} plugins are not enabled
     */
    private static ScanResult scan(JavaPlugin plugin, Class<?>... anchors) {
        Set<Class<?>> components = new LinkedHashSet<>();
        Set<Class<?>> staticTargets = new LinkedHashSet<>();
        for (Class<?> anchor : anchors) {
            String prefix = anchor.getPackageName().replace('.', '/') + "/";

            List<Class<?>> foundComponents = new ArrayList<>();
            List<Class<?>> foundStatic = new ArrayList<>();
            try (JarFile jar = new JarFile(new File(anchor.getProtectionDomain().getCodeSource().getLocation().toURI()))) {
                for (JarEntry entry : Collections.list(jar.entries())) {
                    String name = entry.getName();
                    if (!name.startsWith(prefix) || !name.endsWith(".class") || name.endsWith("module-info.class")) {
                        continue;
                    }

                    Class<?> type;
                    try {
                        type = Class.forName(name.substring(0, name.length() - 6).replace('/', '.'), false, anchor.getClassLoader());
                    } catch (ClassNotFoundException | LinkageError e) {
                        continue;
                    }

                    if (type.isInterface() || !dependsMet(plugin, type)) {
                        continue;
                    }
                    if (!Modifier.isAbstract(type.getModifiers()) && SCANNED.stream().anyMatch(type::isAnnotationPresent)) {
                        foundComponents.add(type);
                    }
                    if (hasStaticInject(type)) {
                        foundStatic.add(type);
                    }
                }
            } catch (Exception e) {
                throw new IllegalStateException("Failed to scan components of " + plugin.getName(), e);
            }

            foundComponents.sort(Comparator.comparing(Class::getName));
            foundStatic.sort(Comparator.comparing(Class::getName));
            components.addAll(foundComponents);
            staticTargets.addAll(foundStatic);
        }
        return new ScanResult(List.copyOf(components), List.copyOf(staticTargets));
    }

    private static boolean hasStaticInject(Class<?> type) {
        try {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) && field.isAnnotationPresent(Inject.class)) {
                    return true;
                }
            }
            return false;
        } catch (LinkageError e) {
            return false;
        }
    }

    private static boolean dependsMet(JavaPlugin plugin, Class<?> type) {
        PluginDepend depend = type.getAnnotation(PluginDepend.class);
        if (depend == null) {
            return true;
        }
        for (String name : depend.plugins()) {
            if (!plugin.getServer().getPluginManager().isPluginEnabled(name)) {
                return false;
            }
        }
        return true;
    }

    private static final class Definition {

        private final Class<?> type;
        private final Class<?>[] binds;
        private final @Nullable String name;
        private final boolean primary;
        private final boolean eager;
        private final boolean factory;
        private final @Nullable Method method;
        private final @Nullable Definition owner;
        private @Nullable Object instance;

        private Definition(Class<?> type, Class<?>[] binds, @Nullable String name, boolean primary, boolean eager,
                           boolean factory, @Nullable Method method, @Nullable Definition owner) {
            this.type = type;
            this.binds = binds;
            this.name = name;
            this.primary = primary;
            this.eager = eager;
            this.factory = factory;
            this.method = method;
            this.owner = owner;
        }

        private boolean matches(Class<?> requested, @Nullable String name) {
            if (name != null && !name.equals(this.name)) {
                return false;
            }
            if (this.binds.length == 0) {
                return requested.isAssignableFrom(this.type);
            }
            for (Class<?> bind : this.binds) {
                if (bind == requested) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public String toString() {
            return this.method != null ? this.method.toString() : this.type.getName();
        }
    }
}
