package br.geoshift

import org.junit.Assert.*
import org.junit.Test

class PointTest {
    @Test fun valid() {
        assertEquals(Point(-90.0,180.0),Point.parse(" -90, 180 "))
        assertEquals(Point(0.0,0.0),Point.parse("0 0"))
    }
    @Test fun invalid() {
        listOf("NaN,1","91,0","0,-181","1,2,3","Rio","Infinity 1").forEach { assertNull(Point.parse(it)) }
    }
    @Test fun crossing() {
        val p = Point(0.0,179.999).move(90.0,222.39)
        assertEquals(-179.999,p.lon,0.00001)
        assertEquals(0.0,p.lat,0.00001)
    }
    @Test fun shortcuts() {
        assertEquals(13,rio.map { it.label }.distinct().size)
        rio.forEach { assertEquals(it.coords,Point.parse(it.coords)?.coords) }
    }
}
