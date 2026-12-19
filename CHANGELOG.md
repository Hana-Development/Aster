# Changelog

All notable changes to Aster will be documented in this file.

## [Unreleased]

### Added
- `Scheduler.execute(Runnable)`: runs the task immediately when already on the scheduler's thread, otherwise schedules it.

## [1.1.0] - 2026-12-18

### Added
- Support for `@Inject` on `static` fields in scanned plugin classes (including Lombok `@UtilityClass`), automatically filled on container start and cleared on stop.
- `Aster.inject(Class<?>)` and `ComponentContainer.injectStaticFields(Class<?>)` for manual static field injection.

### Fixed
- Keep the plugin's `ComponentContainer` registered while plugin disable hooks run.
- Skip constructor bytecode weaving in the Gradle plugin for classes that only declare `static` `@Inject` fields.

## [1.0.0] - 2026-12-16

### Added
- Initial release of Aster (`aster-core`, framework modules, Paper plugin, and `org.hanayori.aster` Gradle plugin).
