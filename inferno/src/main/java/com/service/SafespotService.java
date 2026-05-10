package com.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCAttack;
import com.domain.npc.NPCType;
import com.domain.position.SafespotType;
import com.util.GeometryUtil;
import com.util.InfernoConstants;

@Singleton
@Getter
public class SafespotService
{
	private final Client client;
	private final GeometryUtil geometryUtil;
	private final NPCService npcService;

	private final Map<WorldPoint, Integer> safespotMap = new HashMap<>();
	private final Map<Integer, List<WorldPoint>> safespotAreas = new HashMap<>();
	private final List<WorldPoint> obstacles = new ArrayList<>();

	@Inject
	public SafespotService(Client client, GeometryUtil geometryUtil, NPCService npcService)
	{
		this.client = client;
		this.geometryUtil = geometryUtil;
		this.npcService = npcService;
	}

	public void clear()
	{
		safespotMap.clear();
		safespotAreas.clear();
		obstacles.clear();
	}

	public void clearSafespotMap()
	{
		safespotMap.clear();
		safespotAreas.clear();
	}

	public void addZukShieldSafespot(WorldPoint point, int colorSafeSpotId)
	{
		safespotMap.put(point, colorSafeSpotId);
	}

	public void calculateObstacles()
	{
		obstacles.clear();
		client.getNpcs().forEach(npc ->
			obstacles.addAll(npc.getWorldArea().toWorldPointList())
		);
	}

	public void calculateSafespots(WorldPoint playerLocation, int checkSize,
		Set<NPCType> enabledTypes, boolean includeJadMelee)
	{
		safespotMap.clear();

		int halfSize = checkSize / 2;
		for (int x = -halfSize; x <= halfSize; x++)
		{
			for (int y = -halfSize; y <= halfSize; y++)
			{
				WorldPoint checkLoc = playerLocation.dx(x).dy(y);
				if (obstacles.contains(checkLoc))
				{
					continue;
				}

				evaluateLocation(checkLoc, enabledTypes, includeJadMelee);
			}
		}
	}

	private void evaluateLocation(WorldPoint location, Set<NPCType> enabledTypes, boolean includeJadMelee)
	{
		for (InfernoNPC npc : npcService.getNpcs())
		{
			if (!enabledTypes.contains(npc.getType()))
			{
				continue;
			}

			if (!safespotMap.containsKey(location))
			{
				safespotMap.put(location, InfernoConstants.SAFESPOT_TOTAL);
			}

			boolean canAttack = canAttack(npc, location);
			boolean canMoveToAttack = canMoveToAttack(npc, location);

			if (canAttack || canMoveToAttack)
			{
				updateSafespotForAttackType(location, npc, includeJadMelee);
			}
		}
	}

	private boolean canAttack(InfernoNPC npc, WorldPoint target)
	{
		Integer cached = npc.getSafeSpotCache(target);
		if (cached != null)
		{
			return cached == 2;
		}

		boolean hasLos = geometryUtil.hasLineOfSight(
			target, npc.getNpc().getWorldLocation(),
			npc.getNpc().getWorldArea().getWidth(),
			npc.getNpc().getWorldArea().getHeight());

		boolean hasRange = npc.getType().getDefaultAttack() == NPCAttack.MELEE
			? npc.getNpc().getWorldArea().isInMeleeDistance(target)
			: npc.getNpc().getWorldArea().distanceTo(target) <= npc.getType().getRange();

		if (hasLos && hasRange)
		{
			npc.updateSafeSpotCache(target, 2);
		}

		return hasLos && hasRange;
	}

	private boolean canMoveToAttack(InfernoNPC npc, WorldPoint target)
	{
		Integer cached = npc.getSafeSpotCache(target);
		if (cached != null)
		{
			return cached == 1 || cached == 2;
		}

		boolean result = geometryUtil.canMoveToAttack(
			npc.getNpc().getWorldLocation(),
			npc.getNpc().getWorldArea().getWidth(),
			npc.getNpc().getWorldArea().getHeight(),
			target,
			npc.getType().getRange(),
			npc.getType().getDefaultAttack() == NPCAttack.MELEE,
			obstacles.stream()
				.filter(o -> !npc.getNpc().getWorldArea().toWorldPointList().contains(o))
				.collect(Collectors.toList())
		);

		if (result)
		{
			npc.updateSafeSpotCache(target, 1);
		}

		return result;
	}

