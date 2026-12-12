# QuickVaani — AI-Powered Multilingual Delivery Communication Application
# Cross-platform Makefile (Windows + Linux/macOS)

ifeq ($(OS),Windows_NT)
	MVNW := .\mvnw.cmd
	RM_RF := powershell -NoProfile -Command "Remove-Item -Recurse -Force -ErrorAction SilentlyContinue"
else
	MVNW := ./mvnw
	RM_RF := rm -rf
endif

.PHONY: help setup db-init backend backend-h2 frontend test build build-backend build-frontend clean

help: ## Show all available Makefile commands
	@echo "QuickVaani — Available Make Targets:"
	@echo "  make setup          Install Angular frontend dependencies"
	@echo "  make db-init        Initialize MySQL schema and seed data (requires mysql CLI)"
	@echo "  make backend        Run Spring Boot backend with MySQL (http://localhost:8080)"
	@echo "  make backend-h2     Run Spring Boot backend in zero-config H2 MySQL-mode"
	@echo "  make frontend       Run Angular dev server (http://localhost:4200)"
	@echo "  make test           Run Spring Boot integration & unit tests"
	@echo "  make build          Build both Spring Boot JAR and Angular production bundle"
	@echo "  make clean          Remove generated backend/target and frontend/dist artifacts"

setup: ## Install frontend npm dependencies
	cd frontend && npm install

db-init: ## Apply MySQL schema and seed scripts
	mysql -u root -p < database/schema.sql
	mysql -u root -p < database/seed.sql

backend: ## Start Spring Boot backend connected to MySQL
	cd backend && $(MVNW) spring-boot:run

backend-h2: ## Start Spring Boot backend with embedded H2 (MySQL compatibility mode)
	cd backend && $(MVNW) spring-boot:run "-Dspring-boot.run.profiles=h2"

frontend: ## Start Angular development server
	cd frontend && npm start

test: ## Run backend test suite (8 languages, live re-translation & 3 ConvoZen use cases)
	cd backend && $(MVNW) test

build-backend: ## Package Spring Boot application JAR
	cd backend && $(MVNW) clean package -DskipTests

build-frontend: ## Compile Angular production bundle
	cd frontend && npm run build

build: build-backend build-frontend ## Build full-stack production artifacts

clean: ## Clean build directories
	$(RM_RF) backend/target frontend/dist frontend/.angular
