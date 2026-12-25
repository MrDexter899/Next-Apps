package nextapps.rotation

/** The colour of each state. The owner can pick another one from [CHOICES]. */
object Colors {

    /** All dark enough for white text on top. */
    val CHOICES = intArrayOf(
        0xFFA9741F.toInt(), 0xFF6A5C97.toInt(), 0xFF2F6E93.toInt(), 0xFF3E8156.toInt(),
        0xFFB0524A.toInt(), 0xFF9A4B7C.toInt(), 0xFF3F7C7C.toInt(), 0xFF6B7280.toInt()
    )

    fun default(kind: Kind): Int = when (kind) {
        Kind.DAY1 -> CHOICES[0]
        Kind.WORK -> CHOICES[1]
        Kind.CLEAR -> CHOICES[2]
        Kind.LEAVE -> CHOICES[3]
    }
}
