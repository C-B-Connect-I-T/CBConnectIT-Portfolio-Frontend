package cbconnectit.portfolio.web.pages.projects.project

import cbconnectit.portfolio.web.data.models.domain.Project
import cbconnectit.portfolio.web.utils.MVI

interface ProjectContract : MVI<ProjectContract.State, ProjectContract.Intent, ProjectContract.Effect> {
    data class State(
        val isLoading: Boolean = false,
        val project: Project? = null,
        /** The slug (or id) in the URL names no project: the page shows the 404 content. */
        val notFound: Boolean = false,
    )

    sealed class Intent {
        data object LoadInitialData : Intent()
    }

    sealed class Effect
}
