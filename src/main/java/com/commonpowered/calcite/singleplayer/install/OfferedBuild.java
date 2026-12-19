package com.commonpowered.calcite.singleplayer.install;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.regex.Pattern;

public record OfferedBuild(
	String minecraft,
	String release,
	String name,
	Channel channel,
	LocalDate date,
	String target,
	URI url,
	long size,
	String sha256
) {
	private static final Pattern SLUG = Pattern.compile("[0-9a-z]+(?:[.-][0-9a-z_]+)*");
	private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

	public String id() {
		return this.minecraft + "-" + this.release;
	}

	public static Optional<OfferedBuild> read(final JsonObject build, final String target, final JsonObject file) throws ManifestException {
		String minecraft = slug(build, "minecraft");
		String release = slug(build, "release");
		String name = string(build, "name");
		Optional<Channel> channel = Channel.fromManifest(string(build, "channel"));
		if (channel.isEmpty()) {
			return Optional.empty();
		}
		LocalDate date;
		try {
			date = LocalDate.parse(string(build, "date"));
		} catch (DateTimeParseException e) {
			throw new ManifestException(minecraft + " " + release + " has an unreadable date", e);
		}
		URI url = url(string(file, "url"));
		long size = number(file, "size");
		String sha256 = string(file, "sha256");
		if (size <= 0) {
			throw new ManifestException(minecraft + " " + release + " has size " + size);
		}
		if (!SHA256.matcher(sha256).matches()) {
			throw new ManifestException(minecraft + " " + release + " has an unreadable sha256");
		}
		return Optional.of(new OfferedBuild(minecraft, release, name, channel.get(), date, target, url, size, sha256));
	}

	public JsonObject toJson() {
		JsonObject file = new JsonObject();
		file.addProperty("url", this.url.toString());
		file.addProperty("size", this.size);
		file.addProperty("sha256", this.sha256);
		JsonObject build = new JsonObject();
		build.addProperty("minecraft", this.minecraft);
		build.addProperty("release", this.release);
		build.addProperty("name", this.name);
		build.addProperty("channel", this.channel.manifestName());
		build.addProperty("date", this.date.toString());
		build.addProperty("target", this.target);
		build.add("file", file);
		return build;
	}

	public static Optional<OfferedBuild> fromJson(final JsonObject build) throws ManifestException {
		return read(build, string(build, "target"), object(build, "file"));
	}

	static JsonObject object(final JsonObject parent, final String key) throws ManifestException {
		JsonElement value = parent.get(key);
		if (value == null || !value.isJsonObject()) {
			throw new ManifestException("missing object " + key);
		}
		return value.getAsJsonObject();
	}

	static String string(final JsonObject parent, final String key) throws ManifestException {
		JsonElement value = parent.get(key);
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
			throw new ManifestException("missing text " + key);
		}
		return value.getAsString();
	}

	static long number(final JsonObject parent, final String key) throws ManifestException {
		JsonElement value = parent.get(key);
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
			throw new ManifestException("missing number " + key);
		}
		JsonPrimitive primitive = value.getAsJsonPrimitive();
		try {
			return primitive.getAsBigDecimal().longValueExact();
		} catch (ArithmeticException e) {
			throw new ManifestException(key + " is not a whole number", e);
		}
	}

	private static String slug(final JsonObject parent, final String key) throws ManifestException {
		String value = string(parent, key);
		if (!SLUG.matcher(value).matches()) {
			throw new ManifestException(key + " " + value + " is not a plain name");
		}
		return value;
	}

	private static URI url(final String text) throws ManifestException {
		try {
			URI url = new URI(text);
			if (!url.isAbsolute() || !("https".equals(url.getScheme()) || "http".equals(url.getScheme()))) {
				throw new ManifestException(text + " is not a web address");
			}
			return url;
		} catch (URISyntaxException e) {
			throw new ManifestException(text + " is not a web address", e);
		}
	}
}
