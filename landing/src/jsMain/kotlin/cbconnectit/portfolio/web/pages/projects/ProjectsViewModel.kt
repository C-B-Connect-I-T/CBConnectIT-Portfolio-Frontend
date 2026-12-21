package cbconnectit.portfolio.web.pages.projects

import cbconnectit.portfolio.web.data.models.fold
import cbconnectit.portfolio.web.data.repos.ProjectRepo
import cbconnectit.portfolio.web.data.repos.TagRepo
import cbconnectit.portfolio.web.navigation.Navigation
import cbconnectit.portfolio.web.navigation.ProjectTagFilter
import cbconnectit.portfolio.web.utils.MVI
import com.materialkobweb.components.toast.ToastManager
import com.materialkobweb.utils.ViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProjectsViewModel(
    private val tagFilter: ProjectTagFilter = ProjectTagFilter(emptyList(), isLegacy = false),
    private val projectRepo: ProjectRepo = ProjectRepo,
    private val tagRepo: TagRepo = TagRepo
) : ViewModel(), MVI<ProjectsContract.State, ProjectsContract.Intent, ProjectsContract.Effect> {
    private val _state = MutableStateFlow(ProjectsContract.State())
    override val state: StateFlow<ProjectsContract.State> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<ProjectsContract.Effect>()
    override val effect: SharedFlow<ProjectsContract.Effect> = _effect.asSharedFlow()

    init {
        sendIntent(ProjectsContract.Intent.LoadInitialData)
    }

    override fun sendIntent(intent: ProjectsContract.Intent) = coroutineScope.launch {
        when (intent) {
            is ProjectsContract.Intent.LoadInitialData -> loadInitialData()
            is ProjectsContract.Intent.UpdateFilterTags -> updateFilterTags(intent.tagId)
        }
    }

    private suspend fun loadInitialData() = withContext(Dispatchers.Default) {
        val projectsDeferred = async { projectRepo.getProjects() }
        val tagsDeferred = async { tagRepo.getTags() }

        val projects = projectsDeferred.await().fold(
            onSuccess = { it },
            onError = {
                ToastManager.error(it.message)
                emptyList()
            }
        )
        val tags = tagsDeferred.await().fold(
            onSuccess = { it },
            onError = {
                ToastManager.error(it.message)
                emptyList()
            }
        )

        val filterTags = tagFilter.resolve(tags)
        updateState {
            it.copy(
                projects = projects,
                tags = tags,
                filterTags = filterTags.map { tag -> tag.id },
            )
        }

        // Without tags (a failed load) nothing can be resolved, so the URL is left as it is
        if (tags.isNotEmpty() && tagFilter.needsCanonicalUrl(tags)) {
            emitEffect(ProjectsContract.Effect.ReplaceUrl(Navigation.Screen.Projects.getByTagQuery(filterTags)))
        }
    }

    private fun updateFilterTags(tagId: String) {
        val tempFilterTags = _state.value.filterTags.toMutableList()
        if (tempFilterTags.contains(tagId)) {
            tempFilterTags.remove(tagId)
        } else {
            tempFilterTags.add(tagId)
        }
        updateState { it.copy(filterTags = tempFilterTags) }
    }

    override fun emitEffect(effect: ProjectsContract.Effect) = coroutineScope.launch {
        _effect.emit(effect)
    }

    override fun updateState(block: (ProjectsContract.State) -> ProjectsContract.State) {
        _state.update(block)
    }
}
