# Sistema de Boletos

Plataforma web de ticketing para que organizaciones soliciten acceso, publiquen eventos y vendan entradas; los compradores consultan eventos y el personal valida ingresos. Está construida con Spring Boot, Spring Security/JWT, Spring Data JPA y Angular.

## Requisitos

- Java 17 o superior
- Maven
- Node.js y npm
- **MySQL 8.0 o superior** (base de datos)

## Instalar MySQL

1. Descarga MySQL Community Server desde [mysql.com/downloads](https://dev.mysql.com/downloads/installer/)
2. Instala MySQL en tu computadora
3. Durante la instalación, configura una contraseña para el usuario `root` (o déjala vacía para desarrollo)
4. Asegúrate de que el servicio MySQL esté corriendo

## Configurar base de datos

En `src/main/resources/application.properties`, la base de datos ya está configurada:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/boletos_db?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=
```

Si configuraste una contraseña para `root`, cámbiala en `spring.datasource.password`.

## Ejecutar en local

El proyecto tiene **dos webs separadas** que comparten el mismo backend y la misma base de datos:

| Web | Puerto | Quién la usa | Login |
|---|---|---|---|
| **Web pública** | 4200 | Compradores y visitantes | No obligatorio |
| **Panel interno** | 4201 | Admin, organizador, scanner | Sí, obligatorio |

En una terminal, desde la raíz del proyecto:

```powershell
mvn spring-boot:run
```

En otra terminal, iniciar la web pública:

```powershell
Set-Location boletos-frontend
npm install
npx ng serve web-publica --configuration=development --port=4200
```

En otra terminal más, iniciar el panel interno:

```powershell
Set-Location boletos-frontend
npx ng serve panel-interno --configuration=development --port=4201
```

### Acceder a las webs

| Web | URL |
|---|---|
| **Web pública** | http://localhost:4200 |
| **Panel interno** | http://localhost:4201 |

### Usuarios de demostración

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `admin123` | Administrador |
| `user` | `user123` | Usuario |

### Web pública (localhost:4200)

- **Inicio**: Busca y explora eventos disponibles
- **Detalle del evento**: Ve zonas, precios y mapa de asientos
- **Compra**: Selecciona zona/asiento, ingresa datos y finaliza la compra simulada
- **Mis entradas**: Revisa las entradas compradas y descarga el QR

### Panel interno (localhost:4201)

Requiere login. Después de iniciar sesión:

- **Dashboard**: KPIs de eventos, zonas, estadios y ventas
- **Eventos**: Crea, edita y publica eventos
- **Estadios**: Gestiona recintos y capacidad
- **Zonas**: Define zonas, precios y aforo
- **Personal**: Asigna estadios y eventos al personal de control de acceso
- **Scanner**: Escanea QR con cámara o ingresa token manualmente
- **Reportes**: Gráficos de ventas por zona y exportación a CSV

La base de datos `boletos_db` se crea automáticamente si no existe. Las tablas se crean/actualizan con Hibernate al iniciar. Los usuarios de demostración se crean automáticamente si no existen.

El modelo de operación usa diez tablas:

| Tabla | Qué guarda |
|---|---|
| `estadios` | Nombre, ciudad, país y capacidad del recinto |
| `zonas` | Sectores, precio y aforo; las nuevas zonas de organizadores se vinculan al evento |
| `eventos` | Nombre, tipo, fecha, hora, estadio, organizador y estado de publicación |
| `asientos` | Filas, columnas y estado base de los asientos |
| `asientos_evento` | Estado de cada asiento para un evento concreto |
| `disponibilidad_zona` | Aforo vendido por evento y zona |
| `entradas` | Comprador, evento, zona, asiento opcional, precio, estado, estado del pago, correo, celular y token único del QR |
| `usuarios` | Nombre de inicio de sesión, contraseña cifrada, rol, organización y habilitación de cuenta (`ADMIN`, `USER`, `ORGANIZADOR`, `GESTOR_ESTADIO`, `CONTROL_ACCESO`) |
| `asignaciones_estadio` | Estadios a cargo de cada gestor |
| `asignaciones_evento` | Eventos asignados a cada persona de control de acceso |

El objetivo funcional es una plataforma con varias organizaciones. `ADMIN` tiene alcance global y aprueba organizadores; `ORGANIZADOR` solicita una cuenta, requiere aprobación y administra los eventos propios en estadios que le asigna el administrador; sus eventos comienzan como `BORRADOR` y solo aparecen al público después de publicarse. `CONTROL_ACCESO` solo valida entradas de eventos asignados; `USER` compra y administra sus entradas. `GESTOR_ESTADIO` se conserva para el personal interno de una operadora. La propiedad y las asignaciones se verifican en el backend.

Las zonas históricas siguen ligadas al estadio y continúan funcionando para eventos existentes con asientos numerados. Las nuevas zonas creadas por un organizador se vinculan a su evento, con precio y aforo independientes; por defecto se venden por zona, sin asiento numerado, y el organizador puede activar asientos numerados. El proceso de compra valida que la zona pertenezca al evento y ocupa el aforo dentro de una transacción.

La compra disponible es una simulación: la interfaz lo advierte, no solicita datos de tarjeta y registra `estadoPago=SIMULADO` junto con el precio de la zona. No se conecta a una pasarela ni se realiza cobro. Para cobrar dinero real, se debe integrar un proveedor de pago (Niubiz, Izipay, MercadoPago) y configurar `app.payment.mode=REAL`.

Cada entrada genera un token único (UUID) que se codifica en un QR. El QR contiene solo el token, sin datos personales. El endpoint `/api/validar-ticket/{token}` permite validar la entrada sin exponer su ID interno. La imagen QR se descarga en `/entradas/{id}/qr`.

El formulario de compra captura correo electrónico y celular peruano (9 dígitos). El correo se usa para la confirmación cuando exista configuración SMTP; el celular se guarda como dato de contacto.

El formulario de compra soporta venta mixta: un evento puede tener zonas con asiento numerado y zonas de venta general al mismo tiempo. Al seleccionar una zona, el comprador ve claramente la modalidad ("Asiento numerado" o "Venta general") con una descripción de qué significa. Si la zona requiere asiento, se muestra el mapa interactivo; si no, el comprador avanza directamente a ingresar sus datos.

Una entrada con `estadoPago=SIMULADO` no habilita el acceso: `validarIngreso()` y `marcarUsada()` la rechazan. El método `marcarUsada()` usa lock pesimista para evitar que dos escaneos concurrentes marquen la misma entrada dos veces.

El componente `/scanner` permite al personal de control de acceso validar entradas por su token QR. Muestra el resultado (válida, usada, simulada, cancelada) y un historial de validaciones.

El endpoint `/eventos/{id}/reporte-ventas` devuelve un reporte de ventas por zona: total entradas, vigentes, usadas, canceladas, simuladas e ingreso estimado (excluyendo simulaciones). Solo accesible por ADMIN, ORGANIZADOR del evento o GESTOR_ESTADIO. El panel visual incluye tarjetas resumen, gráficos de barras de progreso por zona (entradas e ingreso), una tabla detallada y un botón para exportar los datos a CSV.

La estructura admite entradas de organizador por el formulario de solicitud y aprobación administrativa. Las cuentas aprobadas requieren que el administrador les asigne uno o más estadios desde “Personal y asignaciones”. Los eventos de legado, sin organizador asociado, siguen visibles al público para no ocultar los datos existentes.

`asientos_evento` protege la ubicación con una restricción única por evento, zona, fila y columna. La generación bloquea la zona y usa inserciones por lotes para evitar duplicados cuando coinciden solicitudes del mapa y de compra.

La base de datos `boletos_db` se crea automáticamente si no existe. Las tablas se crean/actualizan con Hibernate al iniciar. Los usuarios de demostración (`admin` / `admin123` y `user` / `user123`) se crean automáticamente si no existen. Los organizadores pueden solicitar cuenta públicamente, pero requieren aprobación; el administrador crea las demás cuentas operativas. No publiques ni compartas contraseñas, `JWT_SECRET` ni datos de conexión; usa variables secretas en el entorno del backend.

## Pruebas

Backend:

```powershell
mvn test
```

Frontend:

```powershell
Set-Location boletos-frontend
npm test -- --watch=false
npm run build
```

## Arquitectura: dos webs, un backend

El proyecto tiene **dos aplicaciones web separadas** que comparten el mismo backend Spring Boot y la misma base de datos MySQL:

```
Web 1 (Pública) ──┐
                  ├──→ Backend (Spring Boot) ──→ Base de datos (MySQL)
Web 2 (Interna) ──┘
```

### Web 1: Pública (localhost:4200)

Para compradores y visitantes. No requiere login obligatorio.

| Pantalla | Descripción |
|---|---|
| Inicio | Busca y explora eventos disponibles |
| Detalle del evento | Zonas, precios, mapa de asientos |
| Compra | Selecciona zona/asiento, ingresa datos, finaliza compra |
| Mis entradas | Revisa entradas compradas y descarga QR |

### Web 2: Panel interno (localhost:4201)

Para personal autorizado. Requiere login con rol asignado.

| Rol | Qué puede hacer |
|---|---|
| **ADMIN** | Ve todo: usuarios, eventos, reportes, configuración |
| **ORGANIZADOR** | Crea y gestiona sus propios eventos y zonas |
| **CONTROL_ACCESO** | Escanea QR y valida entradas en la puerta |

| Pantalla | Descripción |
|---|---|
| Dashboard | KPIs de eventos, zonas, estadios y ventas |
| Eventos | Crea, edita y publica eventos |
| Estadios | Gestiona recintos y capacidad |
| Zonas | Define zonas, precios y aforo |
| Personal | Asigna estadios y eventos al personal |
| Scanner | Escanea QR con cámara o ingresa token |
| Reportes | Gráficos de ventas y exportación CSV |

### Backend compartido

Ambas webs consumen la misma API REST protegida por JWT. Los endpoints se protegen con `hasRole()` según el rol del usuario. Los servicios, guards e interceptores de Angular se comparten entre ambas aplicaciones desde la carpeta `shared/`.

### Cómo funciona en el backend (Spring Boot)

En `SecurityConfig.java`, cada endpoint se protege por rol:

- `hasRole("ADMIN")` — solo administradores
- `hasAnyRole("ADMIN", "ORGANIZADOR")` — admin u organizador
- `hasAnyRole("ADMIN", "CONTROL_ACCESO")` — admin o control de acceso
- `permitAll()` — público (login, registro, ver eventos)

El token JWT contiene el rol del usuario. Spring Security verifica el rol en cada petición.

### Cómo funciona en el frontend (Angular)

Cada aplicación tiene sus propias rutas y guards:

- **Web pública**: rutas sin guard para eventos, compra y mis entradas
- **Panel interno**: todas las rutas requieren login; los guards (`adminGuard`, `venueManagementGuard`, `scannerGuard`) verifican el rol del usuario

El `AuthService` lee el rol del token JWT y los guards deciden si permitir o bloquear el acceso.

## Endpoints principales

| Método | Endpoint | Uso | Rol requerido |
|---|---|---|---|
| `POST` | `/auth/login` | Iniciar sesión | Público |
| `POST` | `/auth/registro-organizador` | Solicitar cuenta de organizador | Público |
| `PUT` | `/auth/password` | Cambiar contraseña | Autenticado |
| `GET` | `/admin/usuarios` | Listar cuentas | ADMIN |
| `GET` | `/admin/usuarios/organizadores-pendientes` | Organizadores pendientes | ADMIN |
| `PUT` | `/admin/usuarios/{id}/aprobar-organizador` | Aprobar organizador | ADMIN |
| `POST` | `/admin/usuarios` | Crear cuenta | ADMIN |
| `GET` | `/eventos` | Consultar eventos | Público |
| `POST` | `/eventos` | Crear evento | ADMIN, ORGANIZADOR |
| `GET` | `/entradas` | Consultar entradas propias | USER, ADMIN |
| `POST` | `/entradas` | Comprar entrada | USER, ADMIN |
| `GET` | `/entradas/{id}/qr` | Descargar QR (PNG) | USER, ADMIN |
| `POST` | `/api/validar-ticket/{token}` | Validar por token QR | CONTROL_ACCESO, ADMIN |
| `GET` | `/eventos/{id}/reporte-ventas` | Reporte de ventas | ORGANIZADOR, ADMIN |

## Base de datos

El proyecto usa **MySQL** como base de datos. La base de datos `boletos_db` se crea automáticamente si no existe. Las tablas se crean/actualizan con Hibernate al iniciar. Los usuarios de demostración se crean automáticamente si no existen.

Para cambiar la contraseña de MySQL, edita `application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/boletos_db?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=tu-contraseña
```

## Pendiente antes de una publicación pública

- Configurar en `public/runtime-config.js` la URL HTTPS real del backend y en el backend el origen HTTPS exacto del frontend.
- Reemplazar `spring.jpa.hibernate.ddl-auto=update` por migraciones de esquema versionadas (Flyway o Liquibase) antes de desplegar en producción.
- Configurar un `JWT_SECRET` aleatorio y persistente desde el gestor de secretos del hosting. Cambiarlo invalida todos los tokens actuales; las cuentas existentes no se borran.
- Configurar dominio y hosting para frontend/backend, HTTPS, monitorización y copias de seguridad.
### Integraciones externas

El sistema está preparado para conectar servicios externos. Cada integración usa una interfaz abstracta que permite cambiar de proveedor sin modificar el código de negocio. En desarrollo, todas funcionan en modo simulado.

#### 1. Pasarela de pago

El código usa `PaymentGateway` como interfaz abstracta. La implementación actual (`SimulatedPaymentGateway`) simula el pago sin cobrar dinero real. Para aceptar pagos reales:

1. **Elige un proveedor**: Niubiz, Izipay, MercadoPago, etc.
2. **Implementa la interfaz**: Crea una clase que implemente `PaymentGateway` con la API del proveedor elegido.
3. **Configura las credenciales** en `application.properties` o variables de entorno:

```properties
app.payment.mode=REAL
app.payment.provider=NOMBRE_PROVEEDOR
# Credenciales específicas del proveedor...
```

**Importante:** No aceptes dinero real sin antes probar en el entorno de pruebas del proveedor y configurar credenciales de producción.

#### 2. Correo electrónico (SMTP)

El correo de confirmación está preparado pero deshabilitado por defecto (`app.mail.enabled=false`). Cuando se configuren las credenciales SMTP, el sistema envía automáticamente un correo HTML con los datos de la entrada, el precio, la zona y el token QR.

Para habilitarlo, edita `application.properties` o usa variables de entorno:

```properties
app.mail.enabled=true
app.mail.from=tu-correo@proveedor.com
spring.mail.host=smtp.proveedor.com
spring.mail.port=587
spring.mail.username=tu-correo@proveedor.com
spring.mail.password=tu-contraseña-o-token
```

Ejemplo con Gmail (requiere "Contraseña de aplicación"):

```properties
app.mail.enabled=true
app.mail.from=tu-correo@gmail.com
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=tu-correo@gmail.com
spring.mail.password=tu-contraseña-de-aplicacion
```

**Importante:** No compartas las credenciales SMTP en el código ni en el repositorio. Usa variables de entorno o un archivo excluido por `.gitignore`.

#### 3. WhatsApp

El envío de tickets por WhatsApp está preparado con la interfaz `WhatsAppService`. La implementación actual (`SimulatedWhatsAppService`) registra en log lo que se enviaría sin enviar mensajes reales.

Para activar el envío real:

1. **Elige un proveedor**: Twilio, MessageBird, etc.
2. **Implementa la interfaz**: Crea una clase que implemente `WhatsAppService` con la API del proveedor elegido.
3. **Configura las credenciales**:

```properties
app.whatsapp.enabled=true
app.whatsapp.provider=NOMBRE_PROVEEDOR
# Credenciales específicas del proveedor...
```

Cuando `app.whatsapp.enabled=true` y el comprador ingresa un número de celular, el sistema envía automáticamente un mensaje con los datos de la entrada y el token QR.

### Otras funcionalidades pendientes

- El QR se genera con un token UUID único por entrada. La validación por token funciona en `/scanner` y `/api/validar-ticket/{token}`. El componente scanner incluye escaneo con cámara usando `html5-qrcode`: el personal de control de acceso puede activar la cámara del dispositivo para leer el QR directamente, o ingresar el token manualmente como alternativa.
- La sala de espera virtual para picos de demanda se considera después de que el flujo normal de venta esté sólido.
