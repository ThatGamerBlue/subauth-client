package com.thatgamerblue.subauth.neoforge;

import com.google.gson.Gson;
import com.thatgamerblue.subauth.core.WhitelistManager;
import com.thatgamerblue.subauth.neoforge.impl.ConfigWrapper;
import com.thatgamerblue.subauth.neoforge.impl.LogWrapper;
import com.thatgamerblue.subauth.neoforge.impl.PlayerWrapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

public class PlayerJoinEventListener {
	private static final Path CONFIG_FILE = FMLPaths.CONFIGDIR.get().resolve("subauth.json");
	private static final Gson GSON = new Gson();
	private final WhitelistManager whitelistManager;
	private ConfigWrapper config;

	public PlayerJoinEventListener() {
		loadConfig();
		this.whitelistManager = new WhitelistManager(config, new LogWrapper());

		whitelistManager.checkConfiguredConnect();
	}

	public Component checkWhitelistHook(PlayerList list, NameAndId player) {
		PlayerWrapper playerWrapper = new PlayerWrapper(list, player);
		if (!whitelistManager.isAllowedToJoin(playerWrapper)) {
			return Component.literal(config.getDisallowMessage());
		}
		return null;
	}

	@SubscribeEvent
	public void onPlayerJoined(PlayerEvent.PlayerLoggedInEvent event) {
		ServerPlayer player = (ServerPlayer) event.getEntity();
		PlayerWrapper playerWrapper = new PlayerWrapper(player.server.getPlayerList(), player.nameAndId());
		if (whitelistManager.shouldSendNotConfiguredMessage(playerWrapper)) {
			Component message = Component.literal("[SubAuth] SubAuth has not been properly configured, and will not allow users to join! Please check the config file.").withStyle(ChatFormatting.DARK_RED);
			player.sendSystemMessage(message);
		}
	}

	@SubscribeEvent
	public void onServerStopped(ServerStoppedEvent event) {
		whitelistManager.shutdown();
	}

	private void loadConfig() {
		if (!Files.exists(CONFIG_FILE)) {
			try (InputStream is = getClass().getResourceAsStream("/subauth.json")) {
				Files.copy(is, CONFIG_FILE, StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ex) {
				throw new RuntimeException("Failed to load default config file!", ex);
			}
		}

		String configContents;
		try {
			configContents = Files.readString(CONFIG_FILE);
		} catch (IOException ex) {
			throw new RuntimeException("Failed to read config file from disk!", ex);
		}
		this.config = GSON.fromJson(configContents, ConfigWrapper.class);
	}
}
