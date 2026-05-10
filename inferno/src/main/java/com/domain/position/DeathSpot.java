package com.domain.position;

import lombok.Getter;
import net.runelite.api.coords.LocalPoint;

@Getter
public class DeathSpot
{
	private final LocalPoint location;
	private int ticksRemaining;

	public DeathSpot(LocalPoint location, int ticks)
	{
		this.location = location;
		this.ticksRemaining = ticks;
	}

	public void tick()
	{
		ticksRemaining--;
	}

	public boolean isExpired()
	{
		return ticksRemaining <= 0;
	}
}
