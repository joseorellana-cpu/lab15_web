# Lab 15 – Observabilidad (Actuator, Prometheus y Grafana)

Continuación del Lab 14 (Config Server + Resilience4j). Se agrega observabilidad a los microservicios:

- **Actuator** expone salud, métricas y estado de Resilience4j en `/actuator`.
- **Micrometer + Prometheus** (`micrometer-registry-prometheus`) publica las métricas en `/actuator/prometheus`.
- **Prometheus** (puerto 9090) lee esas métricas cada 5 s.
- **Grafana** (puerto 3000) usa Prometheus como fuente de datos y muestra un dashboard de los servicios.

## Cambios en los servicios

`categoria-service`, `producto-service`, `cliente-service`, `pedido-service` y `gateway-service` tienen en su `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

Y en la configuración (en el [config-repo](https://github.com/joseorellana-cpu/config-repo) y, como respaldo, en el `application.yaml` de cada servicio):

```yaml
management:
  endpoints:
    web:
      exposure:
        include: "*"
  endpoint:
    health:
      show-details: always
  prometheus:
    metrics:
      export:
        enabled: true
  metrics:
    tags:
      application: ${spring.application.name}   # etiqueta para filtrar por servicio en Grafana
    distribution:
      percentiles-histogram:
        http.server.requests: true              # permite calcular la latencia p95
```

Como el Config Server tiene prioridad sobre el `application.yaml` local, la lista `include` también se cambió a `"*"` en el config-repo.

## Endpoints de observabilidad

| Servicio | Actuator | Prometheus |
|---|---|---|
| categoria-service | http://localhost:8082/actuator | http://localhost:8082/actuator/prometheus |
| producto-service | http://localhost:8083/actuator | http://localhost:8083/actuator/prometheus |
| cliente-service | http://localhost:8084/actuator | http://localhost:8084/actuator/prometheus |
| pedido-service | http://localhost:8085/actuator | http://localhost:8085/actuator/prometheus |
| gateway-service | http://localhost:8080/actuator | http://localhost:8080/actuator/prometheus |

Otros endpoints útiles: `/actuator/health`, `/actuator/metrics`, `/actuator/metrics/http.server.requests`, `/actuator/circuitbreakers`, `/actuator/bulkheads`.

## Prometheus

1. Descargar Prometheus para Windows desde https://prometheus.io/download/ y descomprimir en `C:\Prometheus`.
2. Copiar [`observabilidad/prometheus/prometheus.yml`](observabilidad/prometheus/prometheus.yml) a `C:\Prometheus\prometheus.yml`. Tiene un *job* por servicio con `metrics_path: /actuator/prometheus`.
3. Ejecutar:

   ```
   C:\Prometheus> prometheus.exe --config.file=prometheus.yml
   ```

4. Abrir http://localhost:9090/targets: los 5 servicios deben estar en estado **UP**.
5. Consultas de ejemplo en http://localhost:9090/query:
   - `up{job=~".*-service"}`
   - `sum by (application) (rate(http_server_requests_seconds_count{uri!~"/actuator.*"}[1m]))`
   - `resilience4j_circuitbreaker_state{state="open"}`

## Grafana

1. Descargar Grafana para Windows desde https://grafana.com/grafana/download y descomprimir en `C:\Grafana` (o usar el instalador).
2. Ejecutar `bin\grafana.exe server` (o iniciar el servicio de Windows) y abrir http://localhost:3000/login. Usuario `admin`, contraseña `admin`: la primera vez pide cambiarla.
3. **Conectar con Prometheus:** *Connections → Data sources → Add data source → Prometheus*, URL `http://localhost:9090`, **Save & test**. Debe aparecer “Successfully queried the Prometheus API”.
4. **Dashboard:** *Dashboards → New → Import* y pegar [`observabilidad/grafana/dashboards/lab15-microservicios.json`](observabilidad/grafana/dashboards/lab15-microservicios.json). Tiene estos paneles:
   - servicios activos (`up`);
   - peticiones por segundo;
   - latencia p95;
   - respuestas por código HTTP;
   - memoria heap y CPU;
   - llamadas fallidas o no permitidas del Circuit Breaker;
   - estado de los Circuit Breakers;
   - capacidad libre de los Bulkheads.

