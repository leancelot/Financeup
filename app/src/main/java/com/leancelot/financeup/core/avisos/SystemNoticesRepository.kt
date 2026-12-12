package com.leancelot.financeup.core.avisos

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.leancelot.financeup.core.datastore.PreferencesRepository
import com.leancelot.financeup.core.security.SafeLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Lê os avisos do sistema da coleção pública `avisos` do Cloud Firestore
 * (leitura liberada, escrita negada nas regras — só o desenvolvedor
 * publica pelo console). A última busca bem-sucedida fica em cache local
 * (DataStore) para a central funcionar offline; qualquer falha de rede
 * ou de configuração do Firebase cai para o cache, sem erro visível.
 */
class SystemNoticesRepository(
  private val preferencesRepository: PreferencesRepository,
) {

  /** Avisos do cache local (última busca bem-sucedida), sem rede. */
  suspend fun cachedNotices(): List<SystemNotice> =
    SystemNoticeParser.decodeCache(preferencesRepository.getSystemNoticesCache())

  /**
   * Busca os avisos ativos no Firestore. Em sucesso, atualiza o cache e
   * devolve a lista nova; em falha, devolve o cache.
   */
  suspend fun refreshNotices(): List<SystemNotice> {
    val fetched = runCatching { fetchFromFirestore() }
      .onFailure { error ->
        if (error is CancellationException) throw error
        SafeLogger.w("SystemNotices", "Falha ao buscar avisos; usando cache.", error)
      }
      .getOrNull()
    if (fetched == null) return cachedNotices()
    runCatching {
      preferencesRepository.setSystemNoticesCache(SystemNoticeParser.encodeCache(fetched))
    }
    return fetched
  }

  private suspend fun fetchFromFirestore(): List<SystemNotice>? {
    val firestore = FirebaseFirestore.getInstance()
    // Só filtro de igualdade (sem orderBy) para não exigir índice composto;
    // a ordenação por data é feita no aparelho pelo parser.
    val query = firestore.collection(COLLECTION)
      .whereEqualTo("ativo", true)
      .limit(FETCH_LIMIT)
    val snapshot = withTimeoutOrNull(TIMEOUT_MILLIS) {
      suspendCancellableCoroutine<QuerySnapshot> { continuation ->
        query.get()
          .addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
          }
          .addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
          }
      }
    } ?: return null
    val documents = snapshot.documents.map { document ->
      document.id to (document.data ?: emptyMap())
    }
    return SystemNoticeParser.process(documents)
  }

  private companion object {
    const val COLLECTION = "avisos"
    const val FETCH_LIMIT = 50L
    const val TIMEOUT_MILLIS = 10_000L
  }
}
