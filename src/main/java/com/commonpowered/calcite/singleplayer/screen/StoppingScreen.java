package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class StoppingScreen extends Screen {
	private static final int TEXT_COLOR = -1;
	private final CalciteSession session;
	private final Screen next;

	public StoppingScreen(final CalciteSession session, final Screen next) {
		super(Gui.SAVING_LEVEL);
		this.session = session;
		this.next = next;
	}

	@Override
	protected void init() {
		this.session.requestStop();
	}

	@Override
	public void tick() {
		if (!this.session.process().isAlive()) {
			CalciteSessions.end(this.session);
			this.minecraft.gui.setScreen(this.next);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(this.font, this.title, this.width / 2, this.height / 2, TEXT_COLOR);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