La carpeta `observabilidad/grafana/provisioning/` permite cargar la fuente de datos y el dashboard automáticamente, si se copia en `C:\Grafana\conf\provisioning\`.

## Prueba de falla observada

Al detener `categoria-service`:

- En Prometheus su target pasa a **DOWN** (`up = 0`).
- En Grafana el panel “Servicios activos” lo muestra en rojo.
- Las llamadas de `producto-service` a categoría aparecen como fallidas o no permitidas, y el Circuit Breaker `categoriaService` pasa a `open`.

Los productos siguen respondiendo con “Categoría temporal no disponible”. Así, la observabilidad permite ver la falla y la resiliencia la contiene.

## Conclusiones

1. Actuator da, sin escribir código, información de salud (base de datos, Eureka, Config Server, disco) y métricas de la JVM, de HTTP y de Resilience4j de cada microservicio.
2. Micrometer funciona como una capa común: con solo agregar `micrometer-registry-prometheus`, las mismas métricas se publican en el formato de texto que entiende Prometheus.
3. Prometheus centraliza las métricas de todos los servicios usando *pull*. La página de *targets* muestra al instante qué servicio está caído.
4. Grafana convierte las consultas PromQL en dashboards (tráfico, latencia p95, errores, memoria y estado de los Circuit Breakers) y sirve para vigilar el sistema completo en una sola vista.
5. Centralizar la configuración de `management` en el config-repo permite activar la observabilidad en todos los servicios a la vez. Junto con Resilience4j se puede detectar, contener y analizar una falla.

---

# Lab 14 – Config Server y Resiliencia

Continuación del Lab 13 (Eureka + API Gateway). Se agrega:

- **config-server (8888):** configuración centralizada leída desde GitHub ([config-repo](https://github.com/joseorellana-cpu/config-repo)).
- **Resilience4j:** Circuit Breaker, Retry y Bulkhead en las llamadas Feign entre servicios.

## Config Server

Cada microservicio solo conserva en `application.yaml` su nombre, el perfil activo y la importación del Config Server:

```yaml
spring:
  application:
    name: producto-service
  profiles:
    active: dev
  config:
    import: optional:configserver:http://localhost:8888
