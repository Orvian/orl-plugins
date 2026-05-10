package com.domain.position;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.util.InfernoConstants;

@AllArgsConstructor
@Getter
public enum SafespotType
{
	NONE(InfernoConstants.SAFESPOT_NONE, "None", null),
	TOTAL(InfernoConstants.SAFESPOT_TOTAL, "Safespot", Color.WHITE),
	MELEE(InfernoConstants.SAFESPOT_MELEE, "Melee", Color.RED),
	RANGE(InfernoConstants.SAFESPOT_RANGE, "Range", Color.GREEN),
	MAGIC(InfernoConstants.SAFESPOT_MAGIC, "Magic", Color.BLUE),
	MELEE_RANGE(InfernoConstants.SAFESPOT_MELEE_RANGE, "Melee+Range", new Color(255, 165, 0)),
	MELEE_MAGIC(InfernoConstants.SAFESPOT_MELEE_MAGIC, "Melee+Magic", new Color(255, 0, 255)),
	RANGE_MAGIC(InfernoConstants.SAFESPOT_RANGE_MAGIC, "Range+Magic", new Color(0, 255, 255)),
	ALL(InfernoConstants.SAFESPOT_ALL, "All", new Color(128, 0, 128));

	private final int code;
	private final String description;
	private final Color color;

	public Color getColor()
	{
		return color;
	}

	public static SafespotType fromCode(int code)
	{
		for (SafespotType type : values())
		{
			if (type.code == code)
			{
				return type;
			}
		}
		return NONE;
	}

	public boolean isSafespot()
	{
		return code == InfernoConstants.SAFESPOT_TOTAL;
	}

	public boolean requiresMeleePrayer()
	{
		return code == InfernoConstants.SAFESPOT_MELEE
			|| code == InfernoConstants.SAFESPOT_MELEE_RANGE
			|| code == InfernoConstants.SAFESPOT_MELEE_MAGIC
			|| code == InfernoConstants.SAFESPOT_ALL;
	}

	public boolean requiresRangePrayer()
	{
		return code == InfernoConstants.SAFESPOT_RANGE
			|| code == InfernoConstants.SAFESPOT_MELEE_RANGE
			|| code == InfernoConstants.SAFESPOT_RANGE_MAGIC
			|| code == InfernoConstants.SAFESPOT_ALL;
	}

	public boolean requiresMagicPrayer()
	{
		return code == InfernoConstants.SAFESPOT_MAGIC
			|| code == InfernoConstants.SAFESPOT_MELEE_MAGIC
			|| code == InfernoConstants.SAFESPOT_RANGE_MAGIC
			|| code == InfernoConstants.SAFESPOT_ALL;
	}
}
