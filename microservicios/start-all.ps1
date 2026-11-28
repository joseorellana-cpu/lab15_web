# Levanta todos los microservicios en orden. Ejecutar desde la carpeta microservicios.
$base = Split-Path -Parent $MyInvocation.MyCommand.Path
$services = @('eureka-server','categoria-service','producto-service','cliente-service','pedido-service','gateway-service')
foreach ($s in $services) {
    Write-Host "Iniciando $s..."
    Start-Process powershell -ArgumentList "-NoExit","-Command","cd `"$base\$s`"; .\mvnw.cmd spring-boot:run" -WindowStyle Normal
    Start-Sleep -Seconds 15
}
Write-Host "Todos los servicios lanzados. Verifica Eureka en http://localhost:8761"