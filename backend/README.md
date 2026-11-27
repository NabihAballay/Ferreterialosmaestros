# Backend — Ferretería Los Maestros

Backend REST con Spring Boot 3, Java 25, Maven y PostgreSQL.

## Requisitos

- Java 25 (LTS)
- Maven 3.6 o superior
- PostgreSQL 14 o superior

## Preparar la base de datos

Crea una base de datos vacía:

```sql
CREATE DATABASE ferreteria_los_maestros;
```


## Ejecutar

Desde esta carpeta:

```bash
mvn spring-boot:run
```


Credenciales demo locales (cámbialas mediante variables de entorno antes de
compartir o desplegar el proyecto):

- ADMIN: `admin@ferreteria.local` / `Admin123!`
- CLIENTE: `cliente@ferreteria.local` / `Cliente123!`

## Verificar

```bash
mvn test
mvn package
```

