package br.geoshift

import kotlin.math.*

data class Point(val lat: Double, val lon: Double, val label: String = "") {
    init { require(lat in -90.0..90.0 && lon in -180.0..180.0) }
    val coords get() = "$lat, $lon"
    fun move(degrees: Double, meters: Double): Point {
        val a = Math.toRadians(lat)
        val b = Math.toRadians(degrees)
        val d = meters / 6371000
        val y = asin((sin(a)*cos(d)+cos(a)*sin(d)*cos(b)).coerceIn(-1.0,1.0))
        val x = atan2(sin(b)*sin(d)*cos(a), cos(d)-sin(a)*sin(y))
        return Point(Math.toDegrees(y), (lon+Math.toDegrees(x)+540)%360-180)
    }
    companion object {
        fun parse(text: String): Point? = runCatching {
            val parts = text.trim().split(Regex("[,;\\s]+"))
            require(parts.size == 2)
            Point(parts[0].toDouble(), parts[1].toDouble())
        }.getOrNull()
    }
}

val rio = listOf(
    Point(-22.9711,-43.1822,"Copacabana"),
    Point(-22.9068,-43.1729,"Rio de Janeiro"),
    Point(-22.7858,-43.3117,"Duque de Caxias"),
    Point(-22.9847,-43.1986,"Ipanema"),
    Point(-23.0004,-43.3659,"Barra da Tijuca"),
    Point(-22.9088,-43.1775,"Centro do Rio de Janeiro"),
    Point(-23.0179,-43.4772,"Recreio dos Bandeirantes"),
    Point(-22.8832,-43.1034,"Niterói"),
    Point(-22.7592,-43.451,"Nova Iguaçu"),
    Point(-22.8039,-43.3722,"São João de Meriti"),
    Point(-22.505,-43.178,"Petrópolis"),
    Point(-22.697,-43.283,"Campos Elíseos"),
    Point(-22.695,-43.306,"Jardim Primavera")
)
