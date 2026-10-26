package io.github.mcvassago.mclog.bukkit.bridge;

import io.github.mcvassago.mclog.tools.LogTools;
import io.github.mcvassago.mclog.tools.MCAgentsToolAdapter;
import io.github.mcvassago.mclog.tools.PluginTool;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.logging.Logger;

/**
 * The binding to the running MCAgents, made by reflection.
 *
 * <p>MCLog is not compiled against MCAgents: the {@code AITool} interface, the
 * provider and its {@code AICredential} record are all looked up in the
 * MCAgents plugin's class loader when MCLog enables. Two calls are used:</p>
 *
 * <pre>
 * void MCAgentsProvider#registerTool(AITool)
 * CompletableFuture&lt;AIResponse&gt; MCAgentsProvider#sendPromptWithTools(
 *         AICredential, String, List&lt;AITool&gt;, BiFunction)
 * </pre>
 *
 * <p>The second runs MCLog's own agent as the server, on exactly the tools
 * MCLog hands it, without MCAgents' category selection.</p>
 */
public final class MCAgentsBridge {

    /**
     * The plugin name to look for on the running server.
     */
    public static final String PLUGIN_NAME = "MCAgents";

    /**
     * The caller type MCAgents gives anything acting as the server.
     */
    public static final String SERVER_TYPE = "server";

    /**
     * The id MCAgents gives the server caller.
     */
    public static final String SERVER_ID = UUID.nameUUIDFromBytes("mcagents:server".getBytes()).toString();

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * The running MCAgents plugin; null until bound.
     */
    private Plugin plugin;

    /**
     * The provider every call goes through; null until bound.
     */
    private Object provider;

    /**
     * MCAgents' {@code AITool} interface; null until bound.
     */
    private Class<?> toolInterface;

    /**
     * {@code AICredential}'s constructor; null until bound.
     */
    private Constructor<?> credential;

    /**
     * {@code sendPromptWithTools(AICredential, String, List, BiFunction)};
     * null until bound.
     */
    private Method promptWithTools;

    /**
     * Builds an unbound bridge.
     *
     * @param logger The plugin logger.
     */
    public MCAgentsBridge(Logger logger) {
        this.logger = logger;
    }

    /**
     * Binds to the running MCAgents.
     *
     * @return True when every call MCLog needs was found.
     */
    public boolean bind() {
        Plugin found = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        if (found == null || !found.isEnabled()) {
            this.logger.warning(PLUGIN_NAME + " is not running; MCLog cannot run its agent.");
            return false;
        }
        try {
            Object resolved = found.getClass().getMethod("getProvider").invoke(found);
            if (resolved == null) {
                this.logger.warning(PLUGIN_NAME + " exposes no provider; MCLog cannot run its agent.");
                return false;
            }
            ClassLoader loader = found.getClass().getClassLoader();
            Class<?> tool = MCAgentsToolAdapter.loadToolInterface(loader);
            Class<?> credentialType = Class.forName(resolved.getClass().getName() + "$AICredential", false,
                    resolved.getClass().getClassLoader());
            this.credential = credentialType.getConstructor(String.class, String.class, String.class, String.class);
            this.promptWithTools = resolved.getClass().getMethod("sendPromptWithTools", credentialType, String.class,
                    List.class, BiFunction.class);
            this.toolInterface = tool;
            this.plugin = found;
            this.provider = resolved;
            this.logger.info("Bound to " + PLUGIN_NAME + " " + found.getDescription().getVersion() + ".");
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            this.provider = null;
            this.logger.warning("Could not bind to " + PLUGIN_NAME + ": " + e + ". MCLog cannot run its agent.");
            return false;
        }
    }

    /**
     * Reports whether the agent can be prompted.
     *
     * @return True once bound and while MCAgents is enabled.
     */
    public boolean isAvailable() {
        return this.provider != null && this.plugin.isEnabled();
    }

    /**
     * Registers tools with MCAgents for every agent to use.
     *
     * @param tools The tools.
     * @return The names handed to MCAgents; empty when none were.
     */
    public List<String> register(List<PluginTool> tools) {
        if (!isAvailable()) {
            return List.of();
        }
        try {
            Method registerTool = this.provider.getClass().getMethod("registerTool", this.toolInterface);
            try {
                this.provider.getClass().getMethod("registerCategory", String.class, String.class)
                        .invoke(this.provider, LogTools.CATEGORY_ID, LogTools.CATEGORY_DESCRIPTION);
            } catch (NoSuchMethodException e) {
                // An older MCAgents files the tools under the categories it knows.
            }
            List<String> names = new ArrayList<>(tools.size());
            for (PluginTool tool : tools) {
                registerTool.invoke(this.provider, MCAgentsToolAdapter.create(this.toolInterface, tool));
                names.add(tool.getName());
            }
            this.logger.info("Registered " + names.size() + " AI tool(s) with " + PLUGIN_NAME + ": "
                    + String.join(", ", names) + ".");
            return List.copyOf(names);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Throwable cause = (e.getCause() == null) ? e : e.getCause();
            this.logger.warning("Could not register MCLog's AI tools with " + PLUGIN_NAME + ": " + cause + ".");
            return List.of();
        }
    }

    /**
     * Prompts MCLog's agent as the server, on exactly the tools given.
     *
     * @param model  The OpenRouter model.
     * @param token  The OpenRouter API key.
     * @param prompt The prompt.
     * @param tools  The tools the agent may call.
     * @return A future completing with the agent's final answer.
     */
    public CompletableFuture<String> prompt(String model, String token, String prompt, List<PluginTool> tools) {
        if (!isAvailable()) {
            return CompletableFuture.failedFuture(new IllegalStateException(PLUGIN_NAME + " is not available."));
        }
        try {
            List<Object> proxies = new ArrayList<>(tools.size());
            for (PluginTool tool : tools) {
                proxies.add(MCAgentsToolAdapter.create(this.toolInterface, tool));
            }
            Object credentialValue = this.credential.newInstance(SERVER_TYPE, SERVER_ID, model, token);
            Object answer = this.promptWithTools.invoke(this.provider, credentialValue, prompt, proxies, null);
            if (!(answer instanceof CompletableFuture<?> future)) {
                return CompletableFuture.failedFuture(new IllegalStateException(PLUGIN_NAME + " returned no reply."));
            }
            return future.thenApply(MCAgentsBridge::content);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Throwable cause = (e.getCause() == null) ? e : e.getCause();
            return CompletableFuture.failedFuture(cause);
        }
    }

    /**
     * Reads {@code AIResponse#content()}.
     *
     * @param response The response.
     * @return The content, blank when it has none.
     */
    private static String content(Object response) {
        if (response == null) {
            return "";
        }
        try {
            Object value = response.getClass().getMethod("content").invoke(response);
            return (value == null) ? "" : value.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }
}
