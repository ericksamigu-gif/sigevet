# 🐾 SIGEVET — Sistema Integral de Gestión Veterinaria

Aplicación web para la gestión clínica y administrativa de clínicas veterinarias: control de propietarios, pacientes (mascotas), agenda de citas médicas, historial clínico, reportes gerenciales y administración de usuarios por roles (RBAC).

---

## 🛠️ Tecnologías Utilizadas

### Backend
- **Java 17** & **Spring Boot 4.1.1** (`spring-boot-starter-webmvc`)
- **Spring Data JPA / Hibernate** + **MySQL 8** (`mysql-connector-j`)
- **Autenticación y Seguridad:** JWT (HMAC-SHA256) mediante interceptor (`JwtInterceptor`) y contraseñas encriptadas con **BCrypt** (`spring-security-crypto`)
- **Reportes Excel:** **Apache POI 5.2.5** (`poi-ooxml`)
- **Integración Externa:** Consulta de datos de DNI mediante API pública (`apis.net.pe`) usando `java.net.http.HttpClient`

### Frontend
- **Thymeleaf** con fragmentos reutilizables (`fragments/layout.html`)
- **HTML5 / CSS3** centralizado y responsivo (`sigevet.css`) con soporte de impresión A4 (`@media print`)
- **JavaScript Vanilla (ES6+)** con `Fetch API` (`async/await`)

---

## 📋 Requisitos Previos

- **Java JDK 17** o superior
- **MySQL Server 8.0** o superior
- **Git** (para clonar el repositorio)
- *(Opcional)* **Maven** — el proyecto incluye Maven Wrapper (`mvnw` / `mvnw.cmd`), por lo que no es obligatorio tener Maven instalado globalmente.

---

## 🚀 Guía Paso a Paso para Levantar el Proyecto

### 1. Clonar el repositorio
```bash
git clone https://github.com/ericksamigu-gif/sigevet.git
cd sigevet
```

### 2. Restaurar la Base de Datos (`sigevet.sql`)
El repositorio incluye el script completo (`sigevet.sql`) con la estructura de tablas, relaciones, campos de auditoría y datos de prueba.

**Opción A — Desde la terminal / consola:**
```bash
mysql -u root -p < sigevet.sql
```

**Opción B — Desde MySQL Workbench:**
1. Conéctate a tu instancia local de MySQL.
2. Ve a **File → Open SQL Script...** y selecciona el archivo `sigevet.sql` en la raíz del proyecto.
3. Haz clic en el icono del rayo (**Execute**) para ejecutar todo el script.

### 3. Configurar credenciales en `application.properties`
Abre el archivo `src/main/resources/application.properties` y verifica o actualiza tu usuario y contraseña de MySQL local:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/sigevet
spring.datasource.username=root
spring.datasource.password=TU_CONTRASEÑA_MYSQL
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
server.port=8081
```

### 4. Ejecutar la aplicación

**En Windows (PowerShell o CMD):**
```powershell
.\mvnw.cmd spring-boot:run
```

**En Linux / macOS:**
```bash
./mvnw spring-boot:run
```

*(También puedes abrir el proyecto en IntelliJ IDEA, NetBeans o VS Code y ejecutar la clase principal `SigevetApplication.java`.)*

---

## 🌐 Acceso al Sistema y Credenciales de Prueba

Una vez iniciada la aplicación, abre tu navegador en:

👉 **http://localhost:8081**

El sistema cuenta con los siguientes usuarios iniciales (clave para todos: **`123456`**):

| Usuario | Contraseña | Rol | Acceso Principal |
| :--- | :--- | :--- | :--- |
| `admin` | `123456` | `ADMINISTRADOR` | Acceso completo a todos los módulos y gestión de usuarios |
| `jlopez` | `123456` | `VETERINARIO` | Agenda de sus citas asignadas, atención médica e historial clínico |
| `mgarcia` | `123456` | `VETERINARIO` | Agenda de sus citas asignadas, atención médica e historial clínico |
| `aperez` | `123456` | `RECEPCIONISTA` | Gestión de clientes, mascotas, citas y reportes |

> Cada usuario puede actualizar su propia contraseña desde el botón **🔑 Cambiar Clave** en la barra superior.

---

## 📦 Módulos del Sistema

- **Inicio (Dashboard):** Indicadores generales y accesos rápidos.
- **Clientes:** Registro con búsqueda de datos por DNI (`apis.net.pe`), búsqueda por nombre completo/DNI y detalle de mascotas.
- **Mascotas:** Gestión de pacientes, selector paginado de propietarios, control de vacunas, alergias y expediente clínico.
- **Citas:** Vista de **Agenda Horaria** (`08:00 AM - 07:00 PM`) y **Vista Lista**, control de cruces de horario, alertas clínicas y atención directa.
- **Historial Clínico:** Consultas médicas con fecha/hora, ficha y receta médica imprimible en A4.
- **Reportes:** Indicadores por rango de fechas y médico, exportación a Excel (`.xlsx`) e impresión A4.
- **Usuarios (solo Administrador):** Control de cuentas, roles (RBAC) y activación/desactivación.
