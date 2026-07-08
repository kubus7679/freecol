# FreeCol — Agent Guide

## Build

- **Java 11 + Ant** (no Maven/Gradle). Dependencies are in `jars/`.
- `ant` — default target `package`, produces `FreeCol.jar`.
- Entrypoint: `net.sf.freecol.FreeCol` (`src/net/sf/freecol/FreeCol.java:115`).
- `ant run` — runs the game (calls `package` first, needs display).
- `ant prepare-commit` — `clean → package → validate → testall` (use before committing).

## Tests

- JUnit 3 (`test/lib/junit.jar`). Test classes extend `junit.framework.TestCase`.
- `ant testall` — full suite (forks JVM, 256M max, headless). CI runs this.
- `ant testci` — same suite, brief output, fails on errors (used by Travis).
- Single test: `ant -lib test/lib/junit.jar -Dtest=<SimpleName> test`  
  (omit `net.sf.freecol` prefix — e.g. `-Dtest=AllTests`). Ant 1.7+ required.
- Locale forced to `Locale.US` by `AllTests.java` wrapper.
- Test source mirrors main: `test/src/net/sf/freecol/{client,common,server,util}/`.

## Architecture

- `src/net/sf/freecol/`: `client/`, `common/`, `server/`, `metaserver/`, `tools/`.
- `data/rules/` — game rule sets (`freecol/`, `classic/`, `testing/`), validated against `schema/specification-schema.xsd`.
- `data/strings/` — translation files (managed via translatewiki).
- Version constant in `FreeCol.java:FREECOL_VERSION` (currently `"1.2.0+git"`).

## Useful targets

| Command | Purpose |
|---|---|
| `ant validate` | Validate rule XML against schema |
| `ant javadoc` | Generate Javadoc |
| `ant translation-report -DlocaleKey=<code>` | Report on translations |
| `ant clean` | Remove build artifacts |
| `ant distclean` | Clean + remove `dist/` |
| `ant nightly-release` | Produce nightly distribution in `dist/releases/` |

## Notes

- All sources UTF-8, `-Xlint:unchecked` and `-Xlint:deprecation` enabled at compile.
- Tests require `java.awt.headless=true` (set automatically via build.xml).
- `freecol.iml` at root for IntelliJ; Eclipse `.classpath`/`.project` in `.gitignore`.
