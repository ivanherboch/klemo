package com.ivanherboch.klemo.data.sync

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import java.io.IOException
import kotlinx.coroutines.tasks.await

/** Ce que Google répond quand Klémo demande à ouvrir son dossier. */
sealed interface Permission {
    /** Accordée : [token] ouvre le dossier pendant une heure. */
    class Granted(val token: String) : Permission

    /** À demander à l'adulte, sur l'écran de Google. */
    class ToAsk(val screen: IntentSender) : Permission
}

/** L'autorisation des parents. Klémo ne voit jamais leur mot de passe, et ne demande que son propre dossier. */
interface GoogleAccess {
    /** [choose] : l'adulte choisit le compte ; sinon c'est [account], ou celui de la dernière fois si son adresse n'est pas connue. */
    suspend fun ask(account: String?, choose: Boolean): Permission

    /** Ce que l'adulte a répondu ; nul s'il a renoncé. */
    fun answer(data: Intent?): Permission.Granted?
    suspend fun forget(token: String)
}

/** Voir https://developer.android.com/identity/authorization. */
class PlayServicesAccess(private val context: Context) : GoogleAccess {
    private val client by lazy { Identity.getAuthorizationClient(context) }

    override suspend fun ask(account: String?, choose: Boolean): Permission {
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(FOLDER))).apply {
            if (choose) setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT) else if (account != null) setAccount(Account(account, "com.google"))
        }.build()
        val result = try {
            client.authorize(request).await()
        } catch (e: ApiException) {
            throw e.explained()
        }
        val screen = result.pendingIntent
        return if (result.hasResolution() && screen != null) Permission.ToAsk(screen.intentSender) else result.granted()
    }

    override fun answer(data: Intent?): Permission.Granted? = try {
        data?.let { client.getAuthorizationResultFromIntent(it).granted() }
    } catch (e: ApiException) {
        // Un Klémo mal déclaré se présente aussi comme un abandon, avec une autre explication.
        if (e.statusCode == CommonStatusCodes.CANCELED && !e.isUndeclared) null else throw e.explained()
    }

    override suspend fun forget(token: String) {
        client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await()
    }

    /** L'adulte peut accepter la connexion et laisser décochée la case du dossier. */
    private fun AuthorizationResult.granted(): Permission.Granted {
        val token = accessToken
        if (token == null || FOLDER !in grantedScopes) throw SyncException(SyncProblem.RECONNECT)
        return Permission.Granted(token)
    }

    private val ApiException.isUndeclared: Boolean get() = statusCode == CommonStatusCodes.DEVELOPER_ERROR || UNDECLARED.any { it in message.orEmpty() }

    private fun ApiException.explained(): Exception {
        val detail = "Google $statusCode ${message.orEmpty()}".take(MOST_DETAIL)
        return when {
            statusCode == CommonStatusCodes.NETWORK_ERROR || statusCode == CommonStatusCodes.TIMEOUT -> IOException(detail)
            isUndeclared -> SyncException(SyncProblem.NOT_DECLARED, detail)
            // Google hésite le plus souvent faute de réseau : on réessaiera, en gardant de quoi comprendre si cela dure.
            statusCode in HESITATIONS -> SyncException(SyncProblem.OFFLINE, detail)
            // Le compte n'est plus sur l'appareil, ou n'a plus donné son accord.
            statusCode == CommonStatusCodes.INVALID_ACCOUNT || statusCode == CommonStatusCodes.SIGN_IN_REQUIRED || statusCode == CommonStatusCodes.RESOLUTION_REQUIRED -> SyncException(SyncProblem.RECONNECT, detail)
            statusCode == CommonStatusCodes.API_NOT_CONNECTED -> SyncException(SyncProblem.NO_GOOGLE, detail)
            else -> SyncException(SyncProblem.OTHER, detail)
        }
    }

    private companion object {
        const val FOLDER = "https://www.googleapis.com/auth/drive.appdata"
        const val MOST_DETAIL = 160

        val HESITATIONS = setOf(CommonStatusCodes.INTERNAL_ERROR, CommonStatusCodes.INTERRUPTED, CommonStatusCodes.REMOTE_EXCEPTION, CommonStatusCodes.CONNECTION_SUSPENDED_DURING_CALL)

        /** Klémo n'est pas déclaré chez Google, ou pas avec la bonne empreinte. */
        val UNDECLARED = listOf("28444", "UNREGISTERED_ON_API_CONSOLE", "not registered", "Developer console")
    }
}
