package com.overlay;

import com.domain.spawn.InfernoNpcSpawn;
import com.domain.spawn.InfernoSpawnLocation;
import com.service.InfernoSpawnPredictor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;
import net.runelite.client.ui.overlay.components.LineComponent;
import javax.inject.Inject;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.util.List;

@Slf4j
public class SpawnPredictorOverlay extends Overlay
{
	private static final Color SPAWN_COLOR = new Color(255, 0, 255, 100);
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color BORDER_COLOR = new Color(255, 0, 255);
	private static final int SPAWN_TILE_SIZE = 4;

	@Inject
	private Client client;

	@Inject
	private InfernoSpawnPredictor spawnPredictor;

	@Inject
	private com.config.InfernoConfig config;

	@Inject
	public SpawnPredictorOverlay()
	{
		setPosition(OverlayPosition.DYNAMIC);
		setPriority(OverlayPriority.HIGH);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!spawnPredictor.isFightCavesActive() || !config.spawnPredictorEnabled())
		{
			return null;
		}

		// Draw spawn location indicators for next wave
		List<InfernoNpcSpawn> nextWaveSpawns = spawnPredictor.getNextWaveSpawns();
		if (nextWaveSpawns.isEmpty())
		{
			return null;
		}

		// Draw spawn tiles if enabled
		if (config.spawnPredictorShowTiles())
		{
			for (InfernoNpcSpawn spawn : nextWaveSpawns)
			{
				drawSpawnIndicator(graphics, spawn);
			}
		}

		// Draw info panel if enabled
		if (config.spawnPredictorShowPanel())
		{
			return drawInfoPanel(graphics);
		}

		return null;
	}

	private void drawSpawnIndicator(Graphics2D graphics, InfernoNpcSpawn spawn)
	{
		InfernoSpawnLocation location = spawn.getSpawnLocation();
		if (location == null)
		{
			return;
		}

		// Convert region coordinates to world coordinates
		// This is a simplified conversion - actual implementation would need proper coordinate mapping
		WorldPoint basePoint = getInfernoBasePoint();
		if (basePoint == null)
		{
			return;
		}

		int worldX = basePoint.getX() + (location.getRegionX() - 30);
		int worldY = basePoint.getY() + (location.getRegionY() - 30);

		WorldPoint spawnPoint = new WorldPoint(worldX, worldY, basePoint.getPlane());
		LocalPoint localPoint = LocalPoint.fromWorld(client, spawnPoint);

		if (localPoint == null)
		{
			return;
		}

		// Draw spawn area indicator
		drawSpawnTile(graphics, localPoint, spawn.getNpcType().name());
	}

	private void drawSpawnTile(Graphics2D graphics, LocalPoint localPoint, String npcName)
	{
		Polygon poly = Perspective.getCanvasTilePoly(client, localPoint);
		if (poly == null)
		{
			return;
		}

		// Draw filled tile
		graphics.setColor(SPAWN_COLOR);
		graphics.fillPolygon(poly);

		// Draw border
		graphics.setColor(BORDER_COLOR);
		graphics.drawPolygon(poly);

		// Draw text label
		Point textLoc = Perspective.getCanvasTextLocation(client, graphics, localPoint, npcName, 0);
		if (textLoc != null)
		{
			graphics.setColor(TEXT_COLOR);
			graphics.drawString(npcName, textLoc.getX() - graphics.getFontMetrics().stringWidth(npcName) / 2, textLoc.getY());
		}
	}

	private Dimension drawInfoPanel(Graphics2D graphics)
	{
		PanelComponent panel = new PanelComponent();
		panel.setPreferredSize(new Dimension(200, 100));

		panel.getChildren().add(TitleComponent.builder()
			.text("Spawn Predictor")
			.color(Color.ORANGE)
			.build());

		panel.getChildren().add(LineComponent.builder()
			.left("Rotation:").right(String.valueOf(spawnPredictor.getCurrentRotation()))
			.build());

		panel.getChildren().add(LineComponent.builder()
			.left("Wave:").right(String.valueOf(spawnPredictor.getCurrentWave() + 1))
			.build());

		List<InfernoNpcSpawn> nextWaveSpawns = spawnPredictor.getNextWaveSpawns();
		if (!nextWaveSpawns.isEmpty())
		{
			for (InfernoNpcSpawn spawn : nextWaveSpawns)
			{
				panel.getChildren().add(LineComponent.builder()
					.left(spawn.getDisplayString())
					.build());
			}
		}

		if (spawnPredictor.isActiveSafetyNet())
		{
			panel.getChildren().add(LineComponent.builder()
				.left("Time Sync")
				.leftColor(Color.YELLOW)
				.build());
		}

		return panel.render(graphics);
	}

	private WorldPoint getInfernoBasePoint()
	{
		// Return a base point for the Inferno arena
		// This would need to be the actual base coordinate of the Inferno
		// For now, using a placeholder that would need to be determined
		return new WorldPoint(2400, 5145, 0);
	}
}
