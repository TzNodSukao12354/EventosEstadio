# 🎫 TicketPe — Contexto Completo del Proyecto

## ¿Qué es este proyecto?

**TicketPe es una plataforma peruana de venta de entradas para eventos.**

Es como Ticketmaster, Teleticket o Joinnus, pero construida desde cero como proyecto de un curso de Spring Boot + Angular de 18 semanas.

### Idea principal

Los **organizadores** (productoras, discotecas, iglesias, universidades) publican sus eventos, definen zonas, precios y cupos. Los **compradores** buscan eventos, eligen zona o asiento, pagan y reciben un QR digital. El **personal de puerta** escanea el QR para controlar el acceso.

```
┌─────────────────────────────────────────────────────────────┐
│                     TICKETPE                                │
│                                                             │
│  ┌──────────────┐         ┌──────────────┐                 │
│  │  Web Pública  │         │ Panel Interno │                 │
│  │  (Puerto 4200)│         │  (Puerto 4201)│                 │
│  │              │         │              │                 │
│  │ • Ver eventos │         │ • Dashboard  │                 │
│  │ • Comprar     │         │ • Eventos    │                 │
│  │ • Mis entradas│         │ • Zonas      │                 │
│  │ • Guest OK    │         │ • Scanner QR │                 │
│  └──────┬───────┘         │ • Reportes   │                 │
│         │                 └──────┬───────┘                 │
│         │                        │                         │
│         └────────┬───────────────┘                         │
│                  │                                         │
│         ┌────────▼────────┐                                │
│         │  Backend API     │                                │
│         │  Spring Boot     │                                │
│         │  (Puerto 8080)   │                                │
│         └────────┬────────┘                                │
│                  │                                         │
│         ┌────────▼────────┐                                │
│         │  Base de Datos   │                                │
│         │  MySQL           │                                │
│         │  (Puerto 3306)   │                                │
│         └─────────────────┘                                │
└─────────────────────────────────────────────────────────────┘
```

---

## Roles del sistema

| Rol | Quién es | Dónde entra | Qué hace |
|-----|----------|-------------|----------|
| **ADMIN** | Administrador de la plataforma | Panel interno (4201) | Aprueba organizadores, ve todo, gestiona usuarios |
| **ORGANIZADOR** | Productora, discoteca, iglesia | Panel interno (4201) | Crea eventos, zonas, precios, ve reportes |
| **USER** | Comprador registrado | Web pública (4200) | Compra entradas, ve sus tickets |
| **CONTROL_ACCESO** | Personal de puerta | Panel interno (4201) | Escanea QR, valida entradas |
| **Invitado** | Visitante sin cuenta | Web pública (4200) | Ve eventos, compra sin login (guest checkout) |

---

## Stack tecnológico

| Capa | Tecnología |
|------|-----------|
| **Backend** | Spring Boot 3.2 (Java) |
| **Base de datos** | MySQL 9.7 |
| **Seguridad** | Spring Security + JWT |
| **Frontend** | Angular (TypeScript) |
| **Estilos** | Bootstrap 5 + CSS personalizado |
| **QR** | ZXing (Java) |
| **Correo** | JavaMail (Gmail SMTP) |
| **Scanner QR** | html5-qrcode |

---

## Temario del curso: Semana 1 a Semana 18

### Semana 1: Spring Boot y Starters

**¿Qué se aprende?**
- Qué es Spring Boot y por qué se usa
- Cómo crear un proyecto con Spring Initializr
- Qué son los "starters" (paquetes de librerías)
- El archivo `pom.xml` (lista de dependencias)
- El archivo `Main.java` (punto de entrada)

**¿Qué se hizo en el proyecto?**
- Se creó el proyecto con Spring Initializr
- Se agregaron los starters: Web, Data JPA, Security, Test, Mail
- Se configuró `pom.xml` con todas las dependencias

**Archivos clave:**
- `pom.xml`
- `src/main/java/com/example/demo/Main.java`

---

### Semana 2: Endpoints y Controladores

**¿Qué se aprende?**
- Qué es un endpoint (una dirección donde el frontend pide datos)
- Los métodos HTTP: GET, POST, PUT, DELETE
- Las anotaciones: `@RestController`, `@GetMapping`, `@PostMapping`, etc.
- Los controllers como "meseros" que reciben peticiones

**¿Qué se hizo en el proyecto?**
- `AuthController.java` → Login
- `EventoController.java` → CRUD de eventos
- `EstadioController.java` → CRUD de estadios
- `ZonaController.java` → CRUD de zonas
- `EntradaController.java` → Compra, cancelación, reportar pérdida
- `AsientoController.java` → Mapa de asientos

