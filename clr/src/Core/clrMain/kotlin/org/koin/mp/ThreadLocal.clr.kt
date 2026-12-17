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

import System.Threading.Monitor

// System.Threading.Monitor is reentrant, like the JVM's synchronized and stately's Native Lock.
actual open class Lockable {
    @PublishedApi
    internal val monitor: Any = Any()

    internal inline fun <R> withLock(block: () -> R): R {
        Monitor.Enter(monitor)
        try {
            return block()
        } finally {
            Monitor.Exit(monitor)
        }
    }
}

actual open class ThreadLocal<T> {
    private val local = System.Threading.ThreadLocal<Any?>()

    @Suppress("UNCHECKED_CAST")
    actual fun get(): T? = local.Value as T?

    actual fun set(value: T?) {
        local.Value = value
    }

    actual fun remove() {
        local.Value = null
    }
}
