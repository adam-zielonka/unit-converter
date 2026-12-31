package pro.adamzielonka.converter.core.model

/** Names a converter file may use in its `icon` field. */
object ConverterIcons {
    const val GENERIC = "generic"

    val ALL: List<String> = listOf(
        "length", "area", "volume", "mass", "temperature", "speed", "time", "data",
        "power", "pressure", "energy", "force", "angle", "frequency", "data-rate", "fuel",
        "science", "kitchen", "money", "star", GENERIC,
    )
}
