package com.commonpowered.calcite.singleplayer.install;

import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

public final class Download {
	private static final int BUFFER_SIZE = 1 << 16;
	private static final String DIGEST = "SHA-256";

	private Download() {
	}

	public static void fetch(final BuildSource source, final OfferedBuild build, final Path destination, final DownloadProgress progress)
		throws LaunchException, InterruptedException {
		boolean verified = false;
		try {
			copyVerified(source, build, destination, progress);
			verified = true;
		} catch (IOException e) {
			if (progress.isCancelled()) {
				throw new InterruptedException("download cancelled");
			}
			throw new LaunchException("calcite.failed.download", List.of(build.name(), String.valueOf(e)), e);
		} finally {
			if (!verified) {
				deleteQuietly(destination);
			}
		}
	}

	private static void copyVerified(final BuildSource source, final OfferedBuild build, final Path destination, final DownloadProgress progress)
		throws IOException, InterruptedException, LaunchException {
		HttpResponse<InputStream> response = source.open(build.url());
		MessageDigest digest = sha256();
		long received = 0L;
		try (InputStream body = response.body(); OutputStream out = Files.newOutputStream(destination)) {
			if (!BuildSource.succeeded(response)) {
				throw new LaunchException("calcite.failed.download", List.of(build.name(), "HTTP " + response.statusCode()));
			}
			byte[] buffer = new byte[BUFFER_SIZE];
			int read;
			while ((read = body.read(buffer)) >= 0) {
				if (progress.isCancelled()) {
					throw new InterruptedException("download cancelled");
				}
				received += read;
				if (received > build.size()) {
					throw new LaunchException("calcite.failed.size", List.of(build.name()));
				}
				digest.update(buffer, 0, read);
				out.write(buffer, 0, read);
				progress.advance(received);
			}
		}
		if (received != build.size()) {
			throw new LaunchException("calcite.failed.size", List.of(build.name()));
		}
		if (!HexFormat.of().formatHex(digest.digest()).equals(build.sha256())) {
			throw new LaunchException("calcite.failed.sha256", List.of(build.name()));
		}
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance(DIGEST);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("every Java runtime has " + DIGEST, e);
		}
	}

	private static void deleteQuietly(final Path file) {
		try {
			Files.deleteIfExists(file);
		} catch (IOException e) {
			file.toFile().deleteOnExit();
		}
	}
}