**Archivos clave:**
- `src/main/java/com/example/demo/controller/`

---

### Semana 3: TDD (Test-Driven Development)

**¿Qué se aprende?**
- Qué es TDD: escribir pruebas ANTES del código
- Los 3 pasos: Red (prueba falla) → Green (código pasa) → Refactor (mejorar)
- Arrange-Act-Assert: preparar, actuar, verificar
- Mockito para simular objetos en pruebas

**¿Qué se hizo en el proyecto?**
- `EntradaServiceTest.java` → 14+ pruebas de compra de entradas
- `EventoServiceTest.java` → Pruebas de eventos
- `EstadioServiceTest.java` → Pruebas de estadios
- `ZonaServiceTest.java` → Pruebas de zonas

**Archivos clave:**
- `src/test/java/com/example/demo/service/`

---

### Semana 4: API REST

**¿Qué se aprende?**
- Qué es REST: reglas para que frontend y backend se comuniquen
- Los 6 principios de REST (cliente-servidor, sin estado, caché, capas, etc.)
- Códigos HTTP: 200 OK, 201 Created, 401 Unauthorized, 404 Not Found, 500 Error
- Cómo funciona una petición completa de frontend a backend

**¿Qué se hizo en el proyecto?**
- Todos los controllers siguen principios RESTful
- API sin estado (stateless) con JWT
- Métodos HTTP estándar para CRUD

**Archivos clave:**
- Todos los controllers de la semana 2

---

### Semana 5: (No documentada)

Posiblemente servicios de negocio o lógica intermedia.

---

### Semana 6: Base de Datos con Spring Data JPA

**¿Qué se aprende?**
- Qué es una base de datos y por qué se usa
- JPA como "traductor" de Java a SQL
- Entidades (models) como planos de tablas
- Repositories como buscadores automáticos
- H2 como base de datos en memoria para desarrollo

**¿Qué se hizo en el proyecto?**
- `Evento.java` → Tabla de eventos
- `Estadio.java` → Tabla de estadios
- `Zona.java` → Tabla de zonas
- `Entrada.java` → Tabla de entradas
- `AsientoEvento.java` → Tabla de asientos
- `DisponibilidadZona.java` → Cupo por zona
- `Usuario.java` → Tabla de usuarios
- Repositories para cada entidad
- Configuración de MySQL en `application.properties`

**Archivos clave:**
- `src/main/java/com/example/demo/model/`
- `src/main/java/com/example/demo/repository/`
- `src/main/resources/application.properties`

---

### Semana 7: (No documentada)

Posiblemente servicios avanzados o integración de componentes.

---

### Semana 8: Spring Security

**¿Qué se aprende?**
- Qué es Spring Security (el "guardia de seguridad" de la aplicación)
- Cómo proteger endpoints
- Qué es CSRF y por qué se desactiva con JWT
- Arquitectura sin estado (stateless)
- Códigos 401 (no autorizado) y 403 (prohibido)

**¿Qué se hizo en el proyecto?**
- `SecurityConfig.java` → Reglas de seguridad
- Endpoints públicos: `/auth/login`, `/eventos`, `/estadios`, `/zonas`
- Endpoints protegidos: `/entradas/**` (requiere login), `/admin/**` (requiere ADMIN)
- `CorsConfig.java` → Permite que Angular hable con Spring Boot

**Archivos clave:**
- `src/main/java/com/example/demo/config/SecurityConfig.java`
- `src/main/java/com/example/demo/config/CorsConfig.java`

---

### Semana 9: Autenticación con JWT

**¿Qué se aprende?**
- Qué es JWT: un "pase de acceso digital"
- Las 3 partes del token: Header, Payload, Signature
- Cómo funciona el login con JWT
- Interceptor en Angular para agregar token automáticamente
- Filter en Spring para verificar token en cada petición

**¿Qué se hizo en el proyecto?**
- `JWTUtil.java` → Crea y verifica tokens
- `JWTAuthorizationFilter.java` → Revisa cada petición
- `AuthController.java` → Endpoint de login
- `jwt.interceptor.ts` → Agrega token en Angular
- `auth.service.ts` → Guarda y maneja el token

**Flujo completo:**
1. Usuario pone usuario y contraseña
2. Frontend envía POST /auth/login
3. Backend verifica credenciales y genera token JWT
4. Token se guarda en localStorage del navegador
5. Cada petición posterior incluye el token
6. Filter verifica el token antes de cada controller

**Archivos clave:**
- `src/main/java/com/example/demo/filter/JWTUtil.java`
- `src/main/java/com/example/demo/filter/JWTAuthorizationFilter.java`
- `boletos-frontend/src/app/shared/interceptors/jwt.interceptor.ts`
- `boletos-frontend/src/app/shared/services/auth.service.ts`

