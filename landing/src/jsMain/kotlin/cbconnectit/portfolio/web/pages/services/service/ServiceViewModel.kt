package cbconnectit.portfolio.web.pages.services.service

import cbconnectit.portfolio.web.data.models.RepoErrorKind
import cbconnectit.portfolio.web.data.models.fold
import cbconnectit.portfolio.web.data.repos.ServiceRepo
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

class ServiceViewModel(
    private val slugOrId: String,
    private val serviceRepo: ServiceRepo = ServiceRepo
) : ViewModel(), MVI<ServiceContract.State, ServiceContract.Intent, ServiceContract.Effect> {

    private val _state = MutableStateFlow(ServiceContract.State())
    override val state: StateFlow<ServiceContract.State> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<ServiceContract.Effect>()
    override val effect: SharedFlow<ServiceContract.Effect> = _effect.asSharedFlow()

    init {
        sendIntent(ServiceContract.Intent.LoadInitialData)
    }

    override fun sendIntent(intent: ServiceContract.Intent) = coroutineScope.launch {
        when (intent) {
            is ServiceContract.Intent.LoadInitialData -> loadInitialData()
        }
    }

    private suspend fun loadInitialData() = withContext(Dispatchers.Default) {
        updateState { it.copy(isLoading = true) }

        serviceRepo.getService(slugOrId).fold(
            onSuccess = { service ->
                updateState {
                    it.copy(
                        isLoading = false,
                        service = service
                    )
                }
            },
            onError = { error ->
                val notFound = error.kind == RepoErrorKind.NOT_FOUND
                updateState { it.copy(isLoading = false, notFound = notFound) }
                if (!notFound) ToastManager.error(error.message)
            }
        )
    }

    override fun emitEffect(effect: ServiceContract.Effect) = coroutineScope.launch {
        _effect.emit(effect)
    }

    override fun updateState(block: (ServiceContract.State) -> ServiceContract.State) {
        _state.update(block)
    }
}
