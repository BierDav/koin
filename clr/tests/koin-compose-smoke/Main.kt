package koincomposesmoke

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.koin.compose.KoinApplication
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

class Node(val kind: String) {
    val children = ArrayList<Node>()
    var text: String = ""
    fun render(sb: StringBuilder = StringBuilder(), depth: Int = 0): String {
        sb.append("  ".repeat(depth)).append(kind)
        if (text.isNotEmpty()) sb.append(' ').append(text)
        sb.append('\n')
        for (child in children) child.render(sb, depth + 1)
        return sb.toString()
    }
}

class NodeApplier(root: Node) : AbstractApplier<Node>(root) {
    override fun insertTopDown(index: Int, instance: Node) {}
    override fun insertBottomUp(index: Int, instance: Node) { current.children.add(index, instance) }
    override fun remove(index: Int, count: Int) { repeat(count) { current.children.removeAt(index) } }
    override fun move(from: Int, to: Int, count: Int) {
        val dest = if (from > to) to else to - count
        val moved = ArrayList<Node>()
        repeat(count) { moved.add(current.children.removeAt(from)) }
        current.children.addAll(dest, moved)
    }
    override fun onClear() { root.children.clear() }
}

@Composable
fun Text(text: String) {
    ComposeNode<Node, NodeApplier>(factory = { Node("text") }, update = { set(text) { this.text = it } })
}

class Repo { val name = "repo" }
class Greeter(val name: String, val repo: Repo) { fun greet() = "hello $name from ${repo.name}" }

val appModule = module {
    single { Repo() }
    factory { (name: String) -> Greeter(name, get()) }
    single(named("answer")) { 42 }
}

@Composable
fun Screen() {
    val koin = getKoin()
    val repo = koinInject<Repo>()
    val greeter = koinInject<Greeter> { parametersOf("compose") }
    val answer = koinInject<Int>(named("answer"))
    // Not "..." + Boolean: DotKt renders that as "True" (see docs/clr-notes.md).
    Text("getKoin single=" + if (koin.get<Repo>() === repo) "yes" else "no")
    Text(greeter.greet())
    Text("answer=$answer")
}

fun main() = runBlocking {
    val root = Node("root")
    val clock = BroadcastFrameClock()
    val recomposer = Recomposer(coroutineContext + clock)
    val runner = launch(clock) { recomposer.runRecomposeAndApplyChanges() }
    val composition = Composition(NodeApplier(root), recomposer)

    composition.setContent {
        KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
            Screen()
        }
    }
    val out = root.render()
    print(out)

    composition.dispose()
    recomposer.cancel()
    runner.join()

    val expected = listOf("text getKoin single=yes", "text hello compose from repo", "text answer=42")
    val ok = expected.all { out.contains(it) }
    println(if (ok) "KOIN COMPOSE SMOKE PASSED" else "KOIN COMPOSE SMOKE FAILED")
    if (!ok) System.Environment.Exit(1)
}
