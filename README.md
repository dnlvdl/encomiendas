# ENCOMIENDAS

[![CI/CD encomiendas](https://github.com/dnlvdl/encomiendas/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/dnlvdl/encomiendas/actions/workflows/ci-cd.yml)

Sistema de gestión de encomiendas desarrollado como microservicios con Spring Boot, conectados a SQL Server.

Repositorio: https://github.com/dnlvdl/encomiendas

## Estructura

| Carpeta | Descripción | Puerto | Base de datos |
|---|---|---|---|
| `pedidos-ms` | Gestión de pedidos: creación, seguimiento, cambio de estado y eliminación | 8080 | `PedidosDB` |
| `logistica-ms` | Vehículos, rutas y asignaciones de pedidos | 8081 | `LogisticaDB` |
| `trabajadores-ms` | Trabajadores: conductores y administrativos | 8082 | `TrabajadorDB` |
| `autenticacion-ms` | Usuarios, roles y login | 8083 | `AutenticacionDB` |

## Requisitos

- JDK 25 (Temurin 25 o similar)
- SQL Server (instancia local `VIDAL`)
- Git
- Postman (opcional, para probar los endpoints)

No es necesario instalar Maven: cada microservicio incluye el wrapper (`mvnw.cmd`).

## 1. Clonar el repositorio

```powershell
git clone https://github.com/dnlvdl/encomiendas.git
cd encomiendas
```

## 2. Crear las bases de datos

Crear en SQL Server las bases `PedidosDB`, `LogisticaDB`, `TrabajadorDB` y `AutenticacionDB` con sus tablas. Los scripts de creación están en la carpeta `sql/`:

- `01_PedidosDB.sql`
- `02_LogisticaDB.sql`
- `03_datos_prueba_PedidosDB.sql` (datos de prueba, opcional)
- `04_TrabajadorDB.sql`
- `05_AutenticacionDB.sql` (incluye roles y permisos)

## 3. Configurar credenciales

Las credenciales no están en el código. Cada microservicio las lee desde variables de entorno:

```powershell
$env:DB_USER = "<usuario de SQL Server>"
$env:DB_PASSWORD = "<clave de SQL Server>"
```

Estas variables deben definirse en la misma ventana de PowerShell donde se ejecuta la aplicación.

## 4. Compilar y ejecutar

Cada microservicio se compila y ejecuta por separado.

### pedidos-ms

```powershell
cd pedidos-ms
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started PedidosMsApplication`, el servicio está disponible en `http://localhost:8080`.

### logistica-ms

En otra ventana de PowerShell (con sus propias variables de entorno):

```powershell
cd logistica-ms
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started LogisticaMsApplication`, el servicio está disponible en `http://localhost:8081`.

### trabajadores-ms

En otra ventana de PowerShell (con sus propias variables de entorno):

```powershell
cd trabajadores-ms
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started TrabajadoresMsApplication`, el servicio está disponible en `http://localhost:8082`.

### autenticacion-ms

En otra ventana de PowerShell (con sus propias variables de entorno):

```powershell
cd autenticacion-ms
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started AutenticacionMsApplication`, el servicio está disponible en `http://localhost:8083`.

### Ejecutar el .jar generado

Después de `clean package`, el archivo queda en `target/`:

```powershell
java -jar target\pedidos-ms-0.0.1-SNAPSHOT.jar
```

## Ejecución con Docker

Levanta SQL Server y los cuatro microservicios en contenedores, sin instalar Java ni SQL Server en el equipo. Solo se necesita **Docker Desktop**.

### Archivos

| Archivo | Función |
|---|---|
| `<servicio>/Dockerfile` | Imagen del microservicio, en dos etapas: compila con JDK y ejecuta solo con JRE |
| `<servicio>/.dockerignore` | Excluye `target/`, Postman y documentación del contexto de build |
| `docker-compose.yml` | SQL Server, inicialización de bases y los cuatro microservicios en una red interna |
| `docker/db-init/init-db.sh` | Ejecuta los scripts de `sql/` la primera vez (solo crea las bases que faltan) |
| `.env.example` | Plantilla de la clave de SQL Server; se copia como `.env`, que no se sube a Git |

### Buenas prácticas aplicadas en los Dockerfile

| Práctica | Cómo se aplica |
|---|---|
| Build multi-etapa | El JDK y Maven quedan en la etapa `build`; la imagen final solo trae el JRE (Alpine) |
| Caché de dependencias | Se copia primero el `pom.xml` y se ejecuta `dependency:go-offline`; cambiar código no vuelve a descargar dependencias |
| Capas de Spring Boot | El jar se extrae en capas (`dependencies`, `spring-boot-loader`, `snapshot-dependencies`, `application`); al cambiar el código solo cambia la última |
| Usuario sin privilegios | El proceso corre como `spring`, no como `root` |
| Healthcheck | `HEALTHCHECK` consulta `/actuator/health`, que incluye la conexión a SQL Server |
| Memoria de la JVM | `-XX:MaxRAMPercentage=75.0` ajusta la JVM al límite del contenedor |
| Sin secretos en la imagen | Las credenciales llegan por variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`) |

### Pasos

```powershell
# 1. Crear el archivo de secretos y editar la clave
copy .env.example .env
notepad .env

# 2. Construir las imágenes y levantar todo
docker compose up -d --build

# 3. Ver el estado (esperar a que los cuatro servicios digan "healthy")
docker compose ps

# 4. Probar
curl.exe http://localhost:8080/actuator/health
curl.exe http://localhost:8080/api/v1/pedidos
```

Los microservicios quedan en los mismos puertos que en local (8080 a 8083), así que las colecciones Postman sirven sin cambios. SQL Server queda accesible desde SSMS en `localhost,14333` con el usuario `sa`.

Comandos útiles:

```powershell
docker compose logs -f pedidos-ms     # ver el log de un servicio
docker compose logs db-init           # ver la creación de las bases
docker compose down                   # detener (los datos se conservan en el volumen)
docker compose down -v                # detener y borrar los datos
```

## Despliegue con Docker Swarm

El archivo `swarm/docker-stack.yml` despliega el sistema completo como un stack de Docker Swarm. A diferencia de `docker-compose.yml`, aquí cada microservicio corre con varias réplicas, todo entra por un único gateway, la clave viaja como *secret*, y los servicios se actualizan sin cortar el servicio.

### Arquitectura del stack

```
                 Cliente (Postman / API Gateway de AWS)
                                  │  :80
                     ┌────────────▼────────────┐
                     │   gateway (nginx) x2    │  routing mesh: responde en cualquier nodo
                     └─┬────────┬────────┬────┬┘
            /pedidos   │        │        │    │  /usuarios /roles /auth
            /personas  │        │        │    │
         ┌─────────────▼┐ ┌─────▼──────┐ ┌▼───────────┐ ┌▼──────────────┐
         │ pedidos-ms x2│ │logistica x2│ │trabajad. x1│ │autenticac. x1 │
         └──────┬───────┘ └─────┬──────┘ └─────┬──────┘ └──────┬────────┘
                └───────────────┴──────┬───────┴───────────────┘
                              red overlay "backend"
                              ┌────────▼─────────┐
                              │ sqlserver x1     │  nodo con etiqueta encomiendas.db=true
                              │ (volumen datos)  │
                              └──────────────────┘
```

| Servicio | Réplicas | Puerto publicado | Imagen |
|---|---|---|---|
| `gateway` | 2 | 80 (único puerto expuesto) | `nginxinc/nginx-unprivileged:stable-alpine` |
| `pedidos-ms` | 2 | — | `encomiendas/pedidos-ms` |
| `logistica-ms` | 2 | — | `encomiendas/logistica-ms` |
| `trabajadores-ms` | 1 | — | `encomiendas/trabajadores-ms` |
| `autenticacion-ms` | 1 | — | `encomiendas/autenticacion-ms` |
| `sqlserver` | 1 | — | `mcr.microsoft.com/mssql/server:2022-latest` |
| `db-init` | 1 (termina) | — | `encomiendas/db-init` |

### Decisiones técnicas del clúster

| Decisión | Motivo | Requisito que atiende |
|---|---|---|
| Varias réplicas por microservicio y `spread: node.id` | Si una réplica o un nodo cae, las demás siguen atendiendo; las réplicas se reparten entre nodos | Disponibilidad, escalabilidad |
| Gateway nginx como única entrada | Los microservicios y la base no publican puertos; `/actuator` no queda expuesto; límite de 20 peticiones/s por IP (responde 429) | Seguridad, mantenibilidad |
| Routing mesh (`mode: ingress`) | El puerto 80 responde en cualquier nodo del clúster, aunque el gateway corra en otro | Disponibilidad |
| IP virtual de cada servicio | El gateway llama a `pedidos-ms:8080` y Swarm reparte entre las réplicas; agregar réplicas no requiere cambiar configuración | Escalabilidad |
| `update_config` con `order: start-first` y `failure_action: rollback` | Las actualizaciones levantan la réplica nueva antes de bajar la antigua; si la nueva no queda sana, Swarm vuelve atrás solo | Disponibilidad, mantenibilidad |
| `restart_policy: any` | Si un microservicio arranca antes que la base y falla, Swarm lo reintenta hasta que conecta | Disponibilidad |
| Healthcheck en cada imagen | Swarm solo envía tráfico a réplicas sanas y reemplaza las que fallan | Disponibilidad |
| Límites de CPU y memoria | Una réplica con problemas no consume los recursos de todo el nodo; la JVM usa el 75 % del límite | Estabilidad |
| SQL Server con 1 réplica y restricción `node.labels.encomiendas.db == true` | El volumen de datos vive en un disco local; fijar el nodo evita que la base se mueva y pierda sus datos | Consistencia de datos |
| Docker secret `mssql_sa_password` | La clave no aparece en variables de entorno ni en `docker inspect`; Spring la lee desde `/run/secrets/DB_PASSWORD` | Seguridad |
| Red `overlay` | Comunica contenedores de distintos nodos como si estuvieran en la misma red | Escalabilidad horizontal |

### Desplegar en este equipo (un nodo manager)

```powershell
docker compose down                 # liberar recursos si estaba corriendo el entorno de compose
copy .env.example .env              # si no existe
powershell -ExecutionPolicy Bypass -File .\swarm\iniciar-swarm.ps1
```

El script inicializa el Swarm, etiqueta el nodo para la base, crea el secret a partir de `.env`, construye las imágenes y despliega el stack. Para revisar el estado:

```powershell
docker stack services encomiendas            # réplicas listas por servicio (ej. 2/2)
docker stack ps encomiendas                  # cada tarea, en qué nodo corre y su estado
docker service logs encomiendas_pedidos-ms   # logs de todas las réplicas de un servicio
```

Todo se consume por el gateway en `http://localhost`. En Postman, importar el entorno `postman/encomiendas-gateway-local.postman_environment.json` y seleccionarlo: las cuatro colecciones pasan a usar el gateway sin cambios.

### Escalar servicios

```powershell
# Escalar hacia arriba (más carga)
docker service scale encomiendas_pedidos-ms=4

# Ver cómo el gateway reparte las peticiones entre las réplicas (cabecera X-Instancia)
powershell -ExecutionPolicy Bypass -File .\swarm\probar-balanceo.ps1

# Escalar hacia abajo
docker service scale encomiendas_pedidos-ms=1

# Escalar varios servicios a la vez
docker service scale encomiendas_logistica-ms=3 encomiendas_trabajadores-ms=2
```

Cada respuesta de los microservicios trae la cabecera `X-Instancia` con el ID del contenedor que la atendió, lo que permite comprobar el balanceo.

### Agregar nodos al clúster

Un clúster Swarm tiene nodos **manager** (administran el clúster y guardan su estado) y **worker** (solo ejecutan contenedores). En producción se usan 1, 3 o 5 managers (número impar, para que siempre haya mayoría) y los workers que haga falta.

**Puertos que deben estar abiertos entre los nodos:**

| Puerto | Protocolo | Uso |
|---|---|---|
| 2377 | TCP | Administración del clúster (solo hacia los managers) |
| 7946 | TCP y UDP | Comunicación entre nodos |
| 4789 | UDP | Tráfico de la red overlay |

**1. En el manager, obtener el comando de unión:**

```bash
docker swarm join-token worker     # para agregar un worker
docker swarm join-token manager    # para agregar otro manager
```

Cada comando imprime una línea como esta:

```bash
docker swarm join --token SWMTKN-1-xxxxxxxx <IP-del-manager>:2377
```

**2. En el nodo nuevo (con Docker instalado), ejecutar esa línea.** El nodo aparece en el clúster:

```bash
docker node ls          # en el manager: lista nodos, rol (Leader / Reachable) y estado
```

**3. Las réplicas se reparten solas.** Swarm coloca las nuevas tareas en el nodo; para redistribuir las existentes:

```bash
docker service update --force encomiendas_pedidos-ms
```

**Otras operaciones de nodos:**

```bash
docker node promote <nodo>                         # worker → manager
docker node demote <nodo>                          # manager → worker
docker node update --availability drain <nodo>     # vaciar un nodo para mantención (sus tareas se mueven)
docker node update --availability active <nodo>    # devolverlo al clúster
docker node update --label-add encomiendas.db=true <nodo>   # elegir el nodo de la base
```

Para que los nodos workers puedan descargar las imágenes, estas deben estar en un registro (en AWS, Amazon ECR). El pipeline CI/CD las publica ahí y despliega con `REGISTRY` y `TAG` apuntando al registro.

### Detener

```powershell
powershell -ExecutionPolicy Bypass -File .\swarm\detener-swarm.ps1          # quita el stack
powershell -ExecutionPolicy Bypass -File .\swarm\detener-swarm.ps1 -Todo    # además borra datos, secret y sale del Swarm
```

## Pipeline CI/CD (GitHub Actions)

El archivo `.github/workflows/ci-cd.yml` se ejecuta automáticamente en cada push a `main`, `develop` o `feature/*`, en cada pull request hacia `main` o `develop`, y a mano desde la pestaña **Actions** (*Run workflow*).

| Etapa | Job | Ramas | Qué hace |
|---|---|---|---|
| 1. Pruebas | `pruebas` (4 en paralelo) | Todas | Instala JDK 25 y ejecuta `mvn verify`: compila, corre las pruebas unitarias y genera el `.jar`. Publica un resumen de pruebas y guarda reportes y `.jar` como artefactos |
| 2. Infraestructura | `infraestructura` | `main` | Guarda las claves en SSM Parameter Store y crea o actualiza toda la infraestructura de AWS con `sam deploy` (CloudFormation) |
| 3. Imágenes | `imagenes` (5 en paralelo) | Todas | Construye las imágenes Docker con caché de capas; en `main` además las publica en Amazon ECR con el SHA del commit y `latest` |
| 4. Despliegue | `despliegue` | `main` | Sube los archivos del stack a S3, ordena al manager (vía Systems Manager, sin SSH) desplegar la versión nueva en Docker Swarm y ejecuta una prueba de humo contra el gateway |

Así, `develop` y `feature/*` validan el código sin tocar la nube, y un merge a `main` lo lleva a producción sin intervención manual.

Trazabilidad: cada ejecución queda asociada al commit que la disparó; las imágenes en ECR se etiquetan con el SHA; el resumen de cada ejecución muestra las pruebas por clase, los recursos creados y la versión desplegada; y el entorno `produccion` de GitHub registra cada despliegue.

### Secrets requeridos en GitHub

*Settings → Secrets and variables → Actions → New repository secret*

| Secret | Uso |
|---|---|
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | Usuario IAM con el que el pipeline opera en AWS |
| `MSSQL_SA_PASSWORD` | Clave de SQL Server en el clúster (se guarda como `SecureString` en SSM y llega a los contenedores como Docker secret) |
| `GATEWAY_SECRET` | Valor compartido entre API Gateway y el gateway del clúster |

## Infraestructura en AWS

Toda la infraestructura está definida como código en `infra/template.yaml` (CloudFormation con la transformación SAM) y la crea el pipeline. No se configura nada a mano en la consola.

| Recurso | Servicio AWS | Detalle |
|---|---|---|
| Registro de imágenes | Amazon ECR | 5 repositorios (`encomiendas/<servicio>`), escaneo de vulnerabilidades al publicar, se conservan las 10 últimas versiones |
| Red | Amazon VPC | VPC `10.20.0.0/16`, subred pública, Internet Gateway |
| Seguridad | Security Group | Solo el puerto 80 abierto hacia afuera; puertos del Swarm (2377, 7946, 4789) solo entre nodos; sin SSH |
| Clúster | Amazon EC2 | 1 manager `c7i-flex.large` (4 GB, aloja SQL Server) y 2 workers `t3.small` (2 GB), Amazon Linux 2023, disco cifrado, IMDSv2 |
| Formación del clúster | SSM Parameter Store | El manager inicia el Swarm y publica su IP y token; los workers los leen y se unen solos |
| IP fija | Elastic IP | Entrada estable del clúster |
| Artefactos de despliegue | Amazon S3 | Archivos del stack por versión (se borran a los 30 días) |
| Claves | SSM Parameter Store | `SecureString` cifrados con KMS |
| Administración remota | AWS Systems Manager | El pipeline ejecuta el despliegue en el manager sin abrir SSH |

### Primer despliegue

1. Crear los 4 secrets de GitHub (tabla de arriba).
2. Llevar los cambios a `main`:
   ```powershell
   git checkout main
   git merge --no-ff develop -m "Release: despliegue en AWS"
   git push origin main
   git checkout develop
   ```
3. En **Actions**, la ejecución de `main` crea la infraestructura (≈ 5 min), publica las imágenes y despliega el stack. El resumen muestra la IP del gateway.

Para ver el clúster desde el PC (con AWS CLI configurado), abrir una sesión en el manager con Systems Manager:

```powershell
aws ssm start-session --target <ManagerInstanceId>
sudo docker node ls
sudo docker stack services encomiendas
```

### Costos y apagado

Con el clúster encendido el costo aproximado es de US$3 a 3,5 por día (cubierto por los créditos del plan gratuito). Para no gastar entre sesiones:

```powershell
powershell -ExecutionPolicy Bypass -File .\infra\apagar-aws.ps1             # apaga los 3 nodos (los datos se conservan)
powershell -ExecutionPolicy Bypass -File .\infra\apagar-aws.ps1 -Encender   # los vuelve a encender
powershell -ExecutionPolicy Bypass -File .\infra\destruir-aws.ps1           # elimina toda la infraestructura
```

## 5. Probar los endpoints

Importar en Postman las colecciones de cada microservicio:

- `pedidos-ms/postman/pedidos-ms.postman_collection.json`
- `logistica-ms/postman/logistica-ms.postman_collection.json`
- `trabajadores-ms/postman/trabajadores-ms.postman_collection.json`
- `autenticacion-ms/postman/autenticacion-ms.postman_collection.json`

Cada colección se ejecuta completa con el **Collection Runner**, en orden. Las peticiones de creación guardan el `id` devuelto en una variable de la colección, así que no hay que copiar IDs a mano. Cada petición tiene un test que valida el código HTTP esperado, y los casos de error validan además el formato del cuerpo.

Para logística, ajustar antes `pedidoId` (un pedido existente) y `conductorId` (un trabajador existente).

### Convenciones de la API

| Situación | Código |
|---|---|
| Creación correcta (incluye cabecera `Location`) | 201 |
| Consulta, actualización o cambio de estado correcto | 200 |
| Eliminación correcta | 204 |
| Datos inválidos, JSON mal formado, parámetro con valor no válido o regla de negocio incumplida | 400 |
| Credenciales incorrectas (solo login) | 401 |
| El recurso o la ruta no existe | 404 |
| Método HTTP no permitido en la ruta | 405 |
| Conflicto con el estado actual: duplicado, transición no permitida, recurso en uso | 409 |
| Error inesperado | 500 |

Todos los errores responden con el mismo formato:

```json
{
  "timestamp": "2026-11-30T10:15:30",
  "status": 409,
  "error": "Conflict",
  "mensaje": "Transición no válida: PENDIENTE_PAGO → ENTREGADO (el siguiente estado permitido es PAGADO)",
  "ruta": "/api/v1/pedidos/1/estado",
  "detalles": []
}
```

En errores de validación, `detalles` trae un elemento por cada campo inválido (por ejemplo `"celular: debe tener 9 dígitos y comenzar con 9"`).

### Arquitectura interna (igual en los cuatro microservicios)

```
com.encomiendas.<servicio>
├── controller      Endpoints REST. Solo recibe DTOs, delega al service y arma la respuesta HTTP.
├── dto             Records de entrada (con validaciones) y de salida. ErrorRespuesta.
├── service         Interfaces con los casos de uso.
│   └── impl        Implementaciones (@Service, @Transactional). Aquí viven las reglas de negocio.
├── repository      Interfaces Spring Data JPA.
├── config          InstanciaFilter: cabecera X-Instancia con el contenedor que respondió.
├── model           Entidades JPA. Nunca salen del service.
└── exception       Excepciones propias y ManejadorGlobalExcepciones (@RestControllerAdvice).
```

| Excepción | Código |
|---|---|
| `RecursoNoEncontradoException` | 404 |
| `SolicitudInvalidaException` | 400 |
| `ConflictoException` | 409 |
| `CredencialesInvalidasException` (autenticacion-ms) | 401 |
| `DataIntegrityViolationException` (restricción de SQL Server) | 409 |

### Endpoints de pedidos (`pedidos-ms`, puerto 8080)

| Método | Ruta | Descripción | Respuesta exitosa |
|---|---|---|---|
| POST | `/api/v1/personas` | Crea un remitente o destinatario | 201 |
| GET | `/api/v1/personas` | Lista las personas | 200 |
| GET | `/api/v1/personas/{id}` | Consulta una persona | 200 |
| PUT | `/api/v1/personas/{id}` | Reemplaza los datos de una persona | 200 |
| DELETE | `/api/v1/personas/{id}` | Elimina una persona sin pedidos | 204 |
| POST | `/api/v1/pedidos` | Crea un pedido (queda en `PENDIENTE_PAGO`) | 201 |
| GET | `/api/v1/pedidos` | Lista todos los pedidos | 200 |
| GET | `/api/v1/pedidos?estado={estado}` | Lista pedidos por estado | 200 |
| GET | `/api/v1/pedidos/{id}` | Consulta un pedido | 200 |
| GET | `/api/v1/pedidos/seguimiento/{codigo}` | Consulta por código de seguimiento | 200 |
| GET | `/api/v1/pedidos/{id}/historial` | Historial de estados del pedido | 200 |
| PUT | `/api/v1/pedidos/{id}` | Modifica el pedido (solo en `PENDIENTE_PAGO`) | 200 |
| PATCH | `/api/v1/pedidos/{id}/estado` | Avanza al siguiente estado | 200 |
| PATCH | `/api/v1/pedidos/{id}/calificacion` | Califica de 1 a 5 (solo `ENTREGADO`) | 200 |
| DELETE | `/api/v1/pedidos/{id}` | Elimina un pedido (solo en `PENDIENTE_PAGO`) | 204 |

Reglas:
- Los estados avanzan de a uno: `PENDIENTE_PAGO → PAGADO → ASIGNADO → EN_TRANSITO → ENTREGADO`. Cada cambio queda en el historial.
- El peso máximo es 50 kg y la declaración de contenido debe aceptarse.
- El remitente y el destinatario deben ser personas distintas.
- Una persona con pedidos no se puede eliminar.

### Endpoints de logística (`logistica-ms`, puerto 8081)

| Método | Ruta | Descripción | Respuesta exitosa |
|---|---|---|---|
| POST | `/api/v1/vehiculos` | Registra un vehículo (patente de 6 caracteres) | 201 |
| GET | `/api/v1/vehiculos` | Lista los vehículos (filtro opcional `?estado=`) | 200 |
| GET | `/api/v1/vehiculos/{id}` | Consulta un vehículo | 200 |
| PUT | `/api/v1/vehiculos/{id}` | Modifica patente y capacidad | 200 |
| PATCH | `/api/v1/vehiculos/{id}/estado` | Cambia el estado (`DISPONIBLE` o `EN_MANTENCION`) | 200 |
| DELETE | `/api/v1/vehiculos/{id}` | Elimina un vehículo sin asignaciones | 204 |
| POST | `/api/v1/rutas` | Crea una ruta | 201 |
| GET | `/api/v1/rutas` | Lista las rutas | 200 |
| GET | `/api/v1/rutas/{id}` | Consulta una ruta | 200 |
| PUT | `/api/v1/rutas/{id}` | Modifica una ruta | 200 |
| DELETE | `/api/v1/rutas/{id}` | Elimina una ruta sin asignaciones | 204 |
| POST | `/api/v1/asignaciones` | Asigna un pedido a un vehículo y una ruta | 201 |
| GET | `/api/v1/asignaciones` | Lista las asignaciones (filtro opcional `?estado=`) | 200 |
| GET | `/api/v1/asignaciones/{id}` | Consulta una asignación | 200 |
| PATCH | `/api/v1/asignaciones/{id}/estado` | Cierra una asignación activa (`FINALIZADA` o `CANCELADA`) | 200 |
| DELETE | `/api/v1/asignaciones/{id}` | Elimina una asignación que no esté activa | 204 |

Reglas:
- El vehículo debe estar `DISPONIBLE` y no tener otra asignación activa.
- El peso del pedido no puede superar la capacidad del vehículo.
- Un pedido no puede tener dos asignaciones activas.
- Un vehículo con una asignación activa no puede pasar a mantención.
- Vehículos y rutas con asignaciones registradas no se eliminan, para no perder la trazabilidad.

**Nota de diseño:** `logistica-ms` no consulta a `pedidos-ms` para conocer el peso del pedido. Por eso el peso se envía en el cuerpo de la asignación.

### Endpoints de trabajadores (`trabajadores-ms`, puerto 8082)

| Método | Ruta | Descripción | Respuesta exitosa |
|---|---|---|---|
| POST | `/api/v1/trabajadores` | Crea un trabajador | 201 |
| GET | `/api/v1/trabajadores` | Lista los trabajadores | 200 |
| GET | `/api/v1/trabajadores/{id}` | Consulta un trabajador | 200 |
| PUT | `/api/v1/trabajadores/{id}` | Reemplaza los datos de un trabajador | 200 |
| PATCH | `/api/v1/trabajadores/{id}/activo` | Invierte el estado activo (sin body) | 200 |
| DELETE | `/api/v1/trabajadores/{id}` | Borra el trabajador de la tabla | 204 |

Reglas:
- `cargoId = 1` corresponde a conductor, que debe tener número de licencia. `cargoId = 2` corresponde a administrativo, que no la necesita. La licencia de un administrativo se guarda vacía aunque se envíe.
- El rut no puede repetirse. La fecha de ingreso no puede ser futura.

### Endpoints de autenticación (`autenticacion-ms`, puerto 8083)

| Método | Ruta | Descripción | Respuesta exitosa |
|---|---|---|---|
| GET | `/api/v1/roles` | Lista los roles con sus permisos | 200 |
| POST | `/api/v1/usuarios` | Crea un usuario con clave y roles | 201 |
| GET | `/api/v1/usuarios` | Lista los usuarios (sin clave) | 200 |
| GET | `/api/v1/usuarios/{id}` | Consulta un usuario | 200 |
| PUT | `/api/v1/usuarios/{id}` | Modifica username, trabajador y roles; la clave solo si se envía | 200 |
| PATCH | `/api/v1/usuarios/{id}/activo` | Invierte el estado activo (sin body) | 200 |
| DELETE | `/api/v1/usuarios/{id}` | Elimina un usuario | 204 |
| POST | `/api/v1/auth/login` | Valida usuario y clave; registra el último acceso | 200 |

Reglas:
- La clave se guarda cifrada con BCrypt; nunca se devuelve en las respuestas.
- Cada usuario queda vinculado a un trabajador (`trabajadorId`) y tiene uno o más roles.
- Los roles se buscan por nombre; si un rol no existe, la operación falla con 404.
- Un usuario inactivo no puede iniciar sesión. El mensaje de error del login es el mismo para usuario inexistente, inactivo o clave incorrecta.

## Pruebas automatizadas

Cada microservicio tiene pruebas unitarias de su capa de servicio (JUnit 5 + Mockito). Los repositorios se simulan, así que las pruebas no necesitan SQL Server y se ejecutan en el pipeline de CI:

```powershell
cd pedidos-ms
.\mvnw.cmd test
```

<!-- Version presentada en el video EP3 -->
