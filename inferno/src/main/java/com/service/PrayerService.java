package com.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Prayer;
import com.config.InfernoConfig;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCAttack;
import com.domain.npc.NPCType;

@Singleton
@Getter
public class PrayerService
{
	private final Client client;
	private final NPCService npcService;
	private final InfernoConfig config;

	private final Map<Integer, Map<NPCAttack, Integer>> upcomingAttacks = new HashMap<>();
	private NPCAttack closestAttack;
	private int closestTick;
	private int closestPriority;
	private long lastTick;

	@Inject
	public PrayerService(Client client, NPCService npcService, InfernoConfig config)
	{
		this.client = client;
		this.npcService = npcService;
		this.config = config;
	}

	public void clear()
	{
		upcomingAttacks.clear();
		closestAttack = null;
		closestTick = Integer.MAX_VALUE;
		closestPriority = Integer.MAX_VALUE;
		lastTick = 0;
	}

	public void calculateUpcomingAttacks(boolean detectBlobDetectionTick)
	{
		upcomingAttacks.clear();
		closestAttack = null;
		closestTick = Integer.MAX_VALUE;
		closestPriority = Integer.MAX_VALUE;
		lastTick = System.currentTimeMillis();

		for (InfernoNPC npc : npcService.getNpcs())
		{
			if (npc.getTicksTillNextAttack() <= 0)
			{
				continue;
			}

			// Only show prayer helper for NPCs that can attack the player
			if (!npc.canAttack(client, client.getLocalPlayer().getWorldLocation()))
			{
				continue;
			}

			// Allow blobs with UNKNOWN attack through if they qualify for detection tick
			boolean isBlobDetection = npc.isBlob() && detectBlobDetectionTick && npc.getTicksTillNextAttack() >= 4;
			if (npc.getNextAttack() == NPCAttack.UNKNOWN && !isBlobDetection)
			{
				continue;
			}

			int ticks = npc.getTicksTillNextAttack();
			NPCAttack attack = npc.getNextAttack();
			int priority = npc.getType().getPriority();

			// Skip NPCs based on their prayer helper config
			if (npc.isBat() && !config.prayerBat())
			{
				continue;
			}
			// Nibblers never show prayer helper
			if (npc.isNibbler())
			{
				continue;
			}
			// Zuk has no prayer to protect against
			if (npc.getType() == NPCType.ZUK)
			{
				continue;
			}
			if (npc.isBlob() && !config.prayerBlob())
			{
				continue;
			}
			// Mini-blobs always show prayer indicators (bypass blob config)
			if (npc.getType() == NPCType.MINI_BLOB && !config.prayerBlob())
			{
				continue;
			}
			if (npc.getType() == NPCType.MELEE && !config.prayerMeleer())
			{
				continue;
			}
			if (npc.getType() == NPCType.RANGER && !config.prayerRanger())
			{
				continue;
			}
			if (npc.getType() == NPCType.MAGE && !config.prayerMage())
			{
				continue;
			}
			if (npc.isJad() && !config.prayerJad())
			{
				continue;
			}
			if (npc.isHealer() && !config.prayerHealerJad())
			{
				continue;
			}

			// Handle blob detection tick logic (exclude mini-blobs which have fixed attack types)
			if (npc.isBlob() && !npc.isMiniBlob() && detectBlobDetectionTick && ticks >= 4)
			{
				addBlobDetectionTicks(npc, ticks);
			}
			// Only add actual attack if blob detection logic didn't run
			if (!(npc.isBlob() && !npc.isMiniBlob() && detectBlobDetectionTick && ticks >= 4))
			{
				addAttack(ticks, attack, priority);
			}
		}

		calculateClosestAttack();
	}

