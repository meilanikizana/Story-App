package com.example.storyapp.view.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.storyapp.R
import com.example.storyapp.databinding.ActivityDetailBinding
import com.example.storyapp.view.ViewModelFactory
import com.example.storyapp.view.welcome.WelcomeActivity

class DetailActivity : AppCompatActivity() {
    private val detailViewModel by viewModels<DetailViewModel> {
        ViewModelFactory.getInstance(this)
    }
    private lateinit var binding: ActivityDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        detailViewModel.getSession().observe(this) { user ->
            if (!user.isLogin) {
                startActivity(Intent(this, WelcomeActivity::class.java))
                finish()
            }
        }

        binding.toolbarDtl.setNavigationIcon(R.drawable.ic_back)
        binding.toolbarDtl.setNavigationOnClickListener {
            finish()
        }

        val storyId = intent.getStringExtra(STORY_ID)

        if (storyId != null) {
            detailViewModel.getDetailStory(storyId)
            detailViewModel.detailStory.observe(this) { story ->
                Glide.with(this)
                    .load(story?.photoUrl)
                    .into(binding.ivDetailPhoto)
                binding.tvDetailName.text = story?.name
                binding.tvDetailDescription.text = story?.description
            }
        }
    }

    companion object {
        const val STORY_ID = "story_id"
    }
}