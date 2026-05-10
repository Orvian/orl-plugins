package com.overlay;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.widgets.Widget;
import net.runelite.client.game.SkillIconManager;
import com.config.InfernoConfig;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCAttack;
import com.domain.npc.NPCType;
import com.service.PrayerService;
import com.service.NPCService;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.OverlayUtil;

public class PrayerOverlay extends Overlay
{
	private static final int TICK_PIXEL_SIZE = 22;
	private static final int BOX_WIDTH = 22;
	private static final int BOX_HEIGHT = 18;
	private static final int PRAYER_GROUP_ID = 541;

	private final Client client;
	private final InfernoConfig config;
	private final PrayerService prayerService;
	private final SkillIconManager iconManager;
	private final NPCService npcService;

	@Inject
	public PrayerOverlay(Client client, InfernoConfig config, PrayerService prayerService, SkillIconManager iconManager, NPCService npcService)
	{
		this.client = client;
		this.config = config;
		this.prayerService = prayerService;
		this.iconManager = iconManager;
		this.npcService = npcService;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(OverlayPriority.HIGHEST);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (config.blobDetectionFlash())
		{
			renderBlobDetectionFlash(graphics);
		}

		if (config.prayerDisplayMode().isWidget())
		{
			// Check if prayer widgets are hidden (prayer tab not active)
			Widget meleePrayerWidget = getPrayerWidget(Prayer.PROTECT_FROM_MELEE);
			Widget rangePrayerWidget = getPrayerWidget(Prayer.PROTECT_FROM_MISSILES);
			Widget magicPrayerWidget = getPrayerWidget(Prayer.PROTECT_FROM_MAGIC);

			boolean prayerWidgetHidden =
				meleePrayerWidget == null
					|| rangePrayerWidget == null
					|| magicPrayerWidget == null
					|| meleePrayerWidget.isHidden()
					|| rangePrayerWidget.isHidden()
					|| magicPrayerWidget.isHidden();

			// Only render if prayer tab is active OR alwaysShowPrayerHelper is enabled
			if (!prayerWidgetHidden || config.alwaysShowPrayerHelper())
			{
				renderPrayerWidgets(graphics);

				if (config.descendingBoxes())
				{
					renderDescendingBoxes(graphics);
				}
			}
		}

		return null;
	}

	private void renderPrayerWidgets(Graphics2D graphics)
	{
		NPCAttack closestAttack = prayerService.getClosestAttack();
		if (closestAttack == null || closestAttack.getPrayer() == null)
		{
			return;
		}

		// Check if user is praying the correct prayer
		Prayer prayerForAttack = null;
		if (client.isPrayerActive(Prayer.PROTECT_FROM_MAGIC))
		{
			prayerForAttack = Prayer.PROTECT_FROM_MAGIC;
		}
		else if (client.isPrayerActive(Prayer.PROTECT_FROM_MISSILES))
		{
			prayerForAttack = Prayer.PROTECT_FROM_MISSILES;
		}
		else if (client.isPrayerActive(Prayer.PROTECT_FROM_MELEE))
		{
			prayerForAttack = Prayer.PROTECT_FROM_MELEE;
		}

		// Only show if praying incorrectly OR if indicateWhenPrayingCorrectly is enabled
		if (closestAttack.getPrayer() != prayerForAttack || config.indicateWhenPrayingCorrectly())
		{
			Widget widget = getPrayerWidget(closestAttack.getPrayer());
			if (widget == null)
			{
				return;
			}

			// Use tick-based coloring: red for 1 tick (critical), yellow for 2+ ticks
			int closestTick = prayerService.getClosestTick();
			Color color = (closestTick == 1) ? config.urgentBoxColor() : config.normalBoxColor();
			renderWidgetOverlay(graphics, widget, color);
		}
	}

	private Widget getPrayerWidget(Prayer prayer)
	{
		int childId;
		switch (prayer)
		{
			case PROTECT_FROM_MAGIC:
				childId = 21;
				break;
			case PROTECT_FROM_MISSILES:
				childId = 22;
				break;
			case PROTECT_FROM_MELEE:
				childId = 23;
				break;
			default:
				return null;
		}
		return client.getWidget(PRAYER_GROUP_ID, childId);
	}