	private void addBlobDetectionTicks(InfernoNPC npc, int ticks)
	{
		int priority = npc.getType().getPriority();
		int detectTick = ticks - 3;

		upcomingAttacks.computeIfAbsent(detectTick, k -> new HashMap<>());
		upcomingAttacks.computeIfAbsent(ticks, k -> new HashMap<>());
		upcomingAttacks.computeIfAbsent(ticks - 4, k -> new HashMap<>());

		// Complex blob detection logic from original
		Map<NPCAttack, Integer> detectTickMap = upcomingAttacks.get(detectTick);
		Map<NPCAttack, Integer> attackTickMap = upcomingAttacks.get(ticks);
		Map<NPCAttack, Integer> earlyTickMap = upcomingAttacks.get(ticks - 4);

		// If there's already a magic attack on the detection tick, group them
		if (hasAttack(detectTickMap, NPCAttack.MAGIC))
		{
			if (detectTickMap.get(NPCAttack.MAGIC) > priority)
			{
				detectTickMap.put(NPCAttack.MAGIC, priority);
			}
		}
		// If there's already a ranged attack on the detection tick, group them
		else if (hasAttack(detectTickMap, NPCAttack.RANGED))
		{
			if (detectTickMap.get(NPCAttack.RANGED) > priority)
			{
				detectTickMap.put(NPCAttack.RANGED, priority);
			}
		}
		// If there's going to be a magic attack on the blob attack tick, pray range on the detect tick
		else if (hasAttack(attackTickMap, NPCAttack.MAGIC) || hasAttack(earlyTickMap, NPCAttack.MAGIC))
		{
			if (!hasAttack(detectTickMap, NPCAttack.RANGED) || detectTickMap.get(NPCAttack.RANGED) > priority)
			{
				detectTickMap.put(NPCAttack.RANGED, priority);
			}
		}
		// If there's going to be a ranged attack on the blob attack tick, pray magic on the detect tick
		else if (hasAttack(attackTickMap, NPCAttack.RANGED) || hasAttack(earlyTickMap, NPCAttack.RANGED))
		{
			if (!hasAttack(detectTickMap, NPCAttack.MAGIC) || detectTickMap.get(NPCAttack.MAGIC) > priority)
			{
				detectTickMap.put(NPCAttack.MAGIC, priority);
			}
		}
		// If there's no magic or ranged attack on the detection tick, default to magic
		else
		{
			detectTickMap.put(NPCAttack.MAGIC, priority);
		}
	}

	private boolean hasAttack(Map<NPCAttack, Integer> map, NPCAttack attack)
	{
		return map != null && map.containsKey(attack);
	}

	private void addAttack(int tick, NPCAttack attack, int priority)
	{
		upcomingAttacks.computeIfAbsent(tick, k -> new HashMap<>());
		Map<NPCAttack, Integer> attacksAtTick = upcomingAttacks.get(tick);

		if (!attacksAtTick.containsKey(attack) || attacksAtTick.get(attack) > priority)
		{
			attacksAtTick.put(attack, priority);
		}
	}

	private void calculateClosestAttack()
	{
		for (Map.Entry<Integer, Map<NPCAttack, Integer>> tickEntry : upcomingAttacks.entrySet())
		{
			int tick = tickEntry.getKey();
			for (Map.Entry<NPCAttack, Integer> attackEntry : tickEntry.getValue().entrySet())
			{
				NPCAttack attack = attackEntry.getKey();
				int priority = attackEntry.getValue();

				if (tick < closestTick || (tick == closestTick && priority < closestPriority))
				{
					closestAttack = attack;
					closestTick = tick;
					closestPriority = priority;
				}
			}
		}
	}

	public Optional<NPCAttack> getAttackForTick(int tick)
	{
		Map<NPCAttack, Integer> attacks = upcomingAttacks.get(tick);
		if (attacks == null || attacks.isEmpty())
		{
			return Optional.empty();
		}

		return attacks.entrySet().stream()
			.min(Comparator.comparingInt(Map.Entry::getValue))
			.map(Map.Entry::getKey);
	}

	public boolean isPrayingCorrectly()
	{
		if (closestAttack == null || closestAttack.getPrayer() == null)
		{
			return true;
		}

		return client.isPrayerActive(closestAttack.getPrayer());
	}

	public boolean shouldIndicatePrayer()
	{
		return closestAttack != null && closestAttack.getPrayer() != null;
	}

	public Prayer getRecommendedPrayer()
	{
		return closestAttack != null ? closestAttack.getPrayer() : null;
	}

	public Map<NPCAttack, Integer> getAttacksAtTick(int tick)
	{
		return upcomingAttacks.getOrDefault(tick, new HashMap<>());
	}

	public int getThreatLevel()
	{
		if (closestAttack == null)
		{
			return 0;
		}

		// Calculate threat based on tick distance and attack priority
		int tickThreat = Math.max(0, 5 - closestTick); // 1 tick = 4, 2 ticks = 3, etc.
		int priorityThreat = Math.max(0, 5 - closestPriority); // Lower priority = stronger monster

		// Count attacks on the closest tick
		Map<NPCAttack, Integer> attacksAtTick = upcomingAttacks.get(closestTick);
		int attackCount = attacksAtTick != null ? attacksAtTick.size() : 1;
		int countThreat = Math.min(3, attackCount - 1); // 1 attack = 0, 2 = 1, 3+ = 2

		return tickThreat + priorityThreat + countThreat;
	}
}
