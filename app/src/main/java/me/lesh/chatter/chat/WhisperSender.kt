package me.lesh.chatter.chat

import android.content.Context
import me.lesh.chatter.R
import me.lesh.chatter.auth.AuthRepository
import me.lesh.chatter.net.HelixApi
import me.lesh.chatter.net.HttpException
import me.lesh.chatter.net.NotLoggedInException
import kotlinx.coroutines.CancellationException
import java.util.UUID

/** Result of sending a whisper; [message] is always worth showing. */
data class WhisperResult(val sent: Boolean, val message: String)

/**
 * A whisper Twitch accepted from [owner]. [id] is the one it keeps in the inbox and in the chat
 * alike. [displayName] is the recipient's when it had to be looked up, null otherwise.
 */
data class SentWhisper(
    val id: String,
    val owner: String,
    val login: String,
    val userId: String,
    val displayName: String?,
    val text: String,
    val timestamp: Long,
)

/**
 * Sends whispers through Helix. Two conditions cannot be checked beforehand: the token needs the
 * whisper scope and the account a verified phone number. Both only show up as a refusal, so every
 * failure is turned into a sentence saying what to do.
 */
class WhisperSender(
    private val context: Context,
    private val helix: HelixApi,
    private val auth: AuthRepository,
    /** Gets every whisper Twitch accepted, from wherever it was sent. */
    private val onSent: suspend (SentWhisper) -> Unit = {},
) {
    /**
     * Whispers [message] to [login]. [userId] saves the lookup where it is already known, e.g. from
     * a received whisper. It only goes out as [account], the user id it was written as. [id] and
     * [timestamp] are kept for it once Twitch accepts it; a whisper tried again keeps both.
     */
    suspend fun send(
        login: String,
        userId: String?,
        message: String,
        account: String? = auth.account?.userId,
        id: String = newId(),
        timestamp: Long = System.currentTimeMillis(),
    ): WhisperResult {
        val me = account ?: return failed(R.string.error_not_connected)
        val helix = helix.onlyWhile { auth.account?.userId == me }
        val text = message.trim()
        if (text.isEmpty()) return failed(R.string.whisper_error_empty)
        return try {
            val found = if (userId == null) helix.users(listOf(login)).firstOrNull() else null
            val target = userId ?: found?.id ?: return failed(R.string.cmd_error_no_user, login)
            helix.sendWhisper(me, target, text)
            onSent(SentWhisper(id, me, login.lowercase(), target, found?.displayName, text, timestamp))
            WhisperResult(sent = true, message = context.getString(R.string.whisper_sent, login))
        } catch (e: HttpException) {
            WhisperResult(sent = false, message = explain(e))
        } catch (_: NotLoggedInException) {
            failed(R.string.notif_reply_other_account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed(R.string.cmd_error_generic, e.message ?: e.toString())
        }
    }

    /**
     * Twitch puts the reason for a refusal in the body; "recipient does not allow whispers" and
     * "sender is not verified" look the same otherwise.
     */
    private fun explain(e: HttpException): String = when {
        // Logging in again fixes both a missing scope and an expired token.
        e.code == 401 -> context.getString(R.string.whisper_error_scope)
        e.code == 403 -> context.getString(R.string.whisper_error_refused, e.apiMessage.orEmpty())
        e.code == 429 -> context.getString(R.string.whisper_error_rate)
        else -> context.getString(R.string.cmd_error_generic, e.apiMessage ?: "HTTP ${e.code}")
    }

    private fun failed(res: Int, vararg args: Any) =
        WhisperResult(sent = false, message = context.getString(res, *args))

    companion object {
        /** Twitch gives a sent whisper no id, so it gets one of its own, unlike any a received one has. */
        fun newId(): String = "sent-${UUID.randomUUID()}"
    }
}
