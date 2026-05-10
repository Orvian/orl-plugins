package com.overlay;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import com.config.InfernoConfig;
import com.domain.position.DeathSpot;
import com.service.DeathSpotService;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

public class DeathSpotOverlay extends Overlay
{
	private final Client client;
	private final InfernoConfig config;
	private final DeathSpotService deathSpotService;

	@Inject
	public DeathSpotOverlay(Client client, InfernoConfig config, DeathSpotService deathSpotService)
	{
		this.client = client;
		this.config = config;
		this.deathSpotService = deathSpotService;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.indicateBlobDeathLocation())
		{
			return null;
		}

		for (DeathSpot spot : deathSpotService.getActiveSpots())
		{
			renderDeathSpot(graphics, spot);
		}

		return null;
	}

	private void renderDeathSpot(Graphics2D graphics, DeathSpot spot)
	{
		LocalPoint localPoint = spot.getLocation();
		if (localPoint == null)
		{
			return;
		}

		Polygon poly = Perspective.getCanvasTilePoly(client, localPoint);
		if (poly == null)
		{
			return;
		}

		Color color = config.getBlobDeathLocationColor();
		if (config.blobDeathLocationFade())
		{
			int alpha = 255 * spot.getTicksRemaining() / 8;
			color = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
		}

		OverlayUtil.renderPolygon(graphics, poly, color);
	}
}
