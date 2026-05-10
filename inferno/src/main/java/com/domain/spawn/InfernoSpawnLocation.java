/*
 * Copyright (c) 2026, Open-RuneLite
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.domain.spawn;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Getter
@Slf4j
public enum InfernoSpawnLocation
{
	NORTH_WEST(10, 50),
	NORTH(30, 50),
	NORTH_EAST(50, 50),
	WEST(10, 30),
	CENTER(30, 30),
	EAST(50, 30),
	SOUTH_WEST(10, 10),
	SOUTH(30, 10),
	SOUTH_EAST(50, 10);

	private final int regionX;
	private final int regionY;

	InfernoSpawnLocation(final int regionX, final int regionY)
	{
		this.regionX = regionX;
		this.regionY = regionY;
	}

	/**
	 * @param sVal Spawn Value (0-14)
	 * @return InfernoSpawnLocation based on spawn value
	 */
	public static InfernoSpawnLocation lookup(int sVal)
	{
		switch (sVal)
		{
			case 0:
			case 7:
			case 14:
			{
				return InfernoSpawnLocation.NORTH_WEST;
			}

			case 1:
			case 8:
			{
				return InfernoSpawnLocation.WEST;
			}

			case 2:
			case 9:
			{
				return InfernoSpawnLocation.SOUTH_WEST;
			}

			case 3:
			case 10:
			{
				return InfernoSpawnLocation.SOUTH;
			}

			case 4:
			case 11:
			{
				return InfernoSpawnLocation.SOUTH_EAST;
			}

			case 5:
			case 12:
			{
				return InfernoSpawnLocation.EAST;
			}

			case 6:
			case 13:
			{
				return InfernoSpawnLocation.CENTER;
			}
		}

		log.debug("Invalid sVal -> {}", sVal);
		return null;
	}

	/**
	 * Get display name for the location
	 */
	public String getDisplayName()
	{
		switch (this)
		{
			case NORTH_WEST: return "NW";
			case NORTH: return "N";
			case NORTH_EAST: return "NE";
			case WEST: return "W";
			case CENTER: return "C";
			case EAST: return "E";
			case SOUTH_WEST: return "SW";
			case SOUTH: return "S";
			case SOUTH_EAST: return "SE";
			default: return "?";
		}
	}
}
