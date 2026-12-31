# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [4.1.0] - 2026-12-31

### Fixed

- `ReactivePagingSupport`: an invalid `?sort=` left the PageHelper page on the pooled thread, so the next unrelated MyBatis query there was paginated by mistake. The sort is now checked first, and the client gets HTTP 400 instead of 500.
- `easy-paging.default-page-size` now applies to `Pageable` parameters. Before, a request without `?size=` always got 20. A default set through `spring.data.web.pageable.default-page-size` or your own customizer still wins.
- WebFlux: `Pageable` parameters now follow `easy-paging.default-page-size`, `max-page-size` (the limit was 2000 before) and `one-indexed-pages`. With `one-indexed-pages`, `R2dbcOffsetPagingSupport` and `ReactivePagingSupport` also return 1-based page numbers.
- `PageResponseFactory` now receives the size and page number that were queried, not the values the client asked for. The page number stays 0-based.
- Keyset endpoints ignore an unknown `?direction=` value instead of returning 500. The docs no longer say that `?direction=ASC` changes the sort order.
- `?direction=BACKWARD` without a cursor, or with an invalid one, now reaches the mapper as `FORWARD`, as documented. It used to select the backward query with empty keys.
- `R2dbcKeysetSupport` returns the first page for a cursor that lacks a key or has a value of the wrong type, instead of failing. It accepts epoch milliseconds for `Instant` keys.
- The reactive auto-configuration only runs in WebFlux applications. An app without spring-webflux, or without a `CursorCodec` bean, failed to start.
- `totalPages` is `-1` when the count query is skipped (`count = false`), as documented. It was `1`.

## [4.0.0] - 2026-05-23

