package com.astelle.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astelle.app.domain.model.TrashSummary
import com.astelle.app.domain.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 回收站的唯一数据出口。
 *
 * 设置页那一行的副标（篇数）和回收站列表共用同一个实例 —— 都在 Activity 的
 * ViewModelStore 里，`hiltViewModel()` 两次拿到的是同一个对象，不会各订一套流。
 */
@HiltViewModel
class TrashViewModel @Inject constructor(
    private val repo: NoteRepository,
) : ViewModel() {

    val items: StateFlow<List<TrashSummary>> = repo.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 设置页「回收站」行尾的篇数 */
    val count: StateFlow<Int> = repo.observeTrashCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        // 顺路清一次到期条目：不用 WorkManager，App 一起来就扫一眼。
        // 真正的兜底还有「进回收站页时再扫一次」（见 TrashPage）
        purgeExpired()
    }

    fun restore(id: String) {
        viewModelScope.launch { repo.restore(id) }
    }

    fun purge(id: String) {
        viewModelScope.launch { repo.purge(id) }
    }

    fun purgeAll() {
        viewModelScope.launch { repo.purgeAll() }
    }

    fun purgeExpired() {
        viewModelScope.launch { repo.purgeExpired(System.currentTimeMillis()) }
    }
}
