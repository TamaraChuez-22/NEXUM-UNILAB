<!-- NEXUM UNILAB · README -->

<div align="center">

# ◈ NEXUM UNILAB

### Gestión inteligente de préstamos y reservas de equipos tecnológicos

**Conectamos personas, equipos y laboratorios en un solo lugar.**

<br/>

![React](https://img.shields.io/badge/React-19-149ECA?style=for-the-badge&logo=react&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-6-3178C6?style=for-the-badge&logo=typescript&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)

<br/>

*Proyecto académico · Universidad Estatal Península de Santa Elena (UPSE)*

</div>

---

## 🚀 ¿Qué es NEXUM UNILAB?

NEXUM UNILAB es una aplicación web diseñada para organizar y agilizar la reserva y el préstamo de equipos tecnológicos de laboratorio. Centraliza el proceso en una plataforma donde cada usuario puede gestionar sus solicitudes y el personal del laboratorio puede administrar las entregas y devoluciones.

El objetivo: **menos procesos manuales, más control y una gestión clara de los recursos tecnológicos.**

## ✨ Funcionalidades principales

| Módulo | ¿Qué permite hacer? |
| --- | --- |
| 🔐 **Autenticación** | Iniciar y cerrar sesión con acceso según el rol del usuario. |
| 🧰 **Catálogo** | Consultar los equipos tecnológicos disponibles. |
| 📝 **Solicitudes** | Crear, consultar y cancelar solicitudes de préstamo. |
| ✅ **Aprobaciones** | Revisar solicitudes y aprobarlas o rechazarlas. |
| 📦 **Entregas** | Registrar la entrega de equipos autorizados. |
| ↩️ **Devoluciones** | Registrar la devolución de los equipos prestados. |

## 👥 Roles del sistema

| Rol | Responsabilidades |
| --- | --- |
| **SOLICITANTE** | Consulta el catálogo, crea solicitudes y administra sus propias solicitudes. |
| **LABORATORISTA** | Administra el catálogo y gestiona las solicitudes, aprobaciones, entregas y devoluciones. |

> La identidad del usuario y los permisos se validan en el servidor; las operaciones están restringidas según el rol correspondiente.

## 🛠️ Tecnologías

<div align="center">

| Capa | Tecnologías |
| --- | --- |
| **Frontend** | React 19 · TypeScript · Vite · React Router · CSS Modules |
| **Backend** | Java 21 · Spring Boot · Maven |
| **Base de datos** | PostgreSQL |
| **Calidad** | ESLint · TypeScript · Maven Tests |

</div>

## ⚙️ Puesta en marcha

### Requisitos previos

- Node.js y npm.
- Java 21.
- PostgreSQL instalado y configurado para el proyecto.

### 1. Clonar el repositorio

```bash
git clone https://github.com/TamaraChuez-22/NEXUM-UNILAB.git
cd NEXUM-UNILAB
```

### 2. Iniciar el backend

Desde la carpeta `backend`:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### 3. Iniciar el frontend

Desde la raíz del proyecto, en otra terminal:

```bash
npm ci
npm run dev
```

Vite inicia la aplicación en la dirección local que muestra la terminal. Durante el desarrollo, las peticiones a `/api` se redirigen al backend en `localhost:8080`.

## 🧪 Comprobaciones

Ejecuta estos comandos desde la raíz para verificar el frontend:

```bash
npm run lint
npx tsc --noEmit
npm run build
```

Para ejecutar las pruebas del backend, desde `backend`:

```powershell
.\mvnw.cmd test
```

## 🛡️ Seguridad

- Acceso mediante autenticación y autorización por roles.
- No se habilita el registro público de usuarios.
- Las credenciales y secretos deben mantenerse fuera del repositorio.
- No subir archivos `.env`, contraseñas ni datos sensibles.

---

<div align="center">

## Uso responsable de herramientas de inteligencia artificial

Durante el desarrollo de **NEXUM UNILAB** se utilizaron herramientas de inteligencia artificial, como ChatGPT y Claude, como apoyo para la planificación, consulta de conceptos técnicos, revisión de código, resolución de errores y elaboración de documentación.

Su uso no sustituyó el trabajo del equipo ni la toma de decisiones técnicas. Las sugerencias generadas fueron revisadas y contrastadas por los integrantes mediante el análisis del código, la ejecución de pruebas y la comprobación del funcionamiento de la aplicación.

Esta experiencia complementó los aprendizajes de la **Unidad 5**, especialmente en el diseño e integración de aplicaciones, desarrollo frontend y backend, gestión de bases de datos, autenticación, autorización y aplicación de buenas prácticas de seguridad. Se reconoce la IA como una herramienta de apoyo que requiere criterio, responsabilidad y verificación humana.

### NEXUM UNILAB

**Tecnología al servicio de una mejor gestión.**

Desarrollado como proyecto académico en la **UPSE**.

<sub>© 2026 · NEXUM UNILAB</sub>

</div>
