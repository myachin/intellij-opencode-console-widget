# OpenCode Usage Widget Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Добавить в Main Toolbar WebStorm виджет OpenCode, показывающий расход за 24 часа и процент месячного лимита в формате `$1.19 · 10.4%`, с безопасным хранением токена, автообновлением и состояниями ошибок.

**Architecture:** Тонкий UI поверх тестируемого ядра: `OpenCodeApi` инкапсулирует HTTP и JSON, `UsageCalculator`/`UsageFormatter` — чистые расчёты, `UsageRefreshEngine` — планирование и переходы состояний, `UsageStateStore` — общее состояние, `OpenCodeSettings`/`TokenStore` — настройки и PasswordSafe, `CustomComponentAction` — виджет Main Toolbar. Сеть выполняется на pooled thread, UI обновляется на EDT.

**Tech Stack:** Kotlin, JDK 21, Gradle IntelliJ Platform Plugin 2.x, WebStorm 2026.3 (build 263.7307.348), IntelliJ Platform `HttpRequests`, Gson, `PasswordSafe`, JUnit 5, `com.sun.net.httpserver.HttpServer` для интеграционных тестов.

## Global Constraints

- Целевая платформа: WebStorm 2026.3.0.1, build `263.7307.348`; `since-build` `263`, `until-build` `263.*`.
- Базовый URL: `https://opencode.ai/console/api`; авторизация: `Authorization: Bearer <token>`; только GET.
- `usage/summary?range=24h` → `totalCostMicroCents`; USD = значение / `100000000`; формат `$` + 2 знака.
- `go/status` → `access.meters.month.limitMicroCents` и `usedMicroCents`; процент = used / limit × 100; формат 1 знак, `<0.1%`, `—`; другие метры игнорируются.
- Токен хранится только в PasswordSafe; не пишется в XML, логи, URL и тексты ошибок.
- Интервал автообновления: по умолчанию 10 минут, допустимо 1–60.
- Плагин read-only: никаких POST/PUT/PATCH/DELETE и действий с аккаунтом.
- В изменение не входят Tool Window, уведомления, Marketplace и другие IDE.
- Источник прогресса — `tasks.md`; чекбоксы в этом файле помогают исполнению, но apply/status читает `tasks.md`.
- После каждой задачи: `./gradlew test`, затем commit. Один тест: `./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"`.

---

### Task 1: Scaffold Gradle project, plugin descriptor and test harness

**Maps to:** `tasks.md` 1.1–1.4.

**Files:**
- Create: `settings.gradle.kts`
- Create: `gradle.properties`
- Create: `build.gradle.kts`
- Create: `src/main/resources/META-INF/plugin.xml`
- Create: `src/main/resources/META-INF/pluginIcon.svg` (copy `project-icon.svg`)
- Create: `src/test/kotlin/dev/local/opencode/usage/SmokeTest.kt`
- Create: `README.md`
- Modify: `.gitignore`

**Interfaces:**
- Consumes: nothing.
- Produces: working Gradle build, `./gradlew test`, plugin loads in sandbox.

- [ ] **Step 1: Create Gradle settings and version properties**

`settings.gradle.kts`:

```kotlin
rootProject.name = "opencode-intellij-widget"
```

`gradle.properties`:

```properties
pluginGroup=dev.local.opencode
pluginName=OpenCode Usage Widget
pluginVersion=0.1.0
kotlinVersion=2.1.20
intellijPlatformPluginVersion=2.5.0
junitVersion=5.11.4
platformType=WS
platformVersion=2026.3
platformBuild=263.7307.348
```

- [ ] **Step 2: Create build.gradle.kts**

```kotlin
import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    kotlin("jvm") version "2.1.20"
    id("org.jetbrains.intellij.platform") version "2.5.0"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

dependencies {
    intellijPlatform {
        create(IntelliJPlatformType.WebStorm, providers.gradleProperty("platformVersion").get())
        // If the exact platform build is unavailable in the repository, replace the line above with:
        // local("/Applications/WebStorm.app/Contents")
        testFramework(TestFrameworkType.Platform.JUnit5)
    }
    testImplementation("org.junit.jupiter:junit-jupiter:${providers.gradleProperty("junitVersion").get()}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin { jvmToolchain(21) }

intellijPlatform {
    pluginConfiguration {
        id = "dev.local.opencode.usage"
        name = "OpenCode Usage Widget"
        version = providers.gradleProperty("pluginVersion").get()
        ideaVersion {
            sinceBuild = "263"
            untilBuild = "263.*"
        }
    }
    buildSearchableOptions = false
}

tasks.test { useJUnitPlatform() }
```

- [ ] **Step 3: Add Gradle wrapper**

If `gradle` is installed:

```bash
gradle wrapper --gradle-version 8.14.3
```

Otherwise download Gradle 8.14.3 into a fresh directory and generate the wrapper there:

```bash
mkdir -p /tmp/gradle-8.14.3
cd /tmp/gradle-8.14.3
curl -fsSL -o gradle.zip https://services.gradle.org/distributions/gradle-8.14.3-bin.zip
unzip -q gradle.zip
cd /Users/user/rep.localized/opencode-intellij-widget
/tmp/gradle-8.14.3/gradle-8.14.3/bin/gradle wrapper --gradle-version 8.14.3
```

Run: `./gradlew --version`
Expected: Gradle 8.14.3, JVM 21.

- [ ] **Step 4: Create minimal plugin descriptor**

`src/main/resources/META-INF/plugin.xml`:

```xml
<idea-plugin>
    <id>dev.local.opencode.usage</id>
    <name>OpenCode Usage Widget</name>
    <vendor>Local</vendor>
    <description>Shows OpenCode 24-hour spend and monthly limit usage in the Main Toolbar.</description>
    <depends>com.intellij.modules.platform</depends>
    <idea-version since-build="263" until-build="263.*"/>
</idea-plugin>
```

Copy the icon:

```bash
mkdir -p src/main/resources/META-INF
cp project-icon.svg src/main/resources/META-INF/pluginIcon.svg
```

- [ ] **Step 5: Create smoke test**

`src/test/kotlin/dev/local/opencode/usage/SmokeTest.kt`:

```kotlin
package dev.local.opencode.usage

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SmokeTest {
    @Test
    fun `test harness runs`() {
        assertTrue(true)
    }
}
```

- [ ] **Step 6: Run build and test**

Run:

```bash
./gradlew build
./gradlew test --tests "dev.local.opencode.usage.SmokeTest"
```

Expected: BUILD SUCCESSFUL, one test passed. If platform resolution fails, switch to `local("/Applications/WebStorm.app/Contents")` and rerun.

- [ ] **Step 7: Document commands and commit**

`README.md` must contain the exact commands:

```markdown
# OpenCode Usage Widget

Shows OpenCode 24-hour spend and monthly limit usage in the WebStorm Main Toolbar.

## Build

    ./gradlew build

## Test

    ./gradlew test

## Run a single test

    ./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"

## Run the plugin in a sandbox IDE

    ./gradlew runIde
```

Append to `.gitignore`:

```gitignore
.kotlin/
```

Commit:

```bash
git add settings.gradle.kts gradle.properties build.gradle.kts gradlew gradlew.bat gradle/wrapper .gitignore src README.md
git commit -m "chore: scaffold Gradle IntelliJ Platform project"
```

### Task 2: Domain model, calculations and formatting

**Maps to:** `tasks.md` 2.1–2.4.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/domain/UsageSummary.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/domain/GoStatus.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/domain/UsageSnapshot.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/domain/UsageCalculator.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/domain/UsageFormatter.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/domain/UsageCalculatorTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/domain/UsageFormatterTest.kt`

**Interfaces:**
- Consumes: nothing.
- Produces: `UsageSummary(totalCostMicroCents: Long)`, `GoStatus(monthlyUsedMicroCents: Long?, monthlyLimitMicroCents: Long?, monthlyResetsAt: Instant?)`, `UsageCalculator.spendUsd(Long): BigDecimal`, `UsageCalculator.monthlyPercent(Long?, Long?): BigDecimal?`, `UsageCalculator.snapshot(UsageSummary, GoStatus, Instant): UsageSnapshot`, `UsageFormatter.formatSpend(BigDecimal): String`, `UsageFormatter.formatPercent(BigDecimal?): String`, `UsageFormatter.formatWidget(BigDecimal, BigDecimal?): String`.

- [ ] **Step 1: Write failing calculation tests**

`UsageCalculatorTest.kt`:

```kotlin
package dev.local.opencode.usage.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class UsageCalculatorTest {
    @Test
    fun `converts micro-cents to USD`() {
        assertEquals(BigDecimal("1.19049775"), UsageCalculator.spendUsd(119049775))
    }

    @Test
    fun `zero spend is zero USD`() {
        assertEquals(BigDecimal("0"), UsageCalculator.spendUsd(0))
    }

    @Test
    fun `calculates monthly percentage`() {
        assertEquals(
            BigDecimal("10.42370815"),
            UsageCalculator.monthlyPercent(625422489, 6000000000)
        )
    }

    @Test
    fun `zero limit returns null`() {
        assertNull(UsageCalculator.monthlyPercent(1, 0))
    }

    @Test
    fun `missing usage or limit returns null`() {
        assertNull(UsageCalculator.monthlyPercent(null, 6000000000))
        assertNull(UsageCalculator.monthlyPercent(1, null))
    }

    @Test
    fun `builds snapshot from both responses`() {
        val snapshot = UsageCalculator.snapshot(
            UsageSummary(119049775),
            GoStatus(625422489, 6000000000, Instant.parse("2026-12-24T15:45:03Z")),
            Instant.parse("2026-12-07T10:00:00Z")
        )
        assertEquals(BigDecimal("1.19049775"), snapshot.spendUsd)
        assertEquals(BigDecimal("10.42370815"), snapshot.monthlyPercent)
        assertEquals(Instant.parse("2026-12-07T10:00:00Z"), snapshot.lastUpdated)
    }
}
```

- [ ] **Step 2: Run tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"`
Expected: compilation failure because `UsageCalculator` does not exist.

- [ ] **Step 3: Implement domain model and calculator**

`UsageSummary.kt`:

