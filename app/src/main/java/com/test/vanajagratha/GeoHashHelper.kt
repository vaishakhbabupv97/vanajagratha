package com.test.vanajagratha

import ch.hsr.geohash.GeoHash

object GeoHashHelper {

    fun encode(latitude: Double, longitude: Double): String {
        return GeoHash.withCharacterPrecision(latitude, longitude, 9).toBase32()
    }
}