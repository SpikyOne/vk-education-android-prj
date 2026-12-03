package ru.grigorev.vkeducationprj.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.grigorev.vkeducationprj.domain.model.AppDetailsDomainModel
import ru.grigorev.vkeducationprj.domain.model.AppDomainModel
import ru.grigorev.vkeducationprj.domain.usecase.GetAppsUseCase
import ru.grigorev.vkeducationprj.domain.usecase.ObserveAppDetailsUseCase
import ru.grigorev.vkeducationprj.domain.usecase.RefreshAppDetailsUseCase
import ru.grigorev.vkeducationprj.domain.usecase.ToggleWishlistUseCase
import javax.inject.Inject

sealed interface AppDetailsUiState {
    data object Loading : AppDetailsUiState

    // ДЗ 11, шаг 7: карточка теперь приходит из БД через Flow.
    // Вместо разового app: AppDomainModel — appDetails: AppDetailsDomainModel
    // (в нём есть всё, что нужно экрану, плюс флаг isInWishlist).
    data class Success(
        val appDetails: AppDetailsDomainModel,
        val showcaseApps: List<AppDomainModel>,
        // ДЗ 11, шаг 7: новое поле стейта — отметка «в списке понравившихся».
        // Дублирует appDetails.isInWishlist, чтобы UI читал его напрямую из стейта.
        val isInWishlist: Boolean = false,
        // ДЗ 9, задание 1: состояние установки приложения на карточке.
        val installState: InstallState = InstallState.NotInstalled
    ) : AppDetailsUiState

    data class Error(val message: String) : AppDetailsUiState
}

