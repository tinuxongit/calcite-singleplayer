package com.commonpowered.calcite.singleplayer.install;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

public final class DownloadProgress {
	private volatile @Nullable OfferedBuild build;
	private volatile long received;
	private volatile boolean cancelled;

	void begin(final OfferedBuild downloading) {
		this.received = 0L;
		this.build = downloading;
	}

	void advance(final long total) {
		this.received = total;
	}

	void cancel() {
		this.cancelled = true;
	}

	boolean isCancelled() {
		return this.cancelled;
	}

	public Optional<OfferedBuild> build() {
		return Optional.ofNullable(this.build);
	}

	public float fraction() {
		OfferedBuild downloading = this.build;
		return downloading == null ? 0.0F : (float)((double)this.received / downloading.size());
	}
}
