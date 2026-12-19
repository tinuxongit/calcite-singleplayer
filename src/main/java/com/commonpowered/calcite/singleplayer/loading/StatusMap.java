package com.commonpowered.calcite.singleplayer.loading;

import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jspecify.annotations.Nullable;

public final class StatusMap implements ChunkLoadStatusView {
	private static final char NO_CHUNK = '.';
	private static final char FIRST_STATUS = 'a';
	private final int radius;
	private final int diameter;
	private volatile @Nullable String statuses;

	public StatusMap(final int radius) {
		this.radius = radius;
		this.diameter = radius * 2 + 1;
	}

	public void update(final String statuses) {
		if (statuses.length() == this.diameter * this.diameter) {
			this.statuses = statuses;
		}
	}

	@Override
	public void moveTo(final ResourceKey<Level> dimension, final ChunkPos centerChunk) {
		this.statuses = null;
	}

	@Override
	public @Nullable ChunkStatus get(final int x, final int z) {
		String current = this.statuses;
		if (current == null || x < 0 || z < 0 || x >= this.diameter || z >= this.diameter) {
			return null;
		}
		char status = current.charAt(x * this.diameter + z);
		if (status == NO_CHUNK) {
			return null;
		}
		List<ChunkStatus> all = ChunkStatus.getStatusList();
		int index = status - FIRST_STATUS;
		return index >= 0 && index < all.size() ? all.get(index) : null;
	}

	@Override
	public int radius() {
		return this.radius;
	}
}
