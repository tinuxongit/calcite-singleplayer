package com.commonpowered.calcite.singleplayer.install;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BuildManifest {
	private static final long FORMAT = 1;

	private BuildManifest() {
	}

	public static List<OfferedBuild> forTarget(final String json, final String target) throws ManifestException {
		JsonObject root;
		try {
			JsonElement parsed = JsonParser.parseString(json);
			if (!parsed.isJsonObject()) {
				throw new ManifestException("the build list is not a JSON object");
			}
			root = parsed.getAsJsonObject();
		} catch (JsonParseException e) {
			throw new ManifestException("the build list is not valid JSON", e);
		}
		long format = OfferedBuild.number(root, "format");
		if (format != FORMAT) {
			throw new ManifestException("the build list has format " + format + ", this mod reads " + FORMAT);
		}
		JsonElement builds = root.get("builds");
		if (builds == null || !builds.isJsonArray()) {
			throw new ManifestException("missing list builds");
		}
		List<OfferedBuild> offered = new ArrayList<>();
		for (JsonElement element : builds.getAsJsonArray()) {
			if (!element.isJsonObject()) {
				throw new ManifestException("a build is not a JSON object");
			}
			JsonObject build = element.getAsJsonObject();
			JsonElement file = OfferedBuild.object(build, "files").get(target);
			if (file == null) {
				continue;
			}
			if (!file.isJsonObject()) {
				throw new ManifestException("a " + target + " file is not a JSON object");
			}
			Optional<OfferedBuild> read = OfferedBuild.read(build, target, file.getAsJsonObject());
			read.ifPresent(offered::add);
		}
		return offered;
	}
}
