package com.leancelot.financeup.core.avisos

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.leancelot.financeup.core.security.SafeLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Erro já traduzido para exibição na área reservada. */
class AdminNoticeException(message: String) : Exception(message)

/**
 * Área reservada do desenvolvedor: login e-mail/senha (Firebase Auth) e
 * publicação/ativação de avisos na coleção `avisos`. As regras do
 * Firestore só aceitam escrita da conta do desenvolvedor; usuários
 * comuns não têm conta e nunca passam por aqui. A senha nunca é
 * gravada localmente nem registrada em log — a sessão é do Firebase.
 */
class AdminNoticesRepository {

  private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
  private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

  /** E-mail da sessão atual, ou null quando ninguém está logado. */
  fun currentEmail(): String? =
    runCatching { auth.currentUser?.email }.getOrNull()

  suspend fun signIn(email: String, password: String): String {
    AdminNotices.validateLogin(email, password)?.let {
      throw AdminNoticeException(it)
    }
    val result = awaitTask {
      auth.signInWithEmailAndPassword(email.trim(), password)
    }
    return result.user?.email ?: email.trim()
  }

  fun signOut() {
    runCatching { auth.signOut() }
  }

  /** Todos os avisos (ativos e inativos), mais recentes primeiro. */
  suspend fun listAll(): List<AdminNotice> {
    val snapshot = awaitTask {
      firestore.collection(COLLECTION).limit(FETCH_LIMIT).get()
    }
    val documents = snapshot.documents.map { document ->
      document.id to (document.data ?: emptyMap())
    }
    return AdminNotices.processAdmin(documents)
  }

  suspend fun publish(title: String, message: String) {
    AdminNotices.validateForm(title, message)?.let {
      throw AdminNoticeException(it)
    }
    awaitTask {
      firestore.collection(COLLECTION).add(
        mapOf(
          "titulo" to title.trim(),
          "mensagem" to message.trim(),
          "ativo" to true,
          "data" to Timestamp.now(),
        ),
      )
    }
  }

  suspend fun setActive(id: String, active: Boolean) {
    awaitTask {
      firestore.collection(COLLECTION).document(id).update("ativo", active)
    }
  }

  private suspend fun <T> awaitTask(block: () -> Task<T>): T {
    val task = try {
      block()
    } catch (error: Exception) {
      throw translate(error)
    }
    val result = withTimeoutOrNull(TIMEOUT_MILLIS) {
      suspendCancellableCoroutine<Result<T>> { continuation ->
        task.addOnSuccessListener { value ->
          if (continuation.isActive) continuation.resume(Result.success(value))
        }
        task.addOnFailureListener { error ->
          if (continuation.isActive) continuation.resume(Result.failure(error))
        }
        task.addOnCanceledListener {
          if (continuation.isActive) {
            continuation.resumeWithException(CancellationException("Operação cancelada."))
          }
        }
      }
    } ?: throw AdminNoticeException(AdminNotices.friendlyError("UNAVAILABLE"))
    return result.getOrElse { error -> throw translate(error) }
  }

  private fun translate(error: Throwable): Throwable {
    if (error is CancellationException || error is AdminNoticeException) return error
    val code = when (error) {
      is FirebaseAuthException -> error.errorCode
      is FirebaseFirestoreException -> error.code.name
      else -> null
    }
    SafeLogger.w("AdminNotices", "Falha na área reservada (código: $code).", error)
    return AdminNoticeException(AdminNotices.friendlyError(code))
  }

  private companion object {
    const val COLLECTION = "avisos"
    const val FETCH_LIMIT = 100L
    const val TIMEOUT_MILLIS = 20_000L
  }
}
