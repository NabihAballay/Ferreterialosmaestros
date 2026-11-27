# Ferretería Los Maestros

## Requisitos

- Docker Desktop con Docker Compose v2
- Java 25 (LTS) y Maven 3.6 o superior
- Node.js 18 o superior y npm

## Levantar el proyecto desde cero

### 1. Iniciar PostgreSQL

Desde la raíz del proyecto:

```bash
docker compose up -d postgres
docker compose ps
```

### 2. Iniciar la API

```bash
cd backend
mvn spring-boot:run
```


### 3. Iniciar el frontend

En otra terminal, desde la raíz:

```powershell
Copy-Item frontend\.env.example frontend\.env
cd frontend
npm install
npm run dev
```

Vite carga `frontend/.env` automáticamente. Para detener PostgreSQL:

```bash
docker compose down
```

## URLs locales

| Servicio | URL |
|---|---|
| Tienda frontend | <http://localhost:5173> |
| API REST | <http://localhost:8080/api> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| PostgreSQL | `localhost:5432` |


## Cuentas

El seed crea estas cuentas para uso local:

- ADMIN: `admin@ferreteria.local` / `Admin123!`
- CLIENTE: `cliente@ferreteria.local` / `Cliente123!`

## Pruebas

```bash
cd backend
mvn test
```

```bash
cd frontend
npm run test:run
```
