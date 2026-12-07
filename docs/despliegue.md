# Despliegue en Apache Tomcat externo

## Preparar PostgreSQL

Solicita al responsable institucional el nombre de base, esquema, usuario, contraseña, modo TLS y permisos autorizados. Conéctate desde la red institucional autorizada. Ejecuta el SQL en tu esquema con el propietario o rol de inicialización autorizado. El comando usa un nombre de esquema PostgreSQL válido y una cuenta con permiso para crear tablas e índices.

```bash
PGOPTIONS="-c search_path=$DB_SCHEMA" psql \
  -h 172.17.42.121 -p 5432 -U "$DB_USER" -d "$DB_NAME" \
  -v ON_ERROR_STOP=1 -f database/museo_shanghai.sql
```

La cuenta que ejecutará la aplicación requiere acceso al esquema, lectura y escritura de las tablas de la aplicación y uso de sus secuencias de identidad. Configura el modo `DB_SSLMODE` exigido por el servidor. Para `verify-full`, usa un nombre de host que coincida con el certificado y la CA indicada por el laboratorio. Puedes configurar la CA con los mecanismos de trust store o SSL de PostgreSQL acordados con el operador.

## Preparar Tomcat

1. Comprueba que el servicio usa JDK 25 y Apache Tomcat 10.1.x. Compila con `mvn clean verify` y conserva `target/museo-shanghai.war`.
2. Define en el entorno del **proceso de Tomcat** `SPRING_PROFILES_ACTIVE=prod`, `DB_HOST=172.17.42.121`, `DB_PORT=5432`, `DB_NAME`, `DB_SCHEMA`, `DB_USER`, `DB_PASSWORD` y `DB_SSLMODE`. En un Tomcat Unix administrado manualmente puede utilizarse un archivo privado `CATALINA_BASE/bin/setenv.sh`. Si el servicio se gestiona con systemd o una plataforma docente, usa su mecanismo de secretos o variables.
3. Define temporalmente `MUSEO_ADMIN_EMAIL` y `MUSEO_ADMIN_PASSWORD`, y opcionalmente las variables `MUSEO_EMPLEADO_*` para aprovisionar las cuentas iniciales. Retíralas del entorno una vez verificado el acceso.
4. Copia el WAR conservando el nombre a `CATALINA_BASE/webapps/` o usa el mecanismo institucional de despliegue. El contexto esperado es `/museo-shanghai`. El conector institucional indicado es `172.17.42.107:8085`.
5. Accede por HTTPS mediante el conector TLS o el proxy institucional. En producción la cookie lleva `Secure`, `HttpOnly` y `SameSite=Lax`. Si la política de Tomcat impide cargar `META-INF/context.xml`, configura el mismo `CookieProcessor` en el descriptor de contexto administrado de la aplicación.
6. Consulta los registros del arranque. Verifica la portada, el inicio de sesión por HTTPS y el catálogo. Después realiza el alta, aprobación y una compra simulada con una cuenta de prueba autorizada.

Los eventos de auditoría usan la dirección remota vista por Tomcat. Si existe un proxy inverso, el administrador debe configurar una `RemoteIpValve` con la lista de proxies de confianza correspondiente para conservar la IP original.

La verificación de entrega se hizo en Tomcat externo local y PostgreSQL local. Las credenciales, la red, el proxy HTTPS y el despliegue institucional quedan a cargo del responsable del laboratorio.
