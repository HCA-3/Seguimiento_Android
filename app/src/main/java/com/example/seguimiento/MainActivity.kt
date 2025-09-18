package com.example.seguimiento

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.seguimiento.adapter.AppSessionAdapter
import com.example.seguimiento.viewmodel.MainViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: AppSessionAdapter

    // UI Components
    private lateinit var permissionCard: MaterialCardView
    private lateinit var btnGrantPermission: MaterialButton
    private lateinit var tvTotalTime: TextView
    private lateinit var tvAppsUsed: TextView
    private lateinit var recyclerViewUsage: RecyclerView
    private lateinit var fabRefresh: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initViews()
        setupViewModel()
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
    }

    private fun initViews() {
        permissionCard = findViewById(R.id.permissionCard)
        btnGrantPermission = findViewById(R.id.btnGrantPermission)
        tvTotalTime = findViewById(R.id.tvTotalTime)
        tvAppsUsed = findViewById(R.id.tvAppsUsed)
        recyclerViewUsage = findViewById(R.id.recyclerViewUsage)
        fabRefresh = findViewById(R.id.fabRefresh)
    }

    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
    }

    private fun setupRecyclerView() {
        adapter = AppSessionAdapter { session ->
            // Handle item click - could show detailed view
            showSessionDetails(session.packageName, session.appName)
        }

        recyclerViewUsage.layoutManager = LinearLayoutManager(this)
        recyclerViewUsage.adapter = adapter
    }

    private fun setupClickListeners() {
        btnGrantPermission.setOnClickListener {
            openUsageAccessSettings()
        }

        fabRefresh.setOnClickListener {
            viewModel.refreshData()
        }
    }

    private fun observeViewModel() {
        viewModel.hasPermission.observe(this) { hasPermission ->
            permissionCard.visibility = if (hasPermission) View.GONE else View.VISIBLE
        }

        viewModel.appSessionsList.observe(this) { sessionsList ->
            adapter.submitList(sessionsList)
        }

        viewModel.totalUsageTime.observe(this) { totalTime ->
            tvTotalTime.text = viewModel.formatDuration(totalTime)
        }

        viewModel.sessionsCount.observe(this) { count ->
            tvAppsUsed.text = count.toString()
        }

        viewModel.isLoading.observe(this) { isLoading ->
            // You could show/hide a progress indicator here
            fabRefresh.isEnabled = !isLoading
        }

        viewModel.errorMessage.observe(this) { errorMessage ->
            errorMessage?.let {
                showError(it)
                viewModel.clearError()
            }
        }
    }

    private fun openUsageAccessSettings() {
        try {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            startActivity(intent)
        } catch (e: Exception) {
            showError("No se pudo abrir la configuración de acceso de uso")
        }
    }

    private fun showSessionDetails(packageName: String, appName: String) {
        // Could implement detailed view for specific session
        Snackbar.make(
            findViewById(R.id.main),
            "Sesión de: $appName",
            Snackbar.LENGTH_SHORT
        ).show()
    }

    private fun showError(message: String) {
        Snackbar.make(
            findViewById(R.id.main),
            message,
            Snackbar.LENGTH_LONG
        ).show()
    }

    override fun onResume() {
        super.onResume()
        // Check permission again when returning from settings
        viewModel.checkPermissionAndLoadData()

        // Auto-refresh every 30 seconds when app is visible
        startAutoRefresh()
    }

    override fun onPause() {
        super.onPause()
        stopAutoRefresh()
    }

    private var refreshRunnable: Runnable? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    private fun startAutoRefresh() {
        stopAutoRefresh() // Stop any existing refresh
        refreshRunnable = Runnable {
            viewModel.refreshData()
            startAutoRefresh() // Schedule next refresh
        }
        handler.postDelayed(refreshRunnable!!, 30000) // 30 seconds
    }

    private fun stopAutoRefresh() {
        refreshRunnable?.let { handler.removeCallbacks(it) }
        refreshRunnable = null
    }
}