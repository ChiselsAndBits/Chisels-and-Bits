package mod.chiselsandbits.api.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.google.common.collect.Lists;
import mod.chiselsandbits.api.client.screen.widget.IChiselsAndBitsWidget;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Custom screens which inherit from this class implement custom logic related to chisels and bits widgets and buttons.
 */
public class AbstractChiselsAndBitsScreen extends Screen implements IChiselsAndBitsScreen {
	private final List<IChiselsAndBitsWidget> widgets = Lists.newArrayList();
	private final List<Renderable> renderables = Lists.newArrayList();

	/**
	 * Chisels and Bits tracks its own initialization state. Vanilla only considers a screen initialized once
	 * {@link Screen#init(int, int)} has fully returned, but subclasses add their widgets during {@link #init()}
	 * and those widgets must be initialized as soon as they are added, so this flag is raised before that.
	 */
	private boolean isInitialized = false;

	/**
	 * Creates a new screen, playing the narration message when opened.
	 *
	 * @param narrationMessage The narration message for the screen.
	 */
	protected AbstractChiselsAndBitsScreen(final Component narrationMessage) {
		super(narrationMessage);
	}

	@Override
	protected void init() {
		super.init();

		this.isInitialized = true;

		this.children().stream().filter(IChiselsAndBitsWidget.class::isInstance)
				.map(IChiselsAndBitsWidget.class::cast)
				.forEach(IChiselsAndBitsWidget::init);
	}

	@Override
	public <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(final T button) {
		return super.addRenderableWidget(button);
	}

	@Override
	public <T extends GuiEventListener & NarratableEntry> T addWidget(final T widget) {
		final T resultingWidget = super.addWidget(widget);

		if (this.isInitialized && widget instanceof IChiselsAndBitsWidget) {
			widgets.add((IChiselsAndBitsWidget) resultingWidget);
			((IChiselsAndBitsWidget) widget).init();
		}

		if (resultingWidget instanceof Renderable) {
			this.renderables.add((Renderable) resultingWidget);
		}

		return resultingWidget;
	}

	@Override
	public void removeWidget(final GuiEventListener listener) {
		super.removeWidget(listener);

		if (listener instanceof IChiselsAndBitsWidget) {
			this.widgets.remove(listener);
			((IChiselsAndBitsWidget) listener).removed();
		}

		if (listener instanceof Renderable) {
			this.renderables.remove(listener);
		}
	}

	@Override
	protected void clearWidgets() {
		this.widgets.stream()
				.filter(IChiselsAndBitsWidget.class::isInstance)
				.map(IChiselsAndBitsWidget.class::cast)
				.forEach(IChiselsAndBitsWidget::removed);

		this.widgets.clear();
		this.renderables.clear();
		super.clearWidgets();
	}

	@Override
	public void removed() {
		this.widgets.stream()
				.filter(IChiselsAndBitsWidget.class::isInstance)
				.map(IChiselsAndBitsWidget.class::cast)
				.forEach(IChiselsAndBitsWidget::removed);
	}

	@Override
	public boolean hasBeenInitialized() {
		return this.isInitialized;
	}

	/**
	 * Returns the widgets which are included in the screen.
	 *
	 * @return The widgets on this screen.
	 */
	public List<IChiselsAndBitsWidget> getWidgets() {
		return widgets;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor guiGraphics) {
		final List<Renderable> renderTargets = new ArrayList<>(this.renderables);

		for (Renderable widget : renderTargets) {
			widget.extractRenderState(guiGraphics);
		}
	}
}
