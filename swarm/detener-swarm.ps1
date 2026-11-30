# detener-swarm.ps1
# Elimina el stack. Con -Todo también borra el volumen de datos, el secret y sale del Swarm.
# Uso:  powershell -ExecutionPolicy Bypass -File .\swarm\detener-swarm.ps1 [-Todo]

param([switch]$Todo)

docker stack rm encomiendas
if ($Todo) {
    Write-Host "Esperando a que terminen los contenedores..."
    Start-Sleep -Seconds 20
    docker volume rm encomiendas_sqlserver-data 2>$null
    docker secret rm mssql_sa_password 2>$null
    docker swarm leave --force
}
