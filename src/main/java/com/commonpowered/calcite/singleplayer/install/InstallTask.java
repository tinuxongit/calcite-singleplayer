package com.commonpowered.calcite.singleplayer.install;

import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;

public final class InstallTask {
	private final DownloadProgress progress = new DownloadProgress();
	private final CompletableFuture<Path> result = new CompletableFuture<>();
	private final Thread thread;

	private InstallTask(final CalciteInstaller installer) {
		this.thread = new Thread(() -> this.run(installer), "Calcite install");
		this.thread.setDaemon(true);
	}

	public static InstallTask start(final CalciteInstaller installer) {
		InstallTask task = new InstallTask(installer);
		task.thread.start();
		return task;
	}

	public DownloadProgress progress() {
		return this.progress;
	}

	public boolean isDone() {
		return this.result.isDone();
	}

	public Path executable() throws LaunchException {
		try {
			return this.result.join();
		} catch (CompletionException e) {
			if (e.getCause() instanceof LaunchException failure) {
				throw failure;
			}
			throw new LaunchException("calcite.failed.unexpected", List.of(String.valueOf(e.getCause())), e.getCause());
		}
	}

	public void cancel() {
		this.progress.cancel();
		this.thread.interrupt();
	}

	private void run(final CalciteInstaller installer) {
		try {
			this.result.complete(installer.resolve(this.progress));
		} catch (LaunchException | RuntimeException e) {
			this.result.completeExceptionally(e);
		} catch (InterruptedException e) {
			this.result.completeExceptionally(new CancellationException("install cancelled"));
		}
	}
}
