package com.service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.coords.LocalPoint;
import com.domain.position.DeathSpot;

@Singleton
@Getter
public class DeathSpotService
{
	private final List<DeathSpot> deathSpots = new ArrayList<>();

	@Inject
	public DeathSpotService()
	{
	}

	public void addDeathSpot(LocalPoint location, int ticks)
	{
		deathSpots.add(new DeathSpot(location, ticks));
	}

	public void tick()
	{
		Iterator<DeathSpot> iterator = deathSpots.iterator();
		while (iterator.hasNext())
		{
			DeathSpot spot = iterator.next();
			spot.tick();
			if (spot.isExpired())
			{
				iterator.remove();
			}
		}
	}

	public void clear()
	{
		deathSpots.clear();
	}

	public List<DeathSpot> getActiveSpots()
	{
		return new ArrayList<>(deathSpots);
	}
}
