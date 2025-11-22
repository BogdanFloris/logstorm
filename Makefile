WRAPPER     := ./gradlew
GRADLE_OPTS ?= --enable-native-access=ALL-UNNAMED

.DEFAULT_GOAL := help

.PHONY: help
help:
	@echo "Targets:"
	@echo "  make build           - Gradle build"
	@echo "  make run             - Run app via Gradle wrapper"
	@echo "  make test            - Run tests"
	@echo "  make clean           - Clean build outputs"

.PHONY: build
build:
	GRADLE_OPTS="$(GRADLE_OPTS)" $(WRAPPER) build

.PHONY: run
run:
	GRADLE_OPTS="$(GRADLE_OPTS)" $(WRAPPER) run

.PHONY: test
test:
	GRADLE_OPTS="$(GRADLE_OPTS)" $(WRAPPER) test

.PHONY: clean
clean:
	GRADLE_OPTS="$(GRADLE_OPTS)" $(WRAPPER) clean
