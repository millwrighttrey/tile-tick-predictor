/*
 * Copyright (c) 2026, Tile Tick Predictor contributors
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
package com.tiletick.pathfinding;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Bundled lookup tables the collision map does not carry:
 * <ul>
 *   <li>object id to side mask (which sides of a centrepiece or ground
 *       decoration cannot be interacted from), and</li>
 *   <li>NPC ids that block player movement.</li>
 * </ul>
 * Both files come from the Path Marker plugin (BSD-2); see NOTICE.txt beside
 * them. Lines are {@code id=value} with an optional {@code // comment}.
 */
@Slf4j
public final class BlockingData
{
	private static final String OBJECT_FILE = "loc_blocking.txt";
	private static final String NPC_FILE = "npc_blocking.txt";

	private static volatile BlockingData instance;

	private final Map<Integer, Integer> objectSideMasks;
	private final Set<Integer> blockingNpcs;

	BlockingData(Map<Integer, Integer> objectSideMasks, Set<Integer> blockingNpcs)
	{
		this.objectSideMasks = objectSideMasks;
		this.blockingNpcs = blockingNpcs;
	}

	public static BlockingData get()
	{
		BlockingData local = instance;
		if (local == null)
		{
			synchronized (BlockingData.class)
			{
				local = instance;
				if (local == null)
				{
					local = load();
					instance = local;
				}
			}
		}
		return local;
	}

	private static BlockingData load()
	{
		Map<Integer, Integer> objects = readPairs(OBJECT_FILE);
		Map<Integer, Integer> npcs = readPairs(NPC_FILE);
		Set<Integer> blocking = new HashSet<>();
		for (Map.Entry<Integer, Integer> e : npcs.entrySet())
		{
			if (e.getValue() == 1)
			{
				blocking.add(e.getKey());
			}
		}
		log.debug("Loaded {} object side masks and {} blocking NPC ids", objects.size(), blocking.size());
		return new BlockingData(Collections.unmodifiableMap(objects), Collections.unmodifiableSet(blocking));
	}

	static Map<Integer, Integer> readPairs(String name)
	{
		Map<Integer, Integer> map = new HashMap<>();
		try (InputStream in = BlockingData.class.getResourceAsStream("/com/tiletick/" + name))
		{
			if (in == null)
			{
				log.warn("Missing bundled data file {}", name);
				return map;
			}
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			String line;
			while ((line = reader.readLine()) != null)
			{
				int comment = line.indexOf("//");
				if (comment >= 0)
				{
					line = line.substring(0, comment);
				}
				line = line.trim();
				if (line.isEmpty())
				{
					continue;
				}
				int eq = line.indexOf('=');
				if (eq <= 0)
				{
					continue;
				}
				try
				{
					int id = Integer.parseInt(line.substring(0, eq).trim());
					int value = Integer.parseInt(line.substring(eq + 1).trim());
					map.put(id, value);
				}
				catch (NumberFormatException ex)
				{
					log.debug("Skipping malformed line in {}: {}", name, line);
				}
			}
		}
		catch (IOException ex)
		{
			log.warn("Failed reading bundled data file {}", name, ex);
		}
		return map;
	}

	/** Side mask for an object, rotated for its placement; 0 when every side is usable. */
	public int objectSideMask(int objectId, int rotation)
	{
		Integer mask = objectSideMasks.get(objectId);
		if (mask == null)
		{
			return 0;
		}
		return ArrivalRules.rotateSideMask(mask, rotation);
	}

	public boolean npcBlocksMovement(int npcId)
	{
		return blockingNpcs.contains(npcId);
	}

	public int objectCount()
	{
		return objectSideMasks.size();
	}

	public int blockingNpcCount()
	{
		return blockingNpcs.size();
	}
}
