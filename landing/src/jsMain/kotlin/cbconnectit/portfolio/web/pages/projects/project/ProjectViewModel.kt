package cbconnectit.portfolio.web.pages.projects.project

import cbconnectit.portfolio.web.data.models.RepoErrorKind
import cbconnectit.portfolio.web.data.models.fold
import cbconnectit.portfolio.web.data.repos.ProjectRepo
import cbconnectit.portfolio.web.utils.MVI
import com.materialkobweb.components.toast.ToastManager
import com.materialkobweb.utils.ViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProjectViewModel(
    private val slugOrId: String,
    private val projectRepo: ProjectRepo = ProjectRepo
) : ViewModel(), MVI<ProjectContract.State, ProjectContract.Intent, ProjectContract.Effect> {

    private val _state = MutableStateFlow(ProjectContract.State())
    override val state: StateFlow<ProjectContract.State> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<ProjectContract.Effect>()
    override val effect: SharedFlow<ProjectContract.Effect> = _effect.asSharedFlow()

    init {
        sendIntent(ProjectContract.Intent.LoadInitialData)
    }

    override fun sendIntent(intent: ProjectContract.Intent) = coroutineScope.launch {
        when (intent) {
            is ProjectContract.Intent.LoadInitialData -> loadInitialData()
        }
    }

    private suspend fun loadInitialData() = withContext(Dispatchers.Default) {
        updateState { it.copy(isLoading = true) }

        projectRepo.getProject(slugOrId).fold(
            onSuccess = { project ->
                updateState { it.copy(isLoading = false, project = project) }
            },
            onError = { error ->
                val notFound = error.kind == RepoErrorKind.NOT_FOUND
                updateState { it.copy(isLoading = false, notFound = notFound) }
                if (!notFound) ToastManager.error(error.message)
            }
        )
    }

    override fun emitEffect(effect: ProjectContract.Effect) = coroutineScope.launch {
        _effect.emit(effect)
    }

    override fun updateState(block: (ProjectContract.State) -> ProjectContract.State) {
        _state.update(block)
    }
}
