package com.config;

import java.awt.Color;
import java.awt.Font;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import com.displaymodes.InfernoNamingDisplayMode;
import com.displaymodes.InfernoPrayerDisplayMode;
import com.displaymodes.InfernoSafespotDisplayMode;
import com.displaymodes.InfernoWaveDisplayMode;
import com.displaymodes.InfernoZukShieldDisplayMode;

@ConfigGroup("inferno")
public interface InfernoConfig extends Config
{
	@ConfigItem(
		position = 0,
		keyName = "version",
		name = "Plugin Version",
		description = "Current version of the Inferno plugin"
	)
	default String version()
	{
		return "0.0.1";
	}

	@ConfigSection(
		name = "Prayer",
		description = "Configuration options for prayer",
		position = 1,
		keyName = "PrayerSection"
	)
	String PrayerSection = "Prayer";

	@ConfigSection(
		name = "Safespots",
		description = "Configuration options for Safespots",
		position = 2,
		keyName = "SafespotsSection"
	)
	String SafespotsSection = "Safespots";

	@ConfigSection(
		name = "Waves",
		description = "Configuration options for Waves",
		position = 3,
		keyName = "WavesSection"
	)
	String WavesSection = "Waves";

	@ConfigSection(
		name = "Extra",
		description = "Configuration options for Extras",
		position = 4,
		keyName = "ExtraSection"
	)
	String ExtraSection = "Extra";

	@ConfigSection(
		name = "Positioning",
		description = "Advanced safespot and positioning guidance overlay",
		position = 5,
		keyName = "PositioningSection"
	)
	String PositioningSection = "Positioning";

	@ConfigSection(
		name = "Spawn Predictor",
		description = "Configuration options for Spawn Predictor",
		position = 6,
		keyName = "SpawnPredictorSection"
	)
	String SpawnPredictorSection = "SpawnPredictor";

	@ConfigSection(
		name = "Nibblers",
		description = "Configuration options for Nibblers",
		position = 5,
		keyName = "NibblersSection"
	)
	String NibblersSection = "Nibblers";

	@ConfigSection(
		name = "Bats",
		description = "Configuration options for Bats",
		position = 6,
		keyName = "BatsSection"
	)
	String BatsSection = "Bats";

	@ConfigSection(
		name = "Blobs",
		description = "Configuration options for Blobs",
		position = 7,
		keyName = "BlobsSection"
	)
	String BlobsSection = "Blobs";

	@ConfigSection(
		name = "Meleers",
		description = "Configuration options for Meleers",
		position = 8,
		keyName = "MeleersSection"
	)
	String MeleersSection = "Meleers";

	@ConfigSection(
		name = "Rangers",
		description = "Configuration options for Rangers",
		position = 9,
		keyName = "RangersSection"
	)
	String RangersSection = "Rangers";

	@ConfigSection(
		name = "Magers",
		description = "Configuration options for Magers",
		position = 10,
		keyName = "MagersSection"
	)
	String MagersSection = "Magers";

	@ConfigSection(
		name = "Jad",
		description = "Configuration options for Jad",
		position = 11,
		keyName = "JadSection"
	)
	String JadSection = "Jad";

	@ConfigSection(
		name = "Jad Healers",
		description = "Configuration options for Jad Healers",
		position = 12,
		keyName = "JadHealersSection"
	)
	String JadHealersSection = "Jad Healers";

	@ConfigSection(
		name = "Zuk",
		description = "Configuration options for Zuk",
		position = 13,
		keyName = "ZukSection"
	)
	String ZukSection = "Zuk";

	@ConfigSection(
		name = "Zuk Healers",
		description = "Configuration options for Zuk Healers",
		position = 14,
		keyName = "ZukHealersSection"
	)
	String ZukHealersSection = "Zuk Healers";

	@ConfigSection(
		name = "Zuk SetTimer",
		description = "Configuration options for Zuk SetTimer",
		position = 15,
		keyName = "ZukSetTimerSection"
	)
	String ZukSetTimerSection = "Zuk SetTimer";


