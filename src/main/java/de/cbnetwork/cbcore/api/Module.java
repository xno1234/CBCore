package de.cbnetwork.cbcore.api;

/**
 * Base interface for all CBCore modules.
 * <p>
 * Each module represents a self-contained feature that can be enabled or disabled
 * independently via the modules.yml configuration. Modules follow a lifecycle
 * managed by the {@link de.cbnetwork.cbcore.managers.ModuleManager}.
 */
public interface Module {

    /**
     * Called when the module is enabled. This typically happens during plugin
     * startup or when the module is reloaded. Modules should register listeners,
     * start scheduled tasks, and initialize their state here.
     */
    void enable();

    /**
     * Called when the module is disabled. This typically happens during plugin
     * shutdown or reload. Modules should cancel tasks, unregister listeners,
     * and clean up their state here.
     */
    void disable();

    /**
     * Returns the unique name of this module.
     *
     * @return the module name (e.g. "tab", "scoreboard")
     */
    String getName();
}
