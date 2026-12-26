package koinviewmodelsmoke

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.*
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

class UnitApplier : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) {}
    override fun insertBottomUp(index: Int, instance: Unit) {}
    override fun remove(index: Int, count: Int) {}
    override fun move(from: Int, to: Int, count: Int) {}
    override fun onClear() {}
}

class Repo { val name = "repo" }
val cleared = ArrayList<String>()

class HomeViewModel(val repo: Repo) : ViewModel() {
    val job = viewModelScope.launch(Dispatchers.Default) { awaitCancellation() }
    override fun onCleared() { cleared.add("home") }
}
class DetailViewModel(val id: String, val repo: Repo) : ViewModel() {
    override fun onCleared() { cleared.add("detail $id") }
}
class SettingsViewModel(val repo: Repo) : ViewModel()

val appModule = module {
    single { Repo() }
    viewModel { HomeViewModel(get()) }
    viewModel { (id: String) -> DetailViewModel(id, get()) }
    viewModelOf(::SettingsViewModel)
    viewModel(named("other")) { SettingsViewModel(Repo()) }
}

class Owner : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }

var failures = 0
fun check(name: String, ok: Boolean) {
    println((if (ok) "ok   " else "FAIL ") + name)
    if (!ok) failures++
}

class Seen {
    val home = ArrayList<HomeViewModel>()
    var first: DetailViewModel? = null
    var second: DetailViewModel? = null
    var settings: SettingsViewModel? = null
    var other: SettingsViewModel? = null
}

@Composable
fun Screen(tick: Int, seen: Seen) {
    val home = koinViewModel<HomeViewModel>()
    val first = koinViewModel<DetailViewModel>(key = "1") { parametersOf("one") }
    val second = koinViewModel<DetailViewModel>(key = "2") { parametersOf("two") }
    val settings = koinViewModel<SettingsViewModel>()
    val other = koinViewModel<SettingsViewModel>(named("other"))
    SideEffect {
        println("composed $tick")
        seen.home.add(home)
        seen.first = first
        seen.second = second
        seen.settings = settings
        seen.other = other
    }
}

fun main() = runBlocking {
    val clock = BroadcastFrameClock()
    val recomposer = Recomposer(coroutineContext + clock)
    val runner = launch(clock) { recomposer.runRecomposeAndApplyChanges() }
    val composition = Composition(UnitApplier(), recomposer)
    val owner = Owner()
    val seen = Seen()
    var tick by mutableStateOf(0)

    composition.setContent {
        KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { Screen(tick, seen) }
        }
    }
    tick = 1
    androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
    withTimeoutOrNull(5_000) {
        while (seen.home.size < 2) {
            delay(20)
            clock.sendFrame(0L)
        }
    }

    check("composed twice", seen.home.size == 2)
    check("the same view model after recomposition", seen.home.distinct().size == 1)
    check("parameters", seen.first?.id == "one" && seen.second?.id == "two")
    check("injected single", seen.home[0].repo === seen.first?.repo && seen.first?.repo === seen.settings?.repo)
    check("qualifier", seen.other != null && seen.other !== seen.settings)
    check("viewModelScope runs", seen.home[0].job.isActive)
    composition.dispose()
    check("not cleared with the composition", cleared.isEmpty())
    owner.viewModelStore.clear()
    check("cleared with the store", cleared.sorted() == listOf("detail one", "detail two", "home"))
    withTimeoutOrNull(5_000) { seen.home[0].job.join() }
    check("viewModelScope cancelled", seen.home[0].job.isCancelled)

    recomposer.cancel()
    runner.join()
    println(if (failures == 0) "KOIN VIEWMODEL SMOKE PASSED" else "KOIN VIEWMODEL SMOKE FAILED ($failures)")
    if (failures != 0) System.Environment.Exit(1)
}
