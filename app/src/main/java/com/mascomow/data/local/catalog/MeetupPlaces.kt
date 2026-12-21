package com.mascomow.data.local.catalog

/** Catálogo sin red. Referencias y alcance de las coordenadas en docs/MEETUP_PLACES.md. */
data class MeetupPlace(
    val id: String,
    val municipality: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
) {
    val label: String get() = "$name, $municipality"
}

object MeetupPlaces {
    val all: List<MeetupPlace> = listOf(
        MeetupPlace("murcia-seda", "Murcia", "Jardín de la Seda", 37.98838, -1.14057),
        MeetupPlace("murcia-malecon", "Murcia", "Jardín del Malecón", 37.98276, -1.13631),
        MeetupPlace("cartagena-juncos", "Cartagena", "Parque de los Juncos", 37.61085, -0.98751),
        MeetupPlace("cartagena-torres", "Cartagena", "Parque Torres", 37.60005, -0.98197),
        MeetupPlace("archena-rio", "Archena", "Paseo del Río", 38.12099, -1.29401),
        MeetupPlace("archena-merendero", "Archena", "Merendero del río Segura", 38.1237, -1.2943),
        MeetupPlace("lorca-alamedas", "Lorca", "Alamedas de Lorca", 37.673847, -1.696689),
        MeetupPlace("caravaca-fuentes", "Caravaca de la Cruz", "Fuentes del Marqués", 38.102612, -1.879974),
        MeetupPlace("mazarron-paseo", "Mazarrón", "Paseo marítimo del Puerto de Mazarrón", 37.56594, -1.25766),
        MeetupPlace("blanca-bayna", "Blanca", "Mirador Alto de Bayna", 38.17613, -1.3657),
        MeetupPlace("santomera-manolo", "Santomera", "Parque Manolo del Jardín", 38.059609, -1.046784),
        MeetupPlace("santomera-huerto", "Santomera", "Casa del Huerto (aparcamiento)", 38.059244, -1.046342),
        MeetupPlace("alcantarilla-acueducto", "Alcantarilla", "Parque del Acueducto", 37.97648, -1.2121),
        MeetupPlace("molina-compania", "Molina de Segura", "Parque de la Compañía", 38.05478, -1.21464),
        MeetupPlace("cieza-ribereno", "Cieza", "Paseo Ribereño (junto al Puente de Alambre)", 38.2329, -1.42341),
        MeetupPlace("yecla-constitucion", "Yecla", "Parque de la Constitución", 38.61502, -1.11475),
        MeetupPlace("yecla-cespin", "Yecla", "Parque del Cespín", 38.61482, -1.10531),
        MeetupPlace("alhama-cubana", "Alhama de Murcia", "Parque de La Cubana", 37.850481, -1.426809),
        MeetupPlace("aguilas-colonia", "Águilas", "Paseo de la Colonia", 37.40164, -1.58305),
        MeetupPlace("sanjavier-almansa", "San Javier", "Parque Almansa", 37.80439, -0.83376),
        MeetupPlace("sanpedro-mar", "San Pedro del Pinatar", "Parque del Mar Reyes de España (Lo Pagán)", 37.81572, -0.78549),
        MeetupPlace("totana-marcos", "Totana", "Parque Marcos Ortiz (Parque de los Patos)", 37.76959, -1.49819),
    )

    val municipalities: List<String> = all.map { it.municipality }.distinct()
        .sortedWith(java.text.Collator.getInstance(java.util.Locale.forLanguageTag("es-ES")))

    fun inMunicipality(municipality: String): List<MeetupPlace> =
        all.filter { it.municipality == municipality }

    fun find(municipality: String, placeId: String?): MeetupPlace? =
        all.firstOrNull { it.id == placeId && it.municipality == municipality }
}
