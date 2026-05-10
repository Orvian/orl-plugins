package com.domain.npc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NpcID;
import net.runelite.api.Prayer;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import com.util.InfernoConstants;
import org.apache.commons.lang3.ArrayUtils;

@Getter
public class InfernoNPC
{
	private final NPC npc;
	private final NPCType type;
	private NPCAttack nextAttack;
	@Setter
	private int ticksTillNextAttack;
	@Setter
	private int idleTicks;
	private int lastAnimation;
	private boolean lastCanAttack;
	private final Map<WorldPoint, Integer> safeSpotCache;

	public InfernoNPC(NPC npc)
	{
		this.npc = npc;
		this.type = NPCType.typeFromId(npc.getId());
		this.nextAttack = type != null ? type.getDefaultAttack() : NPCAttack.UNKNOWN;
		this.ticksTillNextAttack = 0;
		this.lastAnimation = -1;
		this.lastCanAttack = false;
		this.idleTicks = 0;
		this.safeSpotCache = new HashMap<>();
	}

	public NPCType getType()
	{
		return type;
	}

	public void updateNextAttack(NPCAttack attack, int ticks)
	{
		this.idleTicks = 0;
		this.nextAttack = attack;
		this.ticksTillNextAttack = ticks;
	}

	public void updateNextAttack(NPCAttack attack)
	{
		this.nextAttack = attack;
	}

	public void setLastAnimation(int animation)
	{
		this.lastAnimation = animation;
	}

	public void setLastCanAttack(boolean canAttack)
	{
		this.lastCanAttack = canAttack;
	}

	public void updateSafeSpotCache(WorldPoint point, int value)
	{
		safeSpotCache.put(point, value);
	}

	public Integer getSafeSpotCache(WorldPoint point)
	{
		return safeSpotCache.get(point);
	}

	public void clearSafeSpotCache()
	{
		safeSpotCache.clear();
	}

	public boolean isAttacking()
	{
		return ticksTillNextAttack > 0;
	}

	public boolean isJad()
	{
		return type == NPCType.JAD;
	}

	public boolean isZuk()
	{
		return type == NPCType.ZUK;
	}

	public boolean isNibbler()
	{
		return type == NPCType.NIBBLER;
	}

	public boolean isBat()
	{
		return type == NPCType.BAT;
	}

	public boolean isBlob()
	{
		return type == NPCType.BLOB;
	}

	public boolean isMiniBlob()
	{
		return type == NPCType.MINI_BLOB;
	}

	public void setMiniBlobFixedAttackType()
	{
		int npcId = npc.getId();
		if (npcId == NpcID.JALAKREKMEJ)
		{
			this.updateNextAttack(NPCAttack.MAGIC, 4);
		}
		else if (npcId == NpcID.JALAKREKXIL)
		{
			this.updateNextAttack(NPCAttack.RANGED, 4);
		}
		else if (npcId == NpcID.JALAKREKKET)
		{
			this.updateNextAttack(NPCAttack.MELEE, 4);
		}
	}

	public boolean isHealer()
	{
		return type == NPCType.HEALER_JAD || type == NPCType.HEALER_ZUK;
	}

	public boolean canAttack(Client client, WorldPoint target)
	{
		Integer cached = safeSpotCache.get(target);
		if (cached != null)
		{
			return cached == 2;
		}

		WorldView worldView = client.getTopLevelWorldView();
		WorldArea targetArea = new WorldArea(target, 1, 1);
		boolean hasLos = targetArea.hasLineOfSightTo(worldView, npc.getWorldArea());
		boolean hasRange = type.getDefaultAttack() == NPCAttack.MELEE
			? npc.getWorldArea().isInMeleeDistance(target)
			: npc.getWorldArea().distanceTo(target) <= type.getRange();

		if (hasLos && hasRange)
		{
			safeSpotCache.put(target, 2);
		}

		return hasLos && hasRange;
	}

	public boolean canMoveToAttack(Client client, WorldPoint target, List<WorldPoint> obstacles)
	{
		Integer cached = safeSpotCache.get(target);
		if (cached != null)
		{
			return cached == 1 || cached == 2;
		}

		final List<WorldPoint> realObstacles = new java.util.ArrayList<>();
		if (obstacles != null)
		{
			for (WorldPoint obstacle : obstacles)
			{
				if (!npc.getWorldArea().toWorldPointList().contains(obstacle))
				{
					realObstacles.add(obstacle);
				}
			}
		}

		WorldArea targetArea = new WorldArea(target, 1, 1);
		WorldArea currentArea = npc.getWorldArea();
		WorldView worldView = client.getTopLevelWorldView();

		int steps = 0;
		while (steps < 30)
		{
			steps++;

			WorldArea predictedArea = currentArea.calculateNextTravellingPoint(worldView, targetArea, true, x ->
			{
				WorldArea obstacleArea = new WorldArea(x, 1, 1);
				return !realObstacles.stream().anyMatch(o -> obstacleArea.contains(o));
			});

			if (predictedArea == null)
			{
				return false;
			}

			boolean hasRange = type.getDefaultAttack() == NPCAttack.MELEE
				? predictedArea.isInMeleeDistance(target)
				: predictedArea.distanceTo(target) <= type.getRange();

			boolean hasLos = predictedArea.hasLineOfSightTo(worldView, targetArea);

			if (hasRange && hasLos)
			{
				safeSpotCache.put(target, 1);
				return true;
			}

			currentArea = predictedArea;
		}

		return false;
	}

	public boolean getLastCanAttack()
	{
		return lastCanAttack;
	}

