package com.waka.launcher

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waka.launcher.data.AppInfo
import com.waka.launcher.data.AppRepository
import com.waka.launcher.data.LauncherPrefs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = LauncherPrefs(app)
    private var loadJob: Job? = null

    var apps by mutableStateOf<List<AppInfo>>(emptyList())
        private set
    var loaded by mutableStateOf(false)
        private set
    var favorites by mutableStateOf(prefs.favorites())
        private set
    var hidden by mutableStateOf(prefs.hidden())
        private set
    var showHidden by mutableStateOf(false)
        private set

    /** Incrémenté quand on appuie sur Home alors que le launcher est déjà affiché. */
    var homeEvents by mutableIntStateOf(0)
        private set

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            apps = AppRepository.load(getApplication())
            loaded = true
        }
    }

    fun onHomePressed() {
        homeEvents++
    }

    fun favoriteApps(): List<AppInfo> {
        val byPkg = apps.associateBy { it.packageName }
        return favorites.mapNotNull { byPkg[it] }
    }

    fun visibleApps(): List<AppInfo> =
        if (showHidden) apps else apps.filter { it.packageName !in hidden }

    fun toggleFavorite(pkg: String) {
        favorites = if (pkg in favorites) favorites - pkg else favorites + pkg
        prefs.saveFavorites(favorites)
    }

    fun moveFavorite(pkg: String, delta: Int) {
        val list = favorites.toMutableList()
        val from = list.indexOf(pkg)
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (to == from) return
        list.removeAt(from)
        list.add(to, pkg)
        favorites = list
        prefs.saveFavorites(list)
    }

    fun toggleHidden(pkg: String) {
        hidden = if (pkg in hidden) hidden - pkg else hidden + pkg
        prefs.saveHidden(hidden)
        if (hidden.isEmpty()) showHidden = false
    }

    fun toggleShowHidden() {
        showHidden = !showHidden
    }
}
