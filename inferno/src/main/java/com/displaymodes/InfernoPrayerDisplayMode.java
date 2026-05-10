package com.displaymodes;

public enum InfernoPrayerDisplayMode
{
	PRAYER_TAB,
	BOTTOM_RIGHT,
	BOTH;

	public boolean isWidget()
	{
		return this == PRAYER_TAB || this == BOTH;
	}

	public boolean isBottomRight()
	{
		return this == BOTTOM_RIGHT || this == BOTH;
	}
}