	public void gameTick(Client client, WorldPoint lastPlayerLocation, boolean finalPhase, int ticksSinceFinalPhase)
	{
		safeSpotCache.clear();
		this.idleTicks += 1;

		if (ticksTillNextAttack > 0)
		{
			this.ticksTillNextAttack--;
		}

		// Jad animation detection
		if (this.type == NPCType.JAD && this.npc.getAnimation() != -1 && this.npc.getAnimation() != this.lastAnimation)
		{
			final NPCAttack currentAttack = attackFromAnimation(this.npc.getAnimation());
			if (currentAttack != null && currentAttack != NPCAttack.UNKNOWN)
			{
				this.updateNextAttack(currentAttack, this.type.getTicksAfterAnimation());
			}
		}

		if (ticksTillNextAttack <= 0)
		{
			switch (this.type)
			{
				case ZUK:
					if (this.npc.getAnimation() == InfernoConstants.TZKAL_ZUK)
					{
						if (finalPhase)
						{
							if (ticksSinceFinalPhase > 3)
							{
								this.updateNextAttack(this.type.getDefaultAttack(), 7);
							}
						}
						else
						{
							this.updateNextAttack(this.type.getDefaultAttack(), 10);
						}
					}
					break;
				case JAD:
					if (this.nextAttack != NPCAttack.UNKNOWN)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), 8);
					}
					break;
				case BLOB:
					if (!this.lastCanAttack && this.couldAttackPrevTick(client, lastPlayerLocation))
					{
						this.updateNextAttack(NPCAttack.UNKNOWN, 3);
					}
					else if (!this.lastCanAttack && this.canAttack(client, client.getLocalPlayer().getWorldLocation()))
					{
						this.updateNextAttack(NPCAttack.UNKNOWN, 4);
					}
					else if (this.npc.getAnimation() != -1)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), this.type.getTicksAfterAnimation());
					}
					break;
				case MINI_BLOB:
					// Refresh fixed attack type to ensure it's not lost
					this.setMiniBlobFixedAttackType();
					break;
				case BAT:
					if (this.canAttack(client, client.getLocalPlayer().getWorldLocation())
						&& this.npc.getAnimation() != InfernoConstants.JAL_MEJRAH_STAND
						&& this.npc.getAnimation() != -1)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), this.type.getTicksAfterAnimation());
					}
					break;
				case MELEE:
				case RANGER:
				case MAGE:
					if (this.npc.getAnimation() == InfernoConstants.JAL_IMKOT
						|| this.npc.getAnimation() == InfernoConstants.JAL_XIL_RANGE_ATTACK
						|| this.npc.getAnimation() == InfernoConstants.JAL_XIL_MELEE_ATTACK
						|| this.npc.getAnimation() == InfernoConstants.JAL_ZEK_MAGE_ATTACK
						|| this.npc.getAnimation() == InfernoConstants.JAL_ZEK_MELEE_ATTACK)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), this.type.getTicksAfterAnimation());
					}
					else if (this.npc.getAnimation() == 7600)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), 12);
					}
					else if (this.npc.getAnimation() == 7611)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), 8);
					}
					break;
				default:
					if (this.npc.getAnimation() != -1)
					{
						this.updateNextAttack(this.type.getDefaultAttack(), this.type.getTicksAfterAnimation());
					}
					break;
			}
		}

		// Blob prayer detection - only applies to regular blobs, not mini-blobs
		if (this.type == NPCType.BLOB && this.ticksTillNextAttack == 3
			&& client.getLocalPlayer().getWorldLocation().distanceTo(this.npc.getWorldArea()) <= NPCType.BLOB.getRange())
		{
			NPCAttack nextBlobAttack = NPCAttack.UNKNOWN;
			if (client.isPrayerActive(Prayer.PROTECT_FROM_MISSILES))
			{
				nextBlobAttack = NPCAttack.MAGIC;
			}
			else if (client.isPrayerActive(Prayer.PROTECT_FROM_MAGIC))
			{
				nextBlobAttack = NPCAttack.RANGED;
			}

			this.updateNextAttack(nextBlobAttack);
		}

		lastAnimation = this.npc.getAnimation();
		lastCanAttack = this.canAttack(client, client.getLocalPlayer().getWorldLocation());
	}

	private boolean couldAttackPrevTick(Client client, WorldPoint lastPlayerLocation)
	{
		return new WorldArea(lastPlayerLocation, 1, 1).hasLineOfSightTo(
			client.getTopLevelWorldView(), this.npc.getWorldArea());
	}

	public static NPCAttack attackFromAnimation(int animationId)
	{
		int[] meleeIds = {InfernoConstants.JAL_NIB, InfernoConstants.JAL_AK_MELEE_ATTACK, InfernoConstants.JAL_IMKOT, InfernoConstants.JAL_XIL_MELEE_ATTACK, InfernoConstants.JAL_ZEK_MELEE_ATTACK};
		int[] rangedIds = {InfernoConstants.JAL_MEJRAH, InfernoConstants.JAL_AK_RANGE_ATTACK, InfernoConstants.JAL_XIL_RANGE_ATTACK, InfernoConstants.JALTOK_JAD_RANGE_ATTACK};
		int[] magicIds = {InfernoConstants.JAL_AK_MAGIC_ATTACK, InfernoConstants.JAL_ZEK_MAGE_ATTACK, InfernoConstants.JALTOK_JAD_MAGE_ATTACK};
		if (ArrayUtils.contains(meleeIds, animationId)) return NPCAttack.MELEE;
		if (ArrayUtils.contains(rangedIds, animationId)) return NPCAttack.RANGED;
		if (ArrayUtils.contains(magicIds, animationId)) return NPCAttack.MAGIC;
		return null;
	}
}