	@ConfigItem(
		position = 0,
		keyName = "prayerDisplayMode",
		name = "Prayer Display Mode",
		description = "Display prayer indicator in the prayer tab or in the bottom right corner of the screen",
		section = PrayerSection
	)
	default InfernoPrayerDisplayMode prayerDisplayMode()
	{
		return InfernoPrayerDisplayMode.BOTH;
	}

	@ConfigItem(
		position = 1,
		keyName = "indicateWhenPrayingCorrectly",
		name = "Indicate When Praying Correctly",
		description = "Indicate the correct prayer, even if you are already praying that prayer",
		section = PrayerSection
	)
	default boolean indicateWhenPrayingCorrectly()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "descendingBoxes",
		name = "Descending Boxes",
		description = "Draws timing boxes above the prayer icons, as if you were playing Piano Tiles",
		section = PrayerSection
	)
	default boolean descendingBoxes()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "indicateNonPriorityDescendingBoxes",
		name = "Indicate Non-Priority Boxes",
		description = "Render descending boxes for prayers that are not the priority prayer for that tick",
		section = PrayerSection
	)
	default boolean indicateNonPriorityDescendingBoxes()
	{
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "priorityBoxColor",
		name = "Priority Box Color",
		description = "Color of the priority (highest threat) descending box",
		section = PrayerSection
	)
	default Color priorityBoxColor()
	{
		return Color.RED;
	}

	@ConfigItem(
		position = 5,
		keyName = "nonPriorityBoxColor",
		name = "Non-Priority Box Color",
		description = "Color of non-priority descending boxes",
		section = PrayerSection
	)
	default Color nonPriorityBoxColor()
	{
		return Color.ORANGE;
	}

	@ConfigItem(
		position = 6,
		keyName = "urgentBoxColor",
		name = "Urgent Box Color (1 tick)",
		description = "Color of descending boxes when 1 tick away",
		section = PrayerSection
	)
	default Color urgentBoxColor()
	{
		return Color.RED;
	}

	@ConfigItem(
		position = 7,
		keyName = "normalBoxColor",
		name = "Normal Box Color (2+ ticks)",
		description = "Color of descending boxes when 2 or more ticks away",
		section = PrayerSection
	)
	default Color normalBoxColor()
	{
		return new Color(255, 255, 0, 120);
	}

	@ConfigItem(
		position = 8,
		keyName = "prayerCorrectColor",
		name = "Correct Prayer Color",
		description = "Highlight color when praying the correct prayer",
		section = PrayerSection
	)
	default Color prayerCorrectColor()
	{
		return Color.GREEN;
	}

	@ConfigItem(
		position = 9,
		keyName = "prayerWrongColor",
		name = "Wrong Prayer Color",
		description = "Highlight color when praying the wrong prayer (or not praying)",
		section = PrayerSection
	)
	default Color prayerWrongColor()
	{
		return Color.RED;
	}

	@ConfigItem(
		position = 10,
		keyName = "alwaysShowPrayerHelper",
		name = "Always Show Prayer Helper",
		description = "Render prayer helper at all time, even when other inventory tabs are open.",
		section = PrayerSection
	)
	default boolean alwaysShowPrayerHelper()
	{
		return false;
	}

	@ConfigItem(
		position = 11,
		keyName = "prayerWidgetIcon",
		name = "Prayer Widget Icon",
		description = "Show attack style icon inside the highlighted prayer widget",
		section = PrayerSection
	)
	default boolean prayerWidgetIcon()
	{
		return true;
	}

	@ConfigItem(
		position = 12,
		keyName = "npcAttackIcon",
		name = "NPC Attack Icon",
		description = "Show attack style icon next to tick count on NPCs",
		section = PrayerSection
	)
	default boolean npcAttackIcon()
	{
		return true;
	}

	@ConfigItem(
		position = 4,
		keyName = "safespotDisplayMode",
		name = "Tile Safespots",
		description = "Indicate safespots on the ground: safespot (white), pray melee (red), pray range (green), pray magic (blue) and combinations of those",
		section = SafespotsSection
	)
	default InfernoSafespotDisplayMode safespotDisplayMode()
	{
		return InfernoSafespotDisplayMode.AREA;
	}

	@ConfigItem(
		position = 5,
		keyName = "safespotsCheckSize",
		name = "Tile Safespots Check Size",
		description = "The size of the area around the player that should be checked for safespots (SIZE x SIZE area)",
		section = SafespotsSection
	)
	default int safespotsCheckSize()
	{
		return 6;
	}

	@ConfigItem(
		position = 6,
		keyName = "indicateNonSafespotted",
		name = "Non-safespotted NPC's Overlay",
		description = "Red overlay for NPC's that can attack you",
		section = SafespotsSection
	)
	default boolean indicateNonSafespotted()
	{
		return true;
	}

	@ConfigItem(
		position = 7,
		keyName = "indicateTemporarySafespotted",
		name = "Temporary safespotted NPC's Overlay",
		description = "Orange overlay for NPC's that have to move to attack you",
		section = SafespotsSection
	)
	default boolean indicateTemporarySafespotted()
	{
		return true;
	}

	@ConfigItem(
		position = 8,
		keyName = "indicateSafespotted",
		name = "Safespotted NPC's Overlay",
		description = "Green overlay for NPC's that are safespotted (can't attack you)",
		section = SafespotsSection
	)
	default boolean indicateSafespotted()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "waveDisplay",
		name = "Wave Display",
		description = "Shows monsters that will spawn on the selected wave(s).",
		section = WavesSection
	)
	default InfernoWaveDisplayMode waveDisplay()
	{
		return InfernoWaveDisplayMode.BOTH;
	}

	@ConfigItem(
		position = 1,
		keyName = "npcNaming",
		name = "NPC Naming",
		description = "Simple (ex: Bat) or Complex (ex: Jal-MejRah) NPC naming",
		section = WavesSection
	)
	default InfernoNamingDisplayMode npcNaming()
	{
		return InfernoNamingDisplayMode.SIMPLE;
	}

	@ConfigItem(
		position = 2,
		keyName = "npcLevels",
		name = "NPC Levels",
		description = "Show the combat level of the NPC next to their name",
		section = WavesSection
	)
	default boolean npcLevels()
	{
		return false;
	}

	@ConfigItem(
		position = 3,
		keyName = "npcAttackStyle",
		name = "NPC Attack Style",
		description = "Show the attack style in parentheses next to the NPC name (e.g. Jal-Xil (Magic))",
		section = WavesSection
	)
	default boolean npcAttackStyle()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "getWaveOverlayHeaderColor",
		name = "Wave Header",
		description = "Color for Wave Header",
		section = WavesSection
	)
	default Color getWaveOverlayHeaderColor()
	{
		return Color.ORANGE;
	}

	@ConfigItem(
		position = 4,
		keyName = "getWaveTextColor",
		name = "Wave Text Color",
		description = "Color for Wave Texts",
		section = WavesSection
	)
	default Color getWaveTextColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(
		position = 5,
		keyName = "wavePrayerPriority",
		name = "Wave Prayer Priority",
		description = "Show the priority prayer suggestion for each wave based on monster composition",
		section = WavesSection
	)
	default boolean wavePrayerPriority()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "indicateObstacles",
		name = "Obstacles",
		description = "Indicate obstacles that NPC's cannot pass through",
		section = ExtraSection
	)
	default boolean indicateObstacles()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "spawnTimerInfobox",
		name = "Spawn Timer Infobox",
		description = "Display an Infobox that times spawn sets during Zuk fight.",
		section = ExtraSection
	)
	default boolean spawnTimerInfobox()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "zukShieldHud",
		name = "Zuk Shield Direction HUD",
		description = "Show a small HUD indicating the Zuk shield direction (LEFT / CENTER / RIGHT)",
		section = ExtraSection
	)
	default boolean zukShieldHud()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "blobDetectionFlash",
		name = "Blob Detection Tick Flash",
		description = "Flash the prayer widget and show countdown above the blob on its prayer detection tick",
		section = ExtraSection
	)
	default boolean blobDetectionFlash()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "indicateNibblers",
		name = "Indicate Nibblers",
		description = "Indicates nibblers that are alive",
		section = NibblersSection
	)
	default boolean indicateNibblers()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "indicateCentralNibbler",
		name = "Indicate Central Nibbler",
		description = "Indicate the most central nibbler. If multiple nibblers will freeze the same amount of other nibblers, " +
			"the nibbler closest to the player's location is chosen.",
		section = NibblersSection
	)
	default boolean indicateCentralNibbler()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "indicateFrozenNibblers",
		name = "Indicate Frozen Nibblers",
		description = "Draw a cyan outline around nibblers that are currently frozen (cannot move)",
		section = NibblersSection
	)
	default boolean indicateFrozenNibblers()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "prayerBat",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = BatsSection
	)
	default boolean prayerBat()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "ticksOnNpcBat",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = BatsSection
	)
	default boolean ticksOnNpcBat()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "safespotsBat",
		name = "Safespots",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = BatsSection
	)
	default boolean safespotsBat()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "indicateNpcPositionBat",
		name = "Indicate Main Tile",
		description = "Indicate the main tile for multi-tile NPC's. This tile is used for and pathfinding.",
		section = BatsSection
	)
	default boolean indicateNpcPositionBat()
	{
		return false;
	}

	@ConfigItem(
		position = 0,
		keyName = "prayerBlob",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = BlobsSection
	)
	default boolean prayerBlob()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "indicateBlobDetectionTick",
		name = "Indicate Blob Detection Tick",
		description = "Show a prayer indicator (default: magic) for the tick on which the blob will detect prayer",
		section = BlobsSection
	)
	default boolean indicateBlobDetectionTick()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "indicateBlobDeathLocation",
		name = "Indicate Blob Death Location",
		description = "Highlight the death tiles with a tick countdown until mini-blobs spawn",
		section = BlobsSection
	)
	default boolean indicateBlobDeathLocation()
	{
		return false;
	}

	@ConfigItem(
		position = 3,
		keyName = "getBlobDeathLocationColor",
		name = "Blob Death Color",
		description = "Color for blob death location outline",
		hidden = true,
		unhide = "indicateBlobDeathLocation",
		section = BlobsSection
	)
	default Color getBlobDeathLocationColor()
	{
		return Color.ORANGE;
	}

	@ConfigItem(
		position = 4,
		keyName = "blobDeathLocationFade",
		name = "Fade Tile",
		description = "Fades the death tile for a smoother transition.",
		hidden = true,
		unhide = "indicateBlobDeathLocation",
		section = BlobsSection
	)
	default boolean blobDeathLocationFade()
	{
		return true;
	}


	@ConfigItem(
		position = 5,
		keyName = "ticksOnNpcBlob",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = BlobsSection
	)
	default boolean ticksOnNpcBlob()
	{
		return true;
	}

	@ConfigItem(
		position = 6,
		keyName = "safespotsBlob",
		name = "Safespots",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = BlobsSection
	)
	default boolean safespotsBlob()
	{
		return true;
	}

	@ConfigItem(
		position = 7,
		keyName = "indicateNpcPositionBlob",
		name = "Indicate Main Tile",
		description = "Indicate the main tile for multi-tile NPC's. This tile is used for pathfinding.",
		section = BlobsSection
	)
	default boolean indicateNpcPositionBlob()
	{
		return false;
	}


	@ConfigItem(
		position = 0,
		keyName = "prayerMeleer",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = MeleersSection
	)
	default boolean prayerMeleer()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "ticksOnNpcMeleer",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = MeleersSection
	)
	default boolean ticksOnNpcMeleer()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "ticksOnNpcMeleerDig",
		name = "Dig Timer",
		description = "Draws the amount of ticks before the melee will begin the dig animation.\n" +
			"The amount of time is currently unknown. Plugin will count up to 50 \n" +
			"then count up with the danger overlay. This should give a general idea of the time. \n" +
			"Once more data can be collected this can be improved",
		section = MeleersSection
	)
	default boolean ticksOnNpcMeleerDig()
	{
		return false;
	}

	@Range(
		min = 1,
		max = 50
	)
	@ConfigItem(
		position = 3,
		keyName = "digTimerThreshold",
		name = "Tick Draw Threshold",
		description = "Number at which the dig timer should be drawn",
		section = MeleersSection,
		hidden = true,
		unhide = "ticksOnNpcMeleerDig"
	)
	default int digTimerThreshold()
	{
		return 20;
	}

	@Range(
		min = 30,
		max = 70
	)
	@ConfigItem(
		position = 4,
		keyName = "digTimerDangerThreshold",
		name = "Tick Danger Threshold",
		description = "Number at which the dig timer should be dangerous",
		section = MeleersSection,
		hidden = true,
		unhide = "ticksOnNpcMeleerDig"
	)
	default int digTimerDangerThreshold()
	{
		return 50;
	}


	@ConfigItem(
		position = 5,
		keyName = "getMeleeDigSafeColor",
		name = "Dig Safe Color",
		description = "Color for melee when can not dig",
		hidden = true,
		unhide = "ticksOnNpcMeleerDig",
		section = MeleersSection
	)
	default Color getMeleeDigSafeColor()
	{
		return Color.LIGHT_GRAY;
	}

	@ConfigItem(
		position = 6,
		keyName = "getMeleeDigDangerColor",
		name = "Dig Danger Color",
		description = "Color for melee when it can dig",
		hidden = true,
		unhide = "ticksOnNpcMeleerDig",
		section = MeleersSection
	)
	default Color getMeleeDigDangerColor()
	{
		return Color.ORANGE;
	}

	@Range(min = 10,
		max = 48)
	@ConfigItem(
		position = 7,
		keyName = "getMeleeDigFontSize",
		name = "Font size",
		description = "Font size to use under the melee",
		hidden = true,
		unhide = "ticksOnNpcMeleerDig",
		section = MeleersSection
	)
	default int getMeleeDigFontSize()
	{
		return 11;
	}

	@ConfigItem(
		position = 8,
		keyName = "safespotsMeleer",
		name = "Safespots",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = MeleersSection
	)
	default boolean safespotsMeleer()
	{
		return true;
	}

	@ConfigItem(
		position = 9,
		keyName = "indicateNpcPositionMeleer",
		name = "Indicate Main Tile",
		description = "Indicate the main tile for multi-tile NPC's. This tile is used for pathfinding.",
		section = MeleersSection
	)
	default boolean indicateNpcPositionMeleer()
	{
		return false;
	}

	@ConfigItem(
		position = 0,
		keyName = "prayerRanger",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = RangersSection
	)
	default boolean prayerRanger()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "ticksOnNpcRanger",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = RangersSection
	)
	default boolean ticksOnNpcRanger()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "safespotsRanger",
		name = "Safespots",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = RangersSection
	)
	default boolean safespotsRanger()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "indicateNpcPositionRanger",
		name = "Indicate Main Tile",
		description = "Indicate the main tile for multi-tile NPC's. This tile is used for pathfinding.",
		section = RangersSection
	)
	default boolean indicateNpcPositionRanger()
	{
		return false;
	}

	@ConfigItem(
		position = 0,
		keyName = "prayerMage",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = MagersSection
	)
	default boolean prayerMage()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "ticksOnNpcMage",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = MagersSection
	)
	default boolean ticksOnNpcMage()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "safespotsMage",
		name = "Safespots",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = MagersSection
	)
	default boolean safespotsMage()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "indicateNpcPositionMage",
		name = "Indicate Main Tile",
		description = "Indicate the main tile for multi-tile NPC's. This tile is used for pathfinding.",
		section = MagersSection
	)
	default boolean indicateNpcPositionMage()
	{
		return false;
	}

	@ConfigItem(
		position = 0,
		keyName = "prayerHealersJad",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = JadHealersSection
	)
	default boolean prayerHealerJad()
	{
		return false;
	}

	@ConfigItem(
		position = 1,
		keyName = "ticksOnNpcHealersJad",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = JadHealersSection
	)
	default boolean ticksOnNpcHealerJad()
	{
		return false;
	}

	@ConfigItem(
		position = 2,
		keyName = "safespotsHealersJad",
		name = "Safespots",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = JadHealersSection
	)
	default boolean safespotsHealerJad()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "indicateActiveHealersJad",
		name = "Indicate Active Healers",
		description = "Indicate healers that are still healing Jad",
		section = JadHealersSection
	)
	default boolean indicateActiveHealerJad()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "prayerJad",
		name = "Prayer Helper",
		description = "Indicate the correct prayer when this NPC attacks",
		section = JadSection
	)
	default boolean prayerJad()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "ticksOnNpcJad",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = JadSection
	)
	default boolean ticksOnNpcJad()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "safespotsJad",
		name = "Safespots (Melee Range Only)",
		description = "Enable or disable safespot calculation for this specific NPC. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = JadSection
	)
	default boolean safespotsJad()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "indicateActiveHealersZuk",
		name = "Indicate Active Healers",
		description = "Indicate healers that are still healing Zuk",
		section = ZukHealersSection
	)
	default boolean indicateActiveHealerZuk()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "ticksOnNpcZuk",
		name = "Ticks on NPC",
		description = "Draws the amount of ticks before an NPC is going to attack on the NPC",
		section = ZukSection
	)
	default boolean ticksOnNpcZuk()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "showZukShieldSafespotsIndependently",
		name = "Show Zuk Shield Safespots Independently",
		description = "Show Zuk shield safespots even when wave safespots are turned off",
		section = ZukSection
	)
	default boolean showZukShieldSafespotsIndependently()
	{
		return false;
	}

	@ConfigItem(
		position = 2,
		keyName = "safespotsZukShieldBeforeHealers",
		name = "Safespots (Before Healers)",
		description = "Indicate the zuk shield safespots. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect. Shield must go back and forth at least 1 time before the predict option will work.",
		section = ZukSection
	)
	default InfernoZukShieldDisplayMode safespotsZukShieldBeforeHealers()
	{
		return InfernoZukShieldDisplayMode.PREDICT;
	}

	@ConfigItem(
		position = 3,
		keyName = "safespotsZukShieldAfterHealers",
		name = "Safespots (After Healers)",
		description = "Indicate the zuk shield safespots. 'Tile Safespots' in the 'Safespots' category needs to be turned on for this to take effect.",
		section = ZukSection
	)
	default InfernoZukShieldDisplayMode safespotsZukShieldAfterHealers()
	{
		return InfernoZukShieldDisplayMode.LIVE;
	}

	@ConfigItem(
		position = 4,
		keyName = "hideTzKalZukDeath",
		name = "Hide On Death",
		description = "Hide TzKal-Zuk on death animation",
		section = ZukSection
	)
	default boolean hideZukDeath()
	{
		return false;
	}

	@ConfigItem(
		position = 4,
		keyName = "ticksOnNpcZukShield",
		name = "Ticks on Zuk Shield",
		description = "Draws the amount of ticks before Zuk attacks on the floating shield",
		section = ZukSection
	)
	default boolean ticksOnNpcZukShield()
	{
		return true;
	}

	@ConfigItem(
		position = 5,
		keyName = "zukSafespotPath",
		name = "Safespot Path Lines",
		description = "Draw a line from your position to the predicted Zuk safespot",
		section = ZukSection
	)
	default boolean zukSafespotPath()
	{
		return true;
	}

	@ConfigItem(
		position = 0,
		keyName = "zukSetTimerEnabled",
		name = "Enable SetTimer",
		description = "Enable the TzKal-Zuk set timer panel and infobox",
		section = ZukSetTimerSection
	)
	default boolean zukSetTimerEnabled()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "zukSetTimerHide",
		name = "Hide when outside of the Inferno",
		description = "Don't show the button in the sidebar when you're not in the Inferno",
		section = ZukSetTimerSection
	)
	default boolean zukSetTimerHide()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "zukSetTimerInfobox",
		name = "Show infobox when timer is active",
		description = "Display an infobox while the timer is active",
		section = ZukSetTimerSection
	)
	default boolean zukSetTimerInfobox()
	{
		return true;
	}

	// Spawn Predictor Config Options

	@ConfigItem(
		position = 0,
		keyName = "spawnPredictorEnabled",
		name = "Enable Spawn Predictor",
		description = "Enable the Inferno spawn prediction system",
		section = SpawnPredictorSection
	)
	default boolean spawnPredictorEnabled()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "spawnPredictorShowPanel",
		name = "Show Info Panel",
		description = "Display spawn predictor information panel",
		section = SpawnPredictorSection
	)
	default boolean spawnPredictorShowPanel()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "spawnPredictorShowTiles",
		name = "Show Spawn Tiles",
		description = "Highlight predicted spawn locations on the ground",
		section = SpawnPredictorSection
	)
	default boolean spawnPredictorShowTiles()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "spawnPredictorTransparency",
		name = "Tile Transparency",
		description = "Transparency level for spawn tile highlights",
		section = SpawnPredictorSection
	)
	@Range(
		min = 0,
		max = 100
	)
	default int spawnPredictorTransparency()
	{
		return 50;
	}

	// ---- Positioning overlay config items ----

	@ConfigItem(
		position = 0,
		keyName = "positioningOverlayEnabled",
		name = "Enable Positioning Overlay",
		description = "Show advanced tile guidance: stand tiles, move tiles, pillar safespots, kite routes, danger zones",
		section = PositioningSection
	)
	default boolean positioningOverlayEnabled()
	{
		return true;
	}

	@ConfigItem(
		position = 1,
		keyName = "positioningShowPillarSafespots",
		name = "Highlight Pillar Safespots",
		description = "Highlight tiles behind pillars that block ranged/magic line-of-sight",
		section = PositioningSection
	)
	default boolean positioningShowPillarSafespots()
	{
		return true;
	}

	@ConfigItem(
		position = 2,
		keyName = "positioningShowKiteRoutes",
		name = "Highlight Kite Tiles",
		description = "Show tiles that keep melee NPCs at range",
		section = PositioningSection
	)
	default boolean positioningShowKiteRoutes()
	{
		return true;
	}

	@ConfigItem(
		position = 3,
		keyName = "positioningShowSafeTiles",
		name = "Highlight Safe Tiles",
		description = "Show tiles with no incoming threats",
		section = PositioningSection
	)
	default boolean positioningShowSafeTiles()
	{
		return false;
	}

	@ConfigItem(
		position = 4,
		keyName = "positioningShowRiskyTiles",
		name = "Highlight Risky Tiles",
		description = "Show tiles with low threat (single attack style)",
		section = PositioningSection
	)
	default boolean positioningShowRiskyTiles()
	{
		return false;
	}

	@ConfigItem(
		position = 5,
		keyName = "positioningShowDangerTiles",
		name = "Highlight Danger Tiles",
		description = "Show tiles with high threat / multiple attack styles",
		section = PositioningSection
	)
	default boolean positioningShowDangerTiles()
	{
		return true;
	}

	@Getter
	@AllArgsConstructor
	enum FontStyle
	{
		BOLD("Bold", Font.BOLD),
		ITALIC("Italic", Font.ITALIC),
		PLAIN("Plain", Font.PLAIN);

		private String name;
		private int font;

		@Override
		public String toString()
		{
			return getName();
		}
	}
}
