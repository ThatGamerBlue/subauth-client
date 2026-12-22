package com.thatgamerblue.subauth.neoforge;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod("subauth")
public class SubAuthMod {
	public static PlayerJoinEventListener eventHandler;

	public SubAuthMod() {
		eventHandler = new PlayerJoinEventListener();
		NeoForge.EVENT_BUS.register(eventHandler);
	}
}
