package com.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import lombok.Setter;

@Singleton
@Getter
public class WaveService
{
	private static final Pattern WAVE_PATTERN = Pattern.compile("Wave: (\\d+)");

	@Setter
	private int currentWave = -1;

	public int getWave()
	{
		return currentWave;
	}

	@Inject
	public WaveService()
	{
	}

	public boolean parseWaveMessage(String message)
	{
		if (!message.contains("Wave:"))
		{
			return false;
		}

		try
		{
			String substring = message.substring(message.indexOf(": ") + 2);
			currentWave = Integer.parseInt(substring.substring(0, substring.indexOf('<')));
			return true;
		}
		catch (Exception e)
		{
			return false;
		}
	}

	public int getCurrentWave()
	{
		return currentWave;
	}

	public int getNextWave()
	{
		if (currentWave == -1 || currentWave >= 69)
		{
			return -1;
		}
		return currentWave + 1;
	}

	public boolean isInWave(int wave)
	{
		return currentWave == wave;
	}

	public boolean isZukWave()
	{
		return currentWave == 69;
	}

	public boolean isJadWave()
	{
		return currentWave == 67 || currentWave == 68;
	}

	public boolean isActive()
	{
		return currentWave > 0;
	}

	public void reset()
	{
		currentWave = -1;
	}
}
