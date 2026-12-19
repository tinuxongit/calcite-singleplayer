package com.commonpowered.calcite.singleplayer.launch;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CalciteProcess {
	private static final Pattern LOG_LINE = Pattern.compile("^\\[[^\\]]*\\] \\[[^\\]]*\\]: (.*)$");
	private static final Pattern READY = Pattern.compile("^Done \\([0-9.]+s\\)! For help, type \"help\"$");
	private static final Pattern SPAWN_PROGRESS = Pattern.compile("^Preparing spawn area: (\\d+)%$");
	private static final String STOP_COMMAND = "stop\n";
	private static final int KEPT_MESSAGES = 6;
	private final Process process;
	private final Writer console;
	private final Consumer<String> outputSink;
	private final Deque<String> recentMessages = new ArrayDeque<>();
	private volatile boolean ready;
	private volatile int spawnProgress = -1;
	private boolean stopRequested;

	private CalciteProcess(final Process process, final Consumer<String> outputSink) {
		this.process = process;
		this.console = process.outputWriter(StandardCharsets.UTF_8);
		this.outputSink = outputSink;
	}

	public static CalciteProcess start(
		final Path executable, final Path workingDirectory, final Path universe, final String world, final int port, final Consumer<String> outputSink
	) throws LaunchException {
		ProcessBuilder builder = new ProcessBuilder(
			executable.toString(), "--nogui", "--universe", universe.toString(), "--world", world, "--port", Integer.toString(port)
		)
			.directory(workingDirectory.toFile())
			.redirectErrorStream(true);
		Process process;
		try {
			process = builder.start();
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.process", List.of(executable.toString(), String.valueOf(e.getMessage())), e);
		}
		CalciteProcess calcite = new CalciteProcess(process, outputSink);
		Thread reader = new Thread(calcite::pumpOutput, "Calcite output");
		reader.setDaemon(true);
		reader.start();
		return calcite;
	}

	public boolean isReady() {
		return this.ready;
	}

	public boolean isAlive() {
		return this.process.isAlive();
	}

	public OptionalInt spawnProgress() {
		int progress = this.spawnProgress;
		return progress < 0 ? OptionalInt.empty() : OptionalInt.of(progress);
	}

	public int exitCode() {
		return this.process.exitValue();
	}

	public List<String> recentMessages() {
		synchronized (this.recentMessages) {
			return List.copyOf(this.recentMessages);
		}
	}

	public synchronized void requestStop() throws IOException {
		if (this.stopRequested || !this.process.isAlive()) {
			return;
		}
		this.stopRequested = true;
		this.console.write(STOP_COMMAND);
		this.console.flush();
	}

	public void destroy() {
		this.process.destroy();
	}

	public boolean waitForExit(final Duration timeout) throws InterruptedException {
		return this.process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
	}

	private void pumpOutput() {
		try (BufferedReader reader = this.process.inputReader(StandardCharsets.UTF_8)) {
			String line;
			while ((line = reader.readLine()) != null) {
				this.outputSink.accept(line);
				this.record(line);
			}
		} catch (IOException e) {
			this.outputSink.accept("Lost Calcite's output: " + e);
		}
	}

	private void record(final String line) {
		Matcher logLine = LOG_LINE.matcher(line);
		String message = logLine.matches() ? logLine.group(1) : line;
		synchronized (this.recentMessages) {
			this.recentMessages.addLast(message);
			if (this.recentMessages.size() > KEPT_MESSAGES) {
				this.recentMessages.removeFirst();
			}
		}
		Matcher progress = SPAWN_PROGRESS.matcher(message);
		if (progress.matches()) {
			this.spawnProgress = Integer.parseInt(progress.group(1));
		}
		if (READY.matcher(message).matches()) {
			this.ready = true;
		}
	}
}
