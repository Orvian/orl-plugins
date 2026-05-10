package com.overlay;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import com.config.InfernoConfig;
import com.service.SafespotService;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

public class ObstacleOverlay extends Overlay
{
	private final Client client;
	private final InfernoConfig config;
	private final SafespotService safespotService;

	@Inject
	public ObstacleOverlay(Client client, InfernoConfig config, SafespotService safespotService)
	{
		this.client = client;
		this.config = config;
		this.safespotService = safespotService;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.indicateObstacles())
		{
			return null;
		}

		for (WorldPoint obstacle : safespotService.getObstacles())
		{
			renderObstacle(graphics, obstacle);
		}

		return null;
	}

	private void renderObstacle(Graphics2D graphics, WorldPoint point)
	{
		LocalPoint localPoint = LocalPoint.fromWorld(client, point);
		if (localPoint == null)
		{
			return;
		}

		Polygon poly = Perspective.getCanvasTilePoly(client, localPoint);
		if (poly == null)
		{
			return;
		}

		OverlayUtil.renderPolygon(graphics, poly, Color.GRAY);
	}
}
