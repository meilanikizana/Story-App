package com.example.storyapp.view.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.storyapp.data.UserRepository
import com.example.storyapp.data.local.pref.UserModel
import com.example.storyapp.data.remote.response.ListStoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetailViewModel(private val repository: UserRepository) : ViewModel() {
    private val _isLoading = MutableLiveData<Boolean>()

    private val _detailStory = MutableLiveData<ListStoryItem?>()
    val detailStory: LiveData<ListStoryItem?> = _detailStory

    fun getDetailStory(storyId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val story = withContext(Dispatchers.IO) {
                    repository.getOfflineDetailStory(storyId)
                }

                if (story == null) {
                    val response = repository.getDetailStory(storyId)
                    _detailStory.postValue(response?.story)
                } else {
                    _detailStory.postValue(story)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun getSession(): LiveData<UserModel> {
        return repository.getSession().asLiveData()
    }
}