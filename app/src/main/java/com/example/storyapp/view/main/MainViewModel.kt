package com.example.storyapp.view.main

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.storyapp.data.UserRepository
import com.example.storyapp.data.local.pref.UserModel
import com.example.storyapp.data.remote.response.ListStoryItem
import com.example.storyapp.data.remote.response.NewStoryResponse
import com.example.storyapp.helper.wrapEspressoIdlingResource
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import okhttp3.RequestBody

class MainViewModel(private val repository: UserRepository) : ViewModel() {

    private val _imageUri = MutableLiveData<Uri>()
    val imageUri: LiveData<Uri> get() = _imageUri

    private var _stories: LiveData<PagingData<ListStoryItem>>? = null

    val stories: LiveData<PagingData<ListStoryItem>>
        get() = _stories ?: repository.getStories().cachedIn(viewModelScope).also {
            _stories = it
        }

    fun getSession(): LiveData<UserModel> {
        return repository.getSession().asLiveData()
    }

    fun logout() {
        wrapEspressoIdlingResource {
            viewModelScope.launch {
                repository.logout()
            }
        }
    }

    fun setImageUri(uri: Uri) {
        _imageUri.value = uri
    }

    fun uploadStory(
        description: RequestBody,
        photo: MultipartBody.Part,
        lat: RequestBody? = null,
        lon: RequestBody? = null
    ): LiveData<NewStoryResponse> {
        val result = MutableLiveData<NewStoryResponse>()

        viewModelScope.launch {
            try {
                val response = repository.addNewStory(description, photo, lat, lon)
                result.value = response
            } catch (e: Exception) {
                e.printStackTrace()
                result.value =
                    NewStoryResponse(error = true, message = e.localizedMessage ?: "Unknown error")
            }
        }

        return result
    }
}