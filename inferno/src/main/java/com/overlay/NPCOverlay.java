package com.overlay;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import com.config.InfernoConfig;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCAttack;
import com.domain.npc.NPCType;
import com.service.NPCService;
import com.service.SafespotService;
import com.service.ZukShieldService;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

public class NPCOverlay extends Overlay
{
	private static final int TICK_PIXEL_SIZE = 22;

	private final Client client;
	private final InfernoConfig config;
	private final NPCService npcService;
	private final SafespotService safespotService;
	private final SkillIconManager iconManager;
	private final ZukShieldService zukShieldService;

	@Inject
	public NPCOverlay(Client client, InfernoConfig config, NPCService npcService, SafespotService safespotService, SkillIconManager iconManager, ZukShieldService zukShieldService)
	{
		this.client = client;
		this.config = config;
		this.npcService = npcService;
		this.safespotService = safespotService;
		this.iconManager = iconManager;
		this.zukShieldService = zukShieldService;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		for (InfernoNPC npc : npcService.getNpcs())
		{
			if (npc.getNpc().getConvexHull() == null)
			{
				continue;
			}

			renderNPC(graphics, npc);
		}

		return null;
	}

	private void renderNPC(Graphics2D graphics, InfernoNPC npc)
	{
		renderNPCOverlay(graphics, npc);
		renderTicks(graphics, npc);
		renderTicksOnZukShield(graphics, npc);
		renderAttackIcon(graphics, npc);
	}

	private void renderNPCOverlay(Graphics2D graphics, InfernoNPC npc)
	{
		if (!shouldRenderOverlay(npc))
		{
			return;
		}

		Color color = getNPCOverlayColor(npc);
		if (color != null)
		{
			OverlayUtil.renderPolygon(graphics, npc.getNpc().getConvexHull(), color);
		}
	}

	private boolean shouldRenderOverlay(InfernoNPC npc)
	{
		return isTypeEnabled(npc.getType())
			&& (isNormalSafespots(npc) && (isNonSafespotted(npc) || isTemporarySafespotted(npc) || isSafespotted(npc))
			|| isNibblerOverlay(npc)
			|| isJadHealerOverlay(npc) || isZukHealerOverlay(npc));
	}

	private boolean isTypeEnabled(NPCType type)
	{
		return true;
	}

	private boolean isNormalSafespots(InfernoNPC npc)
	{
		switch (npc.getType())
		{
			case BAT: return config.safespotsBat();
			case BLOB: return config.safespotsBlob();
			case MELEE: return config.safespotsMeleer();
			case RANGER: return config.safespotsRanger();
			case MAGE: return config.safespotsMage();
			case HEALER_JAD: return config.safespotsHealerJad();
			case JAD: return config.safespotsJad();
			default: return false;
		}
	}

	private boolean isNonSafespotted(InfernoNPC npc)
	{
		return config.indicateNonSafespotted()
			&& npc.canAttack(client, client.getLocalPlayer().getWorldLocation());
	}

	private boolean isTemporarySafespotted(InfernoNPC npc)
	{
		return config.indicateTemporarySafespotted()
			&& npc.canMoveToAttack(client, client.getLocalPlayer().getWorldLocation(), safespotService.getObstacles());
	}

	private boolean isSafespotted(InfernoNPC npc)
	{
		return config.indicateSafespotted()
			&& !npc.canAttack(client, client.getLocalPlayer().getWorldLocation());
	}

	private boolean isNibblerOverlay(InfernoNPC npc)
	{
		return npc.isNibbler() && config.indicateNibblers();
	}

	private boolean isJadHealerOverlay(InfernoNPC npc)
	{
		return npc.getType() == NPCType.HEALER_JAD
			&& config.indicateActiveHealerJad()
			&& npc.getNpc().getInteracting() != client.getLocalPlayer();
	}

	private boolean isZukHealerOverlay(InfernoNPC npc)
	{
		return npc.getType() == NPCType.HEALER_ZUK
			&& config.indicateActiveHealerZuk()
			&& npc.getNpc().getInteracting() != client.getLocalPlayer();
	}