	private void updateSafespotForAttackType(WorldPoint location, InfernoNPC npc, boolean includeJadMelee)
	{
		NPCAttack attack = npc.getType().getDefaultAttack();
		int code = safespotMap.getOrDefault(location, InfernoConstants.SAFESPOT_TOTAL);

		// Blobs can attack with BOTH magic AND ranged - add both contributions
		if (npc.isBlob())
		{
			code = addAttackToCode(code, NPCAttack.MAGIC);
			code = addAttackToCode(code, NPCAttack.RANGED);
		}
		else if (attack == NPCAttack.MELEE || attack == NPCAttack.MAGIC || attack == NPCAttack.RANGED)
		{
			code = addAttackToCode(code, attack);
		}

		// Jad melee threat when player is in melee distance
		if (npc.isJad() && includeJadMelee && npc.getNpc().getWorldArea().isInMeleeDistance(location))
		{
			code = addAttackToCode(code, NPCAttack.MELEE);
		}

		safespotMap.put(location, code);
	}

	/**
	 * Add an attack threat to the existing safespot code.
	 * Codes: 0=TOTAL, 1=MELEE, 2=RANGE, 3=MAGIC, 4=MELEE+RANGE, 5=MELEE+MAGIC, 6=RANGE+MAGIC, 7=ALL
	 */
	private static int addAttackToCode(int code, NPCAttack attack)
	{
		boolean melee = code == InfernoConstants.SAFESPOT_MELEE
			|| code == InfernoConstants.SAFESPOT_MELEE_RANGE
			|| code == InfernoConstants.SAFESPOT_MELEE_MAGIC
			|| code == InfernoConstants.SAFESPOT_ALL;
		boolean range = code == InfernoConstants.SAFESPOT_RANGE
			|| code == InfernoConstants.SAFESPOT_MELEE_RANGE
			|| code == InfernoConstants.SAFESPOT_RANGE_MAGIC
			|| code == InfernoConstants.SAFESPOT_ALL;
		boolean magic = code == InfernoConstants.SAFESPOT_MAGIC
			|| code == InfernoConstants.SAFESPOT_MELEE_MAGIC
			|| code == InfernoConstants.SAFESPOT_RANGE_MAGIC
			|| code == InfernoConstants.SAFESPOT_ALL;

		if (attack == NPCAttack.MELEE) melee = true;
		else if (attack == NPCAttack.RANGED) range = true;
		else if (attack == NPCAttack.MAGIC) magic = true;

		if (melee && range && magic) return InfernoConstants.SAFESPOT_ALL;
		if (range && magic) return InfernoConstants.SAFESPOT_RANGE_MAGIC;
		if (melee && magic) return InfernoConstants.SAFESPOT_MELEE_MAGIC;
		if (melee && range) return InfernoConstants.SAFESPOT_MELEE_RANGE;
		if (magic) return InfernoConstants.SAFESPOT_MAGIC;
		if (range) return InfernoConstants.SAFESPOT_RANGE;
		if (melee) return InfernoConstants.SAFESPOT_MELEE;
		return InfernoConstants.SAFESPOT_TOTAL;
	}

	public void calculateSafespotAreas()
	{
		safespotAreas.clear();
		for (Map.Entry<WorldPoint, Integer> entry : safespotMap.entrySet())
		{
			safespotAreas.computeIfAbsent(entry.getValue(), k -> new ArrayList<>()).add(entry.getKey());
		}
	}

	public SafespotType getSafespotType(WorldPoint point)
	{
		return SafespotType.fromCode(safespotMap.getOrDefault(point, InfernoConstants.SAFESPOT_NONE));
	}

	public List<WorldPoint> getSafespotPoints(int code)
	{
		return safespotAreas.getOrDefault(code, new ArrayList<>());
	}

	public void addObstacle(WorldPoint obstacle)
	{
		obstacles.add(obstacle);
	}
}
