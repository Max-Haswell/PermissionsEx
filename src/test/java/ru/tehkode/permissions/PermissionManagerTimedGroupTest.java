package ru.tehkode.permissions;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PermissionManagerTimedGroupTest {
	@Test
	public void computesExpirationDelayFromExactMillisecondTime() {
		assertEquals(4100L, PermissionManager.remainingTimedGroupDelayMillis(105L, 100900L));
		assertEquals(1L, PermissionManager.remainingTimedGroupDelayMillis(101L, 100999L));
	}

	@Test
	public void returnsZeroForExpiredTimesAndSaturatesFarFutureTimes() {
		assertEquals(0L, PermissionManager.remainingTimedGroupDelayMillis(100L, 100001L));
		assertEquals(Long.MAX_VALUE, PermissionManager.remainingTimedGroupDelayMillis(Long.MAX_VALUE, 100000L));
	}
}
