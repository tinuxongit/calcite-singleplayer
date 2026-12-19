package com.commonpowered.calcite.singleplayer.host;

import com.google.gson.JsonObject;
import net.minecraft.client.Options;

public record ClientOptions(int viewDistance, int simulationDistance, double entityDistanceScaling, boolean syncWrites) {
	public static ClientOptions of(final Options options) {
		return new ClientOptions(
			options.renderDistance().get(), options.simulationDistance().get(), options.entityDistanceScaling().get(), options.syncWrites
		);
	}

	public JsonObject toJson() {
		JsonObject json = new JsonObject();
		json.addProperty("view_distance", this.viewDistance);
		json.addProperty("simulation_distance", this.simulationDistance);
		json.addProperty("entity_distance_scaling", this.entityDistanceScaling);
		json.addProperty("sync_writes", this.syncWrites);
		return json;
	}
}
