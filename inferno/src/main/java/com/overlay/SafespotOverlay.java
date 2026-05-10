package com.overlay;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import com.util.OverlayGeometryUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import com.config.InfernoConfig;
import com.domain.position.SafespotType;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCType;
import com.util.InfernoConstants;
import com.service.SafespotService;
import com.service.ZukShieldService;
import com.service.NPCService;
import com.displaymodes.InfernoSafespotDisplayMode;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

@Slf4j
public class SafespotOverlay extends Overlay
{
	private final Client client;
	private final InfernoConfig config;
	private final SafespotService safespotService;
	private final ZukShieldService zukShieldService;
	private final NPCService npcService;

	@Inject
	public SafespotOverlay(Client client, InfernoConfig config, SafespotService safespotService,
		ZukShieldService zukShieldService, NPCService npcService)
	{
		this.client = client;
		this.config = config;
		this.safespotService = safespotService;
		this.zukShieldService = zukShieldService;
		this.npcService = npcService;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		// Don't show wave safespots when fighting Zuk - only show Zuk shield safespots
		if (isZukAlive())
		{
			// Only render Zuk shield safespots during Zuk fight if enabled
			if (config.showZukShieldSafespotsIndependently())
			{
				renderZukShieldSafespotArea(graphics);
			}

			if (config.zukShieldHud() && zukShieldService.getZukShield() != null)
			{
				renderZukShieldHud(graphics);
			}

			if (config.zukSafespotPath() && zukShieldService.getZukShield() != null)
			{
				renderZukSafespotPath(graphics);
			}

			return null;
		}

		// Don't show wave safespots when pillars are dead
		if (!hasPillarsAlive())
		{
			return null;
		}

		// Don't render anything if safespot display mode is OFF
		if (config.safespotDisplayMode() == InfernoSafespotDisplayMode.OFF)
		{
			return null;
		}

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		if (config.safespotDisplayMode() == InfernoSafespotDisplayMode.AREA)
		{
			renderAreaSafespots(graphics);
		}

		// Render Zuk shield safespots if independent mode is enabled or if wave safespots are enabled
		if (config.showZukShieldSafespotsIndependently() || config.safespotDisplayMode() == InfernoSafespotDisplayMode.AREA)
		{
			renderZukShieldSafespotArea(graphics);
		}

		if (config.zukShieldHud() && zukShieldService.getZukShield() != null)
		{
			renderZukShieldHud(graphics);
		}

		if (config.zukSafespotPath() && zukShieldService.getZukShield() != null)
		{
			renderZukSafespotPath(graphics);
		}

		return null;
	}

	private void renderClusteredTiles(Graphics2D graphics, List<WorldPoint> points, Color color)
	{
		if (points.isEmpty())
		{
			return;
		}

		Set<WorldPoint> pointSet = new HashSet<>(points);

		Color fillColor = new Color(
			color.getRed(),
			color.getGreen(),
			color.getBlue(),
			20
		);

		Color borderColor = new Color(
			color.getRed(),
			color.getGreen(),
			color.getBlue(),
			220
		);

		graphics.setStroke(new BasicStroke(2));

		for (WorldPoint point : points)
		{
			LocalPoint localPoint = LocalPoint.fromWorld(client, point);
			if (localPoint == null)
			{
				continue;
			}

			Polygon poly = Perspective.getCanvasTilePoly(client, localPoint);
			if (poly == null)
			{
				continue;
			}

			// subtle fill
			graphics.setColor(fillColor);
			graphics.fillPolygon(poly);

			int[] x = poly.xpoints;
			int[] y = poly.ypoints;

			WorldPoint north = new WorldPoint(point.getX(), point.getY() + 1, point.getPlane());
			WorldPoint east = new WorldPoint(point.getX() + 1, point.getY(), point.getPlane());
			WorldPoint south = new WorldPoint(point.getX(), point.getY() - 1, point.getPlane());
			WorldPoint west = new WorldPoint(point.getX() - 1, point.getY(), point.getPlane());

			graphics.setColor(borderColor);

			/*
			 * RuneLite tile polygon order:
			 * 0 = SW
			 * 1 = NW
			 * 2 = NE
			 * 3 = SE
			 */

			// NORTH edge
			if (!pointSet.contains(north))
			{
				graphics.drawLine(x[1], y[1], x[2], y[2]);
			}

			// EAST edge
			if (!pointSet.contains(east))
			{
				graphics.drawLine(x[2], y[2], x[3], y[3]);
			}

			// SOUTH edge
			if (!pointSet.contains(south))
			{
				graphics.drawLine(x[3], y[3], x[0], y[0]);
			}

			// WEST edge
			if (!pointSet.contains(west))
			{
				graphics.drawLine(x[0], y[0], x[1], y[1]);
			}
		}
	}

	private void renderAreaSafespots(Graphics2D graphics)
	{
		Map<Integer, List<WorldPoint>> pointsByCode = new HashMap<>();

		for (Map.Entry<WorldPoint, Integer> entry : safespotService.getSafespotMap().entrySet())
		{
			int code = entry.getValue();
			SafespotType type = SafespotType.fromCode(code);
			if (type == SafespotType.NONE)
			{
				continue;
			}
			pointsByCode.computeIfAbsent(code, k -> new ArrayList<>()).add(entry.getKey());
		}

		for (int code = 0; code <= 7; code++)
		{
			if (!pointsByCode.containsKey(code))
			{
				continue;
			}

			List<WorldPoint> points = pointsByCode.get(code);
			if (points.isEmpty())
			{
				continue;
			}

			SafespotType type = SafespotType.fromCode(code);
			if (type.getColor() == null)
			{
				continue;
			}

			// Use Area union for clean outlines (no random intersections)
			Area area = OverlayGeometryUtil.buildArea(client, points);
			Color fillColor = new Color(
				type.getColor().getRed(),
				type.getColor().getGreen(),
				type.getColor().getBlue(),
				20
			);
			Color borderColor = new Color(
				type.getColor().getRed(),
				type.getColor().getGreen(),
				type.getColor().getBlue(),
				220
			);

			graphics.setColor(fillColor);
			graphics.fill(area);

			graphics.setColor(borderColor);
			graphics.setStroke(new BasicStroke(2));
			OverlayGeometryUtil.drawAreaOutline(graphics, area);
		}
	}

