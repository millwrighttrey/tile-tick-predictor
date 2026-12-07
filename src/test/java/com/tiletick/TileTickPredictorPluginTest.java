package com.tiletick;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Development launcher: starts a RuneLite client with this plugin loaded. */
public class TileTickPredictorPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(TileTickPredictorPlugin.class);
		RuneLite.main(args);
	}
}
