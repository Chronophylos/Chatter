package me.lesh.chatter.settings

/**
 * Which Twitch accounts let others see their 7TV badge and name color. That needs 7TV to learn the
 * account's Twitch id and the channels it writes in; see [me.lesh.chatter.emotes.SevenTvPresence].
 *
 * Off for every account until the user turns it on for that one. Kept per account and outside
 * [Settings], so neither a backup nor another account can agree for it.
 */
data class OwnSevenTvStyle(
    val allowedFor: Set<String> = emptySet(),
    /** Accounts that answered the question or set the switch; each is asked once. */
    val decidedBy: Set<String> = emptySet(),
    /**
     * The switch was turned off back when it counted for the whole app. That stands as an answer
     * for every account; the old default of on agreed to nothing.
     */
    val offForAll: Boolean = false,
) {
    fun allows(userId: String): Boolean = userId in allowedFor

    fun asked(userId: String): Boolean = offForAll || userId in decidedBy

    fun chosen(userId: String, allow: Boolean): OwnSevenTvStyle = copy(
        allowedFor = if (allow) allowedFor + userId else allowedFor - userId,
        decidedBy = decidedBy + userId,
    )

    fun without(userIds: Set<String>): OwnSevenTvStyle = copy(allowedFor = allowedFor - userIds, decidedBy = decidedBy - userIds)
}
