package koinsmoke

import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.dsl.module

class Repo { val id = nextId++ }
class Service(val repo: Repo)
class Greeter(val name: String, val repo: Repo) { fun greet() = "hello $name" }
class Session { val id = nextId++ }
class Presenter(val session: Session)
class Consumer : KoinComponent { val service: Service by inject() }

var nextId = 0
var failures = 0

fun check(name: String, ok: Boolean) {
    println((if (ok) "ok   " else "FAIL ") + name)
    if (!ok) failures++
}

val appModule = module {
    single { Repo() }
    factory { Service(get()) }
    factory { (name: String) -> Greeter(name, get()) }
    single(named("answer")) { 42 }
    scope(named("session")) {
        scoped { Session() }
        factory { Presenter(get()) }
    }
}

fun main() {
    val koin = startKoin { modules(appModule) }.koin

    val repoA = koin.get<Repo>()
    val repoB = koin.get<Repo>()
    check("single returns one instance", repoA === repoB)

    val s1 = koin.get<Service>()
    val s2 = koin.get<Service>()
    check("factory returns new instances", s1 !== s2 && s1.repo === repoA)

    check("qualifier", koin.get<Int>(named("answer")) == 42)

    val greeter = koin.get<Greeter> { parametersOf("dotkt") }
    check("parameters", greeter.greet() == "hello dotkt" && greeter.repo === repoA)

    val scopeA = koin.createScope("a", named("session"))
    val scopeB = koin.createScope("b", named("session"))
    val sessA = scopeA.get<Session>()
    check("scoped is single within a scope", sessA === scopeA.get<Session>())
    check("scoped differs between scopes", sessA !== scopeB.get<Session>())
    check("scope resolves from root", scopeA.get<Presenter>().session === sessA)
    scopeA.close()
    check("closed scope", scopeA.closed)

    check("KoinComponent inject", Consumer().service.repo === repoA)

    check("getOrNull missing", koin.getOrNull<String>() == null)

    // Concurrent resolution of the single from several CLR threads.
    val results = arrayOfNulls<Any>(8)
    // A zero-arg lambda is ambiguous between ThreadStart and ParameterizedThreadStart; the typed
    // one-arg lambda picks ParameterizedThreadStart.
    val threads = ArrayList<System.Threading.Thread>()
    for (i in 0 until 8) {
        threads.add(System.Threading.Thread({ _: Any? -> results[i] = koin.get<Repo>() }))
    }
    for (t in threads) t.Start(null)
    for (t in threads) t.Join()
    check("threads share the single", results.all { it === repoA })

    // DotKt limitation probe (does not fail the test): Kotlin prints "true".
    val flag = repoA === repoB
    println("probe: \"\" + Boolean -> " + ("" + flag) + ", template -> $flag, toString -> ${flag.toString()}")

    stopKoin()
    println(if (failures == 0) "KOIN SMOKE PASSED" else "KOIN SMOKE FAILED ($failures)")
    if (failures != 0) System.Environment.Exit(1)
}
