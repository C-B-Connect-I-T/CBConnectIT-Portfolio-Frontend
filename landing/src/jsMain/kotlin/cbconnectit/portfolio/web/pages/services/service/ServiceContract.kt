package cbconnectit.portfolio.web.pages.services.service

import cbconnectit.portfolio.web.data.models.domain.Service
import cbconnectit.portfolio.web.utils.MVI

interface ServiceContract : MVI<ServiceContract.State, ServiceContract.Intent, ServiceContract.Effect> {
    data class State(
        val isLoading: Boolean = false,
        val service: Service? = null,
        /** The slug (or id) in the URL names no service: the page shows the 404 content. */
        val notFound: Boolean = false,
    )

    sealed class Intent {
        data object LoadInitialData : Intent()
    }

    sealed class Effect
}
