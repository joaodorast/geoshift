package br.geoshift

import org.junit.Assert.*
import org.junit.Test

class GpsGuideTest {
    @Test fun galaxyLte() {
        val first=GpsGuide.forDevice("samsung","SM-A175M/DS",false,false)
        assertEquals("Galaxy A17 4G",first.device)
        assertTrue(first.instructions.contains("Informações do software"))
        assertEquals("Sobre o telefone",first.target)
    }
    @Test fun skipsEnabledStep() {
        val next=GpsGuide.forDevice("Samsung","SM-A175F",true,false)
        assertEquals("Opções do desenvolvedor",next.target)
        assertTrue(next.instructions.contains("localização simulada"))
        assertFalse(next.instructions.contains("PIN"))
    }
    @Test fun alternativeModels() {
        assertEquals("Samsung Galaxy",GpsGuide.forDevice("Samsung","SM-A176B",false,true).device)
        assertEquals("About phone",GpsGuide.forDevice("other","generic",false,true).target)
    }
}
