package live.undercroft.core.testing

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import undercroft.client.UndercroftClient

/**
 * A fake Undercroft API: a Ktor [MockEngine] that serves `fixtures/` by route.
 *
 * ```kotlin
 * val api = FixtureApi {
 *     stream(Fixtures.POSTCODE, fixture = Fixtures.Streams.CUT_OFF)
 *     problem(HttpMethod.Get, "/v1/sources", "rate-limited", retryAfterSeconds = 30)
 * }
 * val client = api.client()
 * ```
 *
 * With [defaults] (the default) it serves the fixtures at their own queries: the reports at
 * the postcodes and UPRNs in [Fixtures], [Fixtures.Streams.COMPLETE] for [Fixtures.POSTCODE]
 * and [Fixtures.UPRN], the addresses, the sources, and the saved report (to `POST` and to
 * fetch). Routes added in [routes] take precedence. A request with no route gets
 * `route-not-found`, and, with [requireKey], one without `Bearer` [Fixtures.API_KEY] gets
 * `unauthorized`, as the API answers. [requests] records every request.
 */
class FixtureApi(
    defaults: Boolean = true,
    private val requireKey: Boolean = true,
    routes: Routes.() -> Unit = {},
) {
    private val table = Routes()

    init {
        if (defaults) table.defaults()
        table.routes()
    }

    val engine: MockEngine = MockEngine { request -> handle(request) }

    /** Every request the engine has had, oldest first. */
    val requests: List<HttpRequestData> get() = engine.requestHistory

    /** A client for this API. It does not close the engine: close it with [close]. */
    fun client(apiKey: String? = Fixtures.API_KEY): UndercroftClient =
        UndercroftClient(Fixtures.BASE_URL, apiKey, engine)

    fun close() = engine.close()

    private fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
        val keyed = request.headers[HttpHeaders.Authorization] == "Bearer ${Fixtures.API_KEY}"
        val response =
            when {
                requireKey && !keyed -> FixtureResponse.problem("unauthorized")
                else -> table.match(request) ?: FixtureResponse.problem("route-not-found")
            }
        return respond(response.body, response.status, response.headers)
    }

    /** What a route answers. */
    class FixtureResponse(
        val body: String,
        val status: HttpStatusCode,
        val headers: Headers,
    ) {
        companion object {
            fun json(
                fixture: String,
                status: HttpStatusCode = HttpStatusCode.OK,
            ) = FixtureResponse(Fixtures.text(fixture), status, headersOf(HttpHeaders.ContentType, "application/json"))

            /** A stream's body, sent whole: the client reads it line by line. */
            fun sse(fixture: String) =
                FixtureResponse(
                    Fixtures.text(fixture),
                    HttpStatusCode.OK,
                    headersOf(
                        HttpHeaders.ContentType to listOf("text/event-stream"),
                        "X-Accel-Buffering" to listOf("no"),
                    ),
                )

            /** `problems/<slug>.json`, with its own status, and `Retry-After` if given. */
            fun problem(
                slug: String,
                retryAfterSeconds: Long? = null,
            ): FixtureResponse {
                val body = Fixtures.text(Fixtures.problem(slug))
                val status =
                    Json
                        .parseToJsonElement(body)
                        .jsonObject["status"]!!
                        .jsonPrimitive.int
                val headers =
                    buildList {
                        add(HttpHeaders.ContentType to listOf("application/problem+json"))
                        if (retryAfterSeconds != null) add(HttpHeaders.RetryAfter to listOf("$retryAfterSeconds"))
                        if (slug == "unauthorized") add(HttpHeaders.WWWAuthenticate to listOf("Bearer"))
                    }
                return FixtureResponse(body, HttpStatusCode.fromValue(status), headersOf(*headers.toTypedArray()))
            }
        }
    }

    /**
     * The route table. A route matches a method, the decoded path, and the query parameters
     * it names; `null` for a postcode or UPRN means any. The last route added that matches wins.
     */
    class Routes internal constructor() {
        private class Route(
            val method: HttpMethod,
            val path: String,
            val query: Map<String, String?>?,
            val response: FixtureResponse,
        )

        private val routes = mutableListOf<Route>()

        /** Answers [method] [path] (decoded, e.g. `/v1/postcodes/ZZ1 1ZZ/addresses`). */
        fun route(
            method: HttpMethod,
            path: String,
            response: FixtureResponse,
            query: Map<String, String?>? = null,
        ) {
            routes += Route(method, path, query, response)
        }

        /** `GET /v1/report`. A `null` [postcode] matches any query. */
        fun report(
            postcode: String?,
            uprn: String? = null,
            fixture: String,
        ) = route(HttpMethod.Get, "/v1/report", FixtureResponse.json(fixture), reportQuery(postcode, uprn))

        /** `GET /v1/report/stream`. A `null` [postcode] matches any query. */
        fun stream(
            postcode: String?,
            uprn: String? = null,
            fixture: String,
        ) = route(HttpMethod.Get, "/v1/report/stream", FixtureResponse.sse(fixture), reportQuery(postcode, uprn))

        fun addresses(
            postcode: String,
            fixture: String,
        ) = route(HttpMethod.Get, "/v1/postcodes/$postcode/addresses", FixtureResponse.json(fixture))

        fun sources(fixture: String = Fixtures.SOURCES) =
            route(HttpMethod.Get, "/v1/sources", FixtureResponse.json(fixture))

        /** `POST /v1/reports`, whatever it is sent: `201` and the saved report. */
        fun save(fixture: String = Fixtures.SAVED_REPORT) =
            route(HttpMethod.Post, "/v1/reports", FixtureResponse.json(fixture, HttpStatusCode.Created))

        fun fetch(
            id: String,
            fixture: String = Fixtures.SAVED_REPORT,
        ) = route(HttpMethod.Get, "/v1/reports/$id", FixtureResponse.json(fixture))

        /** Answers [method] [path] (any query) with the problem [slug]. */
        fun problem(
            method: HttpMethod,
            path: String,
            slug: String,
            retryAfterSeconds: Long? = null,
        ) = route(method, path, FixtureResponse.problem(slug, retryAfterSeconds))

        internal fun defaults() {
            report(Fixtures.POSTCODE, fixture = Fixtures.Reports.ENGLAND_CENTROID)
            report(Fixtures.POSTCODE, Fixtures.UPRN, Fixtures.Reports.ENGLAND_BUILDING)
            report(Fixtures.POSTCODE, Fixtures.UPRN_NOT_IN_POSTCODE, Fixtures.Reports.ENGLAND_PRECISION_NOTE)
            report(Fixtures.POSTCODE_WALES, fixture = Fixtures.Reports.WALES)
            report(Fixtures.POSTCODE_SCOTLAND, fixture = Fixtures.Reports.SCOTLAND)
            report(
                Fixtures.POSTCODE_NORTHERN_IRELAND,
                Fixtures.UPRN_NORTHERN_IRELAND,
                Fixtures.Reports.NORTHERN_IRELAND,
            )
            stream(Fixtures.POSTCODE, Fixtures.UPRN, Fixtures.Streams.COMPLETE)
            for (path in listOf("/v1/report", "/v1/report/stream")) {
                route(
                    HttpMethod.Get,
                    path,
                    FixtureResponse.problem("postcode-not-found"),
                    reportQuery(Fixtures.POSTCODE_NOT_FOUND, null),
                )
            }
            addresses(Fixtures.POSTCODE, Fixtures.ADDRESSES)
            addresses(Fixtures.POSTCODE_EPC_UNAVAILABLE, Fixtures.ADDRESSES_EPC_UNAVAILABLE)
            sources()
            save()
            fetch(Fixtures.SAVED_REPORT_ID)
        }

        internal fun match(request: HttpRequestData): FixtureResponse? {
            val path = "/" + request.url.segments.joinToString("/")
            return routes
                .lastOrNull { route ->
                    route.method == request.method &&
                        route.path == path &&
                        route.query?.all { (name, value) -> request.url.parameters[name] == value } ?: true
                }?.response
        }

        private fun reportQuery(
            postcode: String?,
            uprn: String?,
        ): Map<String, String?>? = postcode?.let { mapOf("postcode" to it, "uprn" to uprn) }
    }
}
