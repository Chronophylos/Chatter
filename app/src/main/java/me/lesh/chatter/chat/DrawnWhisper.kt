package me.lesh.chatter.chat

/**
 * A whisper's text drawn with emotes, with what it was drawn from, so it is drawn only once while
 * its text and emotes stay; see [ChatRepository.drawWhispers].
 */
data class DrawnWhisper(val text: String, val emotes: String?, val outgoing: Boolean, val segments: List<Segment>) {
    fun isOf(whisper: InboxWhisper): Boolean =
        text == whisper.text && emotes == whisper.emotes && outgoing == whisper.outgoing
}
