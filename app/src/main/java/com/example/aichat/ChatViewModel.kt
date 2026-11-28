package com.example.aichat

import android.app.Application
import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()
    val chatId = MutableLiveData(System.currentTimeMillis())
    val messages: LiveData<List<Msg>> = chatId.switchMap { dao.messages(it) }
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    private var job: Job? = null

    fun newChat() { chatId.value = System.currentTimeMillis() }
    fun open(id: Long) { chatId.value = id }
    fun stop() { job?.cancel() }
    fun clearAll() = viewModelScope.launch { dao.clearAll() }

    fun send(text: String) {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            error.value = "Add GEMINI_API_KEY to local.properties"
            return
        }
        val id = chatId.value ?: return
        job = viewModelScope.launch {
            dao.insert(Msg(chatId = id, text = text, isUser = true))
            loading.value = true
            try {
                val contents = dao.history(id).map {
                    Content(if (it.isUser) "user" else "model", listOf(Part(it.text)))
                }
                val res = Repo.api.generate(
                    Repo.MODEL, BuildConfig.GEMINI_API_KEY,
                    GenReq(contents, Content(null, listOf(Part(Repo.SYSTEM))))
                )
                val reply = res.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "Sorry, I got no response."
                dao.insert(Msg(chatId = id, text = reply, isUser = false))
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                error.value = "No internet or request timed out"
            } catch (e: HttpException) {
                error.value = when (e.code()) {
                    429 -> "Rate limit reached, try again shortly"
                    400, 403 -> "Invalid API key or request (${e.code()})"
                    else -> "API error ${e.code()}"
                }
            } catch (e: Exception) {
                error.value = e.message ?: "Something went wrong"
            } finally {
                loading.value = false
            }
        }
    }
}
