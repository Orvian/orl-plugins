package com.util;

import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.Area;
import java.awt.geom.PathIterator;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/**
 * Utility class for shared overlay geometry operations.
 * Provides Area union and outline rendering for consistent tile-based overlays.
 */
public class OverlayGeometryUtil
{
	/**
	 * Builds an Area from a list of WorldPoints using RuneLite's screen-space projection.
	 * Uses Perspective.getCanvasTilePoly for correct perspective handling.
	 */
	public static Area buildArea(Client client, List<WorldPoint> points)
	{
		Area area = new Area();

		for (WorldPoint wp : points)
		{
			LocalPoint lp = LocalPoint.fromWorld(client, wp);
			if (lp == null)
			{
				continue;
			}

			Polygon poly = Perspective.getCanvasTilePoly(client, lp);
			if (poly == null)
			{
				continue;
			}

			area.add(new Area(poly));
		}

		return area;
	}

	/**
	 * Draws outline of an Area by extracting path via PathIterator.
	 * Renders each closed polygon from the area's path segments.
	 */
	public static void drawAreaOutline(Graphics2D g, Area area)
	{
		PathIterator it = area.getPathIterator(null);

		Polygon poly = new Polygon();

		double[] coords = new double[6];

		while (!it.isDone())
		{
			int type = it.currentSegment(coords);

			if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO)
			{
				poly.addPoint((int) coords[0], (int) coords[1]);
			}
			else if (type == PathIterator.SEG_CLOSE)
			{
				if (poly.npoints > 2)
				{
					g.drawPolygon(poly);
				}
				poly = new Polygon();
			}

			it.next();
		}
	}
}
