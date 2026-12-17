package com.localsathi.app;

import com.localsathi.app.data.MumbaiPlacesData;
import com.localsathi.app.service.MumbaiTransitEngine;

import org.junit.Test;

import static org.junit.Assert.*;

public class MumbaiTransitEngineTest {

    @Test
    public void testHaversineZeroForSamePoint() {
        assertEquals(0.0, MumbaiTransitEngine.haversineKm(19.0760, 72.8777, 19.0760, 72.8777), 0.0001);
    }

    @Test
    public void testSuburbanTrainFaresScaleWithClass() {
        int second = MumbaiTransitEngine.calculateTrainFare(18.0, "Western Line", "second");
        int first = MumbaiTransitEngine.calculateTrainFare(18.0, "Western Line", "first");
        int ac = MumbaiTransitEngine.calculateTrainFare(18.0, "Western Line", "ac");
        assertTrue(second > 0);
        assertTrue(first > second);
        assertTrue(ac >= second);
    }

    @Test
    public void testMetroAndTaxiFares() {
        int metro = MumbaiTransitEngine.calculateMetroFare(12.0);
        int taxiDay = MumbaiTransitEngine.taxiFare(5.0, false);
        int taxiNight = MumbaiTransitEngine.taxiFare(5.0, true);
        assertTrue(metro >= 10);
        assertTrue(taxiDay >= 28);
        assertTrue(taxiNight > taxiDay);
    }

    @Test
    public void testSouthMumbaiDetection() {
        assertTrue(MumbaiTransitEngine.isSouthMumbaiZone(18.9220, 72.8347, 18.9438, 72.8235));
        assertFalse(MumbaiTransitEngine.isSouthMumbaiZone(19.1197, 72.8464, 19.2288, 72.8544));
    }

    @Test
    public void testCuratedPlacesLoaded() {
        assertEquals(25, MumbaiPlacesData.getAllPlaces().size());
        assertNotNull(MumbaiPlacesData.generateOfflineBotReply("Tell me about Marine Drive"));
    }
}
