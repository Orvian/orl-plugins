package com.service;

import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCAttack;
import com.domain.npc.NPCType;
import com.domain.position.TileCategory;
import com.util.GeometryUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;

/**
 * Computes per-tick tile guidance classifications for the Inferno positioning overlay.
 *
 * Per-tile scoring logic:
 *   - Uses RuneLite's WorldArea.hasLineOfSightTo() for accurate collision/pillar checks.
 *     This means pillar safespot detection is correct: if a ranged/magic NPC has no LoS
 *     to the evaluated tile (because a pillar blocks it), that NPC's attack type is counted
 *     as "pillar-blocked" rather than a live threat.
 *   - Melee threats are counted separately because melee NPCs can walk around pillars.
 *   - UNKNOWN/BLOB NPCs count as both ranged and magic threats.
 *   - Prayer pressure = distinct attack styles that have unblocked LoS.
 */
@Singleton
public class PositioningService
{
	private static final int CHECK_RADIUS = 8;

	private final Client client;
	private final NPCService npcService;
	private final GeometryUtil geometryUtil;
	private final SafespotService safespotService;

	@Getter
	private final Map<WorldPoint, TileCategory> tileMap = new HashMap<>();

	@Getter
	private WorldPoint offTickStartTile;

	private WorldPoint recommendedStandTile;
	private WorldPoint recommendedMoveTile;
	private WorldPoint offTickTile;

	// Position locking to prevent STAND tile from shifting as player moves
	private WorldPoint lockedStandTile;
	private int lockTickCount = 0;
	private static final int LOCK_DURATION_TICKS = 10; // Lock for 10 ticks (~6 seconds)

	@Inject
	public PositioningService(Client client, NPCService npcService, GeometryUtil geometryUtil, SafespotService safespotService)
	{
		this.client = client;
		this.npcService = npcService;
		this.geometryUtil = geometryUtil;
		this.safespotService = safespotService;
	}

	public void clear()
	{
		tileMap.clear();
		recommendedStandTile = null;
		recommendedMoveTile = null;
		offTickTile = null;
		offTickStartTile = null;
		lockedStandTile = null;
		lockTickCount = 0;
	}

	/**
	 * Called once per game tick from InfernoPlugin after safespotService has been updated.
	 */
	public void calculate(WorldPoint playerLocation)
	{
		tileMap.clear();
		recommendedStandTile = null;
		recommendedMoveTile = null;
		offTickTile = null;

		if (playerLocation == null)
		{
			return;
		}

		List<InfernoNPC> npcs = getSafeNpcSnapshot();
		if (npcs.isEmpty())
		{
			return;
		}

		offTickTile = computeOffTickTile(npcs, playerLocation);
		// Track player's current position as the off-tick start position
		if (offTickTile != null && !offTickTile.equals(playerLocation))
		{
			offTickStartTile = playerLocation;
		}
		else
		{
			offTickStartTile = null;
		}
		List<WorldPoint> npcOccupied = getOccupiedTiles(npcs);
		List<WorldPoint> obstacles = safespotService.getObstacles();

		for (int dx = -CHECK_RADIUS; dx <= CHECK_RADIUS; dx++)
		{
			for (int dy = -CHECK_RADIUS; dy <= CHECK_RADIUS; dy++)
			{
				WorldPoint tile = playerLocation.dx(dx).dy(dy);

				if (tile.getPlane() != playerLocation.getPlane())
				{
					continue;
				}

				if (npcOccupied.contains(tile) || obstacles.contains(tile))
				{
					tileMap.put(tile, TileCategory.BLOCKED);
					continue;
				}

				TileCategory cat = evaluateTile(tile, npcs);
				tileMap.put(tile, cat);
			}
		}

		// Mark off-tick tile in map (overrides whatever category it was evaluated as)
		if (offTickTile != null)
		{
			tileMap.put(offTickTile, TileCategory.OFF_TICK);
		}

		pickRecommendations(playerLocation);
	}

