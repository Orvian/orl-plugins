package com.settimer;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Timer;
import java.util.TimerTask;
import lombok.ToString;
import net.runelite.client.ui.overlay.infobox.InfoBox;
import com.InfernoPlugin;

@ToString
public class ZukSetTimer extends InfoBox
{
	private static Timer timer;

	private ZukSetTimerState state;

	private int currentTime = 3 * 60 + 30;

	public ZukSetTimerState getState()
	{
		return state;
	}

	public void setState(ZukSetTimerState state)
	{
		this.state = state;
	}

	public int getCurrentTime()
	{
		return currentTime;
	}

	private static final int SET_TIME = 3 * 60 + 30; // 3:30
	private static final int JAD_TIME = 1 * 60 + 45; // 1:45
	private static final int DELAYED_START_TIME = 45; // 45 seconds delay after Zuk spawns

	private final InfernoPlugin plugin;

	public ZukSetTimer(BufferedImage image, InfernoPlugin plugin)
	{
		super(image, plugin);

		this.plugin = plugin;
		this.state = ZukSetTimerState.IDLE;
	}

	public void start()
	{
		timer = new Timer();
		timer.scheduleAtFixedRate(new TimerTask()
		{
			@Override
			public void run()
			{
				if (currentTime-- == 0)
				{
					currentTime = SET_TIME;
				}
			}
		}, 0, 1000);
	}

	public void startDelayed()
	{
		// Start with 45 second delay before the first set spawns
		currentTime = DELAYED_START_TIME;
		state = ZukSetTimerState.STARTED;
		timer = new Timer();
		timer.scheduleAtFixedRate(new TimerTask()
		{
			@Override
			public void run()
			{
				if (currentTime-- == 0)
				{
					// After 45 seconds, switch to 3:30 cycle
					currentTime = SET_TIME;
				}
			}
		}, 0, 1000);
	}

	public void pause()
	{
		if (timer != null)
		{
			timer.cancel();
		}
		state = ZukSetTimerState.PAUSED;
	}

	public void resumeWithBonus()
	{
		// Resume with 1:45 bonus added to current time
		currentTime += JAD_TIME;
		state = ZukSetTimerState.RESUMED;
		start();
	}

	public void stop()
	{
		if (timer != null)
		{
			timer.cancel();
		}
		switch (state)
		{
			case STARTED:
				currentTime += JAD_TIME;
				break;
			case IDLE:
			case RESUMED:
				currentTime = SET_TIME;
				break;
			case PAUSED:
			default:
				break;
		}
	}

	@Override
	public String getText()
	{
		final int minutes = currentTime / 60;
		final int seconds = currentTime % 60;
		return String.format("%01d:%02d", minutes, seconds);
	}

	@Override
	public Color getTextColor()
	{
		if (currentTime < 10)
		{
			return Color.RED.brighter();
		}

		return Color.WHITE;
	}
}
