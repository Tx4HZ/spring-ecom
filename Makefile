.PHONY: dev-up dev-down build-auth build-gateway build-all logs-auth logs-gateway

# Поднять весь стек
dev-up:
	docker-compose up --build -d

# Остановить стек
dev-down:
	docker-compose down

# Собрать только auth-service
build-auth:
	cd services/auth-service && mvn clean package -DskipTests

# Собрать только api-gateway
build-gateway:
	cd services/api-gateway && mvn clean package -DskipTests

# Собрать все микросервисы
build-all:
	cd services/auth-service && mvn clean package -DskipTests
	cd services/api-gateway && mvn clean package -DskipTests

# Просмотреть логи
logs-auth:
	docker logs -f auth-service

logs-gateway:
	docker logs -f api-gateway