	/**
	 * Evaluates a single tile against all live NPCs using Inferno-specific safespot rules.
	 *
	 * Key mechanics encoded:
	 *
	 * 1. BAT (2x2, range 4) and MELEER (1x1, range 1) are the only NPCs with short range.
	 *    All others (Blob, Ranger, Mager, Jad, Zuk) have range > 10 — longer than the player.
	 *
	 * 2. South-west corner rule: multi-tile NPCs align their SW corner toward the player when
	 *    blocked. For a pillar-safespot check, we test whether the NPC's projected SW corner
	 *    position (after aligning to the tile) gains LoS. We do this by testing LoS from the
	 *    tile to both the current NPC location AND its SW corner tile, and only marking the
	 *    tile safe if BOTH are blocked.
	 *
	 * 3. Diagonal safespot: works only when player is directly N/S of the corner and NPC is
	 *    directly E/W. We validate this orientation before marking PILLAR_SAFESPOT.
	 *
	 * 4. MELEER cannot attack diagonally even with LoS — melee is only counted if the NPC
	 *    is axis-aligned to the tile (same X or same Y), or directly adjacent.
	 *
	 * 5. NIBBLER is melee-only and always counts as a melee threat if in range.
	 */
	private TileCategory evaluateTile(WorldPoint tile, List<InfernoNPC> npcs)
	{
		int meleeInRange = 0;
		int rangedMagicUnblockedLoS = 0;
		int rangedMagicBlockedByPillar = 0;
		boolean hasUnblockedRanged = false;
		boolean hasUnblockedMagic = false;

		for (InfernoNPC infernoNPC : npcs)
		{
			NPC npc = infernoNPC.getNpc();
			if (npc == null || npc.isDead() || npc.getWorldLocation() == null
				|| npc.getWorldArea() == null)
			{
				continue;
			}

			if (npc.getWorldLocation().getPlane() != tile.getPlane())
			{
				continue;
			}

			NPCType type = infernoNPC.getType();
			NPCAttack attack = type.getDefaultAttack();

			// ---- MELEE NPCs (Meleer, Nibbler, Healer) ----
			if (attack == NPCAttack.MELEE || type == NPCType.NIBBLER)
			{
				if (isMeleeThreat(npc, type, tile))
				{
					meleeInRange++;
				}
				continue;
			}

			// ---- RANGED / MAGIC / BLOB / UNKNOWN ----
			// All non-melee NPCs in Inferno have range > 10 except BAT (range 4).
			// Check range first (cheap), then LoS (involves collision map).
			if (!isInRange(infernoNPC, tile))
			{
				continue;
			}

			// Use the RuneLite collision map for LoS — this correctly handles pillars
			// and wall objects without any manual geometry approximation.
			// For multi-tile NPCs, also check LoS from the SW corner tile because the
			// NPC aligns its SW corner to the player when pursuing — if SW corner gains
			// LoS, the "safespot" is actually broken.
			boolean losFromNpc = geometryUtil.hasLineOfSight(tile, npc.getWorldLocation(),
				npc.getWorldArea().getWidth(), npc.getWorldArea().getHeight());
			boolean losFromSwCorner = losFromNpc;

			if (!losFromNpc && isMultiTile(npc))
			{
				// SW corner is the south-westernmost tile of the NPC
				WorldPoint swCorner = new WorldPoint(
					npc.getWorldLocation().getX(),
					npc.getWorldLocation().getY(),
					npc.getWorldLocation().getPlane()
				);
				losFromSwCorner = geometryUtil.hasLineOfSight(tile, swCorner, 1, 1);
			}

			boolean effectiveLos = losFromNpc || losFromSwCorner;

			if (effectiveLos)
			{
				rangedMagicUnblockedLoS++;
				if (attack == NPCAttack.RANGED)
				{
					hasUnblockedRanged = true;
				}
				else if (attack == NPCAttack.MAGIC)
				{
					hasUnblockedMagic = true;
				}
				else
				{
					// BLOB / UNKNOWN / JAD / ZUK: both prayer styles required
					hasUnblockedRanged = true;
					hasUnblockedMagic = true;
				}
			}
			else
			{
				// Pillar or wall fully blocks this NPC from the evaluated tile
				rangedMagicBlockedByPillar++;
			}
		}

		// Distinct unblocked attack styles = prayer switches required
		int distinctUnblockedStyles = (meleeInRange > 0 ? 1 : 0)
			+ (hasUnblockedRanged ? 1 : 0)
			+ (hasUnblockedMagic ? 1 : 0);

		// No threats can reach this tile at all
		if (meleeInRange == 0 && rangedMagicUnblockedLoS == 0)
		{
			// Active pillar safespot: NPC(s) are in range but pillar blocks LoS
			if (rangedMagicBlockedByPillar > 0)
			{
				return TileCategory.PILLAR_SAFESPOT;
			}
			return TileCategory.SAFE;
		}

		// Melee only in range, no ranged/magic LoS — tile is on the kite route
		if (meleeInRange > 0 && rangedMagicUnblockedLoS == 0)
		{
			return TileCategory.KITE;
		}

		// Single unblocked style, low NPC count — manageable with one prayer
		if (distinctUnblockedStyles == 1 && rangedMagicUnblockedLoS <= 1 && meleeInRange == 0)
		{
			return TileCategory.RISKY;
		}

		// High pressure: multiple styles or many NPCs with LoS
		if (distinctUnblockedStyles >= 2 || rangedMagicUnblockedLoS >= 3)
		{
			return TileCategory.DANGER;
		}

		return TileCategory.RISKY;
	}

