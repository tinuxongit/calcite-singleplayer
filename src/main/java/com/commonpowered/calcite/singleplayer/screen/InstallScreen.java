package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.install.DownloadProgress;
import com.commonpowered.calcite.singleplayer.install.InstallTask;
import com.commonpowered.calcite.singleplayer.install.OfferedBuild;
import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class InstallScreen extends Screen {
	private static final Component CHECKING = Component.translatable("calcite.install.checking");
	private static final int TITLE_Y = 80;
	private static final int BAR_Y = 100;
	private static final int BAR_WIDTH = 200;
	private static final int BAR_HEIGHT = 2;
	private static final int BAR_BACKGROUND = 0xFF000000;
	private static final int BAR_FILL = 0xFF00FF00;
	private static final int BUTTON_Y = 120;
	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_HEIGHT = 20;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private final InstallTask task;
	private final Consumer<Path> onReady;
	private boolean finished;

	public InstallScreen(final InstallTask task, final Consumer<Path> onReady) {
		super(CHECKING);
		this.task = task;
		this.onReady = onReady;
	}

	@Override
	protected void init() {
		this.addRenderableWidget(
			Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
				.bounds((this.width - BUTTON_WIDTH) / 2, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
				.build()
		);
	}

	@Override
	public void tick() {
		if (this.finished || !this.task.isDone()) {
			return;
		}
		this.finished = true;
		try {
			this.onReady.accept(this.task.executable());
		} catch (LaunchException e) {
			LaunchFailure.show(this.minecraft, e);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		DownloadProgress progress = this.task.progress();
		Optional<OfferedBuild> build = progress.build();
		Component heading = build.<Component>map(downloading -> Component.translatable("calcite.install.downloading", downloading.name())).orElse(CHECKING);
		graphics.centeredText(this.font, heading, this.width / 2, TITLE_Y, TEXT_COLOR);
		if (build.isPresent()) {
			int left = (this.width - BAR_WIDTH) / 2;
			graphics.fill(left, BAR_Y, left + BAR_WIDTH, BAR_Y + BAR_HEIGHT, BAR_BACKGROUND);
			graphics.fill(left, BAR_Y, left + Math.round(Math.min(progress.fraction(), 1.0F) * BAR_WIDTH), BAR_Y + BAR_HEIGHT, BAR_FILL);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}

	@Override
	public void onClose() {
		if (this.finished) {
			return;
		}
		this.finished = true;
		this.task.cancel();
		this.minecraft.gui.setScreen(new SelectWorldScreen(new TitleScreen()));
	}
}