	private Color getPrayerColor()
	{
		if (config.indicateWhenPrayingCorrectly())
		{
			return config.prayerCorrectColor();
		}
		return prayerService.isPrayingCorrectly()
			? config.prayerCorrectColor()
			: config.prayerWrongColor();
	}

	private void renderWidgetOverlay(Graphics2D graphics, Widget widget, Color color)
	{
		Rectangle bounds = widget.getBounds();
		if (bounds == null)
		{
			return;
		}

		Color fillColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), 50);

		graphics.setColor(fillColor);
		graphics.fill(bounds);
		graphics.setColor(color);
		graphics.draw(bounds);
	}

	private void renderPrayerIcon(Graphics2D graphics, Widget widget, Skill skill)
	{
		if (skill == null)
		{
			return;
		}

		Rectangle bounds = widget.getBounds();
		if (bounds == null)
		{
			return;
		}

		BufferedImage icon = iconManager.getSkillImage(skill);
		int x = (int) bounds.getX() + (int) bounds.getWidth() / 2 - icon.getWidth() / 2;
		int y = (int) bounds.getY() + (int) bounds.getHeight() / 2 - icon.getHeight() / 2;
		graphics.drawImage(icon, x, y, null);
	}

	private void renderDescendingBoxes(Graphics2D graphics)
	{
		Map<Integer, Map<NPCAttack, Integer>> upcomingAttacks = prayerService.getUpcomingAttacks();
		if (upcomingAttacks.isEmpty())
		{
			return;
		}

		long lastTick = prayerService.getLastTick();

		for (Integer tick : upcomingAttacks.keySet())
		{
			Map<NPCAttack, Integer> attackPriority = upcomingAttacks.get(tick);
			int bestPriority = 999;
			NPCAttack bestAttack = null;

			for (Map.Entry<NPCAttack, Integer> attackEntry : attackPriority.entrySet())
			{
				if (attackEntry.getValue() < bestPriority)
				{
					bestAttack = attackEntry.getKey();
					bestPriority = attackEntry.getValue();
				}
			}

			// Draw tick number above the priority attack's box
			if (bestAttack != null)
			{
				Widget prayerWidget = getPrayerWidget(bestAttack.getPrayer());
				if (prayerWidget != null)
				{
					int labelX = (int) prayerWidget.getBounds().getX()
						+ (int) prayerWidget.getBounds().getWidth() / 2;
					int labelBaseY = (int) prayerWidget.getBounds().getY() - tick * TICK_PIXEL_SIZE - BOX_HEIGHT;
					labelBaseY += TICK_PIXEL_SIZE - (int) ((lastTick + 600 - System.currentTimeMillis()) / 600.0 * TICK_PIXEL_SIZE);

					String tickText = String.valueOf(tick);
					graphics.setFont(new Font("Arial", Font.BOLD, 11));
					java.awt.FontMetrics fm = graphics.getFontMetrics();
					int tw = fm.stringWidth(tickText);

					graphics.setColor(Color.BLACK);
					graphics.drawString(tickText, labelX - tw / 2 + 1, labelBaseY - 2 + 1);
					graphics.setColor(Color.WHITE);
					graphics.drawString(tickText, labelX - tw / 2, labelBaseY - 2);
				}
			}

			for (NPCAttack currentAttack : attackPriority.keySet())
			{
				Color baseColor = (tick == 1) ? config.urgentBoxColor() : config.normalBoxColor();
				Widget prayerWidget = getPrayerWidget(currentAttack.getPrayer());

				if (prayerWidget == null)
				{
					continue;
				}

				int baseX = (int) prayerWidget.getBounds().getX();
				baseX += prayerWidget.getBounds().getWidth() / 2;
				baseX -= BOX_WIDTH / 2;

				int baseY = (int) prayerWidget.getBounds().getY() - tick * TICK_PIXEL_SIZE - BOX_HEIGHT;
				baseY += TICK_PIXEL_SIZE - (int) ((lastTick + 600 - System.currentTimeMillis()) / 600.0 * TICK_PIXEL_SIZE);

				Rectangle boxRectangle = new Rectangle(BOX_WIDTH, BOX_HEIGHT);
				boxRectangle.translate(baseX, baseY);

				boolean isPriority = currentAttack == bestAttack;
				if (isPriority)
				{
					renderFilledRectangle(graphics, boxRectangle, baseColor);
				}
				else if (config.indicateNonPriorityDescendingBoxes())
				{
					renderOutlineRectangle(graphics, boxRectangle, baseColor);
				}
				else
				{
					continue;
				}

				// Draw small skill icon inside the box
				BufferedImage icon = getAttackIcon(currentAttack);
				if (icon != null)
				{
					int iconSize = BOX_HEIGHT - 2;
					graphics.drawImage(
						icon.getScaledInstance(iconSize, iconSize, java.awt.Image.SCALE_SMOOTH),
						baseX + BOX_WIDTH / 2 - iconSize / 2,
						baseY + 1,
						null);
				}
			}
		}
	}

	private BufferedImage getAttackIcon(NPCAttack attack)
	{
		if (attack == null || attack.getPrayer() == null)
		{
			return null;
		}
		switch (attack.getPrayer())
		{
			case PROTECT_FROM_MELEE:
				return iconManager.getSkillImage(Skill.ATTACK, true);
			case PROTECT_FROM_MISSILES:
				return iconManager.getSkillImage(Skill.RANGED, true);
			case PROTECT_FROM_MAGIC:
				return iconManager.getSkillImage(Skill.MAGIC, true);
			default:
				return null;
		}
	}

	private void renderFilledRectangle(Graphics2D graphics, Rectangle rect, Color color)
	{
		graphics.setColor(color);
		graphics.fillRect(rect.x, rect.y, rect.width, rect.height);
		graphics.setColor(Color.BLACK);
		graphics.drawRect(rect.x, rect.y, rect.width, rect.height);
	}

	private void renderOutlineRectangle(Graphics2D graphics, Rectangle rect, Color color)
	{
		Stroke prevStroke = graphics.getStroke();
		graphics.setStroke(new BasicStroke(1.5f));
		graphics.setColor(color);
		graphics.drawRect(rect.x, rect.y, rect.width, rect.height);
		graphics.setStroke(prevStroke);
	}

	private void renderBlobDetectionFlash(Graphics2D graphics)
	{
		for (InfernoNPC infernoNPC : npcService.getNpcs())
		{
			if (infernoNPC.getType() != NPCType.BLOB)
			{
				continue;
			}

			if (infernoNPC.getTicksTillNextAttack() != 3)
			{
				continue;
			}

			// Flash only magic and range prayer widgets (blobs never use melee)
			for (Prayer prayer : new Prayer[]{Prayer.PROTECT_FROM_MISSILES, Prayer.PROTECT_FROM_MAGIC})
			{
				Widget w = getPrayerWidget(prayer);
				if (w == null) continue;
				Rectangle r = new Rectangle(
					(int) w.getBounds().getX(), (int) w.getBounds().getY(),
					(int) w.getBounds().getWidth(), (int) w.getBounds().getHeight());
				graphics.setColor(new Color(255, 255, 0, 80));
				graphics.fill(r);
				Stroke prevStroke = graphics.getStroke();
				graphics.setStroke(new BasicStroke(2));
				graphics.setColor(Color.YELLOW);
				graphics.draw(r);
				graphics.setStroke(prevStroke);
			}

			// Draw "DETECT" countdown above the blob NPC
			NPC npc = infernoNPC.getNpc();
			Point canvasPoint = npc.getCanvasTextLocation(graphics, "DETECT", 0);
			if (canvasPoint != null)
			{
				graphics.setFont(new Font("Arial", Font.BOLD, 14));
				String text = "DETECT";
				java.awt.FontMetrics fm = graphics.getFontMetrics();
				int x = canvasPoint.getX() - fm.stringWidth(text) / 2;
				int y = canvasPoint.getY() - 20;

				graphics.setColor(Color.BLACK);
				graphics.drawString(text, x + 1, y + 1);
				graphics.setColor(Color.YELLOW);
				graphics.drawString(text, x, y);
			}
		}
	}
}