```kotlin
package dev.local.opencode.usage.domain

data class UsageSummary(val totalCostMicroCents: Long)
```

`GoStatus.kt`:

```kotlin
package dev.local.opencode.usage.domain

import java.time.Instant

data class GoStatus(
    val monthlyUsedMicroCents: Long?,
    val monthlyLimitMicroCents: Long?,
    val monthlyResetsAt: Instant?
)
```

`UsageSnapshot.kt`:

```kotlin
package dev.local.opencode.usage.domain

import java.math.BigDecimal
import java.time.Instant

data class UsageSnapshot(
    val spendUsd: BigDecimal,
    val monthlyPercent: BigDecimal?,
    val monthlyUsedMicroCents: Long?,
    val monthlyLimitMicroCents: Long?,
    val monthlyResetsAt: Instant?,
    val lastUpdated: Instant
) {
    val widgetText: String get() = UsageFormatter.formatWidget(spendUsd, monthlyPercent)
}
```

`UsageCalculator.kt`:

```kotlin
package dev.local.opencode.usage.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant

object UsageCalculator {
    private val MICRO_CENTS_PER_USD = BigDecimal(100_000_000)
    private val HUNDRED = BigDecimal(100)

    fun spendUsd(totalCostMicroCents: Long): BigDecimal =
        BigDecimal(totalCostMicroCents).divide(MICRO_CENTS_PER_USD)

    fun monthlyPercent(usedMicroCents: Long?, limitMicroCents: Long?): BigDecimal? {
        if (usedMicroCents == null || limitMicroCents == null || limitMicroCents == 0L) return null
        return BigDecimal(usedMicroCents)
            .multiply(HUNDRED)
            .divide(BigDecimal(limitMicroCents), 8, RoundingMode.HALF_UP)
    }

    fun snapshot(usage: UsageSummary, status: GoStatus, now: Instant): UsageSnapshot =
        UsageSnapshot(
            spendUsd = spendUsd(usage.totalCostMicroCents),
            monthlyPercent = monthlyPercent(status.monthlyUsedMicroCents, status.monthlyLimitMicroCents),
            monthlyUsedMicroCents = status.monthlyUsedMicroCents,
            monthlyLimitMicroCents = status.monthlyLimitMicroCents,
            monthlyResetsAt = status.monthlyResetsAt,
            lastUpdated = now
        )
}
```

- [ ] **Step 4: Run calculation tests and verify pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.domain.UsageCalculatorTest"`
Expected: PASS.

- [ ] **Step 5: Write failing formatter tests**

`UsageFormatterTest.kt`:

```kotlin
package dev.local.opencode.usage.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class UsageFormatterTest {
    @Test
    fun `formats spend with two decimals`() {
        assertEquals("$1.19", UsageFormatter.formatSpend(BigDecimal("1.19049775")))
    }

    @Test
    fun `formats zero spend`() {
        assertEquals("$0.00", UsageFormatter.formatSpend(BigDecimal.ZERO))
    }

    @Test
    fun `formats percentage with one decimal`() {
        assertEquals("10.4%", UsageFormatter.formatPercent(BigDecimal("10.42370815")))
    }

    @Test
    fun `formats zero percentage`() {
        assertEquals("0.0%", UsageFormatter.formatPercent(BigDecimal.ZERO))
    }

    @Test
    fun `formats tiny non-zero percentage`() {
        assertEquals("<0.1%", UsageFormatter.formatPercent(BigDecimal("0.04")))
    }

    @Test
    fun `formats boundary percentage`() {
        assertEquals("0.1%", UsageFormatter.formatPercent(BigDecimal("0.05")))
    }

    @Test
    fun `does not cap percentage above one hundred`() {
        assertEquals("105.6%", UsageFormatter.formatPercent(BigDecimal("105.55")))
    }

    @Test
    fun `formats unavailable percentage`() {
        assertEquals("—", UsageFormatter.formatPercent(null))
    }

    @Test
    fun `formats widget text`() {
        assertEquals(
            "$1.19 · 10.4%",
            UsageFormatter.formatWidget(BigDecimal("1.19049775"), BigDecimal("10.42370815"))
        )
    }
}
```

- [ ] **Step 6: Run formatter tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.domain.UsageFormatterTest"`
Expected: compilation failure because `UsageFormatter` does not exist.

- [ ] **Step 7: Implement formatter**

`UsageFormatter.kt`:

```kotlin
package dev.local.opencode.usage.domain

import java.math.BigDecimal
import java.math.RoundingMode

object UsageFormatter {
    private val TINY_THRESHOLD = BigDecimal("0.05")

    fun formatSpend(spendUsd: BigDecimal): String =
        "$" + spendUsd.setScale(2, RoundingMode.HALF_UP).toPlainString()

    fun formatPercent(percent: BigDecimal?): String {
        if (percent == null) return "—"
        if (percent > BigDecimal.ZERO && percent < TINY_THRESHOLD) return "<0.1%"
        return percent.setScale(1, RoundingMode.HALF_UP).toPlainString() + "%"
    }

    fun formatWidget(spendUsd: BigDecimal, percent: BigDecimal?): String =
        formatSpend(spendUsd) + " · " + formatPercent(percent)
}
```

- [ ] **Step 8: Run tests and commit**

Run: `./gradlew test --tests "dev.local.opencode.usage.domain.*"`
Expected: PASS.

Commit:

```bash
git add src/main/kotlin/dev/local/opencode/usage/domain src/test/kotlin/dev/local/opencode/usage/domain
git commit -m "feat: add OpenCode usage calculations and formatting"
```

### Task 3: API DTOs, HTTP client and error mapping

**Maps to:** `tasks.md` 2.5–2.7.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/api/ApiResult.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/api/ApiError.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/api/OpenCodeApi.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/api/OpenCodeDto.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/api/HttpOpenCodeApi.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/api/OpenCodeDtoTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/api/HttpOpenCodeApiTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/TestHttpServer.kt`

**Interfaces:**
- Consumes: `UsageSummary`, `GoStatus`.
- Produces: `OpenCodeApi.fetchUsageSummary(String): ApiResult<UsageSummary>`, `fetchGoStatus(String): ApiResult<GoStatus>`, `validateToken(String): ApiResult<Unit>`; `ApiResult.Success<T>`, `ApiResult.Failure`; `ApiError.*`; `HttpOpenCodeApi(baseUrl: String = DEFAULT_BASE_URL)`.

- [ ] **Step 1: Write failing DTO tests**

`OpenCodeDtoTest.kt`:

```kotlin
package dev.local.opencode.usage.api

import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class OpenCodeDtoTest {
    private val gson = Gson()

    @Test
    fun `parses usage summary`() {
        val json = """{"totalRequests":"624","totalCostMicroCents":"119049775","services":[]}"""
        val dto = gson.fromJson(json, UsageSummaryDto::class.java)
        assertEquals("119049775", dto.totalCostMicroCents)
    }

    @Test
    fun `parses month meter`() {
        val json = """{"access":{"meters":{"month":{"limitMicroCents":"6000000000","usedMicroCents":"625422489","resetsAt":"2026-12-24T15:45:03.000Z"}}}}"""
        val dto = gson.fromJson(json, GoStatusDto::class.java)
        assertEquals("6000000000", dto.access?.meters?.month?.limitMicroCents)
        assertEquals("625422489", dto.access?.meters?.month?.usedMicroCents)
        assertEquals("2026-12-24T15:45:03.000Z", dto.access?.meters?.month?.resetsAt)
    }

    @Test
    fun `missing month meter is null`() {
        val dto = gson.fromJson("""{"access":{"meters":{}}}""", GoStatusDto::class.java)
        assertNull(dto.access?.meters?.month)
    }
}
```

- [ ] **Step 2: Run DTO tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.api.OpenCodeDtoTest"`
Expected: compilation failure because DTO classes do not exist.

- [ ] **Step 3: Implement DTOs and result types**

`ApiResult.kt`:

```kotlin
package dev.local.opencode.usage.api

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}
```

`ApiError.kt`:

```kotlin
package dev.local.opencode.usage.api

sealed class ApiError(open val message: String) {
    data class Unauthorized(override val message: String = "Token is invalid or expired") : ApiError(message)
    data class RateLimited(override val message: String = "Rate limit exceeded") : ApiError(message)
    data class Network(override val message: String = "Network error") : ApiError(message)
    data class MalformedResponse(override val message: String = "Malformed response") : ApiError(message)
    data class Server(val status: Int, override val message: String = "Server error") : ApiError(message)
}
```

`OpenCodeDto.kt`:

```kotlin
package dev.local.opencode.usage.api

internal data class UsageSummaryDto(val totalCostMicroCents: String?)

internal data class GoStatusDto(val access: AccessDto?)

internal data class AccessDto(val meters: MetersDto?)

internal data class MetersDto(val month: MonthMeterDto?)

internal data class MonthMeterDto(
    val limitMicroCents: String?,
    val usedMicroCents: String?,
    val resetsAt: String?
)
```

- [ ] **Step 4: Run DTO tests and verify pass**

Run: `./gradlew test --tests "dev.local.opencode.usage.api.OpenCodeDtoTest"`
Expected: PASS.

- [ ] **Step 5: Write failing HTTP client tests**

`TestHttpServer.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

class TestHttpServer(
    private val status: Int = 200,
    private val body: String = """{"totalCostMicroCents":"119049775"}"""
) : AutoCloseable {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    var lastMethod: String? = null
    var lastPath: String? = null
    var lastAuth: String? = null

    val baseUrl: String get() = "http://127.0.0.1:${server.address.port}/console/api"

    init {
        server.createContext("/console/api") { exchange ->
            lastMethod = exchange.requestMethod
            lastPath = exchange.requestURI.toString()
            lastAuth = exchange.requestHeaders.getFirst("Authorization")
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    override fun close() = server.stop(0)
}
```

`HttpOpenCodeApiTest.kt`:

```kotlin
package dev.local.opencode.usage.api

import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary
import dev.local.opencode.usage.testutil.TestHttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HttpOpenCodeApiTest {
    @Test
    fun `sends bearer token with GET`() {
        TestHttpServer().use { server ->
            val api = HttpOpenCodeApi(baseUrl = server.baseUrl)
            val result = api.fetchUsageSummary("secret-token")
            assertTrue(result is ApiResult.Success)
            assertEquals("GET", server.lastMethod)
            assertEquals("/console/api/usage/summary?range=24h", server.lastPath)
            assertEquals("Bearer secret-token", server.lastAuth)
        }
    }

    @Test
    fun `maps 401 without leaking token`() {
        TestHttpServer(status = 401, body = """{"error":"unauthorized"}""").use { server ->
            val api = HttpOpenCodeApi(baseUrl = server.baseUrl)
            val result = api.fetchUsageSummary("secret-token") as ApiResult.Failure
            assertEquals(ApiError.Unauthorized(), result.error)
            assertFalse(result.error.message.contains("secret-token"))
        }
    }

    @Test
    fun `maps 429`() {
        TestHttpServer(status = 429, body = """{"error":"rate limited"}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary("token")
            assertEquals(ApiError.RateLimited(), (result as ApiResult.Failure).error)
        }
    }

    @Test
    fun `maps 500`() {
        TestHttpServer(status = 500, body = """{"error":"boom"}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary("token")
            assertEquals(ApiError.Server(500), (result as ApiResult.Failure).error)
        }
    }

    @Test
    fun `maps malformed json`() {
        TestHttpServer(body = "not-json").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchUsageSummary("token")
            assertTrue((result as ApiResult.Failure).error is ApiError.MalformedResponse)
        }
    }

    @Test
    fun `parses go status month meter`() {
        val json = """{"access":{"meters":{"month":{"limitMicroCents":"6000000000","usedMicroCents":"625422489"}}}}"""
        TestHttpServer(body = json).use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).fetchGoStatus("token")
            val status = (result as ApiResult.Success).value
            assertEquals(6000000000L, status.monthlyLimitMicroCents)
            assertEquals(625422489L, status.monthlyUsedMicroCents)
        }
    }

    @Test
    fun `validates token via go status`() {
        TestHttpServer(body = """{"access":{"meters":{}}}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).validateToken("token")
            assertTrue(result is ApiResult.Success)
            assertEquals("/console/api/go/status", server.lastPath)
        }
    }

    @Test
    fun `invalid token validation maps to unauthorized`() {
        TestHttpServer(status = 401, body = """{"error":"unauthorized"}""").use { server ->
            val result = HttpOpenCodeApi(baseUrl = server.baseUrl).validateToken("token")
            assertEquals(ApiError.Unauthorized(), (result as ApiResult.Failure).error)
        }
    }
}
```

- [ ] **Step 6: Run HTTP tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.api.HttpOpenCodeApiTest"`
Expected: compilation failure because `OpenCodeApi`/`HttpOpenCodeApi` do not exist.

- [ ] **Step 7: Implement API interface and HTTP client**

`OpenCodeApi.kt`:

```kotlin
package dev.local.opencode.usage.api

import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary

interface OpenCodeApi {
    fun fetchUsageSummary(token: String): ApiResult<UsageSummary>
    fun fetchGoStatus(token: String): ApiResult<GoStatus>
    fun validateToken(token: String): ApiResult<Unit>
}
```

`HttpOpenCodeApi.kt`:

```kotlin
package dev.local.opencode.usage.api

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.intellij.util.io.HttpRequests
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary
import java.io.IOException
import java.time.Instant

class HttpOpenCodeApi(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val gson: Gson = Gson(),
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 10_000
) : OpenCodeApi {
    override fun fetchUsageSummary(token: String): ApiResult<UsageSummary> =
        get("$baseUrl/usage/summary?range=24h", token) { body ->
            val dto = gson.fromJson(body, UsageSummaryDto::class.java)
            val micro = dto?.totalCostMicroCents?.toLongOrNull()
                ?: return@get ApiResult.Failure(ApiError.MalformedResponse("Missing totalCostMicroCents"))
            ApiResult.Success(UsageSummary(micro))
        }

    override fun fetchGoStatus(token: String): ApiResult<GoStatus> =
        get("$baseUrl/go/status", token) { body ->
            val dto = gson.fromJson(body, GoStatusDto::class.java)
            val month = dto?.access?.meters?.month
            val limit = month?.limitMicroCents?.toLongOrNull()
            val used = month?.usedMicroCents?.toLongOrNull()
            val resets = month?.resetsAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
            if (month != null && (limit == null || used == null)) {
                return@get ApiResult.Failure(ApiError.MalformedResponse("Invalid month meter"))
            }
            ApiResult.Success(GoStatus(used, limit, resets))
        }

    override fun validateToken(token: String): ApiResult<Unit> =
        when (val result = fetchGoStatus(token)) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Failure -> result
        }

    private fun <T> get(url: String, token: String, parse: (String) -> ApiResult<T>): ApiResult<T> {
        return try {
            val body = HttpRequests.request(url)
                .connectTimeout(connectTimeoutMs)
                .readTimeout(readTimeoutMs)
                .throwStatusCodeException(true)
                .tuner { connection ->
                    connection.setRequestProperty("Authorization", "Bearer $token")
                    connection.setRequestProperty("Accept", "application/json")
                }
                .readString()
            parse(body)
        } catch (e: HttpRequests.HttpStatusException) {
            when (e.statusCode) {
                401 -> ApiResult.Failure(ApiError.Unauthorized())
                429 -> ApiResult.Failure(ApiError.RateLimited())
                in 500..599 -> ApiResult.Failure(ApiError.Server(e.statusCode))
                else -> ApiResult.Failure(ApiError.Server(e.statusCode, "Unexpected status ${e.statusCode}"))
            }
        } catch (e: JsonSyntaxException) {
            ApiResult.Failure(ApiError.MalformedResponse())
        } catch (e: IOException) {
            ApiResult.Failure(ApiError.Network())
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://opencode.ai/console/api"
    }
}
```

- [ ] **Step 8: Run API tests and verify token redaction**

Run:

```bash
./gradlew test --tests "dev.local.opencode.usage.api.*"
grep -RniE 'logger|println|System\.out|token' src/main/kotlin/dev/local/opencode/usage/api || true
```

Expected: tests PASS; grep shows no logging of the token. The only token occurrences are parameter names and the `Authorization` header.

- [ ] **Step 9: Commit**

```bash
git add src/main/kotlin/dev/local/opencode/usage/api src/test/kotlin/dev/local/opencode/usage/api src/test/kotlin/dev/local/opencode/usage/testutil/TestHttpServer.kt
git commit -m "feat: add OpenCode API client and error mapping"
```

### Task 4: State store and presenters

**Maps to:** `tasks.md` 3.1 and presentation parts of 5.1–5.2.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/state/UsageWidgetState.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/state/UsageStateStore.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/ui/WidgetPresenter.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/ui/DetailsPresenter.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/state/UsageStateStoreTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/ui/WidgetPresenterTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/ui/DetailsPresenterTest.kt`

**Interfaces:**
- Consumes: `UsageSnapshot`, `UsageFormatter`.
- Produces: `UsageWidgetState` (`NoToken`, `Loading(cached)`, `Ready(snapshot)`, `Error(message, cached)`), `UsageStateStore.state/update/addListener/removeListener`, `WidgetPresenter.render(state): WidgetRender`, `DetailsPresenter.from(state, zone): DetailsModel`.

- [ ] **Step 1: Write failing state and presenter tests**

`UsageStateStoreTest.kt`:

```kotlin
package dev.local.opencode.usage.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.beans.PropertyChangeListener

class UsageStateStoreTest {
    @Test
    fun `notifies listeners on update`() {
        val store = UsageStateStore()
        var received: UsageWidgetState? = null
        val listener = PropertyChangeListener { received = it.newValue as UsageWidgetState }
        store.addListener(listener)
        store.update(UsageWidgetState.NoToken)
        assertEquals(UsageWidgetState.NoToken, received)
        store.removeListener(listener)
    }
}
```

`WidgetPresenterTest.kt`:

```kotlin
package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class WidgetPresenterTest {
    private val snapshot = UsageSnapshot(
        spendUsd = BigDecimal("1.19049775"),
        monthlyPercent = BigDecimal("10.42370815"),
        monthlyUsedMicroCents = 625422489,
        monthlyLimitMicroCents = 6000000000,
        monthlyResetsAt = Instant.parse("2026-12-24T15:45:03Z"),
        lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
    )

    @Test fun `ready state shows formatted values`() {
        assertEquals("$1.19 · 10.4%", WidgetPresenter.render(UsageWidgetState.Ready(snapshot)).text)
    }

    @Test fun `loading state without cache shows placeholder`() {
        assertEquals("Loading…", WidgetPresenter.render(UsageWidgetState.Loading()).text)
    }

    @Test fun `no token state prompts settings`() {
        assertEquals("Set token", WidgetPresenter.render(UsageWidgetState.NoToken).text)
    }

    @Test fun `error state keeps cached value`() {
        val render = WidgetPresenter.render(UsageWidgetState.Error("Network error", snapshot))
        assertEquals("$1.19 · 10.4%", render.text)
        assertTrue(render.isError)
    }

    @Test fun `error state without cache shows error`() {
        val render = WidgetPresenter.render(UsageWidgetState.Error("Network error"))
        assertEquals("Error", render.text)
        assertTrue(render.isError)
    }
}
```

`DetailsPresenterTest.kt`:

```kotlin
package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset

class DetailsPresenterTest {
    private val snapshot = UsageSnapshot(
        spendUsd = BigDecimal("1.19049775"),
        monthlyPercent = BigDecimal("10.42370815"),
        monthlyUsedMicroCents = 625422489,
        monthlyLimitMicroCents = 6000000000,
        monthlyResetsAt = Instant.parse("2026-12-24T15:45:03Z"),
        lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
    )

    @Test fun `ready state exposes details`() {
        val model = DetailsPresenter.from(UsageWidgetState.Ready(snapshot), ZoneOffset.UTC)
        assertEquals("$1.19", model.spend)
        assertEquals("$6.25", model.monthlyUsed)
        assertEquals("$60.00", model.monthlyLimit)
        assertEquals("2026-12-24 15:45", model.resetsAt)
        assertEquals("2026-12-07 10:00:00", model.lastUpdated)
        assertEquals(null, model.error)
    }

