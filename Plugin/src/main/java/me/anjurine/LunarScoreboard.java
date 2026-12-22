package me.anjurine;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;

import java.nio.charset.StandardCharsets;
import java.util.Set;

final class LunarScoreboard implements org.bukkit.event.Listener {
    private static final String JSON_CHANNEL = "apollo:json";
    private static final Set<String> CHANNELS = Set.of("lunar:apollo", JSON_CHANNEL);
    private static final byte[] DISABLE = scoreboardOverride(false);
    private static final byte[] RESET = scoreboardOverride(null);

    private final Plugin plugin;

    LunarScoreboard(Plugin plugin) {
        this.plugin = plugin;
    }

    void register() {
        Messenger messenger = Bukkit.getMessenger();
        for (String channel : CHANNELS) {
            messenger.registerIncomingPluginChannel(plugin, channel, (name, player, data) -> {});
        }
        messenger.registerOutgoingPluginChannel(plugin, JSON_CHANNEL);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getOnlinePlayers().forEach(player -> send(player, DISABLE));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Modern clients can register channels during the configuration phase.
        send(event.getPlayer(), DISABLE);
    }

    @EventHandler
    public void onRegisterChannel(PlayerRegisterChannelEvent event) {
        if (CHANNELS.contains(event.getChannel())) {
            send(event.getPlayer(), DISABLE);
        }
    }

    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        // Apollo resets on disconnect. For a live disable, send the reset before
        // Paper marks the plugin disabled and rejects outgoing plugin messages.
        if (event.getPlugin() == plugin) {
            Bukkit.getOnlinePlayers().forEach(player -> send(player, RESET));
        }
    }

    private void send(Player player, byte[] message) {
        // Paper silently drops messages until the client registers apollo:json.
        if (player.getListeningPluginChannels().containsAll(CHANNELS)) {
            player.sendPluginMessage(plugin, JSON_CHANNEL, message);
        }
    }

    private static byte[] scoreboardOverride(Boolean enabled) {
        // JSON null removes the override, preserving a player's own disabled setting.
        return """
                {
                  "@type": "type.googleapis.com/lunarclient.apollo.configurable.v1.OverrideConfigurableSettingsMessage",
                  "configurable_settings": [{
                    "apollo_module": "mod_setting",
                    "enable": true,
                    "properties": {"scoreboard.enabled": %s}
                  }]
                }
                """.formatted(enabled).getBytes(StandardCharsets.UTF_8);
    }
}
