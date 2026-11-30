# iniciar-swarm.ps1
# Inicializa Docker Swarm en este equipo (nodo manager), crea el secret de la base,
# construye las imágenes y despliega el stack completo.
# Uso (desde la raíz del proyecto):  powershell -ExecutionPolicy Bypass -File .\swarm\iniciar-swarm.ps1

# Sin ErrorActionPreference=Stop: en Windows PowerShell los mensajes de docker por stderr
# se tratarían como errores fatales. Cada paso revisa $LASTEXITCODE.
$raiz = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location $raiz

function Paso($texto) { Write-Host ""; Write-Host "=== $texto ===" -ForegroundColor Cyan }

# 0. El entorno de docker compose usa el mismo volumen de datos: se detiene para no compartirlo.
Paso "0. Deteniendo el entorno de docker compose (si estaba corriendo)"
docker compose down

# 1. Swarm activo (si ya lo está, se omite)
Paso "1. Inicializando Docker Swarm"
$estado = docker info --format "{{.Swarm.LocalNodeState}}"
if ($estado -eq "active") {
    Write-Host "Este nodo ya pertenece a un Swarm."
} else {
    docker swarm init 2>$null
    if ($LASTEXITCODE -ne 0) {
        # Docker Desktop puede tener varias interfaces; se anuncia la local.
        docker swarm init --advertise-addr 127.0.0.1
    }
}
docker node ls

# 2. Etiqueta del nodo que guarda la base de datos (restricción de ubicación de sqlserver)
Paso "2. Marcando este nodo para alojar SQL Server"
$nodo = docker info --format "{{.Swarm.NodeID}}"
docker node update --label-add encomiendas.db=true $nodo | Out-Null
Write-Host "Etiqueta encomiendas.db=true agregada al nodo $nodo"

# 3. Secret con la clave de SQL Server (se lee desde .env y nunca queda en el código)
Paso "3. Creando el secret mssql_sa_password"
$existe = docker secret ls --filter name=mssql_sa_password --format "{{.Name}}"
if ($existe -eq "mssql_sa_password") {
    Write-Host "El secret ya existe."
} else {
    if (-not (Test-Path ".env")) { throw "Falta el archivo .env (copy .env.example .env)" }
    $linea = Get-Content ".env" | Where-Object { $_ -match "^MSSQL_SA_PASSWORD=" } | Select-Object -First 1
    if (-not $linea) { throw "El archivo .env no tiene MSSQL_SA_PASSWORD" }
    $clave = $linea.Substring("MSSQL_SA_PASSWORD=".Length).Trim()
    # Se escribe sin salto de línea final para que la clave llegue exacta al contenedor.
    $temporal = New-TemporaryFile
    [IO.File]::WriteAllText($temporal.FullName, $clave)
    try {
        docker secret create mssql_sa_password $temporal.FullName | Out-Null
    } finally {
        Remove-Item $temporal.FullName -Force
    }
    Write-Host "Secret creado."
}

# 4. Imágenes (Swarm no construye: usa imágenes ya existentes)
Paso "4. Construyendo imágenes"
docker compose build
if ($LASTEXITCODE -ne 0) { throw "Falló la construcción de imágenes" }

# 5. Despliegue del stack
Paso "5. Desplegando el stack 'encomiendas'"
docker stack deploy -c swarm/docker-stack.yml encomiendas
if ($LASTEXITCODE -ne 0) { throw "Falló el despliegue del stack" }

Write-Host ""
Write-Host "Stack desplegado. Los servicios tardan 1 a 3 minutos en quedar listos." -ForegroundColor Green
Write-Host "Revisar estado:   docker stack services encomiendas"
Write-Host "Gateway:          http://localhost/api/v1/pedidos"