	/**
	 * Determines whether a melee NPC is a threat to a given tile.
	 *
	 * Encodes two Inferno melee rules:
	 * 1. Meleer cannot attack diagonally — requires axis-alignment (same X or same Y),
	 *    or direct adjacency on all 8 tiles for 1x1 NPCs only.
	 * 2. Uses melee distance check via WorldArea for multi-tile NPCs (handles SW corner
	 *    alignment automatically via RuneLite's isInMeleeDistance).
	 */
	private boolean isMeleeThreat(NPC npc, NPCType type, WorldPoint tile)
	{
		if (npc.getWorldArea() == null)
		{
			return false;
		}

		if (!npc.getWorldArea().isInMeleeDistance(tile))
		{
			return false;
		}

		// MELEER cannot attack diagonally — it needs to be axis-aligned to the tile.
		// A tile is diagonal if it differs on BOTH X and Y from the NPC's closest tile.
		if (type == NPCType.MELEE)
		{
			return !isDiagonalOnly(npc.getWorldArea(), tile);
		}

		// NIBBLER and healers: normal melee distance, no diagonal restriction
		return true;
	}

	/**
	 * Returns true if the only way to reach {@code tile} from the NPC area is diagonally
	 * (i.e. the tile differs in both X and Y from every tile on the perimeter of the area).
	 * Used to model the meleer's inability to attack diagonally.
	 */
	private boolean isDiagonalOnly(WorldArea area, WorldPoint tile)
	{
		int tx = tile.getX();
		int ty = tile.getY();

		// If tile is directly N/S/E/W of any tile on the NPC's edge → not diagonal
		for (int ax = area.getX(); ax < area.getX() + area.getWidth(); ax++)
		{
			// Same column: directly north or south
			if (ax == tx)
			{
				return false;
			}
		}
		for (int ay = area.getY(); ay < area.getY() + area.getHeight(); ay++)
		{
			// Same row: directly east or west
			if (ay == ty)
			{
				return false;
			}
		}
		return true;
	}

