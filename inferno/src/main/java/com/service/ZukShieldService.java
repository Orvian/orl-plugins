package com.service;

import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import com.util.GeometryUtil;
import com.util.InfernoConstants;

@Singleton
@Getter
public class ZukShieldService
{
	private final GeometryUtil geometryUtil;

	private NPC zukShield;
	private NPC zuk;
	private WorldPoint lastPosition;
	private WorldPoint basePosition;
	private int cornerTicks = InfernoConstants.ZUK_SHIELD_CORNER_TICKS_DEFAULT;
	private int lastDelta = 0;
	private int lastNonZeroDelta = 0;
	private int ticksLeftInCorner = -1;
	private int negativeXCoord = -1;
	private int positiveXCoord = -1;
	private boolean inFinalPhase = false;
	private boolean finalPhaseTick = false;
	private int ticksSinceFinalPhase = 0;

	@Inject
	public ZukShieldService(GeometryUtil geometryUtil)
	{
		this.geometryUtil = geometryUtil;
	}

	public void reset()
	{
		zukShield = null;
		zuk = null;
		lastPosition = null;
		basePosition = null;
		cornerTicks = InfernoConstants.ZUK_SHIELD_CORNER_TICKS_DEFAULT;
		lastDelta = 0;
		lastNonZeroDelta = 0;
		ticksLeftInCorner = -1;
		negativeXCoord = -1;
		positiveXCoord = -1;
		inFinalPhase = false;
		finalPhaseTick = false;
		ticksSinceFinalPhase = 0;
	}

	public void setZukShield(NPC shield)
	{
		this.zukShield = shield;
	}

	public void setZuk(NPC zuk)
	{
		this.zuk = zuk;
	}

	public void resetShieldTracking()
	{
		cornerTicks = InfernoConstants.ZUK_SHIELD_CORNER_TICKS_DEFAULT;
		lastPosition = null;
		basePosition = null;
		lastNonZeroDelta = 0;
		lastDelta = 0;
		ticksLeftInCorner = -1;
		negativeXCoord = -1;
		positiveXCoord = -1;
		inFinalPhase = false;
		finalPhaseTick = false;
		ticksSinceFinalPhase = 0;
	}

	public void updateShieldTracking()
	{
		if (zukShield == null)
		{
			return;
		}

		WorldPoint current = zukShield.getWorldLocation();

		if (lastPosition != null && lastPosition.getX() != current.getX() && cornerTicks == -2)
		{
			basePosition = lastPosition;
			cornerTicks = -1;
		}

		if (lastPosition != null)
		{
			int delta = current.getX() - lastPosition.getX();

			if (delta != 0)
			{
				lastNonZeroDelta = delta;
			}

			if (lastDelta == 0 && delta != 0)
			{
				ticksLeftInCorner = InfernoConstants.ZUK_SHIELD_TICKS_IN_CORNER;
			}

			if (delta == 0)
			{
				updateCornerCoordinates(current);
				if (ticksLeftInCorner > 0)
				{
					ticksLeftInCorner--;
				}
			}

			lastDelta = delta;
		}

		lastPosition = current;
	}

	public void setFinalPhase(boolean finalPhase)
	{
		inFinalPhase = finalPhase;
		if (!finalPhase)
		{
			finalPhaseTick = false;
			ticksSinceFinalPhase = 0;
		}
	}

	private void updateCornerCoordinates(WorldPoint current)
	{
		if (lastNonZeroDelta > 0)
		{
			positiveXCoord = current.getX();
		}
		else if (lastNonZeroDelta < 0)
		{
			negativeXCoord = current.getX();
		}
	}

	public WorldPoint predictShieldPosition(int ticksTilZukAttack)
	{
		if (zukShield == null || positiveXCoord == -1 || negativeXCoord == -1)
		{
			return null;
		}

		int adjustedTicks = inFinalPhase ? ticksTilZukAttack : ticksTilZukAttack - 1;
		if (adjustedTicks < 1)
		{
			if (inFinalPhase)
			{
				return null;
			}
			adjustedTicks = 10;
		}

		WorldPoint current = zukShield.getWorldLocation();
		return geometryUtil.calculatePredictedPosition(
			current, lastPosition, adjustedTicks,
			positiveXCoord, negativeXCoord, ticksLeftInCorner, lastNonZeroDelta);
	}

	public void startFinalPhase()
	{
		inFinalPhase = true;
		ticksSinceFinalPhase = 1;
		finalPhaseTick = true;
	}

	public void tickFinalPhase()
	{
		if (finalPhaseTick)
		{
			finalPhaseTick = false;
		}
		else if (inFinalPhase)
		{
			ticksSinceFinalPhase++;
		}
	}

	public boolean isInFinalPhase()
	{
		return inFinalPhase;
	}

	public int getTicksSinceFinalPhase()
	{
		return ticksSinceFinalPhase;
	}

	public NPC getZuk()
	{
		return zuk;
	}

	public boolean hasValidShieldTracking()
	{
		return positiveXCoord != -1 && negativeXCoord != -1;
	}

	public void advanceCornerTicks()
	{
		if (cornerTicks == -1)
		{
			cornerTicks = 0;
		}
	}

	public String getShieldDirection()
	{
		if (lastNonZeroDelta > 0)
		{
			return "RIGHT";
		}
		else if (lastNonZeroDelta < 0)
		{
			return "LEFT";
		}
		return "CENTER";
	}
}
