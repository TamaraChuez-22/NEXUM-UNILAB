# NEXUM UNILAB

Sistema web para gestionar reservas y préstamos de equipos tecnológicos de laboratorio.

## Tecnologías

- Frontend: React 19, TypeScript, Vite, React Router y CSS Modules.
- Backend: Java 21, Spring Boot 4.2.0 y Maven.
- Base de datos: PostgreSQL.

## Funcionalidades

- Autenticación y control de acceso por roles: SOLICITANTE y LABORATORISTA.
- Catálogo de equipos tecnológicos.
- Creación, consulta y cancelación de solicitudes.
- Aprobación y rechazo de solicitudes.
- Registro de entrega y devolución de equipos.

## Ejecución

Requisitos: Node.js, npm, Java 21 y PostgreSQL configurado.

Frontend, desde la raíz:

    npm ci
    npm run dev

Backend, desde la carpeta backend:

    .\mvnw.cmd spring-boot:run

El frontend utiliza el proxy de Vite para enviar las peticiones /api al backend en localhost:8080.

## Verificación

Frontend:

    npm run lint
    npx tsc --noEmit
    npm run build

Backend, desde backend:

    .\mvnw.cmd test

## Seguridad

La identidad y los permisos se gestionan en el servidor. No se habilita el registro público. No deben versionarse credenciales ni secretos.

Proyecto académico — UPSE.
