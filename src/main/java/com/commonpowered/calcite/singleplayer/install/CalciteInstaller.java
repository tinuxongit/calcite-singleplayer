package com.commonpowered.calcite.singleplayer.install;

import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CalciteInstaller {
	private static final Logger LOGGER = LoggerFactory.getLogger(CalciteInstaller.class);
	private final BuildSource source;
	private final InstalledBuilds installed;
	private final URI manifestUrl;
	private final String minecraft;
	private final Path configFile;

	public CalciteInstaller(final BuildSource source, final InstalledBuilds installed, final URI manifestUrl, final String minecraft, final Path configFile) {
		this.source = source;
		this.installed = installed;
		this.manifestUrl = manifestUrl;
		this.minecraft = minecraft;
		this.configFile = configFile;
	}

	public Path resolve(final DownloadProgress progress) throws LaunchException, InterruptedException {
		Optional<String> currentTarget = Platform.currentTarget();
		if (currentTarget.isEmpty()) {
			throw new LaunchException("calcite.failed.platform", List.of(Platform.describe(), this.configFile.toString()));
		}
		String target = currentTarget.get();
		List<OfferedBuild> offered;
		try {
			offered = BuildManifest.forTarget(this.source.manifest(this.manifestUrl), target);
		} catch (ManifestException e) {
			LOGGER.warn("Could not read the Calcite build list at {}, so the newest installed build runs", this.manifestUrl, e);
			return this.newestInstalled(target, new LaunchException("calcite.failed.offline", List.of(this.minecraft, String.valueOf(e.getMessage())), e));
		}
		Optional<OfferedBuild> chosen = BuildChoice.newest(offered, this.minecraft);
		if (chosen.isEmpty()) {
			LOGGER.warn("The Calcite build list at {} has no build for Minecraft {} on {}, so the newest installed build runs", this.manifestUrl, this.minecraft, target);
			return this.newestInstalled(target, new LaunchException("calcite.failed.unavailable", List.of(this.minecraft, target)));
		}
		OfferedBuild build = chosen.get();
		try {
			Optional<Path> present = this.installed.find(build);
			if (present.isPresent()) {
				return present.get();
			}
			progress.begin(build);
			Path temporary = this.installed.temporaryFile();
			Download.fetch(this.source, build, temporary, progress);
			Path executable = this.installed.install(build, temporary);
			LOGGER.info("Installed {} for Minecraft {} at {}", build.name(), build.minecraft(), executable);
			for (Path left : this.installed.removeOthers(build)) {
				LOGGER.warn("Could not remove the old Calcite build at {}", left);
			}
			return executable;
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.install", List.of(this.installed.directory().toString(), String.valueOf(e)), e);
		}
	}

	private Path newestInstalled(final String target, final LaunchException none) throws LaunchException {
		try {
			Optional<Path> newest = this.installed.newest(this.minecraft, target);
			if (newest.isPresent()) {
				return newest.get();
			}
		} catch (IOException e) {
			none.addSuppressed(e);
		}
		throw none;
	}
}