    @Test fun `error state exposes retry`() {
        val model = DetailsPresenter.from(UsageWidgetState.Error("Network error", snapshot), ZoneOffset.UTC)
        assertEquals("Network error", model.error)
        assertTrue(model.canRetry)
    }
}
```

- [ ] **Step 2: Run tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.state.*" --tests "dev.local.opencode.usage.ui.*"`
Expected: compilation failure because state and presenter classes do not exist.

- [ ] **Step 3: Implement state and presenters**

`UsageWidgetState.kt`:

```kotlin
package dev.local.opencode.usage.state

import dev.local.opencode.usage.domain.UsageSnapshot

sealed interface UsageWidgetState {
    data object NoToken : UsageWidgetState
    data class Loading(val cached: UsageSnapshot? = null) : UsageWidgetState
    data class Ready(val snapshot: UsageSnapshot) : UsageWidgetState
    data class Error(val message: String, val cached: UsageSnapshot? = null) : UsageWidgetState
}
```

`UsageStateStore.kt`:

```kotlin
package dev.local.opencode.usage.state

import java.beans.PropertyChangeListener
import java.beans.PropertyChangeSupport

class UsageStateStore {
    private val support = PropertyChangeSupport(this)

    @Volatile
    var state: UsageWidgetState = UsageWidgetState.NoToken
        private set

    fun update(newState: UsageWidgetState) {
        state = newState
        support.firePropertyChange(PROP_STATE, null, newState)
    }

    fun addListener(listener: PropertyChangeListener) =
        support.addPropertyChangeListener(PROP_STATE, listener)

    fun removeListener(listener: PropertyChangeListener) =
        support.removePropertyChangeListener(PROP_STATE, listener)

    companion object { const val PROP_STATE = "state" }
}
```

`WidgetPresenter.kt`:

```kotlin
package dev.local.opencode.usage.ui

import dev.local.opencode.usage.state.UsageWidgetState

data class WidgetRender(
    val text: String,
    val tooltip: String,
    val isError: Boolean = false
)

object WidgetPresenter {
    fun render(state: UsageWidgetState): WidgetRender = when (state) {
        UsageWidgetState.NoToken -> WidgetRender(
            "Set token",
            "Configure the OpenCode token in Settings → Tools → OpenCode"
        )
        is UsageWidgetState.Loading -> WidgetRender(
            state.cached?.widgetText ?: "Loading…",
            "Refreshing OpenCode usage"
        )
        is UsageWidgetState.Ready -> WidgetRender(
            state.snapshot.widgetText,
            "Updated ${state.snapshot.lastUpdated}"
        )
        is UsageWidgetState.Error -> WidgetRender(
            state.cached?.widgetText ?: "Error",
            state.message,
            isError = true
        )
    }
}
```

`DetailsPresenter.kt`:

```kotlin
package dev.local.opencode.usage.ui

import dev.local.opencode.usage.domain.UsageCalculator
import dev.local.opencode.usage.domain.UsageFormatter
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageWidgetState
import java.math.BigDecimal
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DetailsModel(
    val spend: String,
    val monthlyUsed: String?,
    val monthlyLimit: String?,
    val resetsAt: String?,
    val lastUpdated: String?,
    val error: String?,
    val canRetry: Boolean
)

object DetailsPresenter {
    private val DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val DATE_TIME_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun from(state: UsageWidgetState, zone: ZoneId = ZoneId.systemDefault()): DetailsModel =
        when (state) {
            UsageWidgetState.NoToken -> DetailsModel("—", null, null, null, null, "Token is not configured", false)
            is UsageWidgetState.Loading -> fromSnapshot(state.cached, zone, null)
            is UsageWidgetState.Ready -> fromSnapshot(state.snapshot, zone, null)
            is UsageWidgetState.Error -> fromSnapshot(state.cached, zone, state.message)
        }

    private fun fromSnapshot(snapshot: UsageSnapshot?, zone: ZoneId, error: String?): DetailsModel {
        if (snapshot == null) return DetailsModel("—", null, null, null, null, error, error != null)
        fun amount(micro: Long?): String? =
            micro?.let { UsageFormatter.formatSpend(UsageCalculator.spendUsd(it)) }
        return DetailsModel(
            spend = UsageFormatter.formatSpend(snapshot.spendUsd),
            monthlyUsed = amount(snapshot.monthlyUsedMicroCents),
            monthlyLimit = amount(snapshot.monthlyLimitMicroCents),
            resetsAt = snapshot.monthlyResetsAt?.atZone(zone)?.format(DATE_TIME),
            lastUpdated = snapshot.lastUpdated.atZone(zone).format(DATE_TIME_SECONDS),
            error = error,
            canRetry = error != null
        )
    }
}
```

- [ ] **Step 4: Register UsageStateStore and run tests**

Add inside `<extensions defaultExtensionNs="com.intellij">` in `plugin.xml`:

```xml
<applicationService serviceImplementation="dev.local.opencode.usage.state.UsageStateStore"/>
```

Run: `./gradlew test --tests "dev.local.opencode.usage.state.*" --tests "dev.local.opencode.usage.ui.*"`
Expected: PASS. The service registration is required by `UsageWidgetComponentTest` in Task 8.

Commit:

```bash
git add src/main/kotlin/dev/local/opencode/usage/state src/main/kotlin/dev/local/opencode/usage/ui/WidgetPresenter.kt src/main/kotlin/dev/local/opencode/usage/ui/DetailsPresenter.kt src/test/kotlin/dev/local/opencode/usage/state src/test/kotlin/dev/local/opencode/usage/ui/WidgetPresenterTest.kt src/test/kotlin/dev/local/opencode/usage/ui/DetailsPresenterTest.kt src/main/resources/META-INF/plugin.xml
git commit -m "feat: add usage state store and presenters"
```

### Task 5: Refresh engine and scheduler contracts

**Maps to:** `tasks.md` 3.2–3.4.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/refresh/RefreshScheduler.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/refresh/RefreshRunner.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/refresh/UsageRefreshEngine.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/refresh/UsageRefreshEngineTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/FakeOpenCodeApi.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/FakeTokenStore.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/FakeRefreshScheduler.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/ManualRefreshRunner.kt`

**Interfaces:**
- Consumes: `OpenCodeApi`, `TokenStore`, `OpenCodeSettings`, `UsageStateStore`, `UsageCalculator`.
- Produces: `RefreshScheduler.schedule(Long, () -> Unit)/cancel()`, `RefreshRunner.run(() -> Unit)`, `UsageRefreshEngine.start()/refresh()/close()`.

- [ ] **Step 1: Write failing refresh tests**

`FakeOpenCodeApi.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary

class FakeOpenCodeApi : OpenCodeApi {
    var usage: ApiResult<UsageSummary> = ApiResult.Success(UsageSummary(0))
    var status: ApiResult<GoStatus> = ApiResult.Success(GoStatus(null, null, null))
    var validate: ApiResult<Unit> = ApiResult.Success(Unit)
    var calls = 0

    override fun fetchUsageSummary(token: String): ApiResult<UsageSummary> {
        calls++
        return usage
    }

    override fun fetchGoStatus(token: String): ApiResult<GoStatus> {
        calls++
        return status
    }

    override fun validateToken(token: String): ApiResult<Unit> = validate
}
```

`FakeTokenStore.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.settings.TokenStore

class FakeTokenStore(var token: String? = null) : TokenStore {
    override fun getToken(): String? = token
    override fun setToken(token: String?) { this.token = token }
}
```

`FakeRefreshScheduler.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.refresh.RefreshScheduler

class FakeRefreshScheduler : RefreshScheduler {
    var delayMillis: Long? = null
    var task: (() -> Unit)? = null
    var cancelled = false

    override fun schedule(delayMillis: Long, task: () -> Unit) {
        this.delayMillis = delayMillis
        this.task = task
    }

    override fun cancel() { cancelled = true }
    fun runNext() { task?.invoke() }
}
```

`ManualRefreshRunner.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.refresh.RefreshRunner

class ManualRefreshRunner : RefreshRunner {
    private val tasks = ArrayDeque<() -> Unit>()
    override fun run(task: () -> Unit) { tasks.addLast(task) }
    fun runNext() = tasks.removeFirst().invoke()
    val pending: Int get() = tasks.size
}
```

`UsageRefreshEngineTest.kt`:

```kotlin
package dev.local.opencode.usage.refresh

import dev.local.opencode.usage.api.ApiError
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.domain.GoStatus
import dev.local.opencode.usage.domain.UsageSummary
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeRefreshScheduler
import dev.local.opencode.usage.testutil.FakeTokenStore
import dev.local.opencode.usage.testutil.ManualRefreshRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UsageRefreshEngineTest {
    private val api = FakeOpenCodeApi()
    private val tokenStore = FakeTokenStore("token")
    private val settings = OpenCodeSettings().apply { refreshIntervalMinutes = 10 }
    private val stateStore = UsageStateStore()
    private val scheduler = FakeRefreshScheduler()
    private val runner = ManualRefreshRunner()
    private val engine = UsageRefreshEngine(
        api, tokenStore, settings, stateStore, scheduler, runner,
        Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC)
    )

    @Test
    fun `success updates ready state`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        val state = stateStore.state as UsageWidgetState.Ready
        assertEquals("$1.19 · 10.4%", state.snapshot.widgetText)
        assertEquals(10 * 60_000L, scheduler.delayMillis)
    }

    @Test
    fun `no token shows no-token state and skips api`() {
        tokenStore.token = null
        engine.refresh()
        runner.runNext()
        assertEquals(UsageWidgetState.NoToken, stateStore.state)
        assertEquals(0, api.calls)
    }

    @Test
    fun `failure preserves cached snapshot`() {
        api.usage = ApiResult.Success(UsageSummary(119049775))
        api.status = ApiResult.Success(GoStatus(625422489, 6000000000, null))
        engine.refresh()
        runner.runNext()
        api.usage = ApiResult.Failure(ApiError.Network())
        engine.refresh()
        runner.runNext()
        val state = stateStore.state as UsageWidgetState.Error
        assertEquals("$1.19 · 10.4%", state.cached?.widgetText)
    }

    @Test
    fun `second refresh while in flight is ignored`() {
        engine.refresh()
        engine.refresh()
        assertEquals(1, runner.pending)
    }

    @Test
    fun `close cancels scheduler`() {
        engine.close()
        assertTrue(scheduler.cancelled)
    }
}
```

- [ ] **Step 2: Run tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.refresh.UsageRefreshEngineTest"`
Expected: compilation failure because `UsageRefreshEngine` and refresh contracts do not exist.