---

### Semana 10: (No documentada)

Posiblemente integración de backend o preparación para frontend.

---

### Semanas 11-12: Introducción a Angular

**¿Qué se aprende?**
- Qué es Angular (framework de Google para frontends)
- TypeScript: JavaScript con tipos (como Java para web)
- Componentes: pantalla = `.ts` (lógica) + `.html` (estructura) + `.css` (estilo)
- Rutas: qué pantalla se muestra en cada URL
- Angular CLI: herramienta para crear proyectos

**¿Qué se hizo en el proyecto?**
- Se creó el proyecto con `ng new boletos-frontend`
- Estructura: `components/`, `services/`, `interceptors/`, `app.routes.ts`
- **Dos aplicaciones separadas:**
  - Web pública (puerto 4200): para compradores y visitantes
  - Panel interno (puerto 4201): para admin, organizador, scanner
- Diseño profesional con Bootstrap 5, colores púrpura, fuente Inter

**Archivos clave:**
- `boletos-frontend/` (todo el proyecto)
- `boletos-frontend/src/app/app.routes.ts`
- `boletos-frontend/angular.json` (dos proyectos)

---

### Semanas 13-14: Servicios y HTTP en Angular

**¿Qué se aprende?**
- Qué es un servicio en Angular (mensajero central)
- HttpClient para hacer peticiones HTTP
- Observable: valor que puede cambiar con el tiempo
- Interceptor: guardia que revisa cada petición
- localStorage para guardar el token

**¿Qué se hizo en el proyecto?**
- `boletos.ts` (BoletosService) → 40+ métodos para todas las peticiones
- `auth.service.ts` → Login, logout, verificar token, verificar roles
- `jwt.interceptor.ts` → Agrega token automáticamente

**Métodos del BoletosService:**
- `obtenerEventos()`, `obtenerEstadios()`, `obtenerZonas()`
- `comprarEntrada()`, `comprarEntradaConAsiento()`
- `obtenerEntradas()`, `reportarPerdida()`, `cancelarEntrada()`
- `validarTicket()`, `marcarEntradaUsada()`
- `obtenerReporteVentas()`, `crearZonaEvento()`
- Y muchos más...

**Archivos clave:**
- `boletos-frontend/src/app/shared/services/boletos.ts`
- `boletos-frontend/src/app/shared/services/auth.service.ts`
- `boletos-frontend/src/app/shared/interceptors/jwt.interceptor.ts`

---

### Semanas 15-16: Componentes del Frontend

**¿Qué se aprende?**
- Cómo crear pantallas completas
- `ngIf` para mostrar/ocultar elementos
- `ngFor` para repetir elementos (listas)
- `(click)` para ejecutar código al hacer clic
- `[(ngModel)]` para vincular formularios con variables

**¿Qué se hizo en el proyecto?**

| Componente | URL | Qué hace |
|-----------|-----|----------|
| **Login** | `/login` | Pantalla de inicio de sesión |
| **Lista de eventos** | `/eventos` | Muestra todos los eventos como tarjetas |
| **Comprar entrada** | `/comprar` | Formulario de compra con selector de zona |
| **Mis entradas** | `/mis-entradas` | Muestra las entradas compradas |
| **Admin** | `/admin` | Panel de gestión: dashboard, eventos, zonas |
| **Scanner** | `/scanner` | Escanea QR con cámara o token manual |
| **Reporte ventas** | `/reporte` | Gráficos y tabla de ventas por evento |
| **Personal** | `/personal` | Gestión de personal de control de acceso |
| **Cambiar contraseña** | `/cuenta/seguridad` | Cambio de contraseña |

**Archivos clave:**
- `boletos-frontend/src/app/web-publica/` (componentes públicos)
- `boletos-frontend/src/app/panel-interno/` (componentes del panel)

---

### Semana 17: Mapa de Asientos Visuales

**¿Qué se aprende?**
- Cómo crear un mapa visual tipo cine
- Componente hijo (`@Input()`, `@Output()`)
- Generación automática de asientos según aforo
- Estados de asiento: DISPONIBLE (verde), OCUPADO (rojo), RESERVADO (azul)

**¿Qué se hizo en el proyecto?**
- `AsientoEvento.java` → Model de asiento
- `AsientoEventoService.java` → Genera asientos automáticamente
- `AsientoController.java` → Endpoints de asientos
- `mapa-asientos/` → Componente visual del mapa
- Integración con `comprar-entrada/` para selección de asiento

