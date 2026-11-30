# probar-balanceo.ps1
# Envía varias peticiones al gateway y muestra qué réplica respondió cada una (cabecera X-Instancia).
# Uso:  powershell -ExecutionPolicy Bypass -File .\swarm\probar-balanceo.ps1 [-Ruta /api/v1/pedidos] [-Veces 12]

param(
    [string]$Gateway = "http://localhost",
    [string]$Ruta = "/api/v1/pedidos",
    [int]$Veces = 12
)

$conteo = @{}
for ($i = 1; $i -le $Veces; $i++) {
    try {
        $respuesta = Invoke-WebRequest -Uri ($Gateway + $Ruta) -UseBasicParsing -TimeoutSec 10
        $instancia = $respuesta.Headers["X-Instancia"]
        Write-Host ("{0,2}. HTTP {1}  instancia {2}" -f $i, $respuesta.StatusCode, $instancia)
    } catch {
        $instancia = "error"
        Write-Host ("{0,2}. ERROR {1}" -f $i, $_.Exception.Message) -ForegroundColor Red
    }
    $conteo[$instancia] = 1 + [int]$conteo[$instancia]
}

Write-Host ""
Write-Host "Peticiones por réplica:" -ForegroundColor Cyan
$conteo.GetEnumerator() | Sort-Object Name | Format-Table @{L="Instancia";E={$_.Name}}, @{L="Peticiones";E={$_.Value}} -AutoSize
