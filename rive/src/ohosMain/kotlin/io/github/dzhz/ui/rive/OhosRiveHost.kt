package io.github.dzhz.ui.rive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.interop.ArkUIView2
import androidx.compose.ui.napi.js
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * One per ArkUI host, used only on the UI thread. Match [hostId] to registerRiveSurface on ArkTS.
 * [newSignalId] must return a fresh negative ID. Forward [post] to RiveSurfaces.command in order.
 */
public class OhosRiveHost(
    private val hostId: Int,
    private val newSignalId: () -> Int,
    private val post: (op: String, value: String, body: String?) -> Unit,
) {
    private val sessions = mutableMapOf<Int, Session>()
    private var detached = false

    /** [assetPath] is a local .riv path relative to the entry module's rawfile directory. */
    public fun source(assetPath: String, background: Color = Color.Transparent): RiveSource = object : RiveSource {
        @Composable
        override fun Render(
            binding: RiveBinding,
            playing: Boolean,
            modifier: Modifier,
            onReady: (Map<String, RiveProperty>, RiveSink) -> Unit,
            onFailed: () -> Unit,
        ): Unit = key(this@OhosRiveHost, assetPath, binding.viewModelName) {
            val token = remember { newSignalId() }
            val ready by rememberUpdatedState(onReady)
            val failed by rememberUpdatedState(onFailed)
            val session = remember { Session(token, { schema, sink -> ready(schema, sink) }, { failed() }) }
            if (detached || token >= 0 || sessions[token]?.let { it !== session } == true) {
                LaunchedEffect(session) { failed() }
                return@key
            }
            DisposableEffect(session) {
                sessions[token] = session
                onDispose { session.close() }
            }
            LaunchedEffect(session, playing) {
                session.send("rivePlaying", if (playing) "1" else "0")
            }
            val parameters = remember {
                js {
                    "hostId"(hostId)
                    "token"(token)
                    "assetPath"(assetPath)
                    "viewModelName"(binding.viewModelName)
                }
            }
            ArkUIView2(
                name = "DzhzRiveSurface",
                modifier = modifier,
                parameter = parameters,
                background = background,
                interactive = false,
                stopPropagation = false,
            )
        }
    }

    /** Forward signals 80 (view model schema) and 81 (load/render failure) for this host. */
    public fun receive(token: Int, event: Int, payload: String) {
        val session = sessions[token] ?: return
        when (event) {
            80 -> {
                val schema = runCatching {
                    buildMap<String, RiveProperty> {
                        for ((name, type) in Json.parseToJsonElement(payload).jsonObject) {
                            when (type.jsonPrimitive.content) {
                                "NUMBER" -> put(name, RiveProperty.NUMBER)
                                "TRIGGER" -> put(name, RiveProperty.TRIGGER)
                                "OTHER" -> Unit
                                else -> error("Invalid Rive property type")
                            }
                        }
                    }
                }.getOrNull()
                if (schema == null) session.fail() else session.ready(schema)
            }
            81 -> session.fail()
        }
    }

    /** Release this host before disconnecting the transport. Late events and writes are ignored. */
    public fun detach() {
        detached = true
        sessions.values.toList().forEach { it.close() }
    }

    private inner class Session(
        val token: Int,
        val onReady: (Map<String, RiveProperty>, RiveSink) -> Unit,
        val onFailed: () -> Unit,
    ) : RiveSink {
        private var properties: Map<String, RiveProperty>? = null

        fun send(op: String, body: String) {
            if (sessions[token] !== this || detached) return
            runCatching { post(op, token.toString(), body) }.onFailure { fail() }
        }

        fun close() {
            if (sessions[token] !== this) return
            sessions.remove(token)
            properties = null
            runCatching { post("riveDispose", token.toString(), null) }
        }

        fun fail() {
            if (sessions[token] !== this) return
            close()
            onFailed()
        }

        fun ready(schema: Map<String, RiveProperty>) {
            // An XComponent can acquire a new surface without remounting the Compose session.
            if (properties != null) {
                if (properties != schema) fail()
                return
            }
            properties = schema
            onReady(schema, this)
        }

        override fun number(name: String, value: Float) {
            numbers(mapOf(name to value))
        }

        override fun numbers(values: Map<String, Float>) {
            if (properties == null || values.isEmpty()) return
            send("riveNumber", Json.encodeToString(values))
        }

        override fun fire(name: String) {
            if (properties == null) return
            send("riveTrigger", buildJsonObject { put("name", name) }.toString())
        }
    }
}
