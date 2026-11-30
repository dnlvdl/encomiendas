# syntax=docker/dockerfile:1
# Imagen de un solo uso que crea las bases del sistema con los scripts de sql/.
# Se construye desde la raíz del repositorio:
#   docker build -f docker/db-init/Dockerfile -t encomiendas/db-init .
# Usa la imagen de SQL Server solo porque trae sqlcmd (mssql-tools18); no levanta un servidor.
FROM mcr.microsoft.com/mssql/server:2022-latest

COPY sql/01_PedidosDB.sql sql/02_LogisticaDB.sql sql/03_datos_prueba_PedidosDB.sql \
     sql/04_TrabajadorDB.sql sql/05_AutenticacionDB.sql /sql/
COPY docker/db-init/init-db.sh /scripts/init-db.sh

ENTRYPOINT ["bash", "/scripts/init-db.sh"]
