package com;

import com.google.inject.Provides;
import java.awt.event.KeyEvent;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ItemID;
import net.runelite.api.NPC;
import net.runelite.api.NpcID;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.NPCManager;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import com.domain.npc.InfernoNPC;
import com.domain.npc.NPCAttack;
import com.domain.npc.NPCType;
import com.domain.position.DeathSpot;
import com.overlay.DeathSpotOverlay;
import com.overlay.InfernoSpawnTimerInfobox;
import com.overlay.NPCOverlay;
import com.overlay.ObstacleOverlay;
import com.overlay.InfernoWaveOverlay;
import com.overlay.InfernoInfoBoxOverlay;
import com.overlay.PrayerOverlay;
import com.overlay.SafespotOverlay;
import com.overlay.SpawnPredictorOverlay;
import com.overlay.PositioningOverlay;
import com.service.DeathSpotService;
import com.service.NPCService;
import com.service.PrayerService;
import com.service.SafespotService;
import com.service.WaveService;
import com.service.ZukShieldService;
import com.service.InfernoSpawnPredictor;
import com.service.PositioningService;
import com.settimer.ZukSetTimer;
import com.settimer.ZukSetTimerState;
import com.displaymodes.InfernoWaveDisplayMode;
import com.util.InfernoConstants;
import com.config.InfernoConfig;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.util.HotkeyListener;
import net.runelite.client.util.ImageUtil;
import org.apache.commons.lang3.ArrayUtils;
import org.pf4j.Extension;

