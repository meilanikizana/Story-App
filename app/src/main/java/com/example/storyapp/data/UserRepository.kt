package com.example.storyapp.data

import androidx.lifecycle.LiveData
import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.liveData
import com.example.storyapp.data.local.database.StoryDatabase
import com.example.storyapp.data.local.pref.UserModel
import com.example.storyapp.data.local.pref.UserPreference
import com.example.storyapp.data.remote.response.DetailStoryResponse
import com.example.storyapp.data.remote.response.ListStoryItem
import com.example.storyapp.data.remote.response.LoginResponse
import com.example.storyapp.data.remote.response.NewStoryResponse
import com.example.storyapp.data.remote.response.RegisterResponse
import com.example.storyapp.data.remote.response.StoryResponse
import com.example.storyapp.data.remote.retrofit.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.RequestBody

class UserRepository private constructor(
    private val storyDatabase: StoryDatabase,
    private val userPreference: UserPreference,
    private val apiService: ApiService
) {

    private suspend fun saveSession(user: UserModel) {
        userPreference.saveSession(user)
    }

    fun getSession(): Flow<UserModel> {
        return userPreference.getSession()
    }

    suspend fun logout() {
        userPreference.logout()
    }

    suspend fun register(name: String, email: String, password: String): RegisterResponse {
        try {
            val response = apiService.register(name, email, password)
            if (response.error == true) {
                throw Exception(response.message)
            }
            return response
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun login(email: String, password: String): LoginResponse {
        try {
            val response = apiService.login(email, password)
            if (response.error == true) {
                throw Exception(response.message)
            } else {
                val loginResult = response.loginResult
                val user = UserModel(
                    email = email,
                    token = loginResult?.token ?: "",
                    isLogin = true
                )
                saveSession(user)
            }
            return response
        } catch (e: Exception) {
            throw e
        }
    }

    @OptIn(ExperimentalPagingApi::class)
    fun getStories(): LiveData<PagingData<ListStoryItem>> {
        return Pager(
            config = PagingConfig(
                pageSize = 5
            ),
            remoteMediator = StoryRemoteMediator(storyDatabase, apiService),
            pagingSourceFactory = {
                storyDatabase.storyDao().getAllStory()
            }
        ).liveData
    }

    suspend fun getDetailStory(storyId: String): DetailStoryResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getDetailStory(storyId)
                if (response.error == true) throw Exception("${response.message}")
                response
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun getOfflineDetailStory(storyId: String): ListStoryItem? {
        return storyDatabase.storyDao().getStoryById(storyId)
    }

    suspend fun addNewStory(
        description: RequestBody,
        photo: MultipartBody.Part,
        lat: RequestBody? = null,
        lon: RequestBody? = null
    ): NewStoryResponse {
        val response = apiService.uploadStory(description, photo, lat, lon)
        return response
    }

    suspend fun getStoriesWithLocation(): StoryResponse {
        return apiService.getStoriesWithLocation()
    }

    companion object {
        @Volatile
        private var instance: UserRepository? = null
        fun getInstance(
            storyDatabase: StoryDatabase,
            userPreference: UserPreference,
            apiService: ApiService
        ): UserRepository =
            instance ?: synchronized(this) {
                UserRepository(storyDatabase, userPreference, apiService)
            }.also { instance = it }
    }
}

