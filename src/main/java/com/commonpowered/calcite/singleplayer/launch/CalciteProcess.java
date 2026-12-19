package com.commonpowered.calcite.singleplayer.launch;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class CalciteProcess {
	public static final String LAUNCH_VARIABLE = "CALCITE_EMBEDDED";
	private static final String MACHINE_PREFIX = "\u001ecalcite ";
	private static final Pattern LOG_LINE = Pattern.compile("^\\[[^\\]]*\\] \\[[^\\]]*\\]: (.*)$");
	private static final int KEPT_MESSAGES = 6;
	private static final int NOT_READY = -1;
	private final Process process;
	private final Writer control;
	private final Consumer<String> outputSink;
	private final Consumer<JsonObject> machineSink;
	private final Deque<String> recentMessages = new ArrayDeque<>();
	private volatile int port = NOT_READY;
	private volatile @Nullable String crashReport;
	private volatile boolean stopRequested;

	private CalciteProcess(final Process process, final Consumer<String> outputSink, final Consumer<JsonObject> machineSink) {
		this.process = process;
		this.control = process.outputWriter(StandardCharsets.UTF_8);
		this.outputSink = outputSink;
		this.machineSink = machineSink;
	}

	public static CalciteProcess start(
		final Path executable,
		final Path workingDirectory,
		final Path universe,
		final String world,
		final JsonObject launch,
		final Consumer<String> outputSink,
		final Consumer<JsonObject> machineSink
	) throws LaunchException {
		ProcessBuilder builder = new ProcessBuilder(executable.toString(), "--nogui", "--universe", universe.toString(), "--world", world)
			.directory(workingDirectory.toFile())
			.redirectErrorStream(true);
		builder.environment().put(LAUNCH_VARIABLE, launch.toString());
		Process process;
		try {
			process = builder.start();
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.process", List.of(executable.toString(), String.valueOf(e.getMessage())), e);
		}
		CalciteProcess calcite = new CalciteProcess(process, outputSink, machineSink);
		Thread reader = new Thread(calcite::pumpOutput, "Calcite output");
		reader.setDaemon(true);
		reader.start();
		return calcite;
	}

	public OptionalInt readyPort() {
		int ready = this.port;
		return ready == NOT_READY ? OptionalInt.empty() : OptionalInt.of(ready);
	}

	public Optional<String> crashReport() {
		return Optional.ofNullable(this.crashReport);
	}

	public boolean isAlive() {
		return this.process.isAlive();
	}

	public boolean stopRequested() {
		return this.stopRequested;
	}

	public int exitCode() {
		return this.process.exitValue();
	}

	public List<String> recentMessages() {
		synchronized (this.recentMessages) {
			return List.copyOf(this.recentMessages);
		}
	}

	public synchronized void send(final JsonObject message) throws IOException {
		this.control.write(message.toString());
		this.control.write('\n');
		this.control.flush();
	}

	public synchronized void requestStop() throws IOException {
		if (this.stopRequested || !this.process.isAlive()) {
			return;
		}
		this.stopRequested = true;
		this.control.close();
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
				if (line.startsWith(MACHINE_PREFIX)) {
					this.readMachineLine(line.substring(MACHINE_PREFIX.length()));
				} else {
					this.outputSink.accept(line);
					this.record(line);
				}
			}
		} catch (IOException e) {
			this.outputSink.accept("Lost Calcite's output: " + e);
		}
	}

	private void readMachineLine(final String text) {
		JsonObject message;
		try {
			message = JsonParser.parseString(text).getAsJsonObject();
		} catch (JsonParseException | IllegalStateException e) {
			this.outputSink.accept("Unreadable Calcite message: " + text);
			return;
		}
		switch (message.get("type").getAsString()) {
			case "ready" -> this.port = message.get("port").getAsInt();
			case "crash" -> {
				JsonElement path = message.get("path");
				this.crashReport = path.isJsonNull() ? "" : path.getAsString();
			}
			default -> this.machineSink.accept(message);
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
	}
}
