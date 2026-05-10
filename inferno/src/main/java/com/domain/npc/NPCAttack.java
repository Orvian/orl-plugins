package com.domain.npc;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;

@AllArgsConstructor
@Getter
public enum NPCAttack
{
	MELEE("Melee", Prayer.PROTECT_FROM_MELEE, Skill.ATTACK, Color.RED, 1),
	RANGED("Range", Prayer.PROTECT_FROM_MISSILES, Skill.RANGED, Color.GREEN, 15),
	MAGIC("Magic", Prayer.PROTECT_FROM_MAGIC, Skill.MAGIC, Color.BLUE, 15),
	UNKNOWN("Unknown", null, null, Color.WHITE, 0);

	private final String name;
	private final Prayer prayer;
	private final Skill skill;
	private final Color color;
	private final int range;

	public Prayer getPrayer()
	{
		return prayer;
	}
}
