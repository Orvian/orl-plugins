package com.overlay;

import com.config.InfernoConfig;
import com.domain.position.TileCategory;
import com.service.PositioningService;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Area;
import com.util.OverlayGeometryUtil;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

@Slf4j
public class PositioningOverlay extends Overlay
{
	private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 11);
	private static final Stroke BORDER_STROKE = new BasicStroke(1.5f);
	private static final Stroke STAND_STROKE = new BasicStroke(2.5f);

	private final Client client;
	private final InfernoConfig config;
	private final PositioningService positioningService;

	@Inject
	public PositioningOverlay(Client client, InfernoConfig config, PositioningService positioningService)
	{
		this.client = client;
		this.config = config;
		this.positioningService = positioningService;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(OverlayPriority.HIGH);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.positioningOverlayEnabled())
		{
			return null;
		}

		// Also respect safespot display mode - if safespots are completely disabled,
		// don't show positioning tiles either
		if (config.safespotDisplayMode() == com.displaymodes.InfernoSafespotDisplayMode.OFF)
		{
			return null;
		}

		// Don't show positioning tiles when pillars are dead
		if (!hasPillarsAlive())
		{
			return null;
		}

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		// Copy the tile map to avoid ConcurrentModificationException
		Map<WorldPoint, TileCategory> tiles = new HashMap<>(positioningService.getTileMap());
		if (tiles.isEmpty())
		{
			return null;
		}

		// Group tiles by category
		Map<TileCategory, Set<WorldPoint>> tilesByCategory = new HashMap<>();
		for (Map.Entry<WorldPoint, TileCategory> entry : tiles.entrySet())
		{
			TileCategory cat = entry.getValue();

			if (cat == TileCategory.BLOCKED)
			{
				continue;
			}

			if (!shouldRender(cat))
			{
				continue;
			}

			tilesByCategory.computeIfAbsent(cat, k -> new HashSet<>()).add(entry.getKey());
		}

		// Render each category as connected boundary polygons
		for (Map.Entry<TileCategory, Set<WorldPoint>> entry : tilesByCategory.entrySet())
		{
			TileCategory cat = entry.getKey();
			Set<WorldPoint> points = entry.getValue();
			renderCategoryAsBoundary(graphics, points, cat);
		}

		// Render movement arrow for off-tick scenario
		renderOffTickMovementArrow(graphics);

		return null;
	}

	/**
	 * Renders tiles of a category using Area union (RuneLite-style) for multi-tile areas,
	 * or individual tile rendering for single tiles (STAND).
	 * Uses canvas-space geometry union for clean, stable outlines.
	 */
	private void renderCategoryAsBoundary(Graphics2D graphics, Set<WorldPoint> points, TileCategory cat)
	{
		if (points.isEmpty())
		{
			return;
		}

		// STAND renders as individual tile (always single)
		if (cat == TileCategory.STAND)
		{
			renderSingleTiles(graphics, points, cat);
			return;
		}

		// Multi-tile categories use Area union
		Area area = OverlayGeometryUtil.buildArea(client, new ArrayList<>(points));

		graphics.setColor(cat.getBorderColor());
		graphics.setStroke(BORDER_STROKE);

		OverlayGeometryUtil.drawAreaOutline(graphics, area);

		// Draw single label per category (not per tile)
		if (cat.showLabel() && !points.isEmpty())
		{
			WorldPoint centerPoint = points.iterator().next();
			LocalPoint lp = LocalPoint.fromWorld(client, centerPoint);
			if (lp != null)
			{
				drawLabel(graphics, lp, cat.getLabel(), cat.getBorderColor());
			}
		}
	}

	/**
	 * Renders single tiles individually (for STAND, MOVE_NEXT).
	 */
	private void renderSingleTiles(Graphics2D graphics, Set<WorldPoint> points, TileCategory cat)
	{
		graphics.setColor(cat.getBorderColor());
		graphics.setStroke(STAND_STROKE);

		for (WorldPoint wp : points)
		{
			LocalPoint lp = LocalPoint.fromWorld(client, wp);
			if (lp == null)
			{
				continue;
			}

			Polygon poly = Perspective.getCanvasTilePoly(client, lp);
			if (poly == null)
			{
				continue;
			}

			// Add fill for visibility
			Color fillColor = new Color(
				cat.getBorderColor().getRed(),
				cat.getBorderColor().getGreen(),
				cat.getBorderColor().getBlue(),
				60
			);
			graphics.setColor(fillColor);
			graphics.fillPolygon(poly);

			// Draw outline
			graphics.setColor(cat.getBorderColor());
			graphics.drawPolygon(poly);

			// Label for single tiles
			if (cat.showLabel())
			{
				drawLabel(graphics, lp, cat.getLabel(), cat.getBorderColor());
			}
		}
	}

	/**
	 * Packs x,y coordinates into a single long for fast HashSet lookup.
	 */
	private long pack(int x, int y)
	{
		return (((long) x) << 32) | (y & 0xffffffffL);
	}

	private boolean hasPillarsAlive()
	{
		// Check for pillar NPC by ID: Rocky Support NPC ID 7709
		return client.getNpcs().stream()
			.anyMatch(npc -> npc.getId() == 7709 && !npc.isDead());
	}

	private boolean isZukAlive()
	{
		// Check if Zuk or Zuk shield is in the scene
		return client.getNpcs().stream()
			.anyMatch(npc -> (npc.getId() == net.runelite.api.NpcID.TZKALZUK
				|| npc.getId() == net.runelite.api.NpcID.ANCESTRAL_GLYPH) && !npc.isDead());
	}

	private void renderOffTickMovementArrow(Graphics2D graphics)
	{
		WorldPoint startTile = positioningService.getOffTickStartTile();
		WorldPoint offTickTile = positioningService.getTileMap().entrySet().stream()
			.filter(e -> e.getValue() == TileCategory.OFF_TICK)
			.map(Map.Entry::getKey)
			.findFirst()
			.orElse(null);

		if (startTile == null || offTickTile == null)
		{
			return;
		}

		LocalPoint startLp = LocalPoint.fromWorld(client, startTile);
		LocalPoint endLp = LocalPoint.fromWorld(client, offTickTile);

		if (startLp == null || endLp == null)
		{
			return;
		}

		Point startPoint = Perspective.localToCanvas(client, startLp, client.getPlane());
		Point endPoint = Perspective.localToCanvas(client, endLp, client.getPlane());

		if (startPoint == null || endPoint == null)
		{
			return;
		}

		// Draw arrow from start to off-tick tile
		graphics.setColor(new Color(255, 165, 0, 200)); // Orange
		graphics.setStroke(new BasicStroke(3.0f));
		graphics.drawLine(startPoint.getX(), startPoint.getY(), endPoint.getX(), endPoint.getY());

		// Draw arrow head
		drawArrowHead(graphics,
			new java.awt.Point(startPoint.getX(), startPoint.getY()),
			new java.awt.Point(endPoint.getX(), endPoint.getY()));

		// Draw label showing movement instruction
		graphics.setFont(LABEL_FONT);
		String instruction = "Move here for off-tick";
		Point midPoint = new Point((startPoint.getX() + endPoint.getX()) / 2, (startPoint.getY() + endPoint.getY()) / 2 - 20);
		drawLabel(graphics, startLp, instruction, new Color(255, 165, 0));
	}

	private void drawArrowHead(Graphics2D graphics, java.awt.Point from, java.awt.Point to)
	{
		int arrowSize = 15;
		double angle = Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());

		int x1 = (int) to.getX() - (int)(arrowSize * Math.cos(angle - Math.PI / 6));
		int y1 = (int) to.getY() - (int)(arrowSize * Math.sin(angle - Math.PI / 6));

		int x2 = (int) to.getX() - (int)(arrowSize * Math.cos(angle + Math.PI / 6));
		int y2 = (int) to.getY() - (int)(arrowSize * Math.sin(angle + Math.PI / 6));

		graphics.drawLine((int) to.getX(), (int) to.getY(), x1, y1);
		graphics.drawLine((int) to.getX(), (int) to.getY(), x2, y2);
	}

	private boolean shouldRender(TileCategory cat)
	{
		switch (cat)
		{
			case STAND:
			case MOVE_NEXT:
			case OFF_TICK:
				return true;
			case PILLAR_SAFESPOT:
				return config.positioningShowPillarSafespots();
			case KITE:
				return config.positioningShowKiteRoutes();
			case SAFE:
				return config.positioningShowSafeTiles();
			case RISKY:
				return config.positioningShowRiskyTiles();
			case DANGER:
				return config.positioningShowDangerTiles();
			default:
				return false;
		}
	}

	private void drawLabel(Graphics2D graphics, LocalPoint lp, String text, Color color)
	{
		Point canvasPoint = Perspective.localToCanvas(client, lp, client.getPlane());
		if (canvasPoint == null)
		{
			return;
		}

		Font prevFont = graphics.getFont();
		graphics.setFont(LABEL_FONT);
		FontMetrics fm = graphics.getFontMetrics();
		int tw = fm.stringWidth(text);
		int th = fm.getHeight();

		// Center text on tile
		int x = canvasPoint.getX() - tw / 2;
		int y = canvasPoint.getY() - th / 4;

		// Draw shadow
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, y + 1);

		// Draw text
		graphics.setColor(color);
		graphics.drawString(text, x, y);

		graphics.setFont(prevFont);
	}
}
