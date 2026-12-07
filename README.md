# Supletanes App — Gestión de Suplementos y Seguimiento Nutricional

Aplicación móvil diseñada para ayudar a los usuarios a gestionar su inventario de suplementos, consultar información nutricional y realizar un seguimiento de su plan de alimentación.

## Autor

- **Christopher Espinoza**

## Repositorio y estructura del proyecto

- Ramas del repositorio: `main`, `develop`, `feature/*` y `hotfix/*`
- Frontend Android: `frontend/`
- Backend Spring Boot: `backend/`
- Workflow CI/CD: `.github/workflows/main.yml`
- Dockerfile: `backend/Dockerfile`
- Infraestructura AWS ECS: `backend/infra/ecs/`
- Evidencias Evaluación 3 / EFT: `docs/evidencia/`

## Aplicación y documentación de la API

- **Swagger UI:** [Documentación y pruebas de endpoints](https://supletanesappfinal-production.up.railway.app/swagger-ui/index.html#)
- **Backend público:** [Supletanes App en Railway](https://supletanesappfinal-production.up.railway.app/)

## Arquitectura y tecnologías

### Frontend — Android

- **Lenguaje:** Kotlin.
- **Arquitectura:** MVVM (Model-View-ViewModel).
- **Interfaz:** Jetpack Compose.
- **Concurrencia:** Coroutines y Flow.
- **Comunicación HTTP:** Retrofit.
- **Serialización JSON:** Gson.
- **Pruebas unitarias:** MockK y Coroutine Test.
- **Mapas:** OSMDroid y OpenStreetMap.

Archivos principales:

- `frontend/app/src/main/java/com/example/supletanes/data/api/FoodApi.kt`
- `frontend/app/src/main/java/com/example/supletanes/ui/screens/plan/PlanScreen.kt`
- `frontend/app/src/main/java/com/example/supletanes/ui/screens/plan/viewmodel/PlanViewModel.kt`

### Backend — API REST

- **Lenguaje:** Java 21.
- **Framework:** Spring Boot.
- **Construcción y pruebas:** Maven.
- **Base de datos:** MySQL (desplegada en ECS Fargate con Service Connect) / PostgreSQL 16 (entorno Railway).
- **Documentación de endpoints:** Swagger UI.
- **Verificación de salud:** Spring Boot Actuator, mediante `/actuator/health`.
- **Manejo global de excepciones:** `GlobalExceptionHandler` (`503 Service Unavailable` ante caída de base de datos, `400 Bad Request` en validaciones/parámetros y `500 Internal Server Error` ante errores no controlados).

Código fuente relacionado con alimentos:

`backend/src/main/java/cl/supletanes/supletanes_app/foods`

### API externa

- **Open Food Facts:** consulta de información nutricional y productos mediante su código de barras.

## Endpoints disponibles

### Productos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/productos` | Obtener todos los productos |
| GET | `/api/productos/{id}` | Obtener un producto por ID |
| GET | `/api/productos/categoria/{categoria}` | Filtrar productos por categoría |
| POST | `/api/productos` | Crear un producto |
| PUT | `/api/productos/{id}` | Actualizar un producto |
| DELETE | `/api/productos/{id}` | Eliminar un producto |

### Recordatorios

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/v1/recordatorios` | Crear un recordatorio |
| GET | `/api/v1/recordatorios/usuario/{idUsuario}` | Consultar recordatorios de un usuario |
| PUT | `/api/v1/recordatorios/{id}` | Actualizar un recordatorio |
| DELETE | `/api/v1/recordatorios/{id}` | Eliminar un recordatorio |

### Alimentos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/food/{barcode}` | Consultar un alimento mediante su código de barras |
| GET | `/api/food/api/food/search` | Buscar alimentos |

Para revisar los parámetros y formatos de solicitud y respuesta, consulta Swagger UI.

---

## 1. Arquitectura e Integración CI/CD

El proyecto utiliza **GitHub Actions** (`.github/workflows/main.yml`) para automatizar las validaciones de calidad, auditoría de seguridad, construcción de contenedores y despliegue en **AWS ECS Fargate** con **Service Connect** y monitoreo en **AWS CloudWatch**.

### Estrategia de ramas y flujo colaborativo

- **`main`**: rama de producción. Recibe cambios mediante Pull Requests y despliega tras la aprobación del entorno `production`.
- **`develop`**: rama de integración. Cada push ejecuta las pruebas y el análisis de Trivy.
- **`feature/*`**: ramas temporales para nuevas funcionalidades.
- **`hotfix/*`**: ramas temporales para correcciones urgentes.
- **Trazabilidad**: el trabajo se gestiona mediante Pull Requests y commits descriptivos que documentan el propósito de cada cambio.

### Flujo completo del pipeline

1. **Disparadores:** push a `main` y `develop`, y Pull Requests hacia `main`. El despliegue solo ocurre con push a `main`. Las reglas de protección de rama bloquean el *Merge* si falla el *Policy Gate*.
2. **Pruebas unitarias y cobertura:** se ejecuta `mvn test jacoco:report` dentro de un contenedor Maven con JDK 21 y se extrae la cobertura de instrucciones.
3. **Análisis estático (SonarCloud, bloqueante):** se ejecuta en `main` y en Pull Requests hacia `main`, esperando el resultado del Quality Gate (se omite en `develop` y en ejecuciones de Dependabot).
4. **Vulnerabilidades y secretos (Trivy, bloqueante):** `trivy fs --severity CRITICAL,HIGH --exit-code 1 backend`.
5. **Build y auditoría de imagen:** se construye la imagen etiquetada con el SHA del commit y se analiza con `trivy image --severity CRITICAL --ignore-unfixed --exit-code 1`.
6. **Pruebas de aceptación:** se levantan MySQL y la aplicación en contenedores y se validan `/actuator/health` y `/api/productos`.
7. **Publicación:** si todo aprueba, la imagen se publica en Amazon ECR (`supletanes-app`).
8. **Orquestación:** `render.sh` genera las definiciones y se despliegan los servicios `supletanes-app`, `mysql` y `client` en el clúster `supletanes-ecs`, comunicados mediante ECS Service Connect (`supletanes.local`).
9. **Observabilidad:** se actualiza el dashboard `Dashboard-Mesh-supletanes` y se publican las métricas `DeploymentDurationSeconds` y `TestCoveragePercent`.

### Herramientas y entornos

| Herramienta | Función |
|---|---|
| GitHub, ramas, PRs y protección de ramas | Control de versiones y flujo colaborativo |
| GitHub Actions y Environments | Pipeline CI/CD y aprobación del despliegue |
| Dependabot | Actualización de dependencias |
| Maven y JaCoCo | Compilación, pruebas unitarias y cobertura |
| SonarCloud | Análisis estático y Quality Gate bloqueante |
| Trivy | Auditoría de código, dependencias, secretos e imagen |
| Docker y Amazon ECR | Empaquetado (usuario no root `UID 10001`) y versionado por SHA |
| AWS ECS Fargate + Service Connect | Orquestación y descubrimiento de servicios |
| AWS CloudWatch | Logs, alarma `Supletanes-5XX-Critico`, métricas y dashboard |
| MySQL / PostgreSQL | Persistencia en ECS Fargate / Railway |

### Evidencias

![Pipeline](docs/evidencia/Pipeline.png)
![Servicios ECS](docs/evidencia/ECS.png)
![API](docs/evidencia/API.png)
![Dashboard CloudWatch](docs/evidencia/Dashboard.png)
![Logs](docs/evidencia/Logs.png)
![Alarma](docs/evidencia/Alarma%20SNS.png)
![Correo de alarma](docs/evidencia/Alarma%20SNS%20-%20Correo.png)
![Bloqueo por fallo en pruebas](docs/evidencia/Fallo%20en%20test.png)

---

## 2. Toma de Decisiones Técnicas

La integración de métricas en **AWS CloudWatch** (`Dashboard-Mesh-supletanes` y namespace `Supletanes/CICD`) junto con los reportes del pipeline permite tomar decisiones operativas y de ingeniería basadas en evidencia:

- **Uso de CPU y Memoria en ECS Fargate (Escalamiento de réplicas o recursos):**
  - El monitoreo continuo del consumo de CPU y memoria de las tareas `supletanes-app` y `mysql` permite identificar saturación ante picos de tráfico. Si el uso sostenido supera umbrales críticos (por ejemplo, >75-80% de CPU o memoria), se decide aumentar el `desired-count` de tareas en el servicio ECS para distribuir la carga o ajustar la asignación de vCPU/RAM en la definición de tarea (`td-app.json`).
- **Errores HTTP 5XX y Logs de aplicación (Detección de caídas de base de datos):**
  - Mediante el seguimiento de respuestas `5XX` (como el error `503 Service Unavailable` — `"Base de datos no disponible"` observado al detener el servicio `mysql` a `desired-count 0`) y la alarma `Supletanes-5XX-Critico`, el equipo detecta de inmediato indisponibilidad en la capa de persistencia o fallos de conexión en el pool de Spring Boot. Al cruzar la alerta con los logs centralizados en CloudWatch Logs y las métricas de Service Connect, se diferencia rápidamente si el problema proviene de una caída del contenedor `mysql`, un timeout de red o una excepción no controlada en un endpoint específico.
- **Tiempo de despliegue (`DeploymentDurationSeconds`) (Optimización del ciclo de entrega):**
  - Registrar la duración total desde la generación de manifiestos hasta que `aws ecs wait services-stable` confirma la estabilidad del servicio permite detectar degradaciones en el tiempo de arranque de Spring Boot, demoras en la descarga de imágenes desde ECR o problemas en los *health checks*. Un incremento anómalo en esta métrica indica la necesidad de optimizar el `Dockerfile` (capas y tamaño de imagen) o revisar los tiempos de inicialización de la aplicación.
- **Cobertura JaCoCo (`TestCoveragePercent`) y Quality Gate de SonarCloud (Prevención de regresiones):**
  - Monitorear la evolución del porcentaje de cobertura en cada despliegue y bloquear integraciones mediante SonarCloud y Trivy evita que código sin pruebas unitarias o con vulnerabilidades `HIGH`/`CRITICAL` llegue a producción. Si la cobertura tiende a la baja tras incorporar nuevas funcionalidades, se prioriza la creación de tests antes de continuar agregando características.

---

## 3. Declaración de Uso de Inteligencia Artificial

Se utilizaron herramientas de Inteligencia Artificial, entre ellas Claude (Anthropic), para consultar sintaxis, revisar el proyecto, generar y corregir código de configuración (workflow de GitHub Actions, dashboard de CloudWatch y propiedades) y redactar partes de esta documentación.

---

## 4. Reflexión Individual

### Christopher Espinoza

Terminando el examen me pude dar cuenta de la importancia de cada proceso, durante cada evaluación se fueron agregando pequeñas cosas que a lo largo del tiempo fueron evolucionando y me permitieron controlar mi propio proyecto de una mejor forma, sobre todo la parte de integración con AWS, considero que todo el trabajo realizado forma una gran importancia en todo desarrollo que planea llegar lejos, ya que facilita el trabajo y permite visualizar de mejor manera como funciona.

---

## Cómo utilizar la aplicación

### Aplicación Android

1. Iniciar la aplicación.
2. Presionar el botón **Continuar**.
3. Iniciar sesión o continuar como invitado.
4. Acceder a las diferentes opciones y pantallas disponibles.

### Pruebas de la API

1. Abrir [Swagger UI](https://supletanesappfinal-production.up.railway.app/swagger-ui/index.html#).
2. Seleccionar el endpoint que se desea probar.
3. Presionar **Try it out**.
4. Completar los parámetros requeridos.
5. Presionar **Execute** y revisar la respuesta.

### Ejecución del pipeline

**Flujo normal:**

1. Integrar una rama `feature/*` en `develop`.
2. Abrir un Pull Request de `develop` a `main` e integrarlo cuando los checks aprueben.
3. Aprobar el despliegue al entorno `production` en la pestaña **Actions**.
4. Verificar los servicios en AWS ECS y las métricas en CloudWatch.

**Demostración de bloqueo:**

1. Crear una rama con una falla de pruebas, calidad o seguridad.
2. Abrir un Pull Request hacia `main`.
3. Verificar que el *Policy Gate* falla y bloquea el *Merge*.

## Objetivos del pipeline

- Automatizar la compilación, las pruebas unitarias y de aceptación.
- Incorporar análisis bloqueante con SonarCloud y Trivy.
- Contenerizar el microservicio y publicar imágenes versionadas en Amazon ECR.
- Orquestar los contenedores en AWS ECS Fargate con Service Connect.
- Centralizar logs, alarmas, dashboard y métricas en AWS CloudWatch.
- Proteger la rama `main` deteniendo el flujo ante fallas críticas.