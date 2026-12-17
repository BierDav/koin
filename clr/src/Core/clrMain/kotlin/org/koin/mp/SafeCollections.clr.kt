/*
 * Copyright 2017-Present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.koin.mp

// Lock-guarded collections standing in for ConcurrentHashMap. Koin only reads the views
// (iterate, toTypedArray), so they are snapshots taken under the lock.
internal class SafeHashMap<K, V> : Lockable(), MutableMap<K, V> {
    private val map = HashMap<K, V>()

    override val size: Int get() = withLock { map.size }
    override fun isEmpty(): Boolean = withLock { map.isEmpty() }
    override fun containsKey(key: K): Boolean = withLock { map.containsKey(key) }
    override fun containsValue(value: V): Boolean = withLock { map.containsValue(value) }
    override fun get(key: K): V? = withLock { map[key] }
    override fun put(key: K, value: V): V? = withLock { map.put(key, value) }
    override fun remove(key: K): V? = withLock { map.remove(key) }
    override fun putAll(from: Map<out K, V>) = withLock { map.putAll(from) }
    override fun clear() = withLock { map.clear() }

    override val keys: MutableSet<K> get() = withLock { LinkedHashSet(map.keys) }
    override val values: MutableCollection<V> get() = withLock { ArrayList(map.values) }
    override val entries: MutableSet<MutableMap.MutableEntry<K, V>>
        get() = withLock { LinkedHashMap(map).entries }

    override fun equals(other: Any?): Boolean = withLock { map == other }
    override fun hashCode(): Int = withLock { map.hashCode() }
    override fun toString(): String = withLock { map.toString() }
}

internal class SafeHashSet<E> : Lockable(), MutableSet<E> {
    private val set = HashSet<E>()

    override val size: Int get() = withLock { set.size }
    override fun isEmpty(): Boolean = withLock { set.isEmpty() }
    override fun contains(element: E): Boolean = withLock { set.contains(element) }
    override fun containsAll(elements: Collection<E>): Boolean = withLock { set.containsAll(elements) }
    override fun add(element: E): Boolean = withLock { set.add(element) }
    override fun addAll(elements: Collection<E>): Boolean = withLock { set.addAll(elements) }
    override fun remove(element: E): Boolean = withLock { set.remove(element) }
    override fun removeAll(elements: Collection<E>): Boolean = withLock { set.removeAll(elements) }
    override fun retainAll(elements: Collection<E>): Boolean = withLock { set.retainAll(elements) }
    override fun clear() = withLock { set.clear() }

    // Iterates a snapshot; remove() through the iterator goes back to the guarded set.
    override fun iterator(): MutableIterator<E> {
        val snapshot = withLock { ArrayList(set) }.iterator()
        return object : MutableIterator<E> {
            private var last: Any? = null
            override fun hasNext(): Boolean = snapshot.hasNext()
            override fun next(): E = snapshot.next().also { last = it }
            @Suppress("UNCHECKED_CAST")
            override fun remove() {
                this@SafeHashSet.remove(last as E)
            }
        }
    }

    override fun equals(other: Any?): Boolean = withLock { set == other }
    override fun hashCode(): Int = withLock { set.hashCode() }
    override fun toString(): String = withLock { set.toString() }
}
