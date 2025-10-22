package com.example.storyapp.view.main

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.Toast
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.storyapp.R
import com.example.storyapp.databinding.ActivityAddStoryBinding
import com.example.storyapp.helper.getImageUri
import com.example.storyapp.helper.reduceFileImage
import com.example.storyapp.helper.uriToFile
import com.example.storyapp.view.ViewModelFactory
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import com.yalantis.ucrop.UCrop
import okhttp3.MediaType.Companion.toMediaType

class AddStoryActivity : AppCompatActivity() {
    private val viewModel by viewModels<MainViewModel> {
        ViewModelFactory.getInstance(this)
    }
    private lateinit var binding: ActivityAddStoryBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var currentImageUri: Uri? = null
    private var currentLocation: Pair<Double, Double>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddStoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.imageUri.observe(this) { uri ->
            if (uri != null) {
                currentImageUri = uri
                binding.previewImageView.setImageURI(uri)
            }
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        binding.cbAddLocation.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                getUserLocation()
            } else {
                currentLocation = null
            }
        }

        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

        binding.galleryButton.setOnClickListener { startGallery() }
        binding.cameraButton.setOnClickListener { startCamera() }
        binding.buttonAdd.setOnClickListener { uploadStory() }
    }

    private fun startGallery() {
        launcherGallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private val launcherGallery = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val destinationUri =
                Uri.fromFile(File(cacheDir, "cropped_image_${System.currentTimeMillis()}.jpg"))
            uCropLauncher.launch(
                UCrop.of(uri, destinationUri)
                    .getIntent(this)
            )
        } else {
            Log.d("Photo Picker", "No media selected")
        }
    }

    private val uCropLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val resultUri = UCrop.getOutput(result.data ?: return@registerForActivityResult)
                resultUri?.let {
                    viewModel.setImageUri(it)
                    showImage()
                }
            } else if (result.resultCode == UCrop.RESULT_ERROR) {
                val cropError = UCrop.getError(result.data ?: return@registerForActivityResult)
                Log.e("uCrop", "Crop error: $cropError")
                Toast.makeText(this, getString(R.string.crop_error), Toast.LENGTH_SHORT).show()
            }
        }

    @SuppressLint("QueryPermissionsNeeded")
    private fun startCamera() {
        currentImageUri = getImageUri(this)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        intent.resolveActivity(packageManager)
        intent.putExtra(MediaStore.EXTRA_OUTPUT, currentImageUri)
        launcherIntentCamera.launch(intent)
    }

    private val launcherIntentCamera = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == RESULT_OK) {
            showImage()
        } else {
            currentImageUri = null
        }
    }

    private fun showImage() {
        currentImageUri?.let {
            viewModel.setImageUri(it)
            binding.previewImageView.setImageURI(it)
        }
    }

    private fun uploadStory() {
        currentImageUri?.let { uri ->
            val imageFile = uriToFile(uri, this).reduceFileImage()
            val description = binding.edAddDescription.text.toString()
            showLoading(true)

            val requestBody = description.toRequestBody("text/plain".toMediaType())
            val requestImageFile = imageFile.asRequestBody("image/jpeg".toMediaType())
            val multipartBody = MultipartBody.Part.createFormData(
                "photo",
                imageFile.name,
                requestImageFile
            )

            val lat = currentLocation?.first?.toString()?.toRequestBody("text/plain".toMediaType())
            val lon = currentLocation?.second?.toString()?.toRequestBody("text/plain".toMediaType())
            viewModel.uploadStory(requestBody, multipartBody, lat, lon).observe(this) { response ->
                if (response.error == false) {
                    Toast.makeText(
                        this,
                        getString(R.string.story_upload_success),
                        Toast.LENGTH_SHORT
                    ).show()
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.story_upload_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                    showLoading(false)
                }
            }
        } ?: showToast(getString(R.string.empty_field_story))
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun checkLocationPermission(permission: String): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions())
        { permissions ->
            val isFineLocationGranted = permissions[ACCESS_FINE_LOCATION] ?: false
            val isCoarseLocationGranted = permissions[ACCESS_COARSE_LOCATION] ?: false

            when {
                isFineLocationGranted || isCoarseLocationGranted -> {
                    getUserLocation()
                }

                else -> {
                    showToast(getString(R.string.location_permission_not_granted))
                }
            }
        }

    private fun getUserLocation() {
        if (checkLocationPermission(ACCESS_FINE_LOCATION) ||
            checkLocationPermission(ACCESS_COARSE_LOCATION)
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    currentLocation = Pair(location.latitude, location.longitude)
                } else {
                    Toast.makeText(this, getString(R.string.location_not_found), Toast.LENGTH_SHORT)
                        .show()
                    binding.cbAddLocation.isChecked = false
                }
            }.addOnFailureListener {
                Toast.makeText(this, getString(R.string.location_fetch_error), Toast.LENGTH_SHORT)
                    .show()
                binding.cbAddLocation.isChecked = false
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    ACCESS_FINE_LOCATION,
                    ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
    }
}