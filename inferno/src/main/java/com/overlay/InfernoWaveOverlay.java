package com.overlay;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import lombok.AccessLevel;
import lombok.Setter;
import static com.domain.wave.InfernoWaveMappings.addWaveComponent;
import static com.domain.wave.InfernoWaveMappings.getWavePrayerPriority;
import com.service.WaveService;
import com.config.InfernoConfig;
import com.displaymodes.InfernoWaveDisplayMode;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

@Singleton
public class InfernoWaveOverlay extends Overlay
{
	private final WaveService waveService;
	private final InfernoConfig config;
	private final PanelComponent panelComponent;

	@Setter(AccessLevel.PUBLIC)
	private Color waveHeaderColor;

	@Setter(AccessLevel.PUBLIC)
	private Color waveTextColor;

	@Setter(AccessLevel.PUBLIC)
	private InfernoWaveDisplayMode displayMode;

	@Inject
	InfernoWaveOverlay(final WaveService waveService, final InfernoConfig config)
	{
		this.waveService = waveService;
		this.config = config;
		this.panelComponent = new PanelComponent();
		setPosition(OverlayPosition.TOP_RIGHT);
		setPriority(OverlayPriority.HIGH);
		panelComponent.setPreferredSize(new Dimension(160, 0));
	}

	public Dimension render(final Graphics2D graphics)
	{
		panelComponent.getChildren().clear();

		if (displayMode == InfernoWaveDisplayMode.CURRENT ||
			displayMode == InfernoWaveDisplayMode.BOTH)
		{
			addWaveComponent(
				config,
				panelComponent,
				"Current Wave (Wave " + waveService.getCurrentWave() + ")",
				waveService.getCurrentWave(),
				waveHeaderColor,
				waveTextColor
			);

			if (config.wavePrayerPriority() && waveService.getCurrentWave() > 0)
			{
				final String priority = getWavePrayerPriority(waveService.getCurrentWave());
				if (!priority.isEmpty())
				{
					panelComponent.getChildren().add(
						TitleComponent.builder()
							.text(priority)
							.color(new Color(255, 200, 50))
							.build()
					);
				}
			}
		}

		if (displayMode == InfernoWaveDisplayMode.NEXT ||
			displayMode == InfernoWaveDisplayMode.BOTH)
		{
			addWaveComponent(
				config,
				panelComponent,
				"Next Wave (Wave " + waveService.getNextWave() + ")",
				waveService.getNextWave(),
				waveHeaderColor,
				waveTextColor
			);

			if (config.wavePrayerPriority() && waveService.getNextWave() > 0)
			{
				final String priority = getWavePrayerPriority(waveService.getNextWave());
				if (!priority.isEmpty())
				{
					panelComponent.getChildren().add(
						TitleComponent.builder()
							.text(priority)
							.color(new Color(255, 200, 50))
							.build()
					);
				}
			}
		}

		return panelComponent.render(graphics);
	}
}
