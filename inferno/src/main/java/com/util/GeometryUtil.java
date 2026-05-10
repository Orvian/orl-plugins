package com.util;

import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;

@Singleton
public class GeometryUtil
{
	private final Client client;

	@Inject
	public GeometryUtil(Client client)
	{
		this.client = client;
	}

	public boolean hasLineOfSight(WorldPoint from, WorldPoint to, int width, int height)
	{
		WorldArea fromArea = new WorldArea(from, 1, 1);
		WorldArea toArea = new WorldArea(to, width, height);
		return fromArea.hasLineOfSightTo(client.getTopLevelWorldView(), toArea);
	}

	public boolean isInMeleeDistance(WorldPoint attacker, WorldPoint target, int attackerWidth, int attackerHeight)
	{
		WorldArea attackerArea = new WorldArea(attacker, attackerWidth, attackerHeight);
		return attackerArea.isInMeleeDistance(target);
	}

	public int distanceTo(WorldPoint from, WorldPoint to, int width, int height)
	{
		WorldArea area = new WorldArea(from, width, height);
		return area.distanceTo(to);
	}

	public boolean canMoveToAttack(WorldPoint npcLoc, int npcWidth, int npcHeight, WorldPoint target,
		int attackRange, boolean meleeAttack, List<WorldPoint> obstacles)
	{
		WorldArea currentArea = new WorldArea(npcLoc, npcWidth, npcHeight);
		WorldArea targetArea = new WorldArea(target, 1, 1);

		int steps = 0;
		while (steps < 30)
			{
			steps++;

			WorldArea predictedArea = currentArea.calculateNextTravellingPoint(client.getTopLevelWorldView(), targetArea, true, x ->
			{
				WorldArea obstacleArea = new WorldArea(x, 1, 1);
				return !obstacles.stream().anyMatch(obstacle -> obstacleArea.contains(obstacle));
			});

			if (predictedArea == null)
			{
				return false;
			}

			boolean hasRange = meleeAttack
				? predictedArea.isInMeleeDistance(target)
				: predictedArea.distanceTo(target) <= attackRange;

			boolean hasLos = predictedArea.hasLineOfSightTo(client.getTopLevelWorldView(), targetArea);

			if (hasRange && hasLos)
			{
				return true;
			}

			currentArea = predictedArea;
		}

		return false;
	}

	public WorldPoint calculatePredictedPosition(WorldPoint current, WorldPoint lastPosition,
		int ticksRemaining, int positiveXCoord, int negativeXCoord, int ticksLeftInCorner, int lastNonZeroDelta)
	{
		if (positiveXCoord == -1 || negativeXCoord == -1)
		{
			return current;
		}

		int delta = current.getX() - (lastPosition != null ? lastPosition.getX() : current.getX());
		int direction = delta != 0 ? delta : lastNonZeroDelta;

		int nextX = current.getX();

		if (direction > 0)
		{
			nextX += ticksRemaining;
			if (nextX > positiveXCoord)
			{
				nextX -= ticksLeftInCorner;
				if (nextX <= positiveXCoord)
				{
					nextX = positiveXCoord;
				}
				else
				{
					nextX = positiveXCoord - nextX + positiveXCoord;
				}
			}
		}
		else
		{
			nextX -= ticksRemaining;
			if (nextX < negativeXCoord)
			{
				nextX += ticksLeftInCorner;
				if (nextX >= negativeXCoord)
				{
					nextX = negativeXCoord;
				}
				else
				{
					nextX = negativeXCoord - nextX + negativeXCoord;
				}
			}
		}

		return new WorldPoint(nextX, current.getY(), current.getPlane());
	}
}
