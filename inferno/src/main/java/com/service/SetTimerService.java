package com.service;

import java.util.Timer;
import java.util.TimerTask;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import com.util.InfernoConstants;

@Singleton
public class SetTimerService
{
	public enum TimerState
	{
		IDLE, STARTED, PAUSED, RESUMED
	}

	@Getter
	private TimerState state = TimerState.IDLE;

	@Getter
	private int currentTime = InfernoConstants.SET_TIME_SECONDS;

	private Timer timer;

	@Inject
	public SetTimerService()
	{
	}

	public void start(Runnable onTick)
	{
		timer = new Timer();
		timer.scheduleAtFixedRate(new TimerTask()
		{
			@Override
			public void run()
			{
				if (currentTime-- == 0)
				{
					currentTime = InfernoConstants.SET_TIME_SECONDS;
				}
				onTick.run();
			}
		}, 0, 1000);
		state = TimerState.STARTED;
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
				currentTime += InfernoConstants.JAD_TIME_SECONDS;
				break;
			case IDLE:
			case RESUMED:
				currentTime = InfernoConstants.SET_TIME_SECONDS;
				break;
			default:
				break;
		}
	}

	public void pause()
	{
		stop();
		state = TimerState.PAUSED;
	}

	public void resume(Runnable onTick)
	{
		start(onTick);
		state = TimerState.RESUMED;
	}

	public void reset()
	{
		stop();
		state = TimerState.IDLE;
		currentTime = InfernoConstants.SET_TIME_SECONDS;
	}

	public String getFormattedTime()
	{
		int minutes = currentTime / 60;
		int seconds = currentTime % 60;
		return String.format("%01d:%02d", minutes, seconds);
	}

	public boolean isRunning()
	{
		return state == TimerState.STARTED || state == TimerState.RESUMED;
	}
}