```

Se eliminaron los `application-dev.yml`: puerto, base de datos, Eureka, timeouts de Feign y Resilience4j están en el `config-repo`:

| Archivo del config-repo | Contenido |
|---|---|
| `{servicio}.yml` | común: JPA, `mensaje.texto`, Eureka, Actuator, Resilience4j |
| `{servicio}-dev.yml` | puerto 808x y base `bd_*_dev` |
| `{servicio}-prod.yml` | puerto 909x y servidor de producción |
| `{servicio}-demora.yml` | demora simulada para las pruebas de resiliencia |

**Pruebas:**

- http://localhost:8888/categoria-service/default
- http://localhost:8888/producto-service/dev
- `GET /api/{categorias|productos|clientes|pedidos}/config` en cada servicio (o por el gateway) muestra el `mensaje.texto` y el ambiente recibidos del Config Server.

## Resiliencia (Resilience4j)

| Consumidor → servicio | Patrones | Clase | Fallback |
|---|---|---|---|
| producto → categoria | Retry + Circuit Breaker + Bulkhead | `CategoriaCircuitService` | categoría `"Categoría temporal no disponible"` |
| cliente → pedido | Circuit Breaker | `PedidoCircuitService` | lista vacía y `pedidosDisponibles: false` |
| pedido → cliente | **Retry** + Circuit Breaker | `ClienteResilienteService` | cliente `"Cliente temporal no disponible"` |
| pedido → producto | **Bulkhead** + Circuit Breaker | `ProductoResilienteService` | producto `"Producto temporal no disponible"` |

Endpoints nuevos:

- `GET /api/clientes/{id}/pedidos`: cliente-service consulta a pedido-service.
- `GET /api/pedidos/cliente/{clienteId}`: pedidos de un cliente (lo consume cliente-service).
- Actuator: `/actuator/health`, `/actuator/circuitbreakers`, `/actuator/retries`, `/actuator/bulkheads`.

Configuración (en `config-repo`):

| Instancia | Parámetros |
|---|---|
| Circuit Breakers | ventana 5, mínimo 3 llamadas, 50 % de fallas, 10 s abierto (`clienteService`: ventana 10, mínimo 5, para que el Retry complete sus 3 intentos) |
| `categoriaRetry`, `clienteRetry` | 3 intentos cada 2 s |
| `categoriaBulkhead`, `productoBulkhead` | 2 llamadas simultáneas, espera máxima 1 s |
| Feign en pedido-service | cliente-service 3 s y producto-service 15 s de *read-timeout* |

Un `404` (registro inexistente) no cuenta como falla: está en `ignoreExceptions` y su fallback devuelve `null`, igual que en el Lab 13.

### Simular demoras

La demora (`simulacion.demora-ms`) se aplica en `GET /{id}` de categoria (10 s), cliente (5 s) y producto (10 s). Se activa sin tocar el código, agregando el perfil `demora` al servicio lento:

```
SPRING_PROFILES_ACTIVE=dev,demora
```

(en IntelliJ: *Run → Edit Configurations → Active profiles* = `dev,demora`)

### Escenarios de prueba

Orden de arranque: `config-server` → `eureka-server` → servicios → `gateway-service`.

1. **Circuit Breaker (producto → categoria):** `GET http://localhost:8083/api/productos` devuelve la categoría real. Detener categoria-service y repetir: la categoría pasa a ser `"Categoría temporal no disponible"` y en consola aparece `Fallback ejecutado - Circuit Breaker activado`.
2. **Circuit Breaker (cliente → pedido):** `GET http://localhost:8084/api/clientes/1/pedidos`. Detener pedido-service: responde con `pedidosDisponibles: false` en lugar de un error.
3. **Retry (pedido → cliente):** iniciar cliente-service con el perfil `dev,demora` (5 s). `GET http://localhost:8085/api/pedidos/1`: cada intento supera el *timeout* de 3 s, la consola muestra 3 veces `Llamando a cliente-service...` y luego el fallback.
4. **Bulkhead (pedido → producto):** iniciar producto-service con `dev,demora` (10 s) y abrir varias pestañas con `GET http://localhost:8085/api/pedidos`. Dos solicitudes esperan la respuesta lenta y las demás reciben `"Producto temporal no disponible"` en 1 s.

**Retry vs. Bulkhead:** Retry repite una llamada que falló, así que conviene ante fallas pasajeras (un *timeout* puntual o un reinicio), pero ante un servicio lento multiplica la espera. Bulkhead no repite: limita cuántas llamadas simultáneas pueden ocupar hilos esperando a un servicio lento, para que ese servicio no agote los recursos del consumidor. Se usa cuando la dependencia está saturada o responde lento.

## Observaciones

1. La guía coloca `fallbackMethod` en `@Bulkhead`, `@Retry` y `@CircuitBreaker` a la vez. Como Resilience4j ejecuta `Retry(CircuitBreaker(Bulkhead(llamada)))`, el fallback interno responde primero y el Retry nunca reintenta. Por eso el fallback solo va en la anotación más externa.
2. Las anotaciones de Resilience4j necesitan `spring-boot-starter-aop`, que no aparece en el `pom.xml` de la guía.
3. Sin `ignoreExceptions`, un `404` de Feign abría el Circuit Breaker y se reintentaba como si el servicio estuviera caído.
4. El *read-timeout* de Feign define cuándo una demora se vuelve una falla: 3 s para que se vea el Retry con cliente-service y 15 s para que las llamadas lentas ocupen el Bulkhead.
5. Al registrar un producto o un pedido se sigue llamando directamente con Feign (sin fallback), porque guardar datos con una categoría o un cliente "temporal" sería incorrecto.

## Conclusiones

