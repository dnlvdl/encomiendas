# destruir-aws.ps1
# Elimina TODA la infraestructura de AWS del proyecto (máquinas, red, registro de imágenes,
# bucket y parámetros). Úsalo al terminar la evaluación para no seguir gastando créditos.
# Uso:  powershell -ExecutionPolicy Bypass -File .\infra\destruir-aws.ps1

param([string]$Stack = "encomiendas", [string]$Region = "us-east-1")

$confirmacion = Read-Host "Esto elimina todo el stack '$Stack' en AWS. Escribe ELIMINAR para continuar"
if ($confirmacion -ne "ELIMINAR") { Write-Host "Cancelado."; exit 0 }

# El bucket debe quedar vacío antes de borrarlo.
$bucket = aws cloudformation describe-stacks --stack-name $Stack --region $Region `
    --query "Stacks[0].Outputs[?OutputKey=='BucketArtefactos'].OutputValue" --output text
if ($bucket -and $bucket -ne "None") {
    Write-Host "Vaciando el bucket $bucket ..."
    aws s3 rm "s3://$bucket" --recursive --region $Region | Out-Null
}

Write-Host "Eliminando el stack $Stack (tarda 5 a 10 minutos)..."
aws cloudformation delete-stack --stack-name $Stack --region $Region
aws cloudformation wait stack-delete-complete --stack-name $Stack --region $Region

Write-Host "Eliminando parámetros seguros..."
aws ssm delete-parameters --region $Region --names "/$Stack/mssql-sa-password" "/$Stack/gateway-secret" | Out-Null

Write-Host "Infraestructura eliminada." -ForegroundColor Green
