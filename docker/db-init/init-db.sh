#!/bin/bash
# Crea las bases de datos del sistema ejecutando los scripts de la carpeta sql/.
# Solo crea las bases que no existen, así que se puede ejecutar varias veces sin romper datos.
set -euo pipefail

SQLCMD=/opt/mssql-tools18/bin/sqlcmd
HOST="${DB_HOST:-sqlserver}"

# En Docker Swarm la clave llega como secret (archivo); con docker compose, como variable.
if [ -z "${MSSQL_SA_PASSWORD:-}" ] && [ -n "${MSSQL_SA_PASSWORD_FILE:-}" ]; then
    MSSQL_SA_PASSWORD=$(cat "$MSSQL_SA_PASSWORD_FILE")
fi

conectar() {
    # -C confía en el certificado autofirmado del contenedor; -b corta ante el primer error SQL;
    # -I activa QUOTED_IDENTIFIER (como SSMS), necesario para el índice filtrado de LogisticaDB.
    "$SQLCMD" -S "$HOST" -U sa -P "$MSSQL_SA_PASSWORD" -C -b -I "$@"
}

echo "Esperando a SQL Server en $HOST ..."
for intento in $(seq 1 60); do
    if conectar -Q "SELECT 1" > /dev/null 2>&1; then
        echo "SQL Server responde (intento $intento)."
        break
    fi
    if [ "$intento" -eq 60 ]; then
        echo "SQL Server no respondió a tiempo." >&2
        exit 1
    fi
    sleep 3
done

crear_si_falta() {
    local base=$1
    shift
    local existe
    existe=$(conectar -h -1 -W -Q "SET NOCOUNT ON; SELECT CASE WHEN DB_ID('$base') IS NULL THEN 0 ELSE 1 END" | tr -d '[:space:]')
    if [ "$existe" = "1" ]; then
        echo "$base ya existe: se omite."
        return
    fi
    for script in "$@"; do
        echo "Ejecutando $script ..."
        conectar -f 65001 -i "/sql/$script"
    done
    echo "$base creada."
}

crear_si_falta PedidosDB       01_PedidosDB.sql 03_datos_prueba_PedidosDB.sql
crear_si_falta LogisticaDB     02_LogisticaDB.sql
crear_si_falta TrabajadorDB    04_TrabajadorDB.sql
crear_si_falta AutenticacionDB 05_AutenticacionDB.sql

echo "Bases de datos listas."
