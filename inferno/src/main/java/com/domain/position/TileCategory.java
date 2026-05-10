package com.domain.position;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Classification of every tile evaluated by PositioningService.
 * Priority ordering: STAND > MOVE_NEXT > OFF_TICK > PILLAR_SAFESPOT > KITE > SAFE > RISKY > DANGER
 * OFF_TICK: the specific tile to stand on to force ranger/mager (or blob/bat packs) behind a
 * pillar to attack on different ticks, enabling single-prayer coverage with zero damage.
 * Higher priority categories override lower ones when a tile qualifies for multiple.
 */
@AllArgsConstructor
@Getter
public enum TileCategory
{
	STAND(
		"Optimal Position",
		new Color(0, 255, 0, 180),
		new Color(0, 200, 0, 80),
		8
	),
	MOVE_NEXT(
		"Move here",
		new Color(0, 200, 255, 200),
		new Color(0, 150, 200, 70),
		7
	),
	OFF_TICK(
		"Off-tick",
		new Color(255, 165, 0, 230),
		new Color(200, 120, 0, 90),
		6
	),
	PILLAR_SAFESPOT(
		"Pillar",
		new Color(255, 255, 0, 200),
		new Color(200, 200, 0, 70),
		5
	),
	KITE(
		"Kite",
		new Color(150, 255, 150, 160),
		new Color(100, 200, 100, 50),
		4
	),
	SAFE(
		"Safe",
		new Color(180, 255, 180, 140),
		new Color(80, 180, 80, 40),
		3
	),
	RISKY(
		"Risky",
		new Color(255, 165, 0, 150),
		new Color(200, 130, 0, 50),
		2
	),
	DANGER(
		"Danger",
		new Color(255, 50, 50, 170),
		new Color(200, 0, 0, 60),
		1
	),
	BLOCKED(
		"Blocked",
		new Color(100, 100, 100, 120),
		new Color(60, 60, 60, 40),
		0
	);

	private final String label;
	private final Color borderColor;
	private final Color fillColor;
	private final int priority;

	public boolean isPositive()
	{
		return this == STAND || this == MOVE_NEXT || this == OFF_TICK
			|| this == PILLAR_SAFESPOT || this == KITE || this == SAFE;
	}

	public boolean isNegative()
	{
		return this == RISKY || this == DANGER;
	}

	public boolean showLabel()
	{
		return this == STAND || this == MOVE_NEXT || this == OFF_TICK || this == PILLAR_SAFESPOT;
	}
}