@Extension
@PluginDescriptor(
	name = "Inferno",
	enabledByDefault = false,
	description = "Inferno helper",
	tags = {"combat", "overlay", "pve", "pvm"}
)
@Slf4j
public class InfernoPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private InfoBoxManager infoBoxManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private NPCManager npcManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private KeyManager keyManager;

	@Inject
	private InfernoConfig config;

	@Inject
	private NPCService npcService;

	@Inject
	private PrayerService prayerService;

	@Inject
	private SafespotService safespotService;

	@Inject
	private ZukShieldService zukShieldService;

	@Inject
	private WaveService waveService;

	@Inject
	private DeathSpotService deathSpotService;

	@Inject
	private NPCOverlay npcOverlay;

	@Inject
	private SafespotOverlay safespotOverlay;

	@Inject
	private PrayerOverlay prayerOverlay;

	@Inject
	private DeathSpotOverlay deathSpotOverlay;

	@Inject
	private ObstacleOverlay obstacleOverlay;

	@Inject
	private InfernoWaveOverlay waveOverlay;

	@Inject
	private InfernoInfoBoxOverlay jadOverlay;

	@Inject
	private SpawnPredictorOverlay spawnPredictorOverlay;

	@Inject
	private InfernoSpawnPredictor spawnPredictor;

	@Inject
	private PositioningOverlay positioningOverlay;

	@Inject
	private PositioningService positioningService;

	private ZukSetTimer zukSetTimer;
	private boolean inInferno = false;

	private WorldPoint lastLocation = new WorldPoint(0, 0, 0);
	private long lastTick;
	private InfernoSpawnTimerInfobox spawnTimerInfoBox;
	private boolean zukSetTimerInfoBoxVisible;

	@Provides
	InfernoConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(InfernoConfig.class);
	}

	@Override
	protected void startUp()
	{
		waveOverlay.setDisplayMode(config.waveDisplay());
		waveOverlay.setWaveHeaderColor(config.getWaveOverlayHeaderColor());
		waveOverlay.setWaveTextColor(config.getWaveTextColor());

		overlayManager.add(npcOverlay);
		overlayManager.add(safespotOverlay);
		overlayManager.add(prayerOverlay);
		overlayManager.add(deathSpotOverlay);
		overlayManager.add(obstacleOverlay);
		overlayManager.add(spawnPredictorOverlay);
		overlayManager.add(positioningOverlay);

		if (isInInferno())
		{
			if (config.waveDisplay() != InfernoWaveDisplayMode.NONE)
			{
				overlayManager.add(waveOverlay);
			}

			overlayManager.add(jadOverlay);
		}

		if (config.zukSetTimerEnabled())
		{
			initializeSetTimer();
		}
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(npcOverlay);
		overlayManager.remove(safespotOverlay);
		overlayManager.remove(prayerOverlay);
		overlayManager.remove(deathSpotOverlay);
		overlayManager.remove(obstacleOverlay);
		overlayManager.remove(waveOverlay);
		overlayManager.remove(jadOverlay);
		overlayManager.remove(spawnPredictorOverlay);
		overlayManager.remove(positioningOverlay);

		npcService.clear();
		prayerService.clear();
		safespotService.clear();
		zukShieldService.reset();
		waveService.reset();
		deathSpotService.clear();
		spawnPredictor.reset();
		positioningService.clear();

		// Clean up spawn timer infobox to prevent duplicates on plugin reload
		if (spawnTimerInfoBox != null)
		{
			infoBoxManager.removeInfoBox(spawnTimerInfoBox);
			spawnTimerInfoBox = null;
		}

		if (zukSetTimer != null)
		{
			shutdownSetTimer();
		}

		zukSetTimerInfoBoxVisible = false;
	}

	@Subscribe
	private void onConfigChanged(ConfigChanged event)
	{
		if (!"inferno".equals(event.getGroup()))
		{
			return;
		}

		if (event.getKey().endsWith("color"))
		{
			waveOverlay.setWaveHeaderColor(config.getWaveOverlayHeaderColor());
			waveOverlay.setWaveTextColor(config.getWaveTextColor());
		}
		else if ("waveDisplay".equals(event.getKey()))
		{
			overlayManager.remove(waveOverlay);

			waveOverlay.setDisplayMode(config.waveDisplay());

			if (isInInferno() && config.waveDisplay() != InfernoWaveDisplayMode.NONE)
			{
				overlayManager.add(waveOverlay);
			}
		}

		handleSetTimerConfigChange(event);
	}

	@Subscribe
	private void onGameTick(GameTick event)
	{
		if (!isInInferno())
		{
			return;
		}

		lastTick = System.currentTimeMillis();

		// Monitor Zuk HP to pause set timer at 600 HP
		if (zukSetTimer != null && zukSetTimer.getState() == ZukSetTimerState.STARTED)
		{
			NPC zuk = zukShieldService.getZuk();
			if (zuk != null && zuk.getHealthRatio() > 0)
			{
				// Zuk max HP is 1200, 600 HP is 50% health ratio
				// Pause timer when Zuk reaches 600 HP (or below)
				if (zuk.getHealthRatio() <= 50)
				{
					zukSetTimer.pause();
				}
			}
		}

		for (InfernoNPC infernoNPC : npcService.getNpcs())
		{
			infernoNPC.gameTick(client, lastLocation,
				zukShieldService.isInFinalPhase(),
				zukShieldService.getTicksSinceFinalPhase());
		}

		prayerService.calculateUpcomingAttacks(config.indicateBlobDetectionTick());
		safespotService.calculateObstacles();
		safespotService.clearSafespotMap();

		// During Zuk phase, skip regular safespot calculation
		// Only calculate regular safespots when Zuk is not spawned
		if (zukShieldService.getZuk() == null)
		{
			safespotService.calculateSafespots(
				client.getLocalPlayer().getWorldLocation(),
				config.safespotsCheckSize(),
				getEnabledNPCTypes(),
				config.safespotsJad()
			);
		}

		// Skip positioning calculation during Zuk phase - check for Zuk NPC directly
		boolean zukAlive = client.getNpcs().stream()
			.anyMatch(npc -> npc.getId() == NpcID.TZKALZUK && !npc.isDead());
		if (!zukAlive)
		{
			positioningService.calculate(client.getLocalPlayer().getWorldLocation());
		}

		npcService.calculateCentralNibbler(client.getLocalPlayer().getWorldLocation());

		// Calculate Zuk shield safespots inline after shield tracking
		// Check if Zuk is alive instead of relying on wave number
		NPC zukShield = zukShieldService.getZukShield();
		if (zukShield != null && zukShieldService.getZuk() != null)
		{
			// Clear safespotMap before adding Zuk shield safespots to avoid old wave data
			safespotService.getSafespotMap().clear();

			boolean finalPhase = zukShieldService.isInFinalPhase();
			com.displaymodes.InfernoZukShieldDisplayMode mode = finalPhase
				? config.safespotsZukShieldAfterHealers()
				: config.safespotsZukShieldBeforeHealers();

			// LIVE mode: draw current shield safespot
			if (mode == com.displaymodes.InfernoZukShieldDisplayMode.LIVE
				|| mode == com.displaymodes.InfernoZukShieldDisplayMode.LIVEPLUSPREDICT)
			{
				drawZukSafespot(zukShield.getWorldLocation().getX(), zukShield.getWorldLocation().getY(), 0);
			}

			// PREDICT mode: draw predicted shield safespot
			if (mode == com.displaymodes.InfernoZukShieldDisplayMode.PREDICT
				|| mode == com.displaymodes.InfernoZukShieldDisplayMode.LIVEPLUSPREDICT)
			{
				drawZukPredictedSafespot();
			}
		}

		// Calculate safespot areas AFTER Zuk shield safespots are added
		safespotService.calculateSafespotAreas();

		// Tick final phase counter every game tick during final phase
		zukShieldService.tickFinalPhase();

		deathSpotService.tick();
		calculateSpawnTimerInfobox();

		lastLocation = client.getLocalPlayer().getWorldLocation();
	}

	@Subscribe
	private void onNpcSpawned(NpcSpawned event)
	{
		if (!isInInferno())
		{
			return;
		}

		NPC npc = event.getNpc();

		if (npc.getId() == NpcID.ANCESTRAL_GLYPH)
		{
			zukShieldService.setZukShield(npc);
			return;
		}

		NPCType type = NPCType.typeFromId(npc.getId());
		if (type == null)
		{
			return;
		}

		handleNPCSpawn(npc, type);
	}

	@Subscribe
	private void onNpcDespawned(NpcDespawned event)
	{
		if (!isInInferno())
		{
			return;
		}

		int npcId = event.getNpc().getId();

		if (npcId == NpcID.ANCESTRAL_GLYPH)
		{
			zukShieldService.setZukShield(null);
			return;
		}

		if (npcId == NpcID.TZKALZUK)
		{
			zukShieldService.setZuk(null);
			if (spawnTimerInfoBox != null)
			{
				infoBoxManager.removeInfoBox(spawnTimerInfoBox);
				spawnTimerInfoBox = null;
			}
		}

		npcService.removeNPC(event.getNpc());
	}

	@Subscribe
	private void onAnimationChanged(AnimationChanged event)
	{
		if (!isInInferno())
		{
			return;
		}

		if (event.getActor() instanceof NPC)
		{
			NPC npc = (NPC) event.getActor();
			handleAnimation(npc, npc.getAnimation());
		}
	}

	@Subscribe
	private void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		inInferno = isInInferno();

		if (!inInferno)
		{
			handleLeaveInferno();
		}
		else if (!waveService.isActive())
		{
			waveService.setCurrentWave(1);
			handleEnterInferno();
		}
	}

	@Subscribe
	private void onChatMessage(ChatMessage event)
	{
		if (!isInInferno() || event.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}

		String message = event.getMessage();

		if (message.contains("Wave:"))
		{
			boolean parsed = waveService.parseWaveMessage(message);
		}
	}

	private void handleNPCSpawn(NPC npc, NPCType type)
	{
		InfernoNPC infernoNPC = new InfernoNPC(npc);

		switch (type)
		{
			case BLOB:
				npcService.addNPC(infernoNPC);
				return;
			case MINI_BLOB:
				// Set fixed attack types for mini-blobs based on NPC ID
				infernoNPC.setMiniBlobFixedAttackType();
				npcService.addNPC(infernoNPC);
				return;
			case ZUK:
				zukShieldService.setFinalPhase(false);
				zukShieldService.resetShieldTracking();
				zukShieldService.setZuk(npc);
				positioningService.clear();
				if (config.spawnTimerInfobox())
				{
					if (spawnTimerInfoBox != null)
					{
						infoBoxManager.removeInfoBox(spawnTimerInfoBox);
					}
					spawnTimerInfoBox = new InfernoSpawnTimerInfobox(itemManager.getImage(ItemID.TZREKZUK), this);
					infoBoxManager.addInfoBox(spawnTimerInfoBox);
				}
				npcService.addNPC(infernoNPC);
				return;
			case RANGER:
				// Start Zuk set timer when first set spawns (Jal-Xil or Jal-Zek)
				if (zukShieldService.getZuk() != null && zukSetTimer != null && config.zukSetTimerEnabled())
				{
					if (zukSetTimer.getState() == ZukSetTimerState.IDLE)
					{
						zukSetTimer.start();
						zukSetTimer.setState(ZukSetTimerState.STARTED);
						if (config.zukSetTimerInfobox())
						{
							addZukSetTimerInfoBox();
						}
					}
				}
				if (zukShieldService.getZuk() != null && spawnTimerInfoBox != null)
				{
					spawnTimerInfoBox.reset();
					spawnTimerInfoBox.run();
				}
				break;
			case MAGE:
				// Start Zuk set timer when first set spawns (Jal-Xil or Jal-Zek)
				if (zukShieldService.getZuk() != null && zukSetTimer != null && config.zukSetTimerEnabled())
				{
					if (zukSetTimer.getState() == ZukSetTimerState.IDLE)
					{
						zukSetTimer.start();
						zukSetTimer.setState(ZukSetTimerState.STARTED);
						if (config.zukSetTimerInfobox())
						{
							addZukSetTimerInfoBox();
						}
					}
				}
				if (zukShieldService.getZuk() != null && spawnTimerInfoBox != null)
				{
					spawnTimerInfoBox.reset();
					spawnTimerInfoBox.run();
				}
				break;
			case HEALER_ZUK:
				zukShieldService.startFinalPhase();
				npcService.getNPCsByType(NPCType.ZUK).forEach(zuk -> zuk.setTicksTillNextAttack(-1));
				// Resume Zuk set timer with 1:45 bonus when Jad spawns (healers spawn at 480 HP)
				if (zukSetTimer != null && zukSetTimer.getState() == ZukSetTimerState.PAUSED)
				{
					zukSetTimer.resumeWithBonus();
				}
				break;
			default:
				break;
		}

		npcService.addNPC(infernoNPC);
	}

	private void handleAnimation(NPC npc, int animation)
	{
		if (NPCType.typeFromId(npc.getId()) == NPCType.NIBBLER
			&& animation == InfernoConstants.NIBBLER_DEATH_ANIMATION)
		{
			npcService.removeNPC(npc);
		}

		if (config.indicateBlobDeathLocation()
			&& NPCType.typeFromId(npc.getId()) == NPCType.BLOB
			&& animation == InfernoConstants.BLOB_DEATH_ANIMATION)
		{
			npcService.removeNPC(npc);
			deathSpotService.addDeathSpot(npc.getLocalLocation(), 8);
		}
	}

	private void handleLeaveInferno()
	{
		npcService.clear();
		prayerService.clear();
		safespotService.clear();
		zukShieldService.reset();
		waveService.reset();
		deathSpotService.clear();
		spawnPredictor.reset();
		positioningService.clear();

		if (spawnTimerInfoBox != null)
		{
			infoBoxManager.removeInfoBox(spawnTimerInfoBox);
			spawnTimerInfoBox = null;
		}

		if (config.zukSetTimerEnabled() && zukSetTimer != null)
		{
			zukSetTimer.stop();
			zukSetTimer.setState(ZukSetTimerState.IDLE);
			infoBoxManager.removeIf(ZukSetTimer.class::isInstance);
			zukSetTimerInfoBoxVisible = false;
		}
	}

	private void handleEnterInferno()
	{
		npcService.clear();
	}

	private void initializeSetTimer()
	{
		zukSetTimer = new ZukSetTimer(itemManager.getImage(ItemID.TZREKZUK), this);
	}

	private void shutdownSetTimer()
	{
		infoBoxManager.removeIf(ZukSetTimer.class::isInstance);
		zukSetTimerInfoBoxVisible = false;

		if (zukSetTimer != null)
		{
			zukSetTimer.stop();
			zukSetTimer.setState(ZukSetTimerState.IDLE);
		}

		zukSetTimer = null;
	}

	private void handleSetTimerConfigChange(ConfigChanged event)
	{
		if (event.getKey().equals("zukSetTimerEnabled"))
		{
			if (config.zukSetTimerEnabled())
			{
				if (zukSetTimer == null)
				{
					initializeSetTimer();
				}
			}
			else if (zukSetTimer != null)
			{
				shutdownSetTimer();
			}
			return;
		}

		if (event.getKey().equals("zukSetTimerInfobox"))
		{
			infoBoxManager.removeIf(ZukSetTimer.class::isInstance);
			zukSetTimerInfoBoxVisible = false;

			if (config.zukSetTimerInfobox() && zukSetTimer != null)
			{
				addZukSetTimerInfoBox();
			}
		}
	}

	private void addZukSetTimerInfoBox()
	{
		if (zukSetTimer == null || zukSetTimerInfoBoxVisible)
		{
			return;
		}
		infoBoxManager.addInfoBox(zukSetTimer);
		zukSetTimerInfoBoxVisible = true;
	}

	private boolean isInInferno()
	{
		return ArrayUtils.contains(client.getMapRegions(), InfernoConstants.INFERNO_REGION);
	}

	private Set<NPCType> getEnabledNPCTypes()
	{
		return Stream.of(
				NPCType.BAT, NPCType.BLOB, NPCType.MELEE, NPCType.RANGER,
				NPCType.MAGE, NPCType.JAD, NPCType.HEALER_JAD
			)
			.filter(type -> isNPCTypeEnabled(type))
			.collect(Collectors.toSet());
	}

	private boolean isNPCTypeEnabled(NPCType type)
	{
		switch (type)
		{
			case BAT: return config.safespotsBat();
			case BLOB: return config.safespotsBlob();
			case MELEE: return config.safespotsMeleer();
			case RANGER: return config.safespotsRanger();
			case MAGE: return config.safespotsMage();
			case JAD: return config.safespotsJad();
			case HEALER_JAD: return config.safespotsHealerJad();
			default: return false;
		}
	}

	private void drawZukPredictedSafespot()
	{
		NPC zukShield = zukShieldService.getZukShield();
		if (zukShield == null)
		{
			return;
		}

		boolean finalPhase = zukShieldService.isInFinalPhase();

		for (InfernoNPC infernoNPC : npcService.getNpcs())
		{
			if (infernoNPC.getType() == NPCType.ZUK)
			{
				int ticksTilZukAttack = finalPhase
					? infernoNPC.getTicksTillNextAttack()
					: infernoNPC.getTicksTillNextAttack() - 1;

				if (ticksTilZukAttack < 1)
				{
					if (finalPhase)
					{
						return;
					}
					else
					{
						ticksTilZukAttack = 10;
					}
				}

				WorldPoint predictedPosition = zukShieldService.predictShieldPosition(ticksTilZukAttack);
				if (predictedPosition == null)
				{
					return;
				}

				drawZukSafespot(predictedPosition.getX(), zukShield.getWorldLocation().getY(), 2);
				return;
			}
		}
	}

	private void drawZukSafespot(int xCoord, int yCoord, int colorSafeSpotId)
	{
		// Add 5x3 Zuk shield safespot area (15 tiles total) - offset by -1 in X and -4 in Y
		for (int x = xCoord - 1; x <= xCoord + 3; x++)
		{
			for (int y = yCoord - 4; y <= yCoord - 2; y++)
			{
				net.runelite.api.coords.WorldPoint point = new net.runelite.api.coords.WorldPoint(x, y, client.getPlane());
				safespotService.addZukShieldSafespot(point, colorSafeSpotId);
			}
		}
	}

	private void calculateSpawnTimerInfobox()
	{
		NPC zuk = zukShieldService.getZuk();
		if (zuk == null || zukShieldService.isInFinalPhase() || spawnTimerInfoBox == null)
		{
			return;
		}

		final int pauseHp = 600;
		final int resumeHp = 480;

		Integer zukMaxHp = npcManager.getHealth(zuk.getId());
		if (zukMaxHp == null)
		{
			return;
		}

		int hp = calculateNpcHp(zuk.getHealthRatio(), zuk.getHealthScale(), zukMaxHp);
		if (hp <= 0)
		{
			return;
		}

		if (spawnTimerInfoBox.isRunning())
		{
			if (hp >= resumeHp && hp < pauseHp)
			{
				spawnTimerInfoBox.pause();
			}
		}
		else
		{
			if (hp < resumeHp)
			{
				spawnTimerInfoBox.run();
			}
		}
	}

	private static int calculateNpcHp(int ratio, int health, int maxHp)
	{
		if (ratio < 0 || health <= 0 || maxHp == -1)
		{
			return -1;
		}

		int exactHealth = 0;

		if (ratio > 0)
		{
			int minHealth = 1;
			int maxHealth;

			if (health > 1)
			{
				if (ratio > 1)
				{
					minHealth = (maxHp * (ratio - 1) + health - 2) / (health - 1);
				}

				maxHealth = (maxHp * ratio - 1) / (health - 1);

				if (maxHealth > maxHp)
				{
					maxHealth = maxHp;
				}
			}
			else
			{
				maxHealth = maxHp;
			}

			exactHealth = (minHealth + maxHealth + 1) / 2;
		}

		return exactHealth;
	}

	private boolean hasPillarsAlive()
	{
		// Check for pillar objects by iterating through tiles
		// Pillar Object IDs: 30284 (100%), 30285 (75%), 30286 (50%), 30287 (25%), 30293 (variant)
		try
		{
			net.runelite.api.Tile[][] tiles = client.getScene().getTiles()[client.getPlane()];
			for (net.runelite.api.Tile[] tileRow : tiles)
			{
				for (net.runelite.api.Tile tile : tileRow)
				{
					if (tile == null)
					{
						continue;
					}

					// Check GameObjects
					net.runelite.api.GameObject[] objects = tile.getGameObjects();
					if (objects != null)
					{
						for (net.runelite.api.GameObject obj : objects)
						{
							if (obj != null)
							{
								int id = obj.getId();
								if (id >= 30284 && id <= 30287 || id == 30293)
								{
									return true;
								}
							}
						}
					}

					// Check Decorations
					if (tile.getDecorativeObject() != null)
					{
						int id = tile.getDecorativeObject().getId();
						if (id >= 30284 && id <= 30287 || id == 30293)
						{
							return true;
						}
					}

					// Check WallObjects
					if (tile.getWallObject() != null)
					{
						int id = tile.getWallObject().getId();
						if (id >= 30284 && id <= 30287 || id == 30293)
						{
							return true;
						}
					}

					// Check GroundObjects
					if (tile.getGroundObject() != null)
					{
						int id = tile.getGroundObject().getId();
						if (id >= 30284 && id <= 30287 || id == 30293)
						{
							return true;
						}
					}
				}
			}
		}
		catch (Exception e)
		{
			// If anything goes wrong, assume no pillars to be safe
			return false;
		}

		return false;
	}
}