- [ ] **Step 3: Implement refresh contracts and engine**

`RefreshScheduler.kt`:

```kotlin
package dev.local.opencode.usage.refresh

interface RefreshScheduler {
    fun schedule(delayMillis: Long, task: () -> Unit)
    fun cancel()
}
```

`RefreshRunner.kt`:

```kotlin
package dev.local.opencode.usage.refresh

interface RefreshRunner {
    fun run(task: () -> Unit)
}
```

`UsageRefreshEngine.kt`:

```kotlin
package dev.local.opencode.usage.refresh

import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.domain.UsageCalculator
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.settings.TokenStore
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import java.time.Clock
import java.util.concurrent.atomic.AtomicBoolean

class UsageRefreshEngine(
    private val api: OpenCodeApi,
    private val tokenStore: TokenStore,
    private val settings: OpenCodeSettings,
    private val stateStore: UsageStateStore,
    private val scheduler: RefreshScheduler,
    private val runner: RefreshRunner,
    private val clock: Clock = Clock.systemUTC()
) : AutoCloseable {
    private val inFlight = AtomicBoolean(false)
    private val started = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    private var lastSnapshot: UsageSnapshot? = null

    fun start() {
        if (started.compareAndSet(false, true)) refresh()
    }

    fun refresh() {
        if (closed.get() || !inFlight.compareAndSet(false, true)) return
        runner.run {
            try {
                val token = tokenStore.getToken()
                if (token.isNullOrBlank()) {
                    stateStore.update(UsageWidgetState.NoToken)
                    return@run
                }
                stateStore.update(UsageWidgetState.Loading(lastSnapshot))
                when (val result = fetch(token)) {
                    is ApiResult.Success -> {
                        lastSnapshot = result.value
                        stateStore.update(UsageWidgetState.Ready(result.value))
                    }
                    is ApiResult.Failure -> stateStore.update(UsageWidgetState.Error(result.error.message, lastSnapshot))
                }
                if (!closed.get()) scheduler.schedule(settings.refreshIntervalMinutes * 60_000L) { refresh() }
            } finally {
                inFlight.set(false)
            }
        }
    }

    private fun fetch(token: String): ApiResult<UsageSnapshot> {
        val usage = api.fetchUsageSummary(token)
        if (usage is ApiResult.Failure) return usage
        val status = api.fetchGoStatus(token)
        if (status is ApiResult.Failure) return status
        return ApiResult.Success(
            UsageCalculator.snapshot(
                (usage as ApiResult.Success).value,
                (status as ApiResult.Success).value,
                clock.instant()
            )
        )
    }

    override fun close() {
        closed.set(true)
        scheduler.cancel()
    }
}
```

- [ ] **Step 4: Run tests and commit**

Run: `./gradlew test --tests "dev.local.opencode.usage.refresh.*"`
Expected: PASS.

Commit:

```bash
git add src/main/kotlin/dev/local/opencode/usage/refresh src/test/kotlin/dev/local/opencode/usage/refresh src/test/kotlin/dev/local/opencode/usage/testutil
git commit -m "feat: add refresh engine and scheduler contracts"
```

### Task 6: Token storage, settings state and settings controller

**Maps to:** `tasks.md` 4.1, 4.3.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/CredentialStorage.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/TokenStore.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/PasswordSafeTokenStore.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/OpenCodeSettings.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/SettingsController.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/settings/PasswordSafeTokenStoreTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/settings/OpenCodeSettingsTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/settings/SettingsControllerTest.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/FakeCredentialStorage.kt`

**Interfaces:**
- Consumes: `OpenCodeApi`.
- Produces: `TokenStore.getToken()/setToken(String?)`, `OpenCodeSettings.refreshIntervalMinutes` and constants, `SettingsController.load()/apply(String?, Int): Result<Unit>/checkToken(String): ApiResult<Unit>`.

- [ ] **Step 1: Write failing settings tests**

`FakeCredentialStorage.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import com.intellij.credentialStore.CredentialAttributes
import dev.local.opencode.usage.settings.CredentialStorage

class FakeCredentialStorage : CredentialStorage {
    var value: String? = null
    override fun get(attributes: CredentialAttributes): String? = value
    override fun set(attributes: CredentialAttributes, value: String?) { this.value = value }
}
```

`PasswordSafeTokenStoreTest.kt`:

```kotlin
package dev.local.opencode.usage.settings

import dev.local.opencode.usage.testutil.FakeCredentialStorage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PasswordSafeTokenStoreTest {
    @Test
    fun `saves reads and removes token`() {
        val storage = FakeCredentialStorage()
        val store = PasswordSafeTokenStore(storage)
        store.setToken("secret")
        assertEquals("secret", store.getToken())
        store.setToken(null)
        assertNull(store.getToken())
    }

    @Test
    fun `blank token removes stored value`() {
        val storage = FakeCredentialStorage()
        val store = PasswordSafeTokenStore(storage)
        store.setToken("secret")
        store.setToken("  ")
        assertNull(store.getToken())
    }
}
```

`OpenCodeSettingsTest.kt`:

```kotlin
package dev.local.opencode.usage.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class OpenCodeSettingsTest {
    @Test
    fun `default interval is ten minutes`() {
        assertEquals(10, OpenCodeSettings().refreshIntervalMinutes)
    }

    @Test
    fun `clamps interval to valid range`() {
        val settings = OpenCodeSettings()
        settings.refreshIntervalMinutes = 0
        assertEquals(1, settings.refreshIntervalMinutes)
        settings.refreshIntervalMinutes = 61
        assertEquals(60, settings.refreshIntervalMinutes)
    }

    @Test
    fun `state has no token field`() {
        val names = OpenCodeSettings.State::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse(names.any { it.contains("token") })
    }
}
```

`SettingsControllerTest.kt`:

```kotlin
package dev.local.opencode.usage.settings

import dev.local.opencode.usage.api.ApiError
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsControllerTest {
    private val tokenStore = FakeTokenStore()
    private val settings = OpenCodeSettings()
    private val api = FakeOpenCodeApi()
    private var applied = 0
    private val controller = SettingsController(tokenStore, settings, api) { applied++ }

    @Test
    fun `apply saves token and interval`() {
        val result = controller.apply("secret", 15)
        assertTrue(result.isSuccess)
        assertEquals("secret", tokenStore.token)
        assertEquals(15, settings.refreshIntervalMinutes)
        assertEquals(1, applied)
    }

    @Test
    fun `invalid interval is rejected without saving token`() {
        val result = controller.apply("secret", 0)
        assertTrue(result.isFailure)
        assertEquals(null, tokenStore.token)
        assertEquals(0, applied)
    }

    @Test
    fun `valid token check succeeds`() {
        assertTrue(controller.checkToken("secret") is ApiResult.Success)
    }

    @Test
    fun `invalid token check fails`() {
        api.validate = ApiResult.Failure(ApiError.Unauthorized())
        assertTrue(controller.checkToken("secret") is ApiResult.Failure)
    }

    @Test
    fun `network failure does not discard stored token`() {
        tokenStore.setToken("saved")
        api.validate = ApiResult.Failure(ApiError.Network())
        assertTrue(controller.checkToken("secret") is ApiResult.Failure)
        assertEquals("saved", tokenStore.token)
    }
}
```

- [ ] **Step 2: Run tests and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.*"`
Expected: compilation failure because settings classes do not exist.

- [ ] **Step 3: Implement credential storage, token store, settings and controller**

`CredentialStorage.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.ide.passwordSafe.PasswordSafe

interface CredentialStorage {
    fun get(attributes: CredentialAttributes): String?
    fun set(attributes: CredentialAttributes, value: String?)
}

class IdeCredentialStorage : CredentialStorage {
    override fun get(attributes: CredentialAttributes): String? =
        PasswordSafe.getInstance().getPassword(attributes)

    override fun set(attributes: CredentialAttributes, value: String?) {
        PasswordSafe.getInstance().setPassword(attributes, value)
    }
}
```

`TokenStore.kt`:

```kotlin
package dev.local.opencode.usage.settings

interface TokenStore {
    fun getToken(): String?
    fun setToken(token: String?)
}
```

`PasswordSafeTokenStore.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.credentialStore.CredentialAttributes

class PasswordSafeTokenStore(
    private val storage: CredentialStorage = IdeCredentialStorage()
) : TokenStore {
    private val attributes = CredentialAttributes(serviceName = "OpenCode", userName = "api-token")

    override fun getToken(): String? = storage.get(attributes)

    override fun setToken(token: String?) {
        storage.set(attributes, token?.takeIf { it.isNotBlank() })
    }
}
```

`OpenCodeSettings.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@State(name = "OpenCodeSettings", storages = [Storage("opencode.xml")])
class OpenCodeSettings : PersistentStateComponent<OpenCodeSettings.State> {
    data class State(var refreshIntervalMinutes: Int = DEFAULT_INTERVAL_MINUTES)

    private var myState = State()

    override fun getState(): State = myState
    override fun loadState(state: State) { myState = state }

    var refreshIntervalMinutes: Int
        get() = myState.refreshIntervalMinutes.coerceIn(MIN_INTERVAL, MAX_INTERVAL)
        set(value) { myState.refreshIntervalMinutes = value.coerceIn(MIN_INTERVAL, MAX_INTERVAL) }

    companion object {
        const val DEFAULT_INTERVAL_MINUTES = 10
        const val MIN_INTERVAL = 1
        const val MAX_INTERVAL = 60

        fun getInstance(): OpenCodeSettings =
            ApplicationManager.getApplication().getService(OpenCodeSettings::class.java)
    }
}
```

