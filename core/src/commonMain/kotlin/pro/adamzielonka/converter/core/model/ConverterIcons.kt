package pro.adamzielonka.converter.core.model

/** Names a converter file may use in its `icon` field. */
object ConverterIcons {
    const val GENERIC = "generic"

    /** In the order the editor offers them; [GENERIC] comes last. */
    val ALL: List<String> = listOf(
        // Quantities of the built-in converters.
        "length", "area", "volume", "mass", "temperature", "speed", "time", "data", "power", "pressure",
        "energy", "force", "angle", "frequency", "data-rate", "fuel",
        // Science and technology.
        "science", "electricity", "light", "sound", "music", "flow", "humidity", "weight", "height",
        "geometry", "cube", "shapes", "calculator", "percent", "microscope", "rocket", "planet", "earth",
        "gear", "tools", "chip", "screen", "wireless", "text", "paper", "camera", "color",
        // Nature and weather.
        "sun", "cloud", "snow", "fire", "wind", "solar", "leaf", "tree", "mountain", "farm", "pet", "barrel",
        // Travel and transport.
        "plane", "car", "charging", "boat", "anchor", "train", "bicycle", "truck", "map", "compass",
        // Sport and health.
        "running", "ball", "heart", "pulse", "medicine", "syringe", "blood", "baby", "eye", "person", "shoe",
        // Home, work and money.
        "home", "building", "clothing", "diamond", "money", "shopping", "savings", "exchange", "work",
        "school", "book", "game", "calendar", "timer", "box",
        // Food and drink.
        "kitchen", "cooking", "coffee", "drink", "glass", "cake", "fruit",
        // Everything else.
        "star",
        GENERIC,
    )
}