1. El Config Server separa la configuración del código: se cambia un puerto, una base de datos o un parámetro de resiliencia en GitHub sin recompilar.
2. Los perfiles del config-repo (`dev`, `prod`, `demora`) permiten reutilizar la misma imagen del servicio en distintos escenarios.
3. El Circuit Breaker evita fallas en cascada: si categoria-service cae, producto-service sigue respondiendo con datos parciales.
4. Retry y Bulkhead resuelven problemas distintos (fallas pasajeras frente a saturación) y su efecto depende de los *timeouts* configurados.
5. Actuator (`/actuator/circuitbreakers`) permite observar el estado CLOSED/OPEN/HALF_OPEN de cada circuito y justificar el comportamiento observado.

---

# Lab 13: Service Discovery y API Gateway

Sistema de pedidos con **seis proyectos Spring Boot**. Todos los clientes externos (Postman,
frontend) entran por un único punto, el **API Gateway (8080)**. El gateway consulta a
**Eureka (8761)** y enruta cada petición al microservicio que corresponde. Cada
microservicio tiene su propia base de datos MySQL y se comunica con los demás **solo por REST
mediante OpenFeign**, usando el nombre lógico registrado en Eureka.

## Arquitectura

```
                         Cliente (Postman / Frontend)
                                     │  http://localhost:8080/api/...
                                     ▼
                       ┌───────────────────────────┐
                       │   gateway-service :8080   │  enrutamiento por Path + lb://
                       └─────────────┬─────────────┘
                                     │ consulta instancias
                       ┌─────────────▼─────────────┐
                       │   eureka-server  :8761    │  registro y descubrimiento
                       └─────────────▲─────────────┘
              ┌──────────────┬───────┴───────┬──────────────┐  (todos se registran)
              │              │               │              │
     categoria-service  producto-service  cliente-service  pedido-service
          :8082     ◄─Feign─   :8083          :8084     ─Feign─►  :8085
     bd_categoria_dev   bd_producto_dev   bd_cliente_dev    bd_pedido_dev
                                                  ▲               │
                                                  └─────Feign─────┘ (cliente y producto)
```

| Componente | Rol |
|---|---|
| **Eureka Server** | Registro de servicios. Cada instancia se registra con su `spring.application.name`. |
| **API Gateway** | Punto de entrada único. Enruta según el `Path` hacia `lb://nombre-servicio`, y Spring Cloud LoadBalancer elige la instancia. |
| **Microservicios** | Lógica de negocio y persistencia propias (*database per service*). |
| **OpenFeign** | Comunicación interna entre servicios por nombre lógico. |

## Tecnologías
- Java 17, Spring Boot 3.5.14, Spring Cloud 2025.0.0
- Spring Cloud Gateway (WebFlux), Spring Cloud LoadBalancer, Spring Boot Actuator
- Netflix Eureka Server / Client, Spring Cloud OpenFeign
- Spring Web, Spring Data JPA, Bean Validation, Lombok
- MySQL 8 (también probado con MariaDB 10.4 de XAMPP)
- Maven (se incluye `mvnw` en cada proyecto)

## Requisitos
- JDK 17 o superior (probado con JDK 21)
- MySQL en `localhost:3306`, usuario `root` y contraseña vacía
- Puertos libres: 8761, 8080 y 8082 a 8085
- Postman (o curl)

## Servicios y puertos
| Servicio | Puerto | Base de datos | Consume a |
|---|---|---|---|
| eureka-server | 8761 | — | — |
| gateway-service | **8080** | — | todos (vía `lb://`) |
| categoria-service | 8082 | bd_categoria_dev | — |
| producto-service | 8083 | bd_producto_dev | categoria-service |
| cliente-service | 8084 | bd_cliente_dev | — |
| pedido-service | 8085 | bd_pedido_dev | cliente-service, producto-service |

## Puesta en marcha
1. Crear las bases de datos:
   ```bash
   mysql -u root < database/crear_bases.sql
   ```
2. Levantar los servicios **en este orden**, cada uno en su propia terminal (o con Run en el IDE):
   1. `eureka-server`
   2. `categoria-service`
   3. `producto-service`
   4. `cliente-service`
   5. `pedido-service`
   6. `gateway-service`
   ```bash
   cd eureka-server && ./mvnw spring-boot:run
   ```
