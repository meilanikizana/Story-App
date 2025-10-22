package com.example.storyapp.di

import android.content.Context
import com.example.storyapp.data.local.pref.UserPreference
import com.example.storyapp.data.local.pref.dataStore
import com.example.storyapp.data.UserRepository
import com.example.storyapp.data.local.database.StoryDatabase
import com.example.storyapp.data.remote.retrofit.ApiConfig

object Injection {
    fun provideRepository(context: Context): UserRepository {
        val database = StoryDatabase.getDatabase(context)
        val pref = UserPreference.getInstance(context.dataStore)
        val apiService = ApiConfig.getApiService(context)
        return UserRepository.getInstance(database, pref, apiService)
    }
}