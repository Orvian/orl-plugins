package com.service;

import com.domain.npc.NPCType;
import com.domain.spawn.InfernoNpcSpawn;
import com.domain.spawn.InfernoSpawnRotation;
import com.domain.wave.InfernoWaveMappings;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.task.Schedule;

import javax.inject.Inject;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class InfernoSpawnPredictor
{
	@Inject
	private Client client;

	@Getter
	private List<List<InfernoNpcSpawn>> waveData = new ArrayList<>();

	@Getter
	private LocalTime serverUTCTime;

	private int serverTime = -1;
	private int oldServerTime = -1;
	private int serverTimeSecondOffset = 1;

	@Getter
	private boolean activeSafetyNet = false;

	@Getter
	private boolean serverUTCTimeSecondSet = false;

	@Getter
	private int currentUTCTime;

	@Getter
	private int rotationCol = -1;

	@Getter
	private int currentRotation = -1;

	@Getter
	private int currentWave = -1;

	@Getter
	private boolean active = false;

	@Schedule(period = 500, unit = ChronoUnit.MILLIS)
	public void updateSchedule()
	{
		if (client.getGameState() != GameState.LOGGED_IN || !isInInfernoArea())
		{
			serverUTCTime = null;
			serverUTCTimeSecondSet = false;
			serverTime = -1;
			oldServerTime = -1;
			serverTimeSecondOffset = -1;
			return;
		}

		int currentLocalSecond = LocalTime.now().getSecond();
		serverTime = client.getVarbitValue(8354);

		if (!serverUTCTimeSecondSet)
		{
			if (oldServerTime > 0 && serverTime != oldServerTime)
			{
				serverUTCTime = LocalTime.of(serverTime / 60, serverTime % 60, 0);
				serverUTCTimeSecondSet = true;
				serverTimeSecondOffset = LocalTime.now().getSecond();
			}
			else
			{
				serverUTCTime = LocalTime.of(serverTime / 60, serverTime % 60, currentLocalSecond);
			}

			oldServerTime = serverTime;
		}
		else if (serverTimeSecondOffset != -1)
		{
			oldServerTime = serverTime;

			if (serverTime != oldServerTime)
			{
				serverUTCTime = LocalTime.of(serverTime / 60, serverTime % 60, 0);
				serverTimeSecondOffset = LocalTime.now().getSecond();
			}
			else
			{
				serverUTCTime = LocalTime.of(serverTime / 60, serverTime % 60, OffsetDateTime.now().plusSeconds(-serverTimeSecondOffset).getSecond());
			}
		}

		if (!active && serverUTCTimeSecondSet)
		{
			rotationCol = serverTime % 16;

			int minute = serverUTCTime.getMinute();

			if ((rotationCol == 15 && (minute % 2) != 0) || (rotationCol == 0 && (minute % 2) == 0))
			{
				// Needed in-order to make Rotation 4 (Column 1 and 16) repeat itself
				rotationCol = 1;
			}
			else
			{
				// Because of the modulo above, everything is 1 value lower than it should be ... so +1 to every rotation
				rotationCol++;
				// Ensure rotationCol stays within valid range (1-15)
				if (rotationCol > 15)
				{
					rotationCol = 1;
				}
			}

			currentRotation = InfernoSpawnRotation.translateRotation(rotationCol);
			if (currentRotation != -1)
			{
				int rsVal = InfernoSpawnRotation.getLookupMap().getOrDefault(currentRotation, 0);
				updateWaveData(rsVal);
				active = true;
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (serverUTCTimeSecondSet)
		{
			int serverTimeSeconds = serverUTCTime.getSecond();

			// Since server time can become slightly off, protect the UI to assist in preventing "going in on the wrong rotation"
			activeSafetyNet = serverTimeSeconds <= 5 || serverTimeSeconds >= 55;
		}
		else
		{
			activeSafetyNet = false;
		}
	}

	public boolean isFightCavesActive()
	{
		return isInInfernoArea() && client.getTopLevelWorldView().isInstance();
	}

	public boolean isInInfernoArea()
	{
		return client.getMapRegions() != null && client.getMapRegions().length > 0 && client.getMapRegions()[0] == 9043;
	}

	public void setCurrentWave(int wave)
	{
		this.currentWave = wave;
	}

	public void reset()
	{
		currentUTCTime = -1;
		rotationCol = -1;
		currentRotation = -1;
		currentWave = -1;
		active = false;
	}

	private void updateWaveData(int rsVal)
	{
		waveData = calculateSpawns(rsVal);
	}

	private static List<List<InfernoNpcSpawn>> calculateSpawns(int rsVal)
	{
		ArrayList<List<InfernoNpcSpawn>> spawns = new ArrayList<>();

		int currentCycle = rsVal;

		// Generate waves 1-69 using actual wave data from InfernoWaveMappings
		for (int wave = 1; wave <= 69; wave++)
		{
			List<InfernoNpcSpawn> waveSpawns = generateWaveSpawns(wave, currentCycle);
			spawns.add(waveSpawns);
			currentCycle = (currentCycle + waveSpawns.size()) % 15;
		}

		return spawns;
	}

	private static List<InfernoNpcSpawn> generateWaveSpawns(int wave, int startCycle)
	{
		ArrayList<InfernoNpcSpawn> spawns = new ArrayList<>();
		int currentCycle = startCycle;

		int[] npcIds = InfernoWaveMappings.getWaveMapping().get(wave);
		if (npcIds == null)
		{
			return spawns;
		}

		for (int npcId : npcIds)
		{
			NPCType npcType = mapNpcIdToType(npcId);
			if (npcType != null)
			{
				spawns.add(new InfernoNpcSpawn(npcType, currentCycle));
				currentCycle = (currentCycle + 1) % 15;
			}
		}

		return spawns;
	}

	private static NPCType mapNpcIdToType(int npcId)
	{
		switch (npcId)
		{
			case 32:
				return NPCType.NIBBLER;
			case 85:
				return NPCType.BAT;
			case 165:
				return NPCType.BLOB;
			case 240:
				return NPCType.MELEE;
			case 370:
				return NPCType.RANGER;
			case 490:
				return NPCType.MAGE;
			case 900:
				return NPCType.JAD;
			case 1400:
				return NPCType.ZUK;
			default:
				return null;
		}
	}

	public final LocalTime getUTCTime()
	{
		return LocalTime.now(ZoneId.of("UTC"));
	}

	public final String getUTCFormatted()
	{
		if (serverTime == -1)
		{
			return "";
		}

		return serverUTCTime.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
	}

	/**
	 * Get spawn predictions for a specific wave
	 */
	public List<InfernoNpcSpawn> getWaveSpawns(int wave)
	{
		if (wave < 1 || wave > waveData.size())
		{
			return new ArrayList<>();
		}
		return waveData.get(wave - 1);
	}

	/**
	 * Get spawn predictions for the next wave
	 */
	public List<InfernoNpcSpawn> getNextWaveSpawns()
	{
		return getWaveSpawns(currentWave + 1);
	}
}
