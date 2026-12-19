package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.host.ClientOptions;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.nio.file.Path;

public final class LaunchRequest {
	private LaunchRequest() {
	}

	public static JsonObject of(final GameProfile owner, final Path clientJar, final ClientOptions options, final int statusRadius) {
		JsonObject launch = new JsonObject();
		launch.add("owner", profile(owner));
		launch.addProperty("client_jar", clientJar.toString());
		launch.add("options", options.toJson());
		launch.addProperty("status_radius", statusRadius);
		return launch;
	}

	private static JsonObject profile(final GameProfile owner) {
		JsonArray properties = new JsonArray();
		for (Property property : owner.properties().values()) {
			JsonObject entry = new JsonObject();
			entry.addProperty("name", property.name());
			entry.addProperty("value", property.value());
			if (property.hasSignature()) {
				entry.addProperty("signature", property.signature());
			}
			properties.add(entry);
		}
		JsonObject profile = new JsonObject();
		profile.addProperty("name", owner.name());
		profile.addProperty("id", owner.id().toString());
		profile.add("properties", properties);
		return profile;
	}
}