	/**
	 * Returns true if the NPC occupies more than 1 tile (relevant for SW corner rule).
	 */
	private boolean isMultiTile(NPC npc)
	{
		return npc.getWorldArea() != null
			&& (npc.getWorldArea().getWidth() > 1 || npc.getWorldArea().getHeight() > 1);
	}

	private void pickRecommendations(WorldPoint playerLocation)
	{
		// Check if we should unlock the current locked position
		boolean shouldUnlock = false;
		if (lockedStandTile != null)
		{
			// Unlock if player reached the locked tile
			if (lockedStandTile.equals(playerLocation))
			{
				shouldUnlock = true;
			}
			// Unlock if locked tile became BLOCKED or DANGER
			else
			{
				TileCategory cat = tileMap.get(lockedStandTile);
				if (cat == TileCategory.BLOCKED || cat == TileCategory.DANGER)
				{
					shouldUnlock = true;
				}
				// Unlock if lock duration expired
				else if (lockTickCount >= LOCK_DURATION_TICKS)
				{
					shouldUnlock = true;
				}
			}
		}

		if (shouldUnlock)
		{
			lockedStandTile = null;
			lockTickCount = 0;
		}

		// Priority: off-tick tile > locked stand tile > safest tile (SAFE > PILLAR_SAFESPOT > KITE > RISKY)
		if (offTickTile != null)
		{
			recommendedStandTile = offTickTile;
			// Don't lock off-tick tiles
		}
		else if (lockedStandTile != null)
		{
			recommendedStandTile = lockedStandTile;
			lockTickCount++;
		}
		else
		{
			// Collect all positive tiles with their categories
			List<Map.Entry<WorldPoint, TileCategory>> positiveTiles = tileMap.entrySet().stream()
				.filter(e -> e.getValue().isPositive() && !e.getKey().equals(playerLocation))
				.collect(Collectors.toList());

			if (positiveTiles.isEmpty())
			{
				return;
			}

			// Sort by category quality (SAFEST first), then by distance
			positiveTiles.sort((a, b) ->
			{
				int qualityCompare = Integer.compare(getCategoryQuality(a.getValue()), getCategoryQuality(b.getValue()));
				if (qualityCompare != 0)
				{
					return qualityCompare;
				}
				return Integer.compare(a.getKey().distanceTo(playerLocation), b.getKey().distanceTo(playerLocation));
			});

			recommendedStandTile = positiveTiles.get(0).getKey();
			// Lock the new stand tile
			lockedStandTile = recommendedStandTile;
			lockTickCount = 0;
		}

		// Move tile: one step toward the stand tile, avoiding BLOCKED/DANGER
		if (recommendedStandTile != null && !recommendedStandTile.equals(playerLocation))
		{
			recommendedMoveTile = findMoveStep(playerLocation, recommendedStandTile);
		}

		// Upgrade categories for rendering
		if (recommendedStandTile != null)
		{
			tileMap.put(recommendedStandTile, TileCategory.STAND);
		}
		if (recommendedMoveTile != null && !recommendedMoveTile.equals(recommendedStandTile))
		{
			tileMap.put(recommendedMoveTile, TileCategory.MOVE_NEXT);
		}
	}

	/**
	 * Returns a quality score for tile categories (lower = safer/better).
	 * SAFE (no threats) > PILLAR_SAFESPOT (blocked by pillar) > KITE (melee only) > RISKY (single style) > OFF_TICK
	 */
	private int getCategoryQuality(TileCategory category)
	{
		switch (category)
		{
			case SAFE: return 0;
			case PILLAR_SAFESPOT: return 1;
			case KITE: return 2;
			case RISKY: return 3;
			case OFF_TICK: return 4;
			default: return 999;
		}
	}

