package com.tiletick.movement;

import static com.tiletick.movement.AttackRangeTable.StyleFamily.MAGIC;
import static com.tiletick.movement.AttackRangeTable.StyleFamily.MELEE;
import static com.tiletick.movement.AttackRangeTable.StyleFamily.RANGED;
import static com.tiletick.movement.AttackRangeTable.StyleFamily.RANGED_LONGRANGE;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class AttackRangeTableTest
{
	@Test
	public void meleeWeapons()
	{
		assertEquals(1, AttackRangeTable.range("Abyssal whip", MELEE));
		assertEquals(1, AttackRangeTable.range(null, MELEE));
		assertEquals(1, AttackRangeTable.range("Scythe of vitur", MELEE));
		assertEquals(2, AttackRangeTable.range("Dragon halberd", MELEE));
		assertEquals(2, AttackRangeTable.range("Crystal halberd", MELEE));
	}

	@Test
	public void rangedWeapons()
	{
		assertEquals(7, AttackRangeTable.range("Magic shortbow", RANGED));
		assertEquals(9, AttackRangeTable.range("Magic longbow", RANGED));
		assertEquals(7, AttackRangeTable.range("Rune crossbow", RANGED));
		assertEquals(8, AttackRangeTable.range("Zaryte crossbow", RANGED));
		assertEquals(3, AttackRangeTable.range("Dragon dart", RANGED));
		assertEquals(4, AttackRangeTable.range("Rune knife", RANGED));
		assertEquals(4, AttackRangeTable.range("Dragon thrownaxe", RANGED));
		assertEquals(5, AttackRangeTable.range("Toxic blowpipe", RANGED));
		assertEquals(9, AttackRangeTable.range("Black chinchompa", RANGED));
		assertEquals(9, AttackRangeTable.range("Heavy ballista", RANGED));
		assertEquals(10, AttackRangeTable.range("Twisted bow", RANGED));
		assertEquals(10, AttackRangeTable.range("Bow of faerdhinen (c)", RANGED));
		assertEquals(1, AttackRangeTable.range("Black salamander", RANGED));
	}

	@Test
	public void longrangeAddsTwoCappedAtTen()
	{
		assertEquals(9, AttackRangeTable.range("Magic shortbow", RANGED_LONGRANGE));
		assertEquals(10, AttackRangeTable.range("Magic longbow", RANGED_LONGRANGE));
		assertEquals(10, AttackRangeTable.range("Twisted bow", RANGED_LONGRANGE));
		assertEquals(5, AttackRangeTable.range("Rune dart", RANGED_LONGRANGE));
	}

	@Test
	public void magicIsTen()
	{
		assertEquals(10, AttackRangeTable.range("Trident of the seas", MAGIC));
		assertEquals(10, AttackRangeTable.range("Staff of air", MAGIC));
		assertEquals(10, AttackRangeTable.range(null, MAGIC));
	}
}