@HiltViewModel
class AppDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeAppDetailsUseCase: ObserveAppDetailsUseCase,
    private val refreshAppDetailsUseCase: RefreshAppDetailsUseCase,
    private val toggleWishlistUseCase: ToggleWishlistUseCase,
    private val getAppsUseCase: GetAppsUseCase
) : ViewModel() {

    // appId приходит из маршрута навигации app_details/{appId}
    private val appId: String = checkNotNull(savedStateHandle["appId"])

    private val _uiState = MutableStateFlow<AppDetailsUiState>(AppDetailsUiState.Loading)
    val uiState: StateFlow<AppDetailsUiState> = _uiState.asStateFlow()

    // Одноразовые события (Snackbar): витрина недоступна, ошибка обновления карточки.
    private val _events = Channel<AppUiEvent>(Channel.BUFFERED)
    val events: Flow<AppUiEvent> = _events.receiveAsFlow()

    // Джоба эмуляции установки. Хранится, чтобы её можно было отменить по клику «Отменить».
    private var installJob: Job? = null

    // Витрина строится из каталога и живёт своей жизнью, отдельно от карточки из БД.
    private var showcaseApps: List<AppDomainModel> = emptyList()

    init {
        // ДЗ 11, шаг 7: подписка на обновление данных из репозитория (из БД).
        // Подписываемся ПЕРВЫМИ: любые последующие записи в БД сами приедут на экран.
        observeAppDetails()
        // Витрина: каталог из кэша репозитория (или с сервера при первом запуске).
        loadShowcaseApps()
        // Разовый запрос на сервер: результат пишется в БД и на экран
        // приезжает автоматически через Flow (шаг 7 задания —
        // стейт напрямую из этого метода не обновляется).
        refreshAppDetails()
    }

    // ДЗ 11, шаг 7: подписка на Flow карточки.
    // Room переиздаёт значение при каждом изменении строки app_details,
    // поэтому после toggleWishlist() стейт обновится сам — без ручного refresh.
    private fun observeAppDetails() {
        viewModelScope.launch {
            observeAppDetailsUseCase(appId)
                .catch { e ->
                    // Ошибка чтения из БД — редкость, но нужно её показать.
                    _uiState.value = AppDetailsUiState.Error(
                        e.message ?: "Не удалось прочитать данные из БД"
                    )
                }
                .collect { appDetails ->
                    _uiState.update { current ->
                        when (current) {
                            // Уже показываем контент: обновляем карточку и wishlist,
                            // но НЕ трогаем installState (прогресс установки не сбрасывается).
                            is AppDetailsUiState.Success -> current.copy(
                                appDetails = appDetails,
                                isInWishlist = appDetails.isInWishlist
                            )
                            // Первый приезд данных: Loading -> Success.
                            else -> AppDetailsUiState.Success(
                                appDetails = appDetails,
                                showcaseApps = showcaseApps,
                                isInWishlist = appDetails.isInWishlist
                            )
                        }
                    }
                }
        }
    }

    private fun loadShowcaseApps() {
        viewModelScope.launch {
            try {
                showcaseApps = getAppsUseCase()
            } catch (e: Exception) {
                // Витрина — второстепенный блок: карточка важнее,
                // поэтому вместо Error-стейта только Snackbar.
                _events.trySend(AppUiEvent.ShowSnackbar("Витрина недоступна: ${e.message}"))
            }
            // Если карточка уже успела приехать из БД — подтягиваем витрину в стейт.
            _uiState.update { current ->
                if (current is AppDetailsUiState.Success) {
                    current.copy(showcaseApps = showcaseApps)
                } else {
                    current
                }
            }
        }
    }

    // Бывший loadApp() (ДЗ 8). Теперь это только «тянем с сервера и пишем в БД»:
    // стейт при успехе НЕ обновляем (шаг 7 задания) — данные приедут через Flow.
    // Исключение — ошибки: без данных на экране показываем Error.
    fun refreshAppDetails() {
        viewModelScope.launch {
            try {
                refreshAppDetailsUseCase(appId)
            } catch (e: Exception) {
                val hasContent = _uiState.value is AppDetailsUiState.Success
                if (hasContent) {
                    // На экране уже есть сохранённые данные из БД —
                    // не выкидываем пользователя на экран ошибки, просто сообщаем.
                    _events.trySend(
                        AppUiEvent.ShowSnackbar("Не удалось обновить карточку — показаны сохранённые данные")
                    )
                } else {
                    _uiState.value = AppDetailsUiState.Error(
                        e.message ?: "Не удалось загрузить данные"
                    )
                }
            }
        }
    }

    // ДЗ 11, шаг 8: клик по иконке в тулбаре.
    // Стейт здесь намеренно не трогаем: toggleWishlist пишет новое значение в БД,
    // Room переиздаёт Flow, и стейт обновится в observeAppDetails().
    // Так иконка меняется строго ПОСЛЕ подтверждённого изменения в БД —
    // ровно как требует задание (шаг 9).
    fun toggleWishlist() {
        viewModelScope.launch {
            toggleWishlistUseCase(appId)
        }
    }

    // ДЗ 9, задание 1: кнопка «Установить» / «Отменить».
    fun onInstallClick() {
        val current = _uiState.value
        if (current !is AppDetailsUiState.Success) return

        if (current.installState is InstallState.Installing) {
            // Установка идёт — отменяем джобу и возвращаем состояние в NotInstalled.
            installJob?.cancel()
            installJob = null
            _uiState.update { state ->
                if (state is AppDetailsUiState.Success) {
                    state.copy(installState = InstallState.NotInstalled)
                } else {
                    state
                }
            }
        } else {
            // Запускаем эмуляцию установки: прогресс 0..100 в отдельной корутине.
            installJob = viewModelScope.launch { emulateInstall() }
        }
    }

    // Эмуляция установки: шаг 5% каждые 150 мс, в конце — Installed.
    // Пока джоба выполняется, кнопка показывает «Отменить».
    // Если джобу отменили, цикл прервётся на delay и Installed выставлен не будет.
    private suspend fun emulateInstall() {
        for (progress in 0..100 step 5) {
            delay(150)
            _uiState.update { state ->
                if (state is AppDetailsUiState.Success) {
                    state.copy(installState = InstallState.Installing(progress))
                } else {
                    state
                }
            }
        }
        _uiState.update { state ->
            if (state is AppDetailsUiState.Success) {
                state.copy(installState = InstallState.Installed)
            } else {
                state
            }
        }
    }
}