	private Color getNPCOverlayColor(InfernoNPC npc)
	{
		if (isNonSafespotted(npc))
		{
			return Color.RED;
		}
		if (isTemporarySafespotted(npc))
		{
			return Color.YELLOW;
		}
		if (npc.isNibbler())
		{
			return getNibblerColor(npc);
		}
		if (npc.getType() == NPCType.HEALER_JAD && isJadHealerOverlay(npc))
		{
			return Color.CYAN;
		}
		if (npc.getType() == NPCType.HEALER_ZUK && isZukHealerOverlay(npc))
		{
			return Color.CYAN;
		}
		if (config.indicateSafespotted())
		{
			return Color.GREEN;
		}
		return null;
	}

	private Color getNibblerColor(InfernoNPC npc)
	{
		if (npc == npcService.getCentralNibbler() && config.indicateCentralNibbler())
		{
			return Color.BLUE;
		}
		if (config.indicateFrozenNibblers() && npc.getLastCanAttack())
		{
			return Color.GREEN;
		}
		return Color.CYAN;
	}

	private void renderTicks(Graphics2D graphics, InfernoNPC npc)
	{
		if (!shouldRenderTicks(npc))
		{
			return;
		}

		String text = String.valueOf(npc.getTicksTillNextAttack());
		Point point = npc.getNpc().getCanvasTextLocation(graphics, text, npc.getNpc().getLogicalHeight() + 30);

		if (point != null)
		{
			OverlayUtil.renderTextLocation(graphics, point, text, npc.getType().getColor());
		}
	}

	private void renderTicksOnZukShield(Graphics2D graphics, InfernoNPC npc)
	{
		if (!config.ticksOnNpcZukShield() || npc.getType() != NPCType.ZUK)
		{
			return;
		}

		NPC zukShield = zukShieldService.getZukShield();
		if (zukShield == null || npc.getTicksTillNextAttack() <= 0)
		{
			return;
		}

		String text = String.valueOf(npc.getTicksTillNextAttack());
		Point point = zukShield.getCanvasTextLocation(graphics, text, zukShield.getLogicalHeight() + 30);

		if (point != null)
		{
			OverlayUtil.renderTextLocation(graphics, point, text, npc.getType().getColor());
		}
	}

	private boolean shouldRenderTicks(InfernoNPC npc)
	{
		if (npc.getTicksTillNextAttack() <= 0)
		{
			return false;
		}

		// Check per-NPC type config for ticks
		switch (npc.getType())
		{
			case BAT: return config.ticksOnNpcBat();
			case BLOB: return config.ticksOnNpcBlob();
			case MELEE: return config.ticksOnNpcMeleer();
			case RANGER: return config.ticksOnNpcRanger();
			case MAGE: return config.ticksOnNpcMage();
			case JAD: return config.ticksOnNpcJad();
			case HEALER_JAD: return config.ticksOnNpcHealerJad();
			case ZUK: return config.ticksOnNpcZuk();
			default: return false;
		}
	}

	private void renderAttackIcon(Graphics2D graphics, InfernoNPC npc)
	{
		if (!config.npcAttackIcon() || npc.getNextAttack() == NPCAttack.UNKNOWN)
		{
			return;
		}

		BufferedImage icon = getAttackIcon(npc.getNextAttack());
		if (icon == null)
		{
			return;
		}

		Point point = npc.getNpc().getCanvasImageLocation(icon, npc.getNpc().getLogicalHeight());
		point = new Point(point.getX() - icon.getWidth() / 2, point.getY() - icon.getHeight() / 2);

		OverlayUtil.renderImageLocation(graphics, point, icon);
	}

	private BufferedImage getAttackIcon(NPCAttack attack)
	{
		switch (attack)
		{
			case MELEE: return iconManager.getSkillImage(Skill.ATTACK);
			case RANGED: return iconManager.getSkillImage(Skill.RANGED);
			case MAGIC: return iconManager.getSkillImage(Skill.MAGIC);
			default: return null;
		}
	}
}
