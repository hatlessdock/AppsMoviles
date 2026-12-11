# Sistema de Reservas de Espacios Escolares - Escuela Escritora Marcela Paz

## 👥 Integrantes del Equipo
- **Estudiante 1:** Sergio Cerda
- **Estudiante 2:** César Gálvez
- **Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105)
- **Sección:** 005D
- **Profesor:** Fabián Carvacho Guerrero
- **Planificación (Trello):** [Agregar enlace al tablero de Trello aquí]

## 📝 Descripción del Proyecto
Aplicación móvil Android (**Kotlin + Jetpack Compose**) bajo arquitectura **MVVM**, conectada a un microservicio REST propio en **Java 17 + Spring Boot** (desplegado en Render con PostgreSQL en Neon) y a la API externa pública **Nager.Date**. Permite gestionar la reserva de espacios físicos (canchas, laboratorios, biblioteca y salas) con bloques de 45 minutos, validación automática de días hábiles/feriados y respaldo offline en SQLite.

## 🔐 Roles y Funcionalidades Principales
Toda cuenta nueva se registra en estado **pendiente de aprobación** (`aprobado = false`) y debe ser autorizada por un **Administrador** antes de poder iniciar sesión.

1. **Administrador (`ADMIN`):** Control total; autoriza o deniega cuentas nuevas, aprueba/rechaza reservas, consulta la matriz de ocupación y edita su perfil.
2. **Jefe UTP (`UTP`):** Aprueba y rechaza solicitudes de reserva, consulta la matriz de ocupación y edita su perfil (sin acceso a gestión de usuarios).
3. **Docente (`DOCENTE`):** Solicita reservas normales, prioritarias (con evidencia obligatoria para urgencias del día) o con flexibilidad, adjunta fotografías/documentos, consulta su historial, ve la matriz y edita su perfil.
4. **Inspector (`INSPECTOR`):** Acceso en modo solo lectura a la Matriz de Ocupación para fiscalizar en tiempo real quién ocupa cada espacio, además de editar su perfil.

### Otras Funcionalidades
- **Gestión de Cuentas:** Inicio de sesión, registro con selección de rol, recuperación de contraseña y modificación de perfil.
- **Persistencia Dual (Online + Offline):** Base de datos remota en PostgreSQL (Neon) y respaldo automático local en **SQLite** (`ColegioDatabaseHelper`) + caché reactiva (`ColegioCacheLocal`).
- **Recursos Nativos Integrados:**
  - **Cámara (`TakePicturePreview`):** Captura de evidencia fotográfica para reservas prioritarias o con flexibilidad.
  - **Selector de Documentos (`GetContent`):** Adjunto de archivos de respaldo.
  - **Notificaciones Locales:** Alertas en Android 13+ al registrar o aprobar solicitudes.
  - **Vibración Háptica (`Vibrator`):** Retroalimentación física ante envíos exitosos o errores de validación.
- **Pruebas Unitarias:** Implementadas con JUnit en `app/src/test/java/com/example/colegio/` (`ValidadorReservaTest.kt` y `ValidadorUsuarioTest.kt`).

## 🌐 Endpoints Utilizados

### Microservicio Propio (Spring Boot — `https://appsmoviles.onrender.com`)
| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Verificación de salud del servidor (monitoreado con UptimeRobot). |
| `GET` | `/api/usuarios` | Lista todos los usuarios registrados. |
| `POST` | `/api/usuarios` | Registra un nuevo usuario en estado pendiente de aprobación. |
| `PUT` | `/api/usuarios/{correo}/aprobar` | Autoriza una cuenta pendiente (`aprobado = true`). |
| `PUT` | `/api/usuarios/{correo}/recuperar-contrasena` | Restablece la contraseña de una cuenta existente. |
| `PUT` | `/api/usuarios/{correo}/perfil` | Actualiza el nombre y/o contraseña del usuario. |
| `DELETE` | `/api/usuarios/{correo}` | Deniega y elimina una solicitud de cuenta pendiente. |
| `GET` | `/api/solicitudes` | Lista solicitudes y actualiza automáticamente reservas vencidas (`FINALIZADA` / `RECHAZADA`). |
| `POST` | `/api/solicitudes` | Crea una nueva solicitud de reserva. |
| `PUT` | `/api/solicitudes/{id}/estado?estado=...` | Aprueba o rechaza una solicitud (rechazando automáticamente conflictos en el mismo horario). |

### API Externa Pública (Retrofit)
| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `https://date.nager.at/api/v3/PublicHolidays/{anio}/CL` | Obtiene los feriados legales de Chile para bloquear días inhábiles en el calendario. |

## ⚙️ Pasos para Ejecutar el Proyecto
1. **Clonar el repositorio:**
   ```bash
   git clone [https://github.com/hatlessdock/AppsMoviles.git](https://github.com/hatlessdock/AppsMoviles.git)