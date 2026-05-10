package com.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCType;

@Singleton
@Getter
public class NPCService
{
	private final List<InfernoNPC> npcs = new ArrayList<>();
	private InfernoNPC centralNibbler;

	@Inject
	public NPCService()
	{
	}

	public List<InfernoNPC> getNpcs()
	{
		return npcs;
	}

	public void addNPC(InfernoNPC npc)
	{
		if (npc.getType() == NPCType.BLOB)
		{
			npcs.add(npc);
		}
		else
		{
			npcs.add(0, npc);
		}
	}

	public void removeNPC(NPC npc)
	{
		npcs.removeIf(infernoNPC -> infernoNPC.getNpc() == npc);
		if (centralNibbler != null && centralNibbler.getNpc() == npc)
		{
			centralNibbler = null;
		}
	}

	public void clear()
	{
		npcs.clear();
		centralNibbler = null;
	}

	public Optional<InfernoNPC> findByNPC(NPC npc)
	{
		return npcs.stream()
			.filter(infernoNPC -> infernoNPC.getNpc() == npc)
			.findFirst();
	}

	public List<InfernoNPC> getNPCsByType(NPCType type)
	{
		return npcs.stream()
			.filter(npc -> npc.getType() == type)
			.collect(Collectors.toList());
	}

	public Optional<InfernoNPC> getZuk()
	{
		return npcs.stream()
			.filter(InfernoNPC::isZuk)
			.findFirst();
	}

	public boolean hasZuk()
	{
		return getZuk().isPresent();
	}

	public void calculateCentralNibbler(WorldPoint playerLocation)
	{
		List<InfernoNPC> nibblers = getNPCsByType(NPCType.NIBBLER);
		if (nibblers.isEmpty())
		{
			centralNibbler = null;
			return;
		}

		InfernoNPC bestNibbler = null;
		int bestAmountInArea = 0;
		int bestDistance = Integer.MAX_VALUE;

		for (InfernoNPC nibbler : nibblers)
		{
			int amountInArea = 0;
			int distance = nibbler.getNpc().getWorldLocation().distanceTo(playerLocation);

			for (InfernoNPC check : nibblers)
			{
				if (check.getNpc().getWorldArea().distanceTo(nibbler.getNpc().getWorldArea()) <= 1)
				{
					amountInArea++;
				}
			}

			if (amountInArea > bestAmountInArea
				|| (amountInArea == bestAmountInArea && distance < bestDistance))
			{
				bestNibbler = nibbler;
				bestAmountInArea = amountInArea;
				bestDistance = distance;
			}
		}

		centralNibbler = bestNibbler;
	}

	public void updateNibblersForFrozenStatus()
	{
		if (centralNibbler == null)
		{
			return;
		}

		WorldPoint centralLocation = centralNibbler.getNpc().getWorldLocation();
		for (InfernoNPC npc : getNPCsByType(NPCType.NIBBLER))
		{
			npc.setLastCanAttack(npc.getNpc().getWorldLocation().distanceTo(centralLocation) <= 1);
		}
	}
}