3. Abrir http://localhost:8761 y comprobar que aparecen las **5 instancias**: CATEGORIA, PRODUCTO,
   CLIENTE, PEDIDO y GATEWAY.
4. Esperar unos 30 segundos tras el registro: el gateway refresca su caché de instancias
   periódicamente. Si se adelanta, responderá `503`.

## Rutas expuestas por el gateway (puerto 8080)

### Rutas explícitas (`spring.cloud.gateway.routes`)
| Id | Predicado `Path` | Destino |
|---|---|---|
| categoria-service | `/api/categorias/**` | `lb://categoria-service` |
| producto-service | `/api/productos/**` | `lb://producto-service` |
| cliente-service | `/api/clientes/**` | `lb://cliente-service` |
| pedido-service | `/api/pedidos/**` | `lb://pedido-service` |

### Rutas automáticas (discovery locator)
Con `discovery.locator.enabled: true` y `lower-case-service-id: true`, cada servicio de Eureka
también responde con su nombre como prefijo:
`http://localhost:8080/{nombre-servicio}/...`, por ejemplo
`http://localhost:8080/pedido-service/api/pedidos/1`.

### Endpoints de negocio (todos vía `http://localhost:8080`)
| Servicio | Método | Ruta |
|---|---|---|
| categoria | POST, GET | `/api/categorias` |
| categoria | GET, PUT, DELETE | `/api/categorias/{id}` |
| producto | POST, GET | `/api/productos` |
| producto | GET, PUT, DELETE | `/api/productos/{id}` |
| cliente | POST, GET | `/api/clientes` |
| cliente | GET, PUT, DELETE | `/api/clientes/{id}` |
| pedido | POST, GET | `/api/pedidos` |
| pedido | GET | `/api/pedidos/{id}` (pedido + cliente + producto) |
| pedido | PUT | `/api/pedidos/{id}/anular`, `/pendiente`, `/atender` |

Los pedidos no se eliminan: no existe DELETE.

### Monitoreo del gateway (Actuator)
- `GET http://localhost:8080/actuator/health`: estado del gateway
- `GET http://localhost:8080/actuator/gateway/routes`: rutas cargadas (explícitas y automáticas)

Las URLs de prueba y los bodies de Postman están en [postman/peticiones.md](postman/peticiones.md).

## Manejo de errores
Cada microservicio tiene un `@RestControllerAdvice` global. El gateway reenvía las respuestas
sin modificarlas:

| Código | Caso |
|---|---|
| 400 | Validación (`@Valid`), JSON mal formado o parámetro inválido |
| 404 | Recurso inexistente (local o remoto), o ruta no publicada en el gateway |
| 405 | Método no permitido (ej. DELETE de pedidos) |
| 409 | DNI de cliente duplicado |
| 503 | Servicio caído o aún no registrado en Eureka |

## Estructura de paquetes
```
com.tecsup.<servicio>
├── model        entidades JPA
├── dto          DTOs (datos remotos y respuesta de error)
├── repository   interfaces JpaRepository
├── services     lógica de negocio
├── controller   controladores REST
├── client       interfaces @FeignClient (solo producto y pedido)
└── exception    excepción 404 y @RestControllerAdvice

com.tecsup.gateway_service
└── GatewayServiceApplication   (toda la configuración está en application.yaml)
```

## Notas
- **Nombres en Spring Cloud 2025.0.0:** al arrancar, el gateway muestra avisos de obsolescencia.
  El laboratorio usa `spring-cloud-starter-gateway` y las claves `spring.cloud.gateway.*`, que
  siguen funcionando porque el Gateway las traduce automáticamente. Sus equivalentes nuevos son
  `spring-cloud-starter-gateway-server-webflux` y `spring.cloud.gateway.server.webflux.*`.
- Con MariaDB (XAMPP), Hibernate muestra el aviso `HHH000511` sobre la versión 5.5.5. No afecta
  al laboratorio.
- Las pruebas `*ApplicationTests` levantan el contexto completo y necesitan MySQL encendido.
  Para compilar sin ejecutarlas: `./mvnw package -DskipTests`.