`SettingsController.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import dev.local.opencode.usage.api.ApiResult
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.api.OpenCodeApi
import dev.local.opencode.usage.refresh.UsageRefreshService

data class SettingsModel(val token: String?, val intervalMinutes: Int)

class SettingsController(
    private val tokenStore: TokenStore,
    private val settings: OpenCodeSettings,
    private val api: OpenCodeApi,
    private val onApplied: () -> Unit
) {
    constructor() : this(
        PasswordSafeTokenStore(),
        OpenCodeSettings.getInstance(),
        HttpOpenCodeApi(),
        { ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh() }
    )

    fun load(): SettingsModel = SettingsModel(tokenStore.getToken(), settings.refreshIntervalMinutes)

    fun apply(token: String?, intervalMinutes: Int): Result<Unit> {
        if (intervalMinutes !in OpenCodeSettings.MIN_INTERVAL..OpenCodeSettings.MAX_INTERVAL) {
            return Result.failure(IllegalArgumentException("Interval must be between 1 and 60 minutes"))
        }
        tokenStore.setToken(token)
        settings.refreshIntervalMinutes = intervalMinutes
        onApplied()
        return Result.success(Unit)
    }

    fun checkToken(token: String): ApiResult<Unit> = api.validateToken(token)
}
```

- [ ] **Step 4: Run tests and verify token is absent from settings XML**

Run:

```bash
./gradlew test --tests "dev.local.opencode.usage.settings.*"
grep -RniE 'token' src/main/kotlin/dev/local/opencode/usage/settings/OpenCodeSettings.kt || true
```

Expected: tests PASS; `OpenCodeSettings.kt` contains no `token` field.

- [ ] **Step 5: Commit**

```bash
git add src/main/kotlin/dev/local/opencode/usage/settings src/test/kotlin/dev/local/opencode/usage/settings src/test/kotlin/dev/local/opencode/usage/testutil/FakeCredentialStorage.kt
git commit -m "feat: add token storage and settings controller"
```

### Task 7: Settings UI configurable

**Maps to:** `tasks.md` 4.2.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/SettingsPanel.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/settings/OpenCodeConfigurable.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/settings/OpenCodeConfigurableTest.kt`
- Modify: `src/main/resources/META-INF/plugin.xml`

**Interfaces:**
- Consumes: `SettingsController`, `SettingsModel`.
- Produces: `OpenCodeConfigurable` (`SearchableConfigurable`), `SettingsPanel.isModified()/apply()/reset()`.

- [ ] **Step 1: Write failing configurable test**

`OpenCodeConfigurableTest.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.testutil.FakeOpenCodeApi
import dev.local.opencode.usage.testutil.FakeTokenStore
import javax.swing.JButton

class OpenCodeConfigurableTest : BasePlatformTestCase() {
    fun testSettingsExposeOnlyExpectedControls() {
        val controller = SettingsController(FakeTokenStore(), OpenCodeSettings(), FakeOpenCodeApi()) {}
        val component = OpenCodeConfigurable(controller).createComponent()
        val labels = UIUtil.findComponentsOfType(component, JButton::class.java)
            .mapNotNull { it.text?.takeIf(String::isNotBlank) }
        assertTrue(labels.contains("Check token"))
        assertFalse(labels.any { it.contains("top-up", true) || it.contains("key", true) || it.contains("plan", true) })
    }
}
```

- [ ] **Step 2: Run test and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.OpenCodeConfigurableTest"`
Expected: compilation failure because `SettingsPanel`/`OpenCodeConfigurable` do not exist.

- [ ] **Step 3: Implement settings panel**

`SettingsPanel.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBIntSpinner
import com.intellij.util.ui.FormBuilder
import dev.local.opencode.usage.api.ApiResult
import java.awt.event.ActionListener
import javax.swing.JButton
import javax.swing.JComponent

class SettingsPanel(
    private val controller: SettingsController,
    private var model: SettingsModel
) {
    private val tokenField = JBPasswordField()
    private val intervalSpinner = JBIntSpinner(
        model.intervalMinutes,
        OpenCodeSettings.MIN_INTERVAL,
        OpenCodeSettings.MAX_INTERVAL
    )
    private val statusLabel = JBLabel()
    private val checkButton = JButton("Check token")

    val component: JComponent = FormBuilder.createFormBuilder()
        .addLabeledComponent("Token:", tokenField)
        .addLabeledComponent("Refresh interval (minutes):", intervalSpinner)
        .addComponent(checkButton)
        .addComponent(statusLabel)
        .addComponentFillVertically(javax.swing.JPanel(), 0)
        .panel

    init {
        tokenField.text = model.token ?: ""
        checkButton.addActionListener(checkTokenListener())
    }

    fun isModified(): Boolean =
        String(tokenField.password) != (model.token ?: "") ||
            intervalSpinner.number != model.intervalMinutes

    fun apply(): Result<Unit> =
        controller.apply(String(tokenField.password), intervalSpinner.number)
            .onFailure { statusLabel.text = it.message ?: "Settings error" }

    fun reset(newModel: SettingsModel) {
        model = newModel
        tokenField.text = newModel.token ?: ""
        intervalSpinner.number = newModel.intervalMinutes
        statusLabel.text = ""
    }

    private fun checkTokenListener() = ActionListener {
        val token = String(tokenField.password)
        if (token.isBlank()) {
            statusLabel.text = "Token is empty"
            return@ActionListener
        }
        checkButton.isEnabled = false
        ApplicationManager.getApplication().executeOnPooledThread {
            val result = controller.checkToken(token)
            ApplicationManager.getApplication().invokeLater {
                checkButton.isEnabled = true
                statusLabel.text = when (result) {
                    is ApiResult.Success -> "Token is valid"
                    is ApiResult.Failure -> result.error.message
                }
            }
        }
    }
}
```

- [ ] **Step 4: Implement configurable**

`OpenCodeConfigurable.kt`:

```kotlin
package dev.local.opencode.usage.settings

import com.intellij.openapi.options.SearchableConfigurable
import javax.swing.JComponent

class OpenCodeConfigurable(
    private val controller: SettingsController
) : SearchableConfigurable {
    constructor() : this(SettingsController())

    private var panel: SettingsPanel? = null

    override fun getId(): String = "dev.local.opencode.usage.settings"
    override fun getDisplayName(): String = "OpenCode"

    override fun createComponent(): JComponent {
        val created = SettingsPanel(controller, controller.load())
        panel = created
        return created.component
    }

    override fun isModified(): Boolean = panel?.isModified() ?: false

    override fun apply() {
        panel?.apply()?.onSuccess { panel?.reset(controller.load()) }
    }

    override fun reset() {
        panel?.reset(controller.load())
    }

    override fun disposeUIResources() {
        panel = null
    }
}
```

- [ ] **Step 5: Register configurable in plugin.xml**

Add inside `<extensions defaultExtensionNs="com.intellij">`:

```xml
<applicationConfigurable
    id="dev.local.opencode.usage.settings"
    displayName="OpenCode"
    instance="dev.local.opencode.usage.settings.OpenCodeConfigurable"/>
```

- [ ] **Step 6: Run test and commit**

Run: `./gradlew test --tests "dev.local.opencode.usage.settings.OpenCodeConfigurableTest"`
Expected: PASS.

Commit:

```bash
git add src/main/kotlin/dev/local/opencode/usage/settings/SettingsPanel.kt src/main/kotlin/dev/local/opencode/usage/settings/OpenCodeConfigurable.kt src/test/kotlin/dev/local/opencode/usage/settings/OpenCodeConfigurableTest.kt src/main/resources/META-INF/plugin.xml
git commit -m "feat: add OpenCode settings UI"
```

### Task 8: Main Toolbar widget, popup and actions

**Maps to:** `tasks.md` 5.1–5.3.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/ui/UsageWidgetComponent.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/ui/OpenCodeUsageWidgetAction.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/ui/RefreshUsageAction.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/ui/UsageDetailsPopup.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/ui/UsageWidgetComponentTest.kt`
- Modify: `src/main/resources/META-INF/plugin.xml`

**Interfaces:**
- Consumes: `UsageStateStore`, `WidgetPresenter`, `DetailsPresenter`, `UsageRefreshService`.
- Produces: `UsageWidgetComponent`, `OpenCodeUsageWidgetAction`, `RefreshUsageAction`, `UsageDetailsPopup.show(JComponent)`.

- [ ] **Step 1: Write failing widget test**

`UsageWidgetComponentTest.kt`:

```kotlin
package dev.local.opencode.usage.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.util.ui.UIUtil
import dev.local.opencode.usage.domain.UsageSnapshot
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import com.intellij.ui.components.JBLabel
import java.math.BigDecimal
import java.time.Instant

class UsageWidgetComponentTest : BasePlatformTestCase() {
    fun testRendersReadyState() {
        val store = ApplicationManager.getApplication().getService(UsageStateStore::class.java)
        store.update(
            UsageWidgetState.Ready(
                UsageSnapshot(
                    spendUsd = BigDecimal("1.19049775"),
                    monthlyPercent = BigDecimal("10.42370815"),
                    monthlyUsedMicroCents = 625422489,
                    monthlyLimitMicroCents = 6000000000,
                    monthlyResetsAt = null,
                    lastUpdated = Instant.parse("2026-12-07T10:00:00Z")
                )
            )
        )
        val component = UsageWidgetComponent()
        try {
            val label = UIUtil.findComponentOfType(component, JBLabel::class.java)
            assertEquals("$1.19 · 10.4%", label.text)
        } finally {
            component.dispose()
        }
    }
}
```

- [ ] **Step 2: Run test and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.ui.UsageWidgetComponentTest"`
Expected: compilation failure because `UsageWidgetComponent` does not exist.

- [ ] **Step 3: Implement widget component**

`UsageWidgetComponent.kt`:

