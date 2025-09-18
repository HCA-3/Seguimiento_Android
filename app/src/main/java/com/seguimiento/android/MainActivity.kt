package com.seguimiento.android

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.seguimiento.android.adapter.AppUsageAdapter
import com.seguimiento.android.databinding.ActivityMainBinding
import com.seguimiento.android.service.AppUsageTrackingService
import com.seguimiento.android.utils.PermissionHelper
import com.seguimiento.android.viewmodel.AppUsageViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: AppUsageViewModel
    private lateinit var adapter: AppUsageAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupViewModel()
        checkPermissionsAndStartService()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = getString(R.string.app_name)
    }

    private fun setupRecyclerView() {
        adapter = AppUsageAdapter()
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
    }

    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[AppUsageViewModel::class.java]

        viewModel.allUsageLogs.observe(this) { logs ->
            adapter.submitList(logs)

            if (logs.isEmpty()) {
                binding.tvEmptyState.visibility = android.view.View.VISIBLE
                binding.recyclerView.visibility = android.view.View.GONE
            } else {
                binding.tvEmptyState.visibility = android.view.View.GONE
                binding.recyclerView.visibility = android.view.View.VISIBLE
            }
        }
    }

    private fun checkPermissionsAndStartService() {
        if (!PermissionHelper.hasUsageStatsPermission(this)) {
            showPermissionDialog()
        } else {
            startTrackingService()
        }
    }

    private fun showPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.permission_required_title))
            .setMessage(getString(R.string.permission_required_message))
            .setPositiveButton(getString(R.string.configure)) { _, _ ->
                PermissionHelper.requestUsageStatsPermission(this)
            }
            .setNegativeButton(getString(R.string.cancel)) { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun startTrackingService() {
        val serviceIntent = Intent(this, AppUsageTrackingService::class.java)
        startForegroundService(serviceIntent)
    }

    override fun onResume() {
        super.onResume()
        if (PermissionHelper.hasUsageStatsPermission(this)) {
            startTrackingService()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_clear_logs -> {
                showClearLogsDialog()
                true
            }
            R.id.action_today_only -> {
                toggleTodayFilter(item)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showClearLogsDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.clear_logs_title))
            .setMessage(getString(R.string.clear_logs_message))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                viewModel.clearAllLogs()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun toggleTodayFilter(item: MenuItem) {
        if (item.isChecked) {
            item.isChecked = false
            viewModel.showAllLogs()
            item.title = getString(R.string.today_only)
        } else {
            item.isChecked = true
            viewModel.showTodayLogs()
            item.title = getString(R.string.all_days)
        }
    }
}