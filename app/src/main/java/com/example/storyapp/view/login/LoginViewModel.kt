package com.example.storyapp.view.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.storyapp.data.UserRepository
import com.example.storyapp.data.remote.response.RegisterResponse
import com.example.storyapp.helper.wrapEspressoIdlingResource
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.HttpException

class LoginViewModel(private val repository: UserRepository) : ViewModel() {
    private val _loginResult = MutableLiveData<String?>()
    val loginResult: LiveData<String?> get() = _loginResult

    fun login(email: String, password: String) {
        wrapEspressoIdlingResource {
            viewModelScope.launch {
                try {
                    val response = repository.login(email, password)
                    _loginResult.value = response.error.toString()
                } catch (e: HttpException) {
                    val jsonInString = e.response()?.errorBody()?.string()
                    val errorBody = Gson().fromJson(jsonInString, RegisterResponse::class.java)
                    _loginResult.value = errorBody.message
                }
            }
        }
    }
}