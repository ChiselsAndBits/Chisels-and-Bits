package mod.chiselsandbits.keys.contexts;

import java.util.function.Supplier;

import com.communi.suggestu.scena.core.client.key.IKeyConflictContext;
import com.mojang.blaze3d.platform.InputConstants;

public enum IsPressingDebugKeyConflictContext implements IKeyConflictContext {
	F3_DEBUG_KEY(() -> InputConstants.isKeyDown(InputConstants.KEY_F3));

	private final Supplier<Boolean> isKeyPressed;

	IsPressingDebugKeyConflictContext(final Supplier<Boolean> isKeyPressed) {
		this.isKeyPressed = isKeyPressed;
	}

	@Override
	public boolean isActive() {
		return isKeyPressed.get();
	}

	@Override
	public boolean conflicts(final IKeyConflictContext other) {
		return other == this;
	}
}
