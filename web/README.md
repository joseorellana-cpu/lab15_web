# Panel Web de Observabilidad

Dashboard estático (HTML + React vía CDN) para monitorear los microservicios Spring Boot.

## Uso
1. Levantar los microservicios (ver `../microservicios/README.md`).
2. Abrir `index.html` en el navegador (doble clic o servir con `npx serve .`).
3. El panel consulta `http://localhost:<puerto>/actuator/health` y muestra estado UP/DOWN.
4. Enlaces directos a Prometheus (9090), Grafana (3000) y Eureka (8761).

## Notas
- Los navegadores pueden bloquear peticiones cross-origin (CORS) a los actuator. Si ves DOWN por CORS, sirve este panel con un servidor local y habilita CORS en los servicios, o consulta los endpoints directamente.
- Métricas Prometheus expuestas en `/actuator/prometheus` de cada servicio.