```kotlin
package dev.local.opencode.usage.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import dev.local.opencode.usage.state.UsageStateStore
import java.awt.BorderLayout
import java.awt.Cursor
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.beans.PropertyChangeListener
import javax.swing.JPanel

class UsageWidgetComponent : JPanel(BorderLayout()), Disposable {
    private val label = JBLabel()
    private val store = ApplicationManager.getApplication().getService(UsageStateStore::class.java)
    private val listener = PropertyChangeListener {
        ApplicationManager.getApplication().invokeLater { render() }
    }

    init {
        isOpaque = false
        border = JBUI.Borders.empty(0, 8)
        add(label, BorderLayout.CENTER)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) = UsageDetailsPopup.show(this@UsageWidgetComponent)
        })
        store.addListener(listener)
        render()
    }

    private fun render() {
        val render = WidgetPresenter.render(store.state)
        label.text = render.text
        toolTipText = render.tooltip
    }

    override fun dispose() {
        store.removeListener(listener)
    }
}
```

- [ ] **Step 4: Implement actions and popup**

`OpenCodeUsageWidgetAction.kt`:

```kotlin
package dev.local.opencode.usage.ui

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.actionSystem.ex.CustomComponentAction
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import javax.swing.JComponent

class OpenCodeUsageWidgetAction : AnAction(), CustomComponentAction {
    override fun createCustomComponent(presentation: Presentation, place: String): JComponent {
        val component = UsageWidgetComponent()
        Disposer.register(ApplicationManager.getApplication(), component)
        return component
    }

    override fun actionPerformed(e: AnActionEvent) = Unit

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = true
    }
}
```

`RefreshUsageAction.kt`:

```kotlin
package dev.local.opencode.usage.ui

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import dev.local.opencode.usage.refresh.UsageRefreshService

class RefreshUsageAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
    }
}
```

`UsageDetailsPopup.kt`:

```kotlin
package dev.local.opencode.usage.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import dev.local.opencode.usage.refresh.UsageRefreshService
import dev.local.opencode.usage.settings.OpenCodeConfigurable
import dev.local.opencode.usage.state.UsageStateStore
import java.awt.BorderLayout
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

object UsageDetailsPopup {
    fun show(anchor: JComponent) {
        val state = ApplicationManager.getApplication().getService(UsageStateStore::class.java).state
        val model = DetailsPresenter.from(state)
        val text = buildString {
            append("24h spend: ").append(model.spend).append("<br/>")
            if (model.monthlyUsed != null) append("Monthly used: ").append(model.monthlyUsed).append("<br/>")
            if (model.monthlyLimit != null) append("Monthly limit: ").append(model.monthlyLimit).append("<br/>")
            if (model.resetsAt != null) append("Resets at: ").append(model.resetsAt).append("<br/>")
            if (model.lastUpdated != null) append("Updated: ").append(model.lastUpdated).append("<br/>")
            if (model.error != null) append("<b>").append(model.error).append("</b>")
        }
        val refresh = JButton(if (model.canRetry) "Retry" else "Refresh")
        refresh.addActionListener {
            ApplicationManager.getApplication().getService(UsageRefreshService::class.java).refresh()
        }
        val settings = JButton("Settings")
        settings.addActionListener {
            ShowSettingsUtil.getInstance().showSettingsDialog(null, OpenCodeConfigurable::class.java)
        }
        val buttons = JPanel(FlowLayout(FlowLayout.RIGHT)).apply {
            add(refresh)
            add(settings)
        }
        val panel = JPanel(BorderLayout(0, 8)).apply {
            border = JBUI.Borders.empty(12)
            add(JBLabel("<html>$text</html>"), BorderLayout.CENTER)
            add(buttons, BorderLayout.SOUTH)
        }
        JBPopupFactory.getInstance()
            .createComponentPopupBuilder(panel, null)
            .setTitle("OpenCode Usage")
            .setResizable(false)
            .createPopup()
            .showUnderneathOf(anchor)
    }
}
```

- [ ] **Step 5: Register actions in plugin.xml**

Add after `<extensions>`:

```xml
<actions>
    <action
        id="OpenCode.UsageWidget"
        class="dev.local.opencode.usage.ui.OpenCodeUsageWidgetAction"
        text="OpenCode Usage"
        description="OpenCode 24-hour spend and monthly limit">
        <add-to-group group-id="MainToolbarRight" anchor="last"/>
    </action>
    <action
        id="OpenCode.Refresh"
        class="dev.local.opencode.usage.ui.RefreshUsageAction"
        text="Refresh OpenCode Usage"
        description="Refresh OpenCode usage data"
        icon="AllIcons.Actions.Refresh">
        <add-to-group group-id="MainToolbarRight" anchor="last"/>
    </action>
</actions>
```

- [ ] **Step 6: Run UI tests**

Run: `./gradlew test --tests "dev.local.opencode.usage.ui.*"`
Expected: PASS. Sandbox verification runs in Task 9 after `UsageRefreshService` is registered.

- [ ] **Step 7: Commit**

```bash
git add src/main/kotlin/dev/local/opencode/usage/ui src/test/kotlin/dev/local/opencode/usage/ui/UsageWidgetComponentTest.kt src/main/resources/META-INF/plugin.xml
git commit -m "feat: add Main Toolbar usage widget and popup"
```

### Task 9: Platform adapters, service wiring and integration test

**Maps to:** `tasks.md` 5.4, 6.1.

**Files:**
- Create: `src/main/kotlin/dev/local/opencode/usage/refresh/AlarmRefreshScheduler.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/refresh/PlatformRefreshRunner.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/refresh/UsageRefreshService.kt`
- Create: `src/main/kotlin/dev/local/opencode/usage/OpenCodeStartupActivity.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/testutil/DirectRefreshRunner.kt`
- Create: `src/test/kotlin/dev/local/opencode/usage/PluginIntegrationTest.kt`
- Modify: `src/main/resources/META-INF/plugin.xml`

**Interfaces:**
- Consumes: `UsageRefreshEngine`, `HttpOpenCodeApi`, `PasswordSafeTokenStore`, `OpenCodeSettings`, `UsageStateStore`.
- Produces: application service `UsageRefreshService` (`start()`, `refresh()`, `dispose()`), startup activity, `AlarmRefreshScheduler`, `PlatformRefreshRunner`.

- [ ] **Step 1: Write failing integration test**

`DirectRefreshRunner.kt`:

```kotlin
package dev.local.opencode.usage.testutil

import dev.local.opencode.usage.refresh.RefreshRunner

class DirectRefreshRunner : RefreshRunner {
    override fun run(task: () -> Unit) = task()
}
```

`PluginIntegrationTest.kt`:

```kotlin
package dev.local.opencode.usage

import com.sun.net.httpserver.HttpServer
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.refresh.UsageRefreshEngine
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.state.UsageStateStore
import dev.local.opencode.usage.state.UsageWidgetState
import dev.local.opencode.usage.testutil.DirectRefreshRunner
import dev.local.opencode.usage.testutil.FakeRefreshScheduler
import dev.local.opencode.usage.testutil.FakeTokenStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class PluginIntegrationTest {
    @Test
    fun `engine loads both endpoints`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/console/api/usage/summary") { exchange ->
            val body = """{"totalCostMicroCents":"119049775"}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/console/api/go/status") { exchange ->
            val body = """{"access":{"meters":{"month":{"limitMicroCents":"6000000000","usedMicroCents":"625422489"}}}}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val stateStore = UsageStateStore()
            val engine = UsageRefreshEngine(
                api = HttpOpenCodeApi(baseUrl = "http://127.0.0.1:${server.address.port}/console/api"),
                tokenStore = FakeTokenStore("token"),
                settings = OpenCodeSettings(),
                stateStore = stateStore,
                scheduler = FakeRefreshScheduler(),
                runner = DirectRefreshRunner(),
                clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC)
            )
            engine.refresh()
            val state = stateStore.state as UsageWidgetState.Ready
            assertEquals("$1.19 · 10.4%", state.snapshot.widgetText)
        } finally {
            server.stop(0)
        }
    }
}
```

- [ ] **Step 2: Run test and verify failure**

Run: `./gradlew test --tests "dev.local.opencode.usage.PluginIntegrationTest"`
Expected: compilation failure because `AlarmRefreshScheduler`/`PlatformRefreshRunner`/`UsageRefreshService` do not exist (or the test compiles only after they exist).

- [ ] **Step 3: Implement platform adapters**

`AlarmRefreshScheduler.kt`:

```kotlin
package dev.local.opencode.usage.refresh

import com.intellij.openapi.Disposable
import com.intellij.util.Alarm

class AlarmRefreshScheduler(parent: Disposable) : RefreshScheduler, Disposable {
    private val alarm = Alarm(Alarm.ThreadToUse.POOLED_THREAD, parent)

    override fun schedule(delayMillis: Long, task: () -> Unit) {
        alarm.cancelAllRequests()
        alarm.addRequest({ task() }, delayMillis)
    }

    override fun cancel() = alarm.cancelAllRequests()
    override fun dispose() = cancel()
}
```

`PlatformRefreshRunner.kt`:

```kotlin
package dev.local.opencode.usage.refresh

import com.intellij.openapi.application.ApplicationManager

class PlatformRefreshRunner : RefreshRunner {
    override fun run(task: () -> Unit) {
        ApplicationManager.getApplication().executeOnPooledThread(task)
    }
}
```

`UsageRefreshService.kt`:

```kotlin
package dev.local.opencode.usage.refresh

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import dev.local.opencode.usage.api.HttpOpenCodeApi
import dev.local.opencode.usage.settings.OpenCodeSettings
import dev.local.opencode.usage.settings.PasswordSafeTokenStore
import dev.local.opencode.usage.state.UsageStateStore

class UsageRefreshService : Disposable {
    private val disposable = Disposer.newDisposable("OpenCodeUsageRefresh")
    private var engine: UsageRefreshEngine? = null

    private fun engine(): UsageRefreshEngine {
        engine?.let { return it }
        val created = UsageRefreshEngine(
            api = HttpOpenCodeApi(),
            tokenStore = PasswordSafeTokenStore(),
            settings = OpenCodeSettings.getInstance(),
            stateStore = ApplicationManager.getApplication().getService(UsageStateStore::class.java),
            scheduler = AlarmRefreshScheduler(disposable),
            runner = PlatformRefreshRunner()
        )
        engine = created
        return created
    }

    fun start() = engine().start()
    fun refresh() = engine().refresh()

    override fun dispose() {
        engine?.close()
        Disposer.dispose(disposable)
    }
}
```

`OpenCodeStartupActivity.kt`:

