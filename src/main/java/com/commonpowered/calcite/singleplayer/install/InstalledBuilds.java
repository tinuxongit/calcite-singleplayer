package com.commonpowered.calcite.singleplayer.install;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class InstalledBuilds {
	private static final String METADATA = "build.json";
	private static final String DOWNLOAD_PREFIX = ".download-";
	private static final String DOWNLOAD_SUFFIX = ".part";
	private static final String STAGING_PREFIX = ".install-";
	private static final String EXECUTABLE_PERMISSIONS = "rwxr-xr-x";
	private static final Comparator<Installed> NEWEST_LAST = Comparator.comparing((Installed installed) -> installed.build().date())
		.thenComparing(Installed::installedAt);
	private final Path directory;

	private record Installed(OfferedBuild build, Path folder, Path executable, FileTime installedAt) {
	}

	public InstalledBuilds(final Path directory) {
		this.directory = directory;
	}

	public Path directory() {
		return this.directory;
	}

	public Optional<Path> find(final OfferedBuild build) throws IOException {
		return this.read(this.directory.resolve(build.id()))
			.filter(installed -> installed.build().target().equals(build.target()) && installed.build().sha256().equals(build.sha256()))
			.map(Installed::executable);
	}

	public Optional<Path> newest(final String minecraft, final String target) throws IOException {
		return this.all().stream()
			.filter(installed -> installed.build().minecraft().equals(minecraft) && installed.build().target().equals(target))
			.max(NEWEST_LAST)
			.map(Installed::executable);
	}

	public Path temporaryFile() throws IOException {
		Files.createDirectories(this.directory);
		return Files.createTempFile(this.directory, DOWNLOAD_PREFIX, DOWNLOAD_SUFFIX);
	}

	public Path install(final OfferedBuild build, final Path verified) throws IOException {
		Path staging = Files.createTempDirectory(this.directory, STAGING_PREFIX);
		try {
			Path executable = staging.resolve(Platform.executableName(build.target()));
			Files.move(verified, executable);
			markExecutable(executable);
			Files.writeString(staging.resolve(METADATA), build.toJson().toString(), StandardCharsets.UTF_8);
			Path folder = this.directory.resolve(build.id());
			if (Files.exists(folder)) {
				deleteTree(folder);
			}
			Files.move(staging, folder, StandardCopyOption.ATOMIC_MOVE);
			return folder.resolve(executable.getFileName());
		} catch (IOException e) {
			try {
				deleteTree(staging);
			} catch (IOException cleanup) {
				e.addSuppressed(cleanup);
			}
			throw e;
		}
	}

	public List<Path> removeOthers(final OfferedBuild kept) throws IOException {
		List<Path> removable = new ArrayList<>();
		for (Installed installed : this.all()) {
			OfferedBuild build = installed.build();
			if (build.minecraft().equals(kept.minecraft()) && build.target().equals(kept.target()) && !build.id().equals(kept.id())) {
				removable.add(installed.folder());
			}
		}
		try (Stream<Path> entries = Files.list(this.directory)) {
			entries.filter(InstalledBuilds::isLeftover).forEach(removable::add);
		}
		List<Path> failed = new ArrayList<>();
		for (Path path : removable) {
			try {
				deleteTree(path);
			} catch (IOException e) {
				failed.add(path);
			}
		}
		return failed;
	}

	private List<Installed> all() throws IOException {
		if (!Files.isDirectory(this.directory)) {
			return List.of();
		}
		List<Installed> found = new ArrayList<>();
		try (Stream<Path> entries = Files.list(this.directory)) {
			for (Path folder : entries.filter(Files::isDirectory).filter(path -> !path.getFileName().toString().startsWith(".")).toList()) {
				this.read(folder).ifPresent(found::add);
			}
		}
		return found;
	}

	private Optional<Installed> read(final Path folder) throws IOException {
		Path metadata = folder.resolve(METADATA);
		String text;
		try {
			text = Files.readString(metadata, StandardCharsets.UTF_8);
		} catch (NoSuchFileException e) {
			return Optional.empty();
		}
		Optional<OfferedBuild> build;
		try {
			JsonElement parsed = JsonParser.parseString(text);
			build = parsed.isJsonObject() ? OfferedBuild.fromJson(parsed.getAsJsonObject()) : Optional.empty();
		} catch (JsonParseException | ManifestException e) {
			return Optional.empty();
		}
		if (build.isEmpty() || !folder.getFileName().toString().equals(build.get().id())) {
			return Optional.empty();
		}
		Path executable = folder.resolve(Platform.executableName(build.get().target()));
		if (!Files.isRegularFile(executable) || Files.size(executable) != build.get().size()) {
			return Optional.empty();
		}
		return Optional.of(new Installed(build.get(), folder, executable, Files.getLastModifiedTime(metadata)));
	}

	private static boolean isLeftover(final Path path) {
		String name = path.getFileName().toString();
		return name.startsWith(STAGING_PREFIX) || name.startsWith(DOWNLOAD_PREFIX) && name.endsWith(DOWNLOAD_SUFFIX);
	}

	private static void markExecutable(final Path file) throws IOException {
		PosixFileAttributeView view = Files.getFileAttributeView(file, PosixFileAttributeView.class);
		if (view != null) {
			view.setPermissions(PosixFilePermissions.fromString(EXECUTABLE_PERMISSIONS));
		}
	}

	private static void deleteTree(final Path root) throws IOException {
		List<Path> paths;
		try (Stream<Path> walk = Files.walk(root)) {
			paths = walk.sorted(Comparator.reverseOrder()).toList();
		}
		for (Path path : paths) {
			Files.deleteIfExists(path);
		}
	}
}
