# Laboratorio 15: Implementación de Observabilidad

Proyecto de microservicios Spring Boot con observabilidad completa (Actuator, Prometheus, Grafana) y panel web de monitoreo.

## Estructura
- `microservicios/` - Sistema de microservicios (Eureka, Gateway, categoria, producto, cliente, pedido).
- `web/` - Panel web estático (React CDN) de monitoreo.
- `evidencias/` - Capturas de evidencia.
- `INFORME_LAB15_OBSERVABILIDAD.docx` - Informe completo del laboratorio.

## Ejecución
1. Crear bases de datos: `mysql -u root < microservicios/database/crear_bases.sql`
2. Levantar servicios: `cd microservicios && .\start-all.ps1`
3. Prometheus: copiar `microservicios/prometheus.yml` a `C:\prometheus\prometheus.yml` y ejecutar `prometheus.exe --config.file=prometheus.yml`
4. Grafana: instalar y agregar data source Prometheus (http://localhost:9090).
5. Panel web: abrir `web/index.html`.