```kotlin
package dev.local.opencode.usage

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity
import dev.local.opencode.usage.refresh.UsageRefreshService

class OpenCodeStartupActivity : StartupActivity {
    override fun runActivity(project: Project) {
        ApplicationManager.getApplication().getService(UsageRefreshService::class.java).start()
    }
}
```

- [ ] **Step 4: Register services and startup activity**

`UsageStateStore` уже добавлен в Task 4, а `applicationConfigurable` — в Task 7; не дублируйте эти теги. Итоговый блок `plugin.xml` для полноты:

```xml
<extensions defaultExtensionNs="com.intellij">
    <applicationService serviceImplementation="dev.local.opencode.usage.state.UsageStateStore"/>
    <applicationService serviceImplementation="dev.local.opencode.usage.settings.OpenCodeSettings"/>
    <applicationService serviceImplementation="dev.local.opencode.usage.refresh.UsageRefreshService"/>
    <applicationConfigurable
        id="dev.local.opencode.usage.settings"
        displayName="OpenCode"
        instance="dev.local.opencode.usage.settings.OpenCodeConfigurable"/>
    <startupActivity implementation="dev.local.opencode.usage.OpenCodeStartupActivity"/>
</extensions>
```

- [ ] **Step 5: Run all tests and sandbox**

Run:

```bash
./gradlew test
./gradlew runIde
```

Expected: all tests PASS; sandbox WebStorm starts with the widget. With no token the widget shows `Set token`; the refresh action runs without crashing.

- [ ] **Step 6: Commit**

```bash
git add src/main/kotlin/dev/local/opencode/usage/refresh src/main/kotlin/dev/local/opencode/usage/OpenCodeStartupActivity.kt src/test/kotlin/dev/local/opencode/usage/PluginIntegrationTest.kt src/test/kotlin/dev/local/opencode/usage/testutil/DirectRefreshRunner.kt src/main/resources/META-INF/plugin.xml
git commit -m "feat: wire refresh service and startup activity"
```

### Task 10: Live verification, documentation, security review and archive

**Maps to:** `tasks.md` 6.2–6.4 and workflow follow-up.

**Files:**
- Create: `openspec/changes/add-main-toolbar-usage-widget/verification.md`
- Modify: `README.md`
- Modify: `CLAUDE.md`

- [ ] **Step 1: Build the distributable**

Run:

```bash
./gradlew buildPlugin
ls -la build/distributions
```

Expected: an archive such as `opencode-intellij-widget-0.1.0.zip`.

- [ ] **Step 2: Run live checks in sandbox WebStorm**

Run:

```bash
./gradlew runIde
```

In the sandbox IDE:

1. Open Settings → Tools → OpenCode, enter a real token, set interval to 10, click Check token, then Apply.
2. Verify the widget shows the actual values in the format `$X.XX · Y.Y%`.
3. Click the widget and verify the popup contains spend, monthly used/limit, reset time, last updated, Refresh and Settings.
4. Set interval to 1 minute, wait, verify auto-refresh updates the last updated time, then restore 10.
5. Use the refresh action and verify it updates.
6. Enter an invalid token and verify the error is shown without leaking the token; restore the valid token.
7. Clear the token and verify the `Set token` state.
8. Restart the sandbox IDE and verify the token persists in PasswordSafe and refresh runs on startup.

- [ ] **Step 3: Record verification.md**

Create `openspec/changes/add-main-toolbar-usage-widget/verification.md`:

```markdown
# Verification

Date: 2026-12-07
Platform: WebStorm 2026.3.0.1 (263.7307.348)

## Automated checks

- `./gradlew test` — all tests passed.
- `./gradlew buildPlugin` — archive produced in `build/distributions`.
- `openspec validate --all --strict` — passed.

## Live checks

- [ ] Widget displays `$X.XX · Y.Y%` — command, output, date.
- [ ] Details popup — command, output, date.
- [ ] Auto-refresh and manual refresh — command, output, date.
- [ ] Invalid token error without token leakage — command, output, date.
- [ ] No-token state — command, output, date.
- [ ] Token persists after restart — command, output, date.
```

Fill each item with the command, observed output and date. Do not paste the token.

- [ ] **Step 4: Update documentation**

`README.md` must document:

- what the plugin shows and where;
- build, test, single-test and run commands;
- that the token is stored in PasswordSafe and never committed;
- current limitations: no Tool Window, no notifications, WebStorm 2026.3 only.

`CLAUDE.md` must update the project state, build/test commands, and the fact that the plugin now exists.

- [ ] **Step 5: Run final validation and security review**

Run:

```bash
./gradlew test
./gradlew buildPlugin
openspec validate --all --strict
```

Then run `/security-review` on the diff. Fix findings or explicitly accept them in the PR description, as required by the project process. Check that `CLAUDE.md`, `README.md` and specs match the code.

- [ ] **Step 6: Commit and archive**

```bash
git add openspec/changes/add-main-toolbar-usage-widget/verification.md README.md CLAUDE.md
git commit -m "docs: record verification and update project docs"
```

Archive the change in the same branch:

```text
/openspec-archive-change
```

Verify the archive updated `openspec/specs/` and run `openspec validate --all --strict` again. Commit the archive result on the same branch:

```bash
git add openspec/specs openspec/changes
git commit -m "chore: archive add-main-toolbar-usage-widget"
```

Create a PR only on explicit user request.

## Traceability

| Capability | Plan tasks | Main scenarios |
|---|---|---|
| `opencode-account-data` | 2, 3, 4, 9, 10 | `Usage summary request`, `Monthly limit request`, `Convert micro-cents to USD`, `Calculate monthly percentage`, `Unauthorized response`, `Token absent from diagnostics` |
| `toolbar-usage-widget` | 4, 5, 8, 9, 10 | `Successful data display`, `Loading state`, `No-token state`, `Error with cached data`, `Popup contents`, `Scheduled refresh`, `Manual refresh` |
| `plugin-settings` | 6, 7, 9, 10 | `Save token`, `Remove token`, `Token survives restart`, `Default interval`, `Valid interval`, `Valid token`, `Invalid token` |

## Self-review notes

- Все 40 сценариев из трёх delta-спек присутствуют в `tasks.md`; каждая задача `tasks.md` ссылается на сценарии. Проверено скриптом; при изменении спек повторить проверку.
- В плане нет `TBD`/`TODO`; версии зафиксированы, fallback на локальную WebStorm описан явно.
- Имена и сигнатуры согласованы: `UsageRefreshEngine` использует `close()` (`AutoCloseable`), `UsageRefreshService.dispose()` вызывает `engine.close()`; `FakeOpenCodeApi` содержит `validate`.
- Если `TestFrameworkType.Platform.JUnit5` недоступен в выбранной версии Gradle-плагина, использовать `TestFrameworkType.Platform` и JUnit 4 только для платформенных тестов, оставив JUnit 5 для чистых тестов; зафиксировать выбор в commit message.
- Если `com.google.gson` не виден на compile classpath, добавить `compileOnly("com.google.code.gson:gson:2.11.0")` и проверить загрузку плагина в sandbox; не добавлять вторую копию Gson в runtime без необходимости.
- Если `MainToolbar` в WebStorm 2026.3 не рендерит `CustomComponentAction`, fallback — обычное действие, открывающее popup; зафиксировать отклонение в design и PR.

## Execution adjustments (during apply)

- Task 6 выполняется раньше Task 5: `UsageRefreshEngine` использует `TokenStore` и `OpenCodeSettings`, создаваемые в Task 6. Тесты Task 5 переиспользуют `FakeOpenCodeApi` и `FakeTokenStore` из Task 6.
- Конструкторы без аргументов `SettingsController()` и `OpenCodeConfigurable()` отложены до Task 9: им нужен `UsageRefreshService`. В Task 6/7 реализуются только первичные конструкторы.
- Регистрация `applicationConfigurable` отложена до Task 9 по той же причине.
- `tasks.md` 3.2 (атомарное объединение и последний снимок) реализуется в Task 5.
- Task 9 (platform wiring) выполняется раньше Task 8: действия и popup Task 8 зависят от `UsageRefreshService`. Sandbox-проверка Task 9 переносится в Task 10.
- Task 9 добавляет отложенные конструкторы `SettingsController()` и `OpenCodeConfigurable()` и регистрирует `applicationConfigurable`.
- Task 8 тестирует `UsageWidgetComponent` в plain JUnit 5 с внедряемым `UsageStateStore`, потому что `BasePlatformTestCase` недоступен в текущем `TestFrameworkType.JUnit5`.
- В WebStorm 2026.3 new UI группы `MainToolbar` нет: зарегистрированы `MainToolbarNewUI` и её секции `MainToolbarLeft/Center/Right`. Оба действия добавлены в `MainToolbarRight`; regression-тест `PluginXmlTest` фиксирует group id.
- Фрагмент Task 8 для `UsageWidgetComponent.render()` в плане опускал визуальный признак ошибки. Реализация дополнительно задаёт `label.icon = AllIcons.General.Warning`, когда `WidgetRender.isError`, и очищает иконку в остальных состояниях, чтобы сценарий `Error with cached data` показывал кэшированное значение именно с индикатором ошибки. Это покрыто `UsageWidgetComponentTest`.
- `UsageRefreshEngine.refresh()` теперь коалесцирует вызов, пришедший во время уже выполняющегося запроса, ровно в одно последующее обновление через `pendingRefresh`; `close()` сбрасывает этот флаг. Благодаря этому Apply в настройках во время идущего refresh не теряется и новый токен запрашивается сразу после завершения текущего запроса, при этом параллельный запрос не запускается.
- Live-баг: после старта IDE виджет оставался в `NoToken` до ручного Refresh. Причина — единственный автоматический триггер (project-scoped startup activity) мог выполниться до доступности токена, а ветка `NoToken` не перевзводила планировщик; виджет при первом показе refresh не инициировал. Исправлено: `UsageWidgetComponent` при первом показе в `NoToken` вызывает `UsageRefreshService.refresh()`, а `UsageRefreshEngine` планирует следующий refresh и при `NoToken`. Покрыто тестами `UsageWidgetComponentTest` и `UsageRefreshEngineTest`.
