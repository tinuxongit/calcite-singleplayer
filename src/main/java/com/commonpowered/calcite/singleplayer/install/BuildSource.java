package com.commonpowered.calcite.singleplayer.install;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import org.jspecify.annotations.Nullable;

public final class BuildSource {
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
	private static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(30);
	private static final int OK = 200;
	private final HttpClient client;
	private final String userAgent;
	private @Nullable CompletableFuture<String> manifest;

	public BuildSource(final String userAgent) {
		this.client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).followRedirects(HttpClient.Redirect.NORMAL).build();
		this.userAgent = userAgent;
	}

	public String manifest(final URI url) throws ManifestException, InterruptedException {
		CompletableFuture<String> pending;
		synchronized (this) {
			if (this.manifest == null) {
				this.manifest = this.fetchManifest(url);
			}
			pending = this.manifest;
		}
		try {
			return pending.get();
		} catch (ExecutionException e) {
			Throwable cause = e.getCause();
			if (cause instanceof ManifestException manifestFailure) {
				throw manifestFailure;
			}
			throw new ManifestException(String.valueOf(cause), cause);
		}
	}

	HttpResponse<InputStream> open(final URI url) throws IOException, InterruptedException {
		return this.client.send(this.request(url), HttpResponse.BodyHandlers.ofInputStream());
	}

	static boolean succeeded(final HttpResponse<?> response) {
		return response.statusCode() == OK;
	}

	private CompletableFuture<String> fetchManifest(final URI url) {
		return this.client.sendAsync(this.request(url), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(response -> {
			if (!succeeded(response)) {
				throw new CompletionException(new ManifestException(url + " answered HTTP " + response.statusCode()));
			}
			return response.body();
		});
	}

	private HttpRequest request(final URI url) {
		return HttpRequest.newBuilder(url).timeout(RESPONSE_TIMEOUT).header("User-Agent", this.userAgent).GET().build();
	}
}