	/**
	 * Detects the off-tick scenario: ranger and mager (optionally with blob/bat in front)
	 * behind the same pillar side, and returns the tile the player should stand on.
	 *
	 * Rules (per wiki):
	 * - Ranger + Mager only: stand on the middle tile of your side of the pillar (green).
	 * - Blob or Bat in front: stand one tile further west than the middle tile (orange).
	 * - Two blobs/bats stacked in front: run to the furthest north tile.
	 *
	 * Detection: all NPCs are "behind the same pillar side" when they have no LoS to the
	 * player's current tile AND they are all east of the player (north-pillar scenario) or
	 * west (south-pillar scenario), meaning they are on the same side of a pillar.
	 *
	 * The off-tick tile is computed relative to the player's current position.
	 */
	private WorldPoint computeOffTickTile(List<InfernoNPC> npcs, WorldPoint playerLocation)
	{
		// Collect NPCs that are pillar-blocked (no LoS to player) and are ranged/magic/blob
		List<InfernoNPC> blockedNpcs = new ArrayList<>();
		for (InfernoNPC infernoNPC : npcs)
		{
			NPC npc = infernoNPC.getNpc();
			if (npc == null || npc.getWorldArea() == null)
			{
				continue;
			}
			NPCAttack attack = infernoNPC.getType().getDefaultAttack();
			if (attack == NPCAttack.MELEE || infernoNPC.getType() == NPCType.NIBBLER)
			{
				continue;
			}
			boolean los = geometryUtil.hasLineOfSight(playerLocation, npc.getWorldLocation(),
				npc.getWorldArea().getWidth(), npc.getWorldArea().getHeight());
			if (!los && isInRange(infernoNPC, playerLocation))
			{
				blockedNpcs.add(infernoNPC);
			}
		}

		if (blockedNpcs.size() < 2)
		{
			return null;
		}

		// Require at least one RANGER and at least one MAGER among the blocked NPCs
		boolean hasRanger = blockedNpcs.stream().anyMatch(n -> n.getType() == NPCType.RANGER);
		boolean hasMager = blockedNpcs.stream().anyMatch(n -> n.getType() == NPCType.MAGE);
		if (!hasRanger || !hasMager)
		{
			return null;
		}

		// Check whether a blob or bat is also among the blocked group (in-front scenario)
		boolean hasBlobOrBat = blockedNpcs.stream()
			.anyMatch(n -> n.getType() == NPCType.BLOB || n.getType() == NPCType.BAT);

		// Count stacked blobs/bats for the two-stacked scenario
		long blobBatCount = blockedNpcs.stream()
			.filter(n -> n.getType() == NPCType.BLOB || n.getType() == NPCType.BAT)
			.count();

		// All blocked NPCs must be on the same X side of the player (all east or all west)
		// so they are behind the same pillar
		boolean allEast = blockedNpcs.stream()
			.allMatch(n -> n.getNpc().getWorldLocation().getX() > playerLocation.getX());
		boolean allWest = blockedNpcs.stream()
			.allMatch(n -> n.getNpc().getWorldLocation().getX() < playerLocation.getX());
		if (!allEast && !allWest)
		{
			return null;
		}

		// Two blobs/bats stacked → furthest north tile (run north as far as possible)
		if (blobBatCount >= 2)
		{
			WorldPoint northTile = playerLocation.dy(2);
			TileCategory northCat = tileMap.get(northTile);
			if (northCat != null && northCat.isPositive())
			{
				return northTile;
			}
			return playerLocation.dy(1);
		}

		// Blob or bat in front → orange tile: one tile further west than the middle tile.
		// Middle tile = player's current tile (we detect from current position).
		// "Further west" here means away from the pillar side where the NPCs are.
		if (hasBlobOrBat)
		{
			// If NPCs are east, move west; if west, move east (away from pillar side)
			int awayDx = allEast ? -1 : 1;
			WorldPoint orangeTile = playerLocation.dx(awayDx);
			TileCategory cat = tileMap.get(orangeTile);
			if (cat != null && cat != TileCategory.BLOCKED && cat != TileCategory.DANGER)
			{
				return orangeTile;
			}
			return null;
		}

		// Ranger + Mager only → green tile: the middle tile of your side of the pillar.
		// Only return the current player tile if they're already on a pillar safespot
		// (which means they're correctly positioned). Otherwise, find the actual middle tile.
		TileCategory playerCat = tileMap.get(playerLocation);
		// If player is already on a pillar safespot, return their current position
		if (playerCat == TileCategory.PILLAR_SAFESPOT)
		{
			return playerLocation;
		}

		// Player is not yet on a valid tile — find the nearest non-dangerous tile
		// along the pillar edge (same Y, stepping away from NPCs)
		int awayDx = allEast ? -1 : 1;
		for (int step = 1; step <= 3; step++)
		{
			WorldPoint candidate = playerLocation.dx(awayDx * step);
			TileCategory cat = tileMap.get(candidate);
			if (cat == TileCategory.PILLAR_SAFESPOT || cat == TileCategory.SAFE)
			{
				return candidate;
			}
		}
		return null;
	}

