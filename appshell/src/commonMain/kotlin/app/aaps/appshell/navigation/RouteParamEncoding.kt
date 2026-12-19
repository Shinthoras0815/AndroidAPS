package app.aaps.appshell.navigation

private const val HEX_DIGITS = "0123456789ABCDEF"

/**
 * Percent-encodes [value] so it can be used as one query parameter of a route.
 *
 * Letters, digits and `-._~` stay as they are. Every other UTF-8 byte becomes `%XX`, also the
 * space, so the result has no `&`, `=`, `#`, `?`, `%` or `+` that could change the meaning of the
 * route. Navigation decodes the value once before the screen reads it.
 */
internal fun encodeRouteParam(value: String): String = buildString {
    for (byte in value.encodeToByteArray()) {
        val code = byte.toInt() and 0xFF
        val char = code.toChar()
        if (char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9' || char in "-._~") {
            append(char)
        } else {
            append('%')
            append(HEX_DIGITS[code shr 4])
            append(HEX_DIGITS[code and 0x0F])
        }
    }
}
