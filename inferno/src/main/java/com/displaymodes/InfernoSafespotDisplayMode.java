package com.displaymodes;

import lombok.AccessLevel;
import lombok.Getter;

@Getter(AccessLevel.PACKAGE)
public enum InfernoSafespotDisplayMode
{
	OFF("Off"),
	AREA("Area");

	final private String name;

	InfernoSafespotDisplayMode(String name)
	{
		this.name = name;
	}

	@Override
	public String toString()
	{
		return this.name;
	}
}