	private void renderZukShieldSafespotArea(Graphics2D graphics)
	{
		// Render Zuk shield safespots (codes 0 for LIVE, 2 for PREDICT)
		// Use simple Area union for each code separately to maintain forward prediction indicators
		for (int code : new int[]{0, 2})
		{
			List<WorldPoint> points = safespotService.getSafespotPoints(code);
			if (points.isEmpty())
			{
				continue;
			}

			SafespotType type = SafespotType.fromCode(code);
			if (type.getColor() == null)
			{
				continue;
			}

			// Use simple Area union - buildArea handles the geometry
			Area area = OverlayGeometryUtil.buildArea(client, points);
			Color fillColor = new Color(
				type.getColor().getRed(),
				type.getColor().getGreen(),
				type.getColor().getBlue(),
				20
			);
			Color borderColor = new Color(
				type.getColor().getRed(),
				type.getColor().getGreen(),
				type.getColor().getBlue(),
				220
			);

			graphics.setColor(fillColor);
			graphics.fill(area);

			graphics.setColor(borderColor);
			graphics.setStroke(new BasicStroke(2));
			OverlayGeometryUtil.drawAreaOutline(graphics, area);
		}
	}

	private void renderZukShieldHud(Graphics2D graphics)
	{
		final int delta = zukShieldService.getLastNonZeroDelta();
		final int negX = zukShieldService.getNegativeXCoord();
		final int posX = zukShieldService.getPositiveXCoord();
		NPC zukShield = zukShieldService.getZukShield();
		if (zukShield == null)
		{
			return;
		}
		final int shieldX = zukShield.getWorldLocation().getX();

		final String direction;
		final Color dirColor;
		if (delta > 0)
		{
			direction = "Shield: RIGHT >>";
			dirColor = new Color(100, 200, 255);
		}
		else if (delta < 0)
		{
			direction = "Shield: << LEFT";
			dirColor = new Color(255, 150, 50);
		}
		else
		{
			direction = "Shield: CENTER";
			dirColor = Color.WHITE;
		}

		final String cornerText;
		if (posX != -1 && shieldX == posX)
		{
			cornerText = " [RIGHT CORNER]";
		}
		else if (negX != -1 && shieldX == negX)
		{
			cornerText = " [LEFT CORNER]";
		}
		else
		{
			cornerText = "";
		}

		final String hudText = direction + cornerText;
		graphics.setFont(new Font("Arial", Font.BOLD, 14));
		final java.awt.FontMetrics fm = graphics.getFontMetrics();
		final int x = client.getCanvasWidth() / 2 - fm.stringWidth(hudText) / 2;
		final int y = client.getCanvasHeight() - 60;

		graphics.setColor(Color.BLACK);
		graphics.drawString(hudText, x + 1, y + 1);
		graphics.setColor(dirColor);
		graphics.drawString(hudText, x, y);
	}

	private void renderZukSafespotPath(Graphics2D graphics)
	{
		NPC zukShield = zukShieldService.getZukShield();
		if (zukShield == null)
		{
			return;
		}

		final int negX = zukShieldService.getNegativeXCoord();
		final int posX = zukShieldService.getPositiveXCoord();
		final int delta = zukShieldService.getLastNonZeroDelta();

		if (negX == -1 || posX == -1 || delta == 0)
		{
			return;
		}

		WorldPoint predictedSafespot = zukShieldService.predictShieldPosition(getZukTicksTillNextAttack());
		if (predictedSafespot == null)
		{
			return;
		}

		final WorldPoint playerLoc = client.getLocalPlayer().getWorldLocation();

		final LocalPoint safespotLocal = LocalPoint.fromWorld(client, predictedSafespot);
		final LocalPoint playerLocal = LocalPoint.fromWorld(client, playerLoc);

		if (safespotLocal == null || playerLocal == null)
		{
			return;
		}

		final Point safespotScreen = Perspective.localToCanvas(client, safespotLocal, client.getPlane());
		final Point playerScreen = Perspective.localToCanvas(client, playerLocal, client.getPlane());

		if (safespotScreen == null || playerScreen == null)
		{
			return;
		}

		graphics.setColor(new Color(0, 255, 255, 150));
		graphics.setStroke(new BasicStroke(2));
		graphics.drawLine((int) playerScreen.getX(), (int) playerScreen.getY(), (int) safespotScreen.getX(), (int) safespotScreen.getY());
		graphics.setStroke(new BasicStroke(1));
	}

	private int getZukTicksTillNextAttack()
	{
		for (InfernoNPC infernoNPC : npcService.getNpcs())
		{
			if (infernoNPC.getType() == NPCType.ZUK)
			{
				int ticks = infernoNPC.getTicksTillNextAttack();
				if (zukShieldService.isInFinalPhase())
				{
					return ticks;
				}
				else
				{
					int adjusted = ticks - 1;
					return adjusted < 1 ? 10 : adjusted;
				}
			}
		}
		return 10;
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
}
