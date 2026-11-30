# apagar-aws.ps1
# Detiene (o enciende) las 3 máquinas del clúster para no gastar créditos entre sesiones.
# Los datos y la configuración se conservan; al encender, el Swarm vuelve solo.
# Uso:  powershell -ExecutionPolicy Bypass -File .\infra\apagar-aws.ps1            (apagar)
#       powershell -ExecutionPolicy Bypass -File .\infra\apagar-aws.ps1 -Encender  (encender)

param([switch]$Encender, [string]$Stack = "encomiendas", [string]$Region = "us-east-1")

$ids = aws cloudformation describe-stacks --stack-name $Stack --region $Region `
    --query "Stacks[0].Outputs[?OutputKey=='NodosIds'].OutputValue" --output text
if (-not $ids -or $LASTEXITCODE -ne 0) { throw "No se encontró el stack '$Stack' en $Region" }
$lista = $ids -split ","

if ($Encender) {
    aws ec2 start-instances --region $Region --instance-ids $lista | Out-Null
    Write-Host "Encendiendo $($lista.Count) nodos..."
    aws ec2 wait instance-running --region $Region --instance-ids $lista
    Write-Host "Nodos encendidos. El Swarm y los servicios tardan 2 a 4 minutos en quedar listos." -ForegroundColor Green
} else {
    aws ec2 stop-instances --region $Region --instance-ids $lista | Out-Null
    Write-Host "Apagando $($lista.Count) nodos..."
    aws ec2 wait instance-stopped --region $Region --instance-ids $lista
    Write-Host "Nodos apagados. Solo se cobran los discos y la IP fija (centavos por día)." -ForegroundColor Green
}