**Flujo de compra con mapa:**
1. Usuario ve lista de eventos
2. Elige evento y hace clic en "Comprar"
3. Elige zona (VIP, General, Tribuna)
4. Se muestra el mapa con asientos disponibles (verde) y ocupados (rojo)
5. Hace clic en un asiento verde → se marca en azul
6. Hace clic en "Comprar" → asiento se reserva y entrada se crea

**Archivos clave:**
- `src/main/java/com/example/demo/model/AsientoEvento.java`
- `src/main/java/com/example/demo/service/AsientoEventoService.java`
- `boletos-frontend/src/app/components/mapa-asientos/`

---

### Semana 18: (Integración final y despliegue)

**¿Qué se espera?**
- Integración de todas las partes
- Pruebas finales del sistema completo
- Preparación para presentación

**¿Qué se hizo en el proyecto?**
- ✅ Flujo completo funcionando: compra → QR → escaneo → reportes
- ✅ Correo electrónico configurado (Gmail)
- ✅ Dos webs separadas funcionando
- ✅ Base de datos MySQL conectada
- ✅ Scanner QR con cámara
- ✅ Reportes con gráficos y exportación CSV
- ✅ Protección concurrente (lock pesimista)
- ✅ Token QR único por entrada

---

## Flujo completo del sistema

### Como comprador (invitado)

1. Abre **http://localhost:4200**
2. Ve eventos disponibles (no necesita login)
3. Hace clic en "Comprar entradas"
4. Selecciona zona y cantidad
5. Ingresa nombre, correo y celular
6. Finaliza la compra (SIMULADA)
7. Recibe correo de confirmación
8. Ve su entrada en "Mis Entradas"

### Como administrador

1. Abre **http://localhost:4201**
2. Inicia sesión con `admin` / `admin123`
3. En el **Dashboard** ve KPIs (eventos, zonas, ventas)
4. En **Eventos** crea, edita y publica eventos
5. En **Zonas** agrega zonas con precio y aforo
6. En **Reportes** ve gráficos y exporta CSV
7. En **Scanner** escanea QR con cámara

### Como personal de puerta

1. Abre **http://localhost:4201**
2. Inicia sesión con rol CONTROL_ACCESO
3. Va a **Scanner**
4. Activa la cámara o ingresa token manualmente
5. Escanea el QR de la entrada
6. El sistema valida y muestra:
   - ✅ VIGENTE (verde) → Puede ingresar
   - ❌ USADA (rojo) → Ya fue usada
   - ⚠️ SIMULADO (amarillo) → No habilita acceso

---

## Tablas de la base de datos

| Tabla | Para qué sirve |
|-------|---------------|
| `usuarios` | Usuarios, organizadores, admins, scanners |
| `eventos` | Eventos publicados |
| `estadios` | Locales o recintos |
| `zonas` | Zonas o secciones dentro del recinto |
| `entradas` | Entradas vendidas (tickets) |
| `asientos_evento` | Asientos numerados por evento |
| `disponibilidad_zona` | Cupo disponible por zona |
| `asignaciones_estadio` | Personal asignado a estadios |
| `asignaciones_evento` | Personal asignado a eventos |

---

## Cómo encender el proyecto

### Terminal 1 — Backend (Spring Boot)

```powershell
mvn spring-boot:run
```

### Terminal 2 — Web Pública (Angular)

```powershell
cd boletos-frontend
npx ng serve web-publica --configuration=development --port=4200
```

### Terminal 3 — Panel Interno (Angular)

```powershell
cd boletos-frontend
npx ng serve panel-interno --configuration=development --port=4201
```

### URLs

| Servicio | URL |
|----------|-----|
| Web Pública | http://localhost:4200 |
| Panel Interno | http://localhost:4201 |
| Backend API | http://localhost:8080 |

### Usuarios de prueba

| Usuario | Contraseña | Rol |
|---------|------------|-----|
| `admin` | `admin123` | Administrador |
| `user` | `user123` | Comprador |

---

## Qué falta para producción

| Servicio | Estado | Qué falta |
|----------|--------|-----------|
| **Pasarela de pago** | Simulado | Elegir proveedor (Niubiz, Izipay, MercadoPago) y obtener credenciales |
| **Correo SMTP** | ✅ Configurado | Ya funciona con Gmail |
| **WhatsApp** | Código preparado | Elegir proveedor (Twilio, MessageBird) y configurar |
| **Sala de espera** | No implementado | Para picos de demanda futura |
| **Despliegue** | Local | Dominio, hosting, HTTPS |

---

## Resumen del proyecto

> **TicketPe es una plataforma peruana de ticketing donde organizadores publican eventos, definen zonas o asientos, y los usuarios compran, pagan y reciben un QR digital para ingresar.**

**Dos webs, un backend, una base de datos. Público sin cuenta, interno con roles.**
