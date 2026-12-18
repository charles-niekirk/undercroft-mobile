package live.undercroft.core.client

import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.UndercroftClient
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.logging.Handler
import java.util.logging.LogManager
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/**
 * No request header, and so no API key, reaches a logger: not stdout or stderr, not
 * java.util.logging (where OkHttp writes), and Ktor's `Logging` plugin isn't even on the
 * classpath.
 */
class NoHeaderLoggingTest {
    private val secret = Fixtures.API_KEY.substringAfterLast('_')

    @Test
    fun ktorLoggingIsNotOnTheClasspath() {
        assertFailsWith<ClassNotFoundException> {
            Class.forName("io.ktor.client.plugins.logging.LoggingKt")
        }
    }

    @Test
    fun accepted401AndFailedCallsLogNothing() =
        runTest {
            val output = ByteArrayOutputStream()
            val records = mutableListOf<LogRecord>()
            val handler =
                object : Handler() {
                    override fun publish(record: LogRecord) {
                        records += record
                    }

                    override fun flush() = Unit

                    override fun close() = Unit
                }
            val root: Logger = LogManager.getLogManager().getLogger("")
            val (out, err) = System.out to System.err
            root.addHandler(handler)
            System.setOut(PrintStream(output, true))
            System.setErr(PrintStream(output, true))
            val results =
                try {
                    listOf(
                        FixtureApi(),
                        FixtureApi { problem(HttpMethod.Get, "/v1/sources", "unauthorized") },
                        FixtureApi { problem(HttpMethod.Get, "/v1/sources", "internal") },
                    ).map { api ->
                        val secrets = InMemorySecretStore(Fixtures.API_KEY)
                        val provider =
                            ClientProvider(secrets, FakeSettingsStore(), backgroundScope) { url, key ->
                                UndercroftClient(url, key.value, api.engine)
                            }
                        provider.state.first { it is ClientState.Ready }
                        provider.checkKey().also { provider.close() }
                    }
                } finally {
                    System.setOut(out)
                    System.setErr(err)
                    root.removeHandler(handler)
                }
            assertEquals(
                listOf(KeyCheckResult.Accepted, KeyCheckResult.Refused, KeyCheckResult.Failed(500, "internal")),
                results,
            )
            val logged = output.toString() + records.joinToString("\n") { "${it.message} ${it.parameters?.toList()}" }
            assertFalse(logged.contains(secret), "the key was logged")
            assertFalse(logged.contains(HTTP_AUTHORIZATION, ignoreCase = true), "a request header was logged")
        }

    private companion object {
        const val HTTP_AUTHORIZATION = "Authorization"
    }
}