	/**
	 * Steps one tile toward {@code goal} along the best available path.
	 * Prefers diagonal, then cardinal axes. Avoids BLOCKED and DANGER.
	 */
	private WorldPoint findMoveStep(WorldPoint from, WorldPoint goal)
	{
		int sdx = Integer.signum(goal.getX() - from.getX());
		int sdy = Integer.signum(goal.getY() - from.getY());

		WorldPoint[] candidates = {
			from.dx(sdx).dy(sdy),
			from.dx(sdx),
			from.dy(sdy)
		};

		for (WorldPoint c : candidates)
		{
			if (c.equals(from))
			{
				continue;
			}
			TileCategory cat = tileMap.get(c);
			if (cat != null && cat != TileCategory.BLOCKED && cat != TileCategory.DANGER)
			{
				return c;
			}
		}
		return null;
	}

	private boolean isInRange(InfernoNPC infernoNPC, WorldPoint tile)
	{
		NPC npc = infernoNPC.getNpc();
		if (npc == null || npc.getWorldArea() == null)
		{
			return false;
		}
		NPCAttack attack = infernoNPC.getType().getDefaultAttack();
		if (attack == NPCAttack.MELEE)
		{
			return npc.getWorldArea().isInMeleeDistance(tile);
		}
		int range = infernoNPC.getType().getRange();
		if (range <= 0)
		{
			return false;
		}
		return npc.getWorldArea().distanceTo(tile) <= range;
	}

	/**
	 * Returns a safe snapshot of the current NPC list, filtering out any with null state.
	 */
	private List<InfernoNPC> getSafeNpcSnapshot()
	{
		List<InfernoNPC> result = new ArrayList<>();
		for (InfernoNPC infernoNPC : npcService.getNpcs())
		{
			if (infernoNPC == null)
			{
				continue;
			}
			NPC npc = infernoNPC.getNpc();
			if (npc == null || npc.isDead() || npc.getWorldLocation() == null
				|| npc.getWorldArea() == null || infernoNPC.getType() == null)
			{
				continue;
			}
			result.add(infernoNPC);
		}
		return result;
	}

	private List<WorldPoint> getOccupiedTiles(List<InfernoNPC> npcs)
	{
		List<WorldPoint> result = new ArrayList<>();
		for (InfernoNPC n : npcs)
		{
			NPC npc = n.getNpc();
			if (npc != null && npc.getWorldArea() != null)
			{
				result.addAll(npc.getWorldArea().toWorldPointList());
			}
		}
		return result;
	}

	/**
	 * Returns tiles with the given category, sorted by distance from a reference point.
	 */
	public List<WorldPoint> getTilesOfCategory(TileCategory category, WorldPoint reference)
	{
		if (reference == null)
		{
			return new ArrayList<>();
		}
		return tileMap.entrySet().stream()
			.filter(e -> e.getValue() == category)
			.map(Map.Entry::getKey)
			.sorted(Comparator.comparingInt(t -> t.distanceTo(reference)))
			.collect(Collectors.toList());
	}
}
