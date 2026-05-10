package com.domain.npc;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.api.NpcID;

@AllArgsConstructor
@Getter
public enum NPCType
{
	NIBBLER("Nibbler", new int[]{NpcID.JALNIB}, NPCAttack.MELEE, 4, 99, 100, Color.CYAN),
	BAT("Bat", new int[]{NpcID.JALMEJRAH}, NPCAttack.RANGED, 3, 4, 7, Color.MAGENTA),
	BLOB("Blob", new int[]{NpcID.JALAK}, NPCAttack.UNKNOWN, 6, 15, 4, Color.YELLOW),
	MINI_BLOB("Mini Blob", new int[]{NpcID.JALAKREKMEJ, NpcID.JALAKREKXIL, NpcID.JALAKREKKET}, NPCAttack.UNKNOWN, 6, 15, 4, Color.ORANGE),
	MELEE("Meleer", new int[]{NpcID.JALIMKOT}, NPCAttack.MELEE, 4, 1, 3, Color.RED),
	RANGER("Ranger", new int[]{NpcID.JALXIL, NpcID.JALXIL_7702}, NPCAttack.RANGED, 4, 98, 2, Color.GREEN),
	MAGE("Mager", new int[]{NpcID.JALZEK, NpcID.JALZEK_7703}, NPCAttack.MAGIC, 4, 98, 1, Color.BLUE),
	JAD("Jad", new int[]{NpcID.JALTOKJAD, NpcID.JALTOKJAD_7704, NpcID.JALTOKJAD_10623}, NPCAttack.UNKNOWN, 3, 99, 0, Color.ORANGE),
	HEALER_JAD("Healer (Jad)", new int[]{NpcID.YTHURKOT, NpcID.YTHURKOT_7701, NpcID.YTHURKOT_7705, NpcID.YTHURKOT_10624}, NPCAttack.MELEE, 4, 1, 6, Color.PINK),
	ZUK("Zuk", new int[]{NpcID.TZKALZUK}, NPCAttack.UNKNOWN, 10, 99, 99, Color.WHITE),
	HEALER_ZUK("Healer (Zuk)", new int[]{NpcID.JALMEJJAK, 10624}, NPCAttack.MELEE, -1, 99, 100, Color.PINK);

	private final String name;
	private final int[] npcIds;
	private final NPCAttack defaultAttack;
	private final int ticksAfterAnimation;
	private final int range;
	private final int priority;
	private final Color color;

	public static NPCType typeFromId(int npcId)
	{
		for (NPCType type : values())
		{
			for (int id : type.getNpcIds())
			{
				if (id == npcId)
				{
					return type;
				}
			}
		}
		return null;
	}

	public boolean matchesId(int npcId)
	{
		for (int id : npcIds)
		{
			if (id == npcId)
			{
				return true;
			}
		}
		return false;
	}
}