**Renumbering of `0.5.0`** per the new [Spring-major-aligned versioning policy](https://github.com/devslab-kr/.github/blob/main/.github/VERSIONING.md). No API, behaviour, or dependency changes — the major number is bumped from `0.5` to `4.0` to match the Spring Boot major (Spring Boot 4) this line targets. The published JAR bytes are identical to `0.5.0` apart from the version coordinate in the POM.

Going forward, all Spring Boot 4 releases of this starter ship on the `4.x.y` line. The Spring Boot 3 line is renumbered to `3.x.y` in the same wave (`0.4.0` → `3.0.0`). The previous `0.4.0` / `0.5.0` artifacts remain on Maven Central as historical references.

The renumber is motivated by [devslab-examples PR #50](https://github.com/devslab-kr/devslab-examples/pull/50), where Dependabot's standard `semver-major` ignore failed to hold the SB3 demos at `0.4.x` (because `0.4 → 0.5` reads as a minor bump even though it's the SB3 → SB4 line jump in this repo). Aligning library majors with Spring Boot majors makes that ignore rule do the right thing automatically.

### Upgrading from `0.5.0`

```diff
- implementation("kr.devslab:easy-paging-spring-boot-starter:0.5.0")
+ implementation("kr.devslab:easy-paging-spring-boot-starter:4.0.0")
- implementation("kr.devslab:easy-paging-spring-boot-starter-reactive:0.5.0")
+ implementation("kr.devslab:easy-paging-spring-boot-starter-reactive:4.0.0")
```

No other changes. Same Spring Boot 4 baseline, same MyBatis 4.0.1 / PageHelper 4.0.0, same APIs.

## [0.5.0] - 2026-05-23

**Spring Boot 4 release line.** First cut of the `0.5.x` line targeting Spring Boot 4 / Spring Framework 7 / Jackson 3. The `0.4.x` branch continues as the Spring Boot 3.3–3.5 maintenance line and still receives security patches.

### Changed

- **Spring Boot baseline raised to 4.0+** (built/tested against `4.0.6`). Pulls in Spring Framework 7, Jakarta EE 11, Jackson 3, and Servlet 6.1.
- **PageHelper bumped** `2.1.1` → `4.0.0` (its first SB4-compatible release), which transitively brings `mybatis-spring-boot-starter` `3.0.4` → `4.0.1`. The starter now also pins `4.0.1` directly for conflict-resolution stability.
- **`spring-boot-starter-aop` renamed to `spring-boot-starter-aspectj`** in SB4. Same artifact contents, new ID — followed.
- **`io.spring.dependency-management` bumped** `1.1.6` → `1.1.7` (the SB4-compatible plugin release).
- **`@Nullable` annotation source switched** from `org.springframework.lang.Nullable` (deprecated in Spring 7) to `org.jspecify.annotations.Nullable`. Pulled in transitively via `spring-core 7.x`.
- **Jackson 2 → 3 migration** in main + test code:
    - imports moved from `com.fasterxml.jackson.*` to `tools.jackson.*`
    - `JsonProcessingException` → `JacksonException` (Jackson 3 base type)
    - removed explicit `JavaTimeModule` registration — Jackson 3 ships Java 8 date/time integrated by default
- **Starter now auto-registers `PageableHandlerMethodArgumentResolver` + `SortHandlerMethodArgumentResolver`** for servlet MVC, and the reactive equivalents for WebFlux. SB4 dropped the auto-config that previously did this for MVC, and WebFlux never had one — so apps no longer need a per-app `WebMvcConfigurer` / `WebFluxConfigurer` to use `Pageable pageable` controller parameters. Existing `PageableHandlerMethodArgumentResolverCustomizer` beans (e.g. `easy-paging.one-indexed-pages=true`) are still applied to the starter-registered resolvers.

### Migration notes

If you are coming from `0.4.x` (Spring Boot 3.3–3.5):

- Bump Spring Boot to 4.x + this starter to `0.5.x` together.
- Bump the dependency-management plugin to `1.1.7`.
- Bump Gradle wrapper to **8.14+** (the SB4 plugin refuses older Gradle).
- If your tests use `@AutoConfigureMockMvc` or `@AutoConfigureWebTestClient`, the imports moved to dedicated `spring-boot-starter-{webmvc,webflux}-test` modules (must be declared explicitly now).
- If your tests use Testcontainers, 2.x renamed module artifacts (`postgresql` → `testcontainers-postgresql`, etc.), moved `*Container` classes out of `org.testcontainers.containers.*` into dedicated per-module packages, and dropped the self-typed generic on `PostgreSQLContainer<SELF>` / `MySQLContainer<SELF>`.

If you are staying on Spring Boot 3.3–3.5, use the [`0.4.x` maintenance branch](https://github.com/devslab-kr/easy-paging-spring-boot-starter/tree/0.4.x) — same API, certified against the SB3 BOM.

### Demos

Four new SB4 demos added in [devslab-examples](https://github.com/devslab-kr/devslab-examples): `easy-paging-sb4-demo`, `easy-paging-sb4-keyset-demo`, `easy-paging-sb4-postgres-demo`, `easy-paging-sb4-reactive-demo`. The original 4 SB3 demos remain and pin against `0.4.0`.

## [0.4.0] - 2026-05-20

### Added
- **Dialect-compat test layer** — new `testDialect` Gradle task runs the
  `@Tag("dialect-compat")` tests against real PostgreSQL + MySQL via
  Testcontainers, in addition to the existing fast H2 path. Catches the
  PageHelper dialect-rewriting paths and R2DBC type-binding behavior
  that H2 doesn't exercise (the same class of issue that surfaced
  during reactive module development). Tagged so the day-to-day
  `./gradlew test` stays under 30s; CI runs both as parallel jobs.
- **New optional artifact `easy-paging-spring-boot-starter-reactive`** —
  native R2DBC + WebFlux support, intended for projects on Spring Data
  R2DBC. Existing MyBatis users add nothing; the new starter is purely
  additive. Three pieces ship:
  - `R2dbcOffsetPagingSupport.paginate(template, entity, criteria,
    pageable)` — runs the page-rows query and the count query in
    parallel via `Mono.zip` and produces the same `PageResponse`
    envelope as the MyBatis side.
  - `R2dbcKeysetSupport.paginate(template, entity, baseFilter, keys,
    request, keyExtractor, codec)` — keyset/cursor pagination on
    R2DBC. Builds the lexicographic `WHERE` clause, flips `ORDER BY`
    for backward scans, runs the `size + 1` query, and assembles a
    `KeysetPage`. Built-in type coercion for `Instant`,
    `LocalDateTime`, `OffsetDateTime`, `LocalDate`, `UUID`, primitive
    wrappers, and `String` cursor values.
  - `ReactiveKeysetRequestArgumentResolver` — WebFlux counterpart of
    the servlet `KeysetRequestArgumentResolver`. Auto-registered when
    WebFlux is on the classpath; consumers declare `KeysetRequest`
    parameters on WebFlux handlers without manual wiring.
- `PageResponse.of(rows, pageable, total)` — new core factory for the
  "known total" case (the typical R2DBC pattern). Complements the
  existing `PageResponse.from(list, pageable)` which infers the total
  from a PageHelper-wrapped list. Rejects negative totals to surface
  the "did you mean `from()`?" case loudly.

### Changed
- **Gradle build migrated to multi-module structure.** Source files
  moved from `src/` to `core/src/` (no code changes; rename detection
  preserves history). The published artifact coordinates are
  byte-identical (`kr.devslab:easy-paging-spring-boot-starter`); the
  on-disk jar filename and POM `artifactId` are both pinned explicitly
  via `base.archivesName` and `mavenPublishing.coordinates(...)`. The
  new `reactive/` subproject lives alongside `core/` and publishes
  separately as `kr.devslab:easy-paging-spring-boot-starter-reactive`.
- CI / release workflow paths updated for the new layout: jacoco
  coverage report now resolves under `core/build/...`; release asset
  glob now `**/build/libs/*.jar` so future modules' jars attach
  automatically.

### Notes
- Strictly additive for existing v0.3 consumers — adding the
  `easy-paging-spring-boot-starter-reactive` dependency is opt-in and
  the existing `easy-paging-spring-boot-starter` coordinates and
  behavior are unchanged.

## [0.3.0] - 2026-05-18

### Added
- **Keyset reverse direction is now fully wired up.** `KeysetPage.prevCursor`
  is no longer always `null` — it's populated whenever a page that isn't
  the first is returned, encoded with `BACKWARD` direction so the client
  can blindly use `?cursor=prevCursor` to navigate toward newer items.
  The cursor field semantics are **direction-invariant**: `nextCursor`
  always means "load more in display order" (older items when sorted
  DESC by time), `prevCursor` always means "load newer items". The
  client never has to track which way they're currently scanning — the
  cursor token carries the direction and the resolver decodes it.
- `KeysetPage.build` now handles `BACKWARD` scans correctly: it expects
  the mapper to return rows in reverse display order (e.g. `ORDER BY
  time ASC` when the user view is DESC) and reverses them back to
  display order automatically, so the returned `content` list always
  matches what the user expects to see.
- Consumer-side requirement for backward navigation: write a mirror
  `findBefore` mapper query (flip comparisons, flip `ORDER BY`) and
  dispatch on `request.direction()` in the controller. The keyset
  [guide](https://easy-paging.devslab.kr/guides/keyset/#bidirectional-scrolling)
  shows the full pattern.

### Changed
- **Spring Boot baseline bumped from 3.3.5 to 3.5.3.** Both the
  `org.springframework.boot` Gradle plugin and the
  `spring-boot-dependencies` BOM are now pinned to 3.5.3, which is the
  currently OSS-supported line (3.3 and 3.4 reached OSS end-of-life
  before this release). This is an *internal* build baseline change —
  consumers on Spring Boot 3.3+ continue to work because the library
  declares its Spring dependencies via `api(...)` without version
  pinning, so the consumer's BOM wins at resolution time. Anyone on
  3.5+ gets the freshest transitive dependency graph automatically.
- **PageHelper bumped from 2.1.0 to 2.1.1** — picks up MyBatis 3.5.19
  and PageHelper engine 6.1.1 (both patch-level bug fixes upstream).
- **`mybatis-spring-boot-starter:3.0.4` is now an `api` dependency.**
  Previously consumers had to add it themselves because PageHelper
  2.1.x still ships its own transitive `mybatis-spring-boot-starter:2.3.2`
  (Spring Boot 2.7 line) and we relied on the consumer to override it.
  Now the library declares 3.0.4 directly, so Gradle's conflict
  resolution forces the Boot-3-compatible starter onto every consumer's
  classpath automatically. Consumers who need a different MyBatis line
  can exclude the group and declare their own — see the *Installation*
  guide for the exact snippet.
- Docs: `installation` pages updated to reflect both changes (3.5
  baseline, transitive MyBatis starter).

## [0.2.0] - 2026-05-18

### Added
- **`easy-paging.one-indexed-pages` configuration option** (default `false`).
  When `true`, page numbers are 1-based on both incoming requests and
  outgoing responses: `?page=1` is the first page, and the response's
  `page` field starts at `1`. Internally, Spring's
  `PageableHandlerMethodArgumentResolver` is configured with
  `setOneIndexedParameters(true)` (input half) and the aspect shifts the
  response `page` field by `+1` (output half) — both halves are wired by
  the auto-configuration when the property is on. Keyset endpoints are
  unaffected (cursors don't use page numbers).
- `PageResponse.withOneIndexedPages()` — pure transform that shifts the
  `page` field by `+1`. The aspect calls it; manual callers can use it
  too if they construct `PageResponse` directly.
- Docs site: **API (Javadoc)** reference page linking to javadoc.io for
  the auto-mirrored Javadoc, with a quick-reference table of the main
  public types.

### Changed
- Docs: `Sorting & Page Numbering` no longer says "1-based is planned"
  — it documents the new `one-indexed-pages` option.
- Docs: `Configuration` reference adds the new property with the same
  detail level as the other entries.

### Notes
- Backward compatible: default behavior is unchanged (0-based). Existing
  consumers do not need to opt in.

## [0.1.2] - 2026-05-17

### Added
- **Documentation site** at [easy-paging.devslab.kr](https://easy-paging.devslab.kr/),
  built with MkDocs Material. 14 pages in English and Korean covering
  getting-started, feature guides, configuration reference, changelog,
  and contributing. Auto-deployed via GitHub Actions on every push
  to `main`.
- README badges + prominent docs-site link in both languages.

### Changed
- POM `<url>` now points to the docs site (`https://easy-paging.devslab.kr`)
  instead of the GitHub repository. The repo URL remains in `<scm>` and
  `<issueManagement>`. As a result, the "Project" link on Maven Central
  and mvnrepository.com listings will lead first-time visitors to the
  docs site rather than the source code.

### Notes
- No functional changes to the library itself — this release is
  documentation-only. Consumers do not need to upgrade unless they want
  the new docs link in their dependency tooling.

## [0.1.1] - 2026-05-14

### Added
- HTTP 400 response for SQL-injection-like sort parameters
  (`?sort=name;DROP TABLE`). The aspect now wraps `IllegalArgumentException`
  from `SortConverter` in a `ResponseStatusException(BAD_REQUEST)` so clients
  get a proper status instead of a generic 500.
- JaCoCo coverage reporting (`./gradlew jacocoTestReport`) with XML + HTML
  output. Wired into CI and uploaded to Codecov on every push to `main`.
- Coverage badge + CI badge in both READMEs.
- New integration tests:
  - `AutoPaginateWebMvcIntegrationTest` — exercises the aspect through the
    full Spring MVC stack (5 scenarios: happy path, multi-column sort,
    injection rejection, ThreadLocal cleanup after error, oversize clamping).
  - `PageResponseFactoryIntegrationTest` — verifies that a registered
    `PageResponseFactory` bean replaces the default envelope.

### Changed
- README (English and Korean) clarifies the **0-based** page numbering
  convention and the fact that `mybatis-spring-boot-starter` is **not**
  transitive (consumers add it explicitly, which matches existing
  MyBatis project setups).
- Aspect cleanup is now unified: both `SortConverter` failures and mapper
  exceptions release the PageHelper `ThreadLocal` through a single `finally`
  block.
- Test fixture `data.sql` resets the identity sequence (`TRUNCATE … RESTART
  IDENTITY`) so repeated context starts during a test run see deterministic
  IDs.

### Coverage
- Line: 86 % · Branch: 71 % (43 tests across unit + integration)

## [0.1.0] - 2026-05-12

### Added
- `@AutoPaginate` aspect for offset pagination driven by Spring Data `Pageable`,
  backed by PageHelper. Clamps page size, propagates sort, cleans up the
  PageHelper `ThreadLocal` in `finally`.
- `PageResponse<T>` envelope (Spring Data-shaped, Jackson-friendly).
- `SortConverter` with a strict identifier whitelist (rejects SQL injection via
  the `sort` query parameter).
- `@KeysetPaginate` + `KeysetRequest` argument resolver + `KeysetPage<T>`
  envelope for cursor-based pagination.
- `Cursor` / `CursorCodec` — Base64-URL JSON tokens with optional HMAC-SHA256
  signing, payload size cap, tamper detection.
- `ReactivePagingSupport` for using PageHelper from Reactor code on a
  blocking-IO scheduler.
- `PageResponseFactory` SPI for overriding the default response envelope.
- Spring Boot auto-configuration:
  - `EasyPagingAutoConfiguration` (core)
  - `EasyPagingWebMvcConfiguration` (servlet — argument resolver)
  - `ReactiveEasyPagingAutoConfiguration` (reactor marker)
- Configuration metadata for IDE auto-completion of `easy-paging.*` properties.
- GitHub Actions workflows for CI and Maven Central release.

[Unreleased]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v4.1.0...HEAD
[4.1.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v4.0.0...v4.1.0
[4.0.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/releases/tag/v4.0.0
[0.5.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v0.4.0...v0.5.0
[0.4.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v0.1.2...v0.2.0
[0.1.2]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v0.1.1...v0.1.2
[0.1.1]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/devslab-kr/easy-paging-spring-boot-starter/releases/tag/v0.1.0
