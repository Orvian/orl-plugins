package com.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class InfernoConstants
{
	public static final int INFERNO_REGION = 9043;
	public static final String VERSION = "0.0.1";

	// Animation IDs
	public static final int JAL_NIB = 7574;
	public static final int JAL_MEJRAH = 7578;
	public static final int JAL_MEJRAH_STAND = 7577;
	public static final int JAL_AK_RANGE_ATTACK = 7581;
	public static final int JAL_AK_MELEE_ATTACK = 7582;
	public static final int JAL_AK_MAGIC_ATTACK = 7583;
	public static final int JAL_IMKOT = 7597;
	public static final int JAL_XIL_MELEE_ATTACK = 7604;
	public static final int JAL_XIL_RANGE_ATTACK = 7605;
	public static final int JAL_ZEK_MAGE_ATTACK = 7610;
	public static final int JAL_ZEK_MELEE_ATTACK = 7612;
	public static final int JALTOK_JAD_MAGE_ATTACK = 7592;
	public static final int JALTOK_JAD_RANGE_ATTACK = 7593;
	public static final int TZKAL_ZUK = 7566;

	public static final int BLOB_DEATH_ANIMATION = 7587;
	public static final int NIBBLER_DEATH_ANIMATION = 7576;

	// Prayer Widget
	public static final int PRAYER_GROUP_ID = 541;
	public static final int PRAYER_WIDGET_PROTECT_MAGIC = 21;
	public static final int PRAYER_WIDGET_PROTECT_RANGE = 22;
	public static final int PRAYER_WIDGET_PROTECT_MELEE = 23;

	// Overlay dimensions
	public static final int TICK_PIXEL_SIZE = 22;
	public static final int BOX_WIDTH = 22;
	public static final int BOX_HEIGHT = 18;

	// Safespot type codes
	public static final int SAFESPOT_NONE = -1;
	public static final int SAFESPOT_TOTAL = 0;
	public static final int SAFESPOT_MELEE = 1;
	public static final int SAFESPOT_RANGE = 2;
	public static final int SAFESPOT_MAGIC = 3;
	public static final int SAFESPOT_MELEE_RANGE = 4;
	public static final int SAFESPOT_MELEE_MAGIC = 5;
	public static final int SAFESPOT_RANGE_MAGIC = 6;
	public static final int SAFESPOT_ALL = 7;

	// Zuk shield tracking
	public static final int ZUK_SHIELD_CORNER_TICKS_DEFAULT = -2;
	public static final int ZUK_PAUSE_HP = 600;
	public static final int ZUK_RESUME_HP = 480;
	public static final int ZUK_SHIELD_TICKS_IN_CORNER = 4;

	// SetTimer defaults (seconds)
	public static final int SET_TIME_SECONDS = 3 * 60 + 30;
	public static final int JAD_TIME_SECONDS = 1 * 60 + 45;
}
